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
                    known = holder.immersiveNature$tickBiomes().getBiome(pos);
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
