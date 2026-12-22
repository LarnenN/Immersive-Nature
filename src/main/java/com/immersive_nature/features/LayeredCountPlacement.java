package com.immersive_nature.features;

import com.immersive_nature.reg.ModFeatures;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

import java.util.stream.Stream;

/**
 * Exactly vanilla's count_on_every_layer (same positions, same random numbers), only faster: vanilla scans a column
 * from the top down to the bottom of the world again for every layer it asks about (and a whole column each time it
 * finds no more layers). Here each column is scanned once, straight in its chunk sections, and its layers are
 * remembered while the positions are worked out (nothing is placed in the meantime, so the blocks don't change).
 * <p>
 * needs_blocks_from: for features that only work next to blocks at this height or higher. Where the land in the chunk
 * and around it ends lower, there are no positions at all.
 */
public class LayeredCountPlacement extends PlacementModifier {
    public static final Codec<LayeredCountPlacement> CODEC = RecordCodecBuilder.create(i -> i.group(
            IntProvider.codec(0, 256).fieldOf("count").forGetter(p -> p.count),
            Codec.INT.optionalFieldOf("needs_blocks_from", Integer.MIN_VALUE).forGetter(p -> p.needsBlocksFrom)
    ).apply(i, LayeredCountPlacement::new));

    private final IntProvider count;
    private final int needsBlocksFrom;

    private LayeredCountPlacement(IntProvider count, int needsBlocksFrom) {
        this.count = count;
        this.needsBlocksFrom = needsBlocksFrom;
    }

    @Override
    public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos pos) {
        if (needsBlocksFrom != Integer.MIN_VALUE && !hasBlocksFrom(context, pos)) return Stream.empty();
        Stream.Builder<BlockPos> builder = Stream.builder();
        int[][] layers = new int[256][];
        int layer = 0;
        boolean found;
        do {
            found = false;
            for (int j = 0; j < this.count.sample(random); ++j) { // sampled on every check, as vanilla does
                int x = random.nextInt(16) + pos.getX();
                int z = random.nextInt(16) + pos.getZ();
                int column = (x & 15) << 4 | (z & 15);
                int[] ys = layers[column];
                if (ys == null) ys = layers[column] = scan(context, x, z);
                if (layer < ys.length) {
                    builder.add(new BlockPos(x, ys[layer], z));
                    found = true;
                }
            }
            ++layer;
        } while (found);
        return builder.build();
    }

    /** All layers of the column from the top down, found exactly as vanilla's findOnGroundYPosition finds each one. */
    private static int[] scan(PlacementContext context, int x, int z) {
        int top = context.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        ChunkAccess chunk = context.getLevel().getChunk(x >> 4, z >> 4);
        int[] ys = new int[8];
        int n = 0;
        boolean emptyAbove = isEmpty(chunk.getBlockState(new BlockPos(x, top, z)));
        for (int y = top - 1; y >= context.getMinBuildHeight(); --y) {
            LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
            if (section.hasOnlyAir()) {
                y &= ~15; // (on to the section below)
                emptyAbove = true;
                continue;
            }
            for (int bottom = y & ~15; y >= bottom; --y) {
                BlockState state = section.getBlockState(x & 15, y & 15, z & 15);
                boolean empty = isEmpty(state);
                if (!empty && emptyAbove && !state.is(Blocks.BEDROCK)) {
                    if (n == ys.length) ys = java.util.Arrays.copyOf(ys, n * 2);
                    ys[n++] = y + 1;
                }
                emptyAbove = empty;
            }
            ++y; // (the outer loop takes it off again)
        }
        return java.util.Arrays.copyOf(ys, n);
    }

    private boolean hasBlocksFrom(PlacementContext context, BlockPos pos) {
        for (int cx = (pos.getX() >> 4) - 1; cx <= (pos.getX() >> 4) + 1; cx++) {
            for (int cz = (pos.getZ() >> 4) - 1; cz <= (pos.getZ() >> 4) + 1; cz++) {
                if (context.getLevel().getChunk(cx, cz).getHighestSectionPosition() + 15 >= needsBlocksFrom) return true;
            }
        }
        return false;
    }

    private static boolean isEmpty(BlockState state) {
        return state.isAir() || state.is(Blocks.WATER) || state.is(Blocks.LAVA);
    }

    @Override
    public PlacementModifierType<?> type() {
        return ModFeatures.COUNT_ON_EVERY_LAYER.get();
    }
}
