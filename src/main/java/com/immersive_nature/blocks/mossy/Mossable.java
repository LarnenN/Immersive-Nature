package com.immersive_nature.blocks.mossy;

import com.google.common.base.Suppliers;
import com.google.common.collect.BiMap;
import com.google.common.collect.ImmutableBiMap;
import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.util.PatchSpreader;
import com.immersive_nature.util.Weatherable;
import com.immersive_nature.util.WeatheringHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;
import java.util.function.Supplier;

public interface Mossable extends Weatherable {

    Supplier<BiMap<Block, Block>> MOSS_LEVEL_INCREASES = Suppliers.memoize(() -> {
        var builder = ImmutableBiMap.<Block, Block>builder()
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
        WeatheringHelper.addOptional(builder, "quark:vertical_cobblestone_slab", "quark:vertical_mossy_cobblestone_slab");
        WeatheringHelper.addOptional(builder, "quark:vertical_stone_brick_slab", "quark:vertical_mossy_stone_brick_slab");

        return builder.build();
    });


    Supplier<BiMap<Block, Block>> MOSS_LEVEL_DECREASES = Suppliers.memoize(() -> MOSS_LEVEL_INCREASES.get().inverse());

    static BlockState getUnaffectedMossBlock(BlockState state) {
        Block block2 = state.getBlock();
        Block block3 = MOSS_LEVEL_DECREASES.get().get(block2);
        while (block3 != null) {
            block2 = block3;
            block3 = MOSS_LEVEL_DECREASES.get().get(block2);
        }
        return block2.withPropertiesOf(state);
    }

    static BlockState getMossyBlock(BlockState state) {
        Block block2 = state.getBlock();
        Block block3 = MOSS_LEVEL_INCREASES.get().get(block2);
        while (block3 != null) {
            block2 = block3;
            block3 = MOSS_LEVEL_INCREASES.get().get(block2);
        }
        return block2.withPropertiesOf(state);
    }


    static Optional<Block> getIncreasedMossBlock(Block block) {
        return Optional.ofNullable(MOSS_LEVEL_INCREASES.get().get(block));
    }

    default Optional<BlockState> getNextMossy(BlockState state) {
        return getIncreasedMossBlock(state.getBlock()).map(block -> block.withPropertiesOf(state));
    }


    MossSpreader getMossSpreader();

    @Override
    default <T extends Enum<?>> Optional<PatchSpreader<T>> getPatchSpreader(Class<T> weatheringClass) {
        if (weatheringClass == MossLevel.class) {
            return Optional.of((PatchSpreader<T>) getMossSpreader());
        }
        return Optional.empty();
    }

    default boolean shouldWeather(BlockState state, BlockPos pos, Level level) {
        if (!CommonConfigs.MOSS_SPREADING_ENABLED.get()) return false;
        return this.getMossSpreader().getWantedWeatheringState(false, pos, level);
    }

    MossLevel getMossLevel();

    boolean isWeathering(BlockState state);

    enum MossLevel {
        UNAFFECTED,
        MOSSY;
    }

    /** Moss grows faster while it rains on the block or right next to it. */
    /** Immersive Nature: moss doesn't grow in the frost (config seasons.cold_plant_growth); only looked up after a successful roll. */
    static boolean mossStopsInCold(ServerLevel level, BlockPos pos, RandomSource random) {
        float f = CommonConfigs.Growth.cold;
        // not in caves and other places no daylight reaches
        if (f >= 1 || level.getBrightness(net.minecraft.world.level.LightLayer.SKY, pos) == 0 && noSkyAround(level, pos)
                || !com.immersive_nature.seasons.Climate.isCold(level, pos)) return false;
        return random.nextFloat() >= f;
    }

    private static boolean noSkyAround(ServerLevel level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            if (level.getBrightness(net.minecraft.world.level.LightLayer.SKY, pos.relative(d)) > 0) return false;
        }
        return true;
    }

    static float mossChance(float base, ServerLevel level, BlockPos pos) {
        // config mossy_blocks.spread_speed: 1 = the old speed
        base *= CommonConfigs.MOSS_SPREAD_SPEED.get().floatValue();
        double mult = CommonConfigs.MOSS_RAIN_MULTIPLIER.get();
        if (mult <= 1 || !com.immersive_nature.util.NatureWeather.isRaining(level)) return base;
        if (level.isRainingAt(pos.above())) return (float) (base * mult);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (level.isRainingAt(pos.relative(d))) return (float) (base * mult);
        }
        return base;
    }

    @Override
    default void tryWeather(BlockState state, ServerLevel serverLevel, BlockPos pos, RandomSource random) {
        if (random.nextFloat() < mossChance(this.getWeatherChanceSpeed(), serverLevel, pos) && !mossStopsInCold(serverLevel, pos, random)
                && !com.immersive_nature.util.BuildingWeathering.slowed(serverLevel, pos, random)) {
            Optional<BlockState> opt = Optional.empty();
            if (this.getMossSpreader().getWantedWeatheringState(true, pos, serverLevel)) {
                opt = this.getNextMossy(state);
            }
            BlockState newState = opt.orElse(state.setValue(Weatherable.WEATHERABLE, WeatheringState.FALSE));
            if (newState != state) {
                serverLevel.setBlock(pos, newState, opt.isPresent() ? Block.UPDATE_CLIENTS : UNSEEN);
                //schedule block event in 1 tick
                if (!newState.hasProperty(Weatherable.WEATHERABLE)) {
                    serverLevel.scheduleTick(pos, state.getBlock(), 1);
                }
            }
        }
    }


}
