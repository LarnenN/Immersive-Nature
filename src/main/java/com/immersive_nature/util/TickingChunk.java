package com.immersive_nature.util;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/**
 * Immersive Nature: reads for code that runs during a chunk's random ticks (water erosion and soaking, the water
 * random tick, grass spreading, snow and ice). The level reads a block by first looking up its chunk, and in random
 * ticks that lookup usually misses Minecraft's small chunk cache (each tick jumps to another chunk), which made it the
 * most expensive part of these ticks. A block inside the chunk being ticked is read straight from that chunk, which
 * the server is holding anyway (vanilla's random tick reads its blocks the same way); any other block is read from
 * the level as before. Same blocks, same results.
 */
public final class TickingChunk {
    private TickingChunk() {
    }

    /** Implemented by ServerLevel (ServerLevelChunkTickMixin): the chunk whose random ticks run right now, or null. */
    public interface Holder {
        @Nullable
        LevelChunk immersiveNature$tickingChunk();

        /** The level's biome lookup, but reading the biomes of the ticked chunk straight from that chunk. */
        net.minecraft.world.level.biome.BiomeManager immersiveNature$tickBiomes();

        /** The biomes looked up in this chunk tick, or null outside of it and on any other thread. */
        @Nullable
        Memo immersiveNature$biomeMemo();

        /** The "cold enough to snow" answers of this chunk tick, or null outside of it and on any other thread. */
        @Nullable
        Memo immersiveNature$coldMemo();
    }

    /**
     * The last few answers of one chunk tick, by block position: snow, growths and erosion often ask about the same
     * block two or three times in a row (its biome, whether it is cold there). Nothing changes these answers during a
     * chunk tick (the season moves on only after all chunks ticked), so they are the same as asking again. Emptied
     * at the start and end of every chunk tick; only the thread ticking the chunk uses it.
     */
    public static final class Memo {
        private static final int SIZE = 4;
        private final long[] pos = new long[SIZE];
        private final Object[] key = new Object[SIZE];
        private final Object[] value = new Object[SIZE];
        private int count;
        private int next;

        public void clear() {
            for (int i = 0; i < count; i++) {
                key[i] = null;
                value[i] = null;
            }
            count = 0;
            next = 0;
        }

        /** The answer kept for this block and key (identity), or null. */
        @Nullable
        public Object get(long blockPos, @Nullable Object k) {
            for (int i = 0; i < count; i++) {
                if (pos[i] == blockPos && key[i] == k) return value[i];
            }
            return null;
        }

        public void put(long blockPos, @Nullable Object k, Object v) {
            pos[next] = blockPos;
            key[next] = k;
            value[next] = v;
            next = (next + 1) & (SIZE - 1);
            if (count < SIZE) count++;
        }
    }

    /** The "cold enough to snow" answers of the chunk tick running on this thread, or null. */
    @Nullable
    public static Memo coldMemo(LevelReader level) {
        return level instanceof Holder holder ? holder.immersiveNature$coldMemo() : null;
    }

    /** The chunk being ticked if pos is inside it, else null. */
    @Nullable
    private static LevelChunk inside(LevelReader level, BlockPos pos) {
        if (level instanceof Holder holder) {
            LevelChunk chunk = holder.immersiveNature$tickingChunk();
            if (chunk != null && chunk.getPos().x == (pos.getX() >> 4) && chunk.getPos().z == (pos.getZ() >> 4)) {
                return chunk;
            }
        }
        return null;
    }

    /**
     * True if this block and the blocks next to it are in chunks that are there right now, so they can be read and
     * changed (level.isLoaded is already true while a chunk is still being made: reading it would stop the server until
     * it is done). Asking loads nothing.
     */
    public static boolean loadedAround(Level level, BlockPos pos) {
        // (all neighbours of the chunk being ticked are loaded)
        if (!(level instanceof net.minecraft.server.level.ServerLevel server) || inside(level, pos) != null) return true;
        net.minecraft.server.level.ServerChunkCache chunks = server.getChunkSource();
        for (int x = (pos.getX() - 1) >> 4; x <= (pos.getX() + 1) >> 4; x++) {
            for (int z = (pos.getZ() - 1) >> 4; z <= (pos.getZ() + 1) >> 4; z++) {
                if (chunks.getChunkNow(x, z) == null) return false;
            }
        }
        return true;
    }

    /** Same as level.getBlockState(pos). */
    public static BlockState state(LevelReader level, BlockPos pos) {
        LevelChunk chunk = inside(level, pos);
        if (chunk == null) return level.getBlockState(pos);
        return ((Level) level).isOutsideBuildHeight(pos) ? Blocks.VOID_AIR.defaultBlockState() : chunk.getBlockState(pos);
    }

    /** Same as level.getFluidState(pos). */
    public static FluidState fluid(LevelReader level, BlockPos pos) {
        LevelChunk chunk = inside(level, pos);
        if (chunk == null) return level.getFluidState(pos);
        return ((Level) level).isOutsideBuildHeight(pos) ? Fluids.EMPTY.defaultFluidState() : chunk.getFluidState(pos);
    }

    /** Implemented by LevelChunk (snow.LevelChunkMixin): per section, its one biome, MIXED, or null (not known yet). */
    public interface BiomeSections {
        @Nullable
        Object[] immersiveNature$uniformBiomes();

        void immersiveNature$setUniformBiomes(@Nullable Object[] sections);
    }

    private static final Object MIXED = new Object();

