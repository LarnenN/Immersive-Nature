package com.immersive_nature.snow;

import com.immersive_nature.configs.CommonConfigs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/**
 * Immersive Nature: melting snow leaves water. Each melted layer leaves 1/8 block of water (Flowing Fluids) with the
 * config chance: where the snow was if it is gone, otherwise next to the pile at the ground, so thick snow gives
 * puddles and streams around it while it melts.
 */
public final class Meltwater {

    private Meltwater() {
    }

    public static void afterLayerMelted(ServerLevel level, BlockPos pos) {
        double chance = CommonConfigs.SNOW_MELTWATER.get();
        if (chance <= 0 || level.random.nextDouble() >= chance) {
            return;
        }
        if (tryPlace(level, pos)) {
            return;
        }
        // still snow there: the water runs out at the foot of the pile
        int start = level.random.nextInt(4);
        for (int i = 0; i < 4; i++) {
            BlockPos side = pos.relative(Direction.from2DDataValue((start + i) & 3));
            if (tryPlace(level, side) || tryPlace(level, side.below())) {
                return;
            }
        }
    }

    private static boolean tryPlace(ServerLevel level, BlockPos pos) {
        // not next to heat (torches, campfires...): the water would steam away, and it would wash torches off
        if (!level.isLoaded(pos) || level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos) >= 8) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        BlockState below = level.getBlockState(pos.below());
        if (state.getFluidState().is(FluidTags.WATER) && !state.getFluidState().isSource()) {
            com.immersive_nature.fluids.FFFluidUtils.addAmountToFluidAtPosWithRemainderAndTrySpreadIfFull(level, pos, Fluids.WATER, 1);
            return true;
        }
        if (!state.isAir() || below.isAir() || !below.getFluidState().isEmpty()
                || !below.isFaceSturdy(level, pos.below(), Direction.UP)) {
            return false;
        }
        level.setBlock(pos, com.immersive_nature.fluids.FFFluidUtils.getBlockForFluidByAmount(Fluids.WATER, 1), 3);
        return true;
    }
}
