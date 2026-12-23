package com.immersive_nature.util;

import com.immersive_nature.reg.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * Which blocks can make the stones and bricks next to them weather (see MossSpreader and CrackSpreader): mossy and
 * cracked blocks, sources of moss and cracks, water, lava, fire and stones that are weathering themselves. A stone with
 * none of them around never weathers, and nearly every stone that hears of a change next to it (redstone, building,
 * digging) has none: then there is nothing more to work out, and redstone on bricks costs about what it costs without
 * the mod.
 */
public final class WeatherAgents {
    /** Implemented by BlockState (BlockStateBaseMixin): the answer for this state, 0 = not asked yet, 1 = no, 2 = yes. */
    public interface Known {
        byte immersiveNature$weatherAgent();

        void immersiveNature$weatherAgent(byte answer);
    }

    private static final Direction[] SIDES = Direction.values();

    private WeatherAgents() {
    }

    /** Whether a block next to pos can make it weather. */
    public static boolean around(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos side = new BlockPos.MutableBlockPos();
        for (Direction direction : SIDES) {
            if (isAgent(level.getBlockState(side.setWithOffset(pos, direction)))) return true;
        }
        return false;
    }

    private static boolean isAgent(BlockState state) {
        Known known = (Known) state;
        byte answer = known.immersiveNature$weatherAgent();
        if (answer == 0) {
            answer = (byte) (workOut(state) ? 2 : 1);
            known.immersiveNature$weatherAgent(answer);
        }
        return answer == 2;
    }

    private static boolean workOut(BlockState state) {
        FluidState fluid = state.getFluidState();
        return state.is(ModTags.MOSSY) || state.is(ModTags.MOSS_SOURCE) || state.is(ModTags.CRACKED) || state.is(ModTags.CRACK_SOURCE)
                || fluid.is(FluidTags.WATER) || fluid.is(FluidTags.LAVA) || state.getBlock() instanceof FireBlock
                || state.getBlock() instanceof Weatherable weatherable && weatherable.isWeathering(state);
    }

    /** After /reload: the tags may have changed. */
    public static void forget() {
        for (BlockState state : Block.BLOCK_STATE_REGISTRY) ((Known) state).immersiveNature$weatherAgent((byte) 0);
    }
}
