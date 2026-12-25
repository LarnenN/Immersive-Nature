package com.immersive_nature.blocks.stone;

import com.immersive_nature.util.BlockPairs;
import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.reg.ModTags;
import com.immersive_nature.seasons.Climate;
import com.immersive_nature.util.NatureWeather;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;


/** Moss on stones: from water, mossy stones and moss sources, not next to lava. */
public final class Moss extends Spreading {

    static final Moss INSTANCE = new Moss();

    /** Clean stone and what it is with moss. */
    public static final BlockPairs GROWN = new BlockPairs(pairs -> {
        pairs
                .put(Blocks.STONE, ModBlocks.MOSSY_STONE.get())
                .put(Blocks.STONE_STAIRS, ModBlocks.MOSSY_STONE_STAIRS.get())
                .put(Blocks.STONE_SLAB, ModBlocks.MOSSY_STONE_SLAB.get())
                .put(Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE)
                .put(ModBlocks.STONE_WALL.get(), ModBlocks.MOSSY_STONE_WALL.get())
                .put(Blocks.COBBLESTONE_STAIRS, Blocks.MOSSY_COBBLESTONE_STAIRS)
                .put(Blocks.COBBLESTONE_SLAB, Blocks.MOSSY_COBBLESTONE_SLAB)
                .put(Blocks.COBBLESTONE_WALL, Blocks.MOSSY_COBBLESTONE_WALL)
                .put(Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS)
                .put(Blocks.CHISELED_STONE_BRICKS, ModBlocks.MOSSY_CHISELED_STONE_BRICKS.get())
                .put(Blocks.STONE_BRICK_STAIRS, Blocks.MOSSY_STONE_BRICK_STAIRS)
                .put(Blocks.STONE_BRICK_SLAB, Blocks.MOSSY_STONE_BRICK_SLAB)
                .put(Blocks.STONE_BRICK_WALL, Blocks.MOSSY_STONE_BRICK_WALL)
                .put(Blocks.BRICKS, ModBlocks.MOSSY_BRICKS.get())
                .put(Blocks.BRICK_STAIRS, ModBlocks.MOSSY_BRICK_STAIRS.get())
                .put(Blocks.BRICK_SLAB, ModBlocks.MOSSY_BRICK_SLAB.get())
                .put(Blocks.BRICK_WALL, ModBlocks.MOSSY_BRICK_WALL.get());
        BlockPairs.addOptional(pairs, "quark:vertical_cobblestone_slab", "quark:vertical_mossy_cobblestone_slab");
        BlockPairs.addOptional(pairs, "quark:vertical_stone_brick_slab", "quark:vertical_mossy_stone_brick_slab");
    });

    private Moss() {
        super(0.3, 0.5, true);
    }

    @Override
    protected boolean isOn() {
        return CommonConfigs.MOSS_SPREADING_ENABLED.get();
    }

    @Override
    protected boolean canHappenTo(Stone.Kind kind) {
        return kind.moss();
    }

    @Override
    protected boolean hasIt(BlockState state) {
        return state.is(ModTags.MOSSY);
    }

    @Override
    protected Effect strongEffect(BlockState state) {
        var fluid = state.getFluidState();
        if (fluid.is(FluidTags.LAVA)) return Effect.PREVENT;
        return state.is(ModTags.MOSS_SOURCE) || fluid.is(FluidTags.WATER) ? Effect.WEATHER : Effect.NONE;
    }

    /** The block with moss, the same one if no moss grows on it. */
    public static BlockState mossy(BlockState state) {
        return GROWN.next(state).orElse(state);
    }

    /** The block without its moss, the same one if it has none. */
    public static BlockState clean(BlockState state) {
        return GROWN.previous(state).orElse(state);
    }

    /** Bone meal: each stone around gets mossy with a chance of one half. */
    static void growAround(ServerLevel level, RandomSource random, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (random.nextFloat() <= 0.5f) continue;
            BlockPos side = pos.relative(direction);
            BlockState state = level.getBlockState(side);
            if (state.getBlock() instanceof Stone && mossy(state) != state) level.setBlockAndUpdate(side, mossy(state));
        }
    }

    /** The chance per random tick (mossy_blocks.spread_speed), more while it rains on the stone or right next to it. */
    static float chance(ServerLevel level, BlockPos pos) {
        float chance = 0.1f * CommonConfigs.MOSS_SPREAD_SPEED.get().floatValue();
        double rain = CommonConfigs.MOSS_RAIN_MULTIPLIER.get();
        if (rain <= 1 || !NatureWeather.isRaining(level)) return chance;
        if (level.isRainingAt(pos.above())) return (float) (chance * rain);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level.isRainingAt(pos.relative(side))) return (float) (chance * rain);
        }
        return chance;
    }

    /** Moss doesn't grow in the frost (seasons.cold_plant_growth), but in caves and other places without daylight it does. */
    static boolean stopsInCold(ServerLevel level, BlockPos pos, RandomSource random) {
        float growth = CommonConfigs.Growth.cold;
        if (growth >= 1 || !seesDaylight(level, pos) || !Climate.isCold(level, pos)) return false;
        return random.nextFloat() >= growth;
    }

    private static boolean seesDaylight(ServerLevel level, BlockPos pos) {
        if (level.getBrightness(LightLayer.SKY, pos) > 0) return true;
        for (Direction side : Direction.values()) {
            if (level.getBrightness(LightLayer.SKY, pos.relative(side)) > 0) return true;
        }
        return false;
    }
}