    /**
     * The biome of pos if its whole chunk section is in one biome, else null. Minecraft blurs biome borders: the biome
     * of a block is one of the 8 biome cells (4x4x4 blocks) around it, picked by a pseudo-random distance. For blocks
     * of a section those cells all lie within the section's cells and one cell around them (6x6x6 cells), so when all
     * of those are the same biome every block of the section gets that biome, whichever cell would have been picked.
     * Worked out once per section and kept on the chunk (cleared when /fillbiome changes the biomes).
     */
    @Nullable
    @SuppressWarnings("unchecked")
    private static net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> uniformBiome(net.minecraft.world.level.biome.BiomeManager biomes, LevelChunk chunk, BlockPos pos) {
        if (!(chunk instanceof BiomeSections sections) || pos.getX() >> 4 != chunk.getPos().x || pos.getZ() >> 4 != chunk.getPos().z) {
            return null;
        }
        int index = chunk.getSectionIndex(pos.getY());
        if (index < 0 || index >= chunk.getSectionsCount()) return null;
        Object[] known = sections.immersiveNature$uniformBiomes();
        if (known == null) {
            known = new Object[chunk.getSectionsCount()];
            sections.immersiveNature$setUniformBiomes(known);
        }
        Object one = known[index];
        if (one == null) {
            one = findUniform(biomes, chunk, index);
            known[index] = one;
        }
        if (one instanceof Object[] cells) {
            // a section across a biome border: per 4x4x4 cell, its biome if the 3x3x3 cells around it are all that biome
            // (a block's 8 candidate cells always lie among them)
            one = cells[((pos.getX() >> 2) & 3) << 4 | ((pos.getY() >> 2) & 3) << 2 | ((pos.getZ() >> 2) & 3)];
        }
        return one == MIXED ? null : (net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>) one;
    }

    private static Object findUniform(net.minecraft.world.level.biome.BiomeManager biomes, LevelChunk chunk, int index) {
        int qx = chunk.getPos().x << 2;
        int qz = chunk.getPos().z << 2;
        int qy = chunk.getSectionYFromSectionIndex(index) << 2;
        Object[][][] grid = new Object[6][6][6];
        boolean same = true;
        Object first = null;
        for (int x = 0; x < 6; x++) {
            for (int y = 0; y < 6; y++) {
                for (int z = 0; z < 6; z++) {
                    Object b = biomes.getNoiseBiomeAtQuart(qx - 1 + x, qy - 1 + y, qz - 1 + z);
                    grid[x][y][z] = b;
                    if (first == null) first = b;
                    else if (b != first) same = false;
                }
            }
        }
        if (same) return first;
        Object[] cells = new Object[64];
        for (int cx = 0; cx < 4; cx++) {
            for (int cy = 0; cy < 4; cy++) {
                for (int cz = 0; cz < 4; cz++) {
                    Object b = grid[cx + 1][cy + 1][cz + 1];
                    check:
                    for (int x = cx; x <= cx + 2; x++) {
                        for (int y = cy; y <= cy + 2; y++) {
                            for (int z = cz; z <= cz + 2; z++) {
                                if (grid[x][y][z] != b) {
                                    b = MIXED;
                                    break check;
                                }
                            }
                        }
                    }
                    cells[cx << 4 | cy << 2 | cz] = b;
                }
            }
        }
        return cells;
    }

    /** Same as level.getBiome(pos) for a block of this chunk, using its one-biome sections (server thread only). */
    public static net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biomeIn(LevelChunk chunk, BlockPos pos) {
        Level level = chunk.getLevel();
        if (level.getServer() != null && level.getServer().isSameThread()) {
            net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> one = uniformBiome(level.getBiomeManager(), chunk, pos);
            if (one != null) return one;
        }
        return level.getBiome(pos);
    }

    /** The biomes of this chunk changed (/fillbiome): forget what was known about it and the chunks around it. */
    public static void biomesChanged(LevelChunk chunk) {
        if (!(chunk.getLevel() instanceof net.minecraft.server.level.ServerLevel level)) return;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (level.getChunkSource().getChunkNow(chunk.getPos().x + dx, chunk.getPos().z + dz) instanceof BiomeSections s) {
                    s.immersiveNature$setUniformBiomes(null);
                }
            }
        }
    }

    /**
     * Same as level.getBiome(pos). Finding the biome of a block looks at the biomes around it (Minecraft blurs the
     * borders between biomes), and each of them was looked up through the level's chunk map; inside the chunk being
     * ticked they are read from that chunk. Same biome.
     */
    public static net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome(LevelReader level, BlockPos pos) {
        if (level instanceof Holder holder) {
            LevelChunk chunk = holder.immersiveNature$tickingChunk();
            if (chunk != null) {
                Memo memo = holder.immersiveNature$biomeMemo();
                if (memo == null) {
                    return holder.immersiveNature$tickBiomes().getBiome(pos);
                }
                long p = pos.asLong();
                @SuppressWarnings("unchecked")
                net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> known = (net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>) memo.get(p, null);
                if (known == null) {
                    known = uniformBiome(holder.immersiveNature$tickBiomes(), chunk, pos);
                    if (known == null) known = holder.immersiveNature$tickBiomes().getBiome(pos);
                    memo.put(p, null, known);
                }
                return known;
            }
        }
        return level.getBiome(pos);
    }

    /** Same as level.getChunkAt(pos). */
    public static LevelChunk chunkAt(Level level, BlockPos pos) {
        LevelChunk chunk = inside(level, pos);
        return chunk != null ? chunk : level.getChunkAt(pos);
    }
}
