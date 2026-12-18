package com.immersive_nature.features;

import com.immersive_nature.reg.ModFeatures;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

import java.util.stream.Stream;

/**
 * Exactly vanilla's count_on_every_layer (same positions, same random numbers), only faster: vanilla scans a column
 * from the top down to the bottom of the world again for every layer it asks about (and a whole column each time it
 * finds no more layers). Here each column is scanned once and its layers are remembered while the positions are worked
 * out (nothing is placed in the meantime, so the blocks don't change).
 */
public class LayeredCountPlacement extends PlacementModifier {
    public static final Codec<LayeredCountPlacement> CODEC = IntProvider.codec(0, 256).fieldOf("count")
            .xmap(LayeredCountPlacement::new, p -> p.count).codec();

    private final IntProvider count;

    private LayeredCountPlacement(IntProvider count) {
        this.count = count;
    }

    @Override
    public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos pos) {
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
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, top, z);
        int[] ys = new int[8];
        int n = 0;
        BlockState above = context.getBlockState(at);
        for (int y = top; y >= context.getMinBuildHeight() + 1; --y) {
            at.setY(y - 1);
            BlockState below = context.getBlockState(at);
            if (!isEmpty(below) && isEmpty(above) && !below.is(Blocks.BEDROCK)) {
                if (n == ys.length) ys = java.util.Arrays.copyOf(ys, n * 2);
                ys[n++] = y;
            }
            above = below;
        }
        return java.util.Arrays.copyOf(ys, n);
    }

    private static boolean isEmpty(BlockState state) {
        return state.isAir() || state.is(Blocks.WATER) || state.is(Blocks.LAVA);
    }

    @Override
    public PlacementModifierType<?> type() {
        return ModFeatures.COUNT_ON_EVERY_LAYER.get();
    }
}
