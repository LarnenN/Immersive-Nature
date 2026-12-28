package com.immersive_nature.fluids;

import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import com.immersive_nature.util.TickingChunk;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/**
 * Random ticks even out the surface of water: one level goes to the first lower place in some direction, up to 32 blocks
 * away (fluids.general.random_tick_leveling_distance; an idea of Flowing Fluids by Traben). On a lake or a sea nearly
 * every walk goes all the way over full water, so it reads the surface straight from the chunks it crosses.
 */
public final class Levelling {
    private Levelling() {
    }

    /** @param aside a side it takes a step to now and then instead of going ahead, null = always ahead */
    public static void walk(ServerLevel level, BlockPos pos, Fluid fluid, int amount, Direction ahead, @Nullable Direction aside) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        LevelChunk chunk = null;
        LevelChunkSection surface = null, above = null;
        for (int i = 0; i < FiniteFluids.randomTickLevelingDistance; i++) {
            Direction step = aside == null || level.random.nextBoolean() ? ahead : aside;
            x += step.getStepX();
            z += step.getStepZ();
            if (chunk == null || chunk.getPos().x != x >> 4 || chunk.getPos().z != z >> 4) {
                // (where the loaded chunks end it stops instead of waiting for the next one to be loaded or made)
                chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
                if (chunk == null) return;
                surface = chunk.getSection(chunk.getSectionIndex(y));
                int next = chunk.getSectionIndex(y + 1);
                above = next < chunk.getSectionsCount() ? chunk.getSection(next) : null;
            }
            BlockState state = surface.getBlockState(x & 15, y & 15, z & 15);
            if (!(state.getBlock() instanceof LiquidBlock) || !state.getFluidState().getType().isSame(fluid)) return;
            if (above != null && above.getBlockState(x & 15, (y + 1) & 15, z & 15).getFluidState().getType().isSame(fluid)) return;
            int there = state.getFluidState().getAmount();
            if (there > amount) return;
            if (there < amount - 1) {
                BlockPos lower = new BlockPos(x, y, z);
                if (!TickingChunk.loadedAround(level, lower)) return;
                FFFluidUtils.setFluidStateAtPosToNewAmount(level, lower, fluid, there + 1);
                FFFluidUtils.setFluidStateAtPosToNewAmount(level, pos, fluid, amount - 1);
                return;
            }
        }
    }
}
