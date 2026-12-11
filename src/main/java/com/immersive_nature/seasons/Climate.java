package com.immersive_nature.seasons;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import com.immersive_nature.configs.CommonConfigs;
import sereneseasons.api.season.Season;
import sereneseasons.api.season.SeasonHelper;
import sereneseasons.init.ModConfig;
import sereneseasons.init.ModTags;
import sereneseasons.season.SeasonHooks;

/**
 * Immersive Nature: the one place that says how warm it is. Everything that melts, freezes or frosts asks this,
 * and it is fully Serene Seasons: the biome's temperature in the current season (Serene Seasons itself falls back to
 * the plain biome temperature in dimensions and biomes without seasons).
 */
public final class Climate {

    private Climate() {
    }

    /** The temperature here in the current season (Minecraft scale: snow below 0.15, plains 0.8, desert 2). */
    public static float temperature(Level level, BlockPos pos, Holder<Biome> biome) {
        if (level.dimensionType().ultraWarm()) {
            return 3;
        }
        return SeasonHooks.getBiomeTemperature(level, biome, pos);
    }

    /** The largest evaporation speed of the year (config), to check a roll before looking anything up. */
    public static float maxEvaporation() {
        return Math.max(1, Math.max(CommonConfigs.SUMMER_EVAPORATION.get().floatValue(), CommonConfigs.WINTER_EVAPORATION.get().floatValue()));
    }

    /**
     * How many times faster than normal water evaporates here now: faster in summer, slower in winter (config);
     * in tropical biomes the dry season counts as summer. Nothing where it is cold enough to freeze.
     */
    public static float evaporation(Level level, BlockPos pos) {
        Holder<Biome> biome = com.immersive_nature.util.TickingChunk.biome(level, pos);
        if (isCold(level, pos, biome)) {
            return 0;
        }
        Season season = season(level, biome);
        if (season == Season.SUMMER) {
            return CommonConfigs.SUMMER_EVAPORATION.get().floatValue();
        }
        return season == Season.WINTER ? CommonConfigs.WINTER_EVAPORATION.get().floatValue() : 1;
    }

    /** How many times faster farmland dries out here now: faster in summer (config). */
    public static float farmlandDrying(Level level, BlockPos pos) {
        return season(level, com.immersive_nature.util.TickingChunk.biome(level, pos)) == Season.SUMMER
                ? CommonConfigs.SUMMER_FARMLAND_DRYING.get().floatValue() : 1;
    }

    /** The season here; tropical biomes: dry season = summer, wet season = spring. Null without seasons. */
    @org.jetbrains.annotations.Nullable
    public static Season season(Level level, Holder<Biome> biome) {
        if (!ModConfig.seasons.isDimensionWhitelisted(level.dimension()) || biome.is(ModTags.Biomes.BLACKLISTED_BIOMES)) {
            return null;
        }
        if (biome.is(ModTags.Biomes.TROPICAL_BIOMES)) {
            Season.TropicalSeason t = SeasonHelper.getSeasonState(level).getTropicalSeason();
            return t == Season.TropicalSeason.EARLY_DRY || t == Season.TropicalSeason.MID_DRY || t == Season.TropicalSeason.LATE_DRY
                    ? Season.SUMMER : Season.SPRING;
        }
        return SeasonHelper.getSeasonState(level).getSeason();
    }

    /**
     * Whether still water here may freeze: lakes, ponds and puddles freeze all over, oceans and rivers only along
     * their shores (water with a block beside it that is neither water nor ice).
     */
    public static boolean mayFreezeHere(LevelReader level, BlockPos pos, Holder<Biome> biome) {
        if (!biome.is(net.minecraft.tags.BiomeTags.IS_OCEAN) && !biome.is(net.minecraft.tags.BiomeTags.IS_RIVER)) {
            return true;
        }
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            BlockPos p = pos.relative(d);
            // ice counts as water here, so the ice stays a rim along the shore instead of creeping over the whole sea
            if (level.hasChunkAt(p) && !level.getFluidState(p).is(net.minecraft.tags.FluidTags.WATER)
                    && !(level.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.IceBlock)) {
                return true;
            }
        }
        return false;
    }

    /** Cold enough for snow and frost here in the current season. */
    public static boolean isCold(LevelReader level, BlockPos pos, Holder<Biome> biome) {
        if (level instanceof Level l && l.dimensionType().ultraWarm()) {
            return false;
        }
        return SeasonHooks.coldEnoughToSnowSeasonal(level, biome, pos);
    }

    public static boolean isCold(Level level, BlockPos pos) {
        return isCold(level, pos, com.immersive_nature.util.TickingChunk.biome(level, pos));
    }
}
