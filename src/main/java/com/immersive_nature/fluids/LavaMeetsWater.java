package com.immersive_nature.fluids;

import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import com.immersive_nature.events.ModEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

import java.util.List;

/**
 * Immersive Nature: lava hardening against water, with finite water (Flowing Fluids levels).
 * <ul>
 *     <li>A lava block with all 8 levels makes obsidian, less lava makes stone.</li>
 *     <li>Each time lava hardens against water it uses up 1 level of that water; the rest of the water stays.
 *     Falling water (it keeps coming from above) and water in waterlogged blocks are not used up, like when water
 *     puts out fire.</li>
 *     <li>Lava flowing down into water turns that water block into stone: 1 level of the water is used up and the
 *     rest is pushed into the water and air around it.</li>
 * </ul>
 * The same goes for the fluid generators that need water (andesite, granite, diorite, smooth basalt, crying obsidian).
 */
public final class LavaMeetsWater {
    /** Lava needs all its 8 levels to become obsidian. */
    public static final int LAVA_LEVELS_FOR_OBSIDIAN = 8;

    private static final Direction[] AROUND = {Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.DOWN};

    private LavaMeetsWater() {
    }

    /** These rules apply while Flowing Fluids handles both lava and water (finite fluids). */
    public static boolean active() {
        return FiniteFluids.enableMod && FiniteFluids.isFluidAllowed(Fluids.LAVA) && FiniteFluids.isFluidAllowed(Fluids.WATER);
    }

    /** What a lava block hardens into when it touches water. */
    public static BlockState hardened(FluidState lava) {
        return lava.getAmount() >= LAVA_LEVELS_FOR_OBSIDIAN ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.STONE.defaultBlockState();
    }

    /** Uses up 1 level of the water at waterPos (not falling water nor water in a waterlogged block). */
    public static void useWater(Level level, BlockPos waterPos) {
        BlockState water = level.getBlockState(waterPos);
        if (water.getFluidState().is(FluidTags.WATER)) ModEvents.useWaterLevel(level, waterPos, water);
    }

    /** Uses up 1 level of a water block touching pos: the first plain water block found around it, if any. */
    public static void useTouchingWater(Level level, BlockPos pos) {
        for (Direction dir : AROUND) {
            BlockPos at = pos.relative(dir);
            BlockState state = level.getBlockState(at);
            if (state.getBlock() instanceof LiquidBlock && state.getFluidState().is(FluidTags.WATER)
                    && state.getValue(LiquidBlock.LEVEL) < 8) {
                ModEvents.useWaterLevel(level, at, state);
                return;
            }
        }
    }

    /**
     * Lava flowed down into the water block at pos, which has just become stone: 1 level of that water is used up,
     * the rest is pushed into the water and air around it (what does not fit anywhere near is lost).
     */
    public static void pushAsideWaterUnderStone(LevelAccessor level, BlockPos pos, BlockState waterBefore) {
        if (!(waterBefore.getBlock() instanceof LiquidBlock)) return;
        int left = waterBefore.getFluidState().getAmount() - 1;
        if (left <= 0) return;
        var placed = FFFluidUtils.placeConnectedFluidAmountAndPlaceActionCanIgnoreStart(
                level, pos, left, Fluids.WATER, 40, true, false, List.of(pos), false);
        if (placed.second() != null) placed.second().run();
    }
}
