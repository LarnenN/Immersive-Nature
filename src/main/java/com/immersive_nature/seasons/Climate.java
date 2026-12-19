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

    /** Hot here now by the Serene Seasons temperature: deserts, savannas, badlands and other biomes of 1.0 and more. */
    public static boolean isHot(Level level, BlockPos pos, Holder<Biome> biome) {
        return temperature(level, pos, biome) >= 1.0f;
    }

    private static final BiomeValues BIOME_EVAPORATION = new BiomeValues(CommonConfigs.BIOME_EVAPORATION);
    private static final BiomeValues BIOME_RAIN = new BiomeValues(CommonConfigs.BIOME_RAIN);
    private static final BiomeValues BIOME_SNOWFALL = new BiomeValues(CommonConfigs.BIOME_SNOWFALL);
    private static final BiomeValues BIOME_SNOW_MELT = new BiomeValues(CommonConfigs.BIOME_SNOW_MELT);

    /** After /reload: biome tags may have changed. */
    public static void clearBiomeCaches() {
        BIOME_EVAPORATION.clearCache();
        BIOME_RAIN.clearCache();
        BIOME_SNOWFALL.clearCache();
        BIOME_SNOW_MELT.clearCache();
    }

    private static float max(float a, float listMax) {
        return Float.isNaN(listMax) ? a : Math.max(a, listMax);
    }

    /** The largest evaporation speed there can be (config), to check a roll before looking anything up. */
    public static float maxEvaporation() {
        float season = Math.max(1, (float) CommonConfigs.Hot.summerEvaporation);
        return season * max(3, BIOME_EVAPORATION.max());
    }

    /**
     * How many times faster than normal water evaporates here now: the biome (hotter = faster, or the biome list)
     * times the season: faster in summer (config); in tropical biomes the dry season counts as summer. Winter needs
     * no factor of its own: the colder temperature of the season already slows it, and nothing evaporates where it
     * is cold enough to freeze.
     */
    public static float evaporation(Level level, BlockPos pos) {
        Holder<Biome> biome = com.immersive_nature.util.TickingChunk.biome(level, pos);
        if (isCold(level, pos, biome)) {
            return 0;
        }
        float speed = BIOME_EVAPORATION.get(biome);
        if (Float.isNaN(speed)) {
            float effect = (float) CommonConfigs.Hot.evaporationTemperatureEffect;
            speed = effect == 0 ? 1 : net.minecraft.util.Mth.clamp(1 + (temperature(level, pos, biome) - 0.8f) * effect, 0.25f, 3);
        }
        return season(level, biome) == Season.SUMMER ? speed * (float) CommonConfigs.Hot.summerEvaporation : speed;
    }

    /** How wet the biome is: x (1 + (downfall / 0.4 - 1) x effect), from x0.25 to x4. */
    private static float wetness(Holder<Biome> biome) {
        float effect = (float) CommonConfigs.Hot.precipitationDownfallEffect;
        if (effect == 0) {
            return 1;
        }
        float downfall = biome.value().getModifiedClimateSettings().downfall();
        return net.minecraft.util.Mth.clamp(1 + (downfall / 0.4f - 1) * effect, 0.25f, 4);
    }

    private static float maxWetness() {
        float effect = (float) CommonConfigs.Hot.precipitationDownfallEffect;
        return net.minecraft.util.Mth.clamp(1 + 1.5f * effect, 1, 4);
    }

    /** How many times as much rain water falls here as normal (the biome's wetness or the biome list). */
    public static float rainfall(Holder<Biome> biome) {
        float v = BIOME_RAIN.get(biome);
        return Float.isNaN(v) ? wetness(biome) : v;
    }

    public static float maxRainfall() {
        return max(maxWetness(), BIOME_RAIN.max());
    }

    /** How many times as much snow falls here as normal (the biome's wetness or the biome list). */
    public static float snowfall(Holder<Biome> biome) {
        float v = BIOME_SNOWFALL.get(biome);
        return Float.isNaN(v) ? wetness(biome) : v;
    }

    /**
     * How many times as fast as before snow melts here now: the config speed, the temperature (warmer = faster) or
     * the biome list, and the season (faster in spring and summer).
     */
    public static float snowMelt(Level level, BlockPos pos, Holder<Biome> biome) {
        float speed = BIOME_SNOW_MELT.get(biome);
        if (Float.isNaN(speed)) {
            float effect = (float) CommonConfigs.Hot.snowMeltTemperatureEffect;
            speed = (float) CommonConfigs.Hot.snowMeltSpeed
                    * (effect == 0 ? 1 : net.minecraft.util.Mth.clamp(1 + (temperature(level, pos, biome) - 0.15f) * effect, 0.25f, 6));
        }
        Season season = season(level, biome);
        if (season == Season.SPRING) {
            speed *= (float) CommonConfigs.Hot.springSnowMelt;
        } else if (season == Season.SUMMER) {
            speed *= (float) CommonConfigs.Hot.summerSnowMelt;
        }
        return speed;
    }

    /**
     * How many times as fast fire burns and spreads here now: the temperature (hotter = faster) and the season
     * (summer or the tropical dry season faster, winter slower).
     */
    public static float fireSpeed(Level level, BlockPos pos) {
        // only in the worlds with seasons (not in the Nether: its "hot" biomes would make every fire there race)
        if (!SeasonNow.hasSeasons(level)) {
            return 1;
        }
        Holder<Biome> biome = com.immersive_nature.util.TickingChunk.biome(level, pos);
        float effect = (float) CommonConfigs.Hot.fireTemperatureEffect;
        float speed = effect == 0 ? 1 : net.minecraft.util.Mth.clamp(1 + (temperature(level, pos, biome) - 0.8f) * effect, 0.5f, 2);
        Season season = season(level, biome);
        if (season == Season.SUMMER) {
            speed *= (float) CommonConfigs.Hot.summerFireSpeed;
        } else if (season == Season.WINTER) {
            speed *= (float) CommonConfigs.Hot.winterFireSpeed;
        }
        return speed;
    }

    /** Snow falls on this spot or right next to it (open sky, cold enough to snow), for putting out fire. */
    public static boolean isSnowingNear(Level level, BlockPos pos) {
        if (!level.isRaining() || !CommonConfigs.Hot.snowfallPutsOutFire) {
            return false;
        }
        if (snowsOn(level, pos)) {
            return true;
        }
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            if (snowsOn(level, pos.relative(d))) {
                return true;
            }
        }
        return false;
    }

    /** Snow falls on this spot: open sky, rain or snow weather, and cold enough to snow here (Serene Seasons). */
    public static boolean snowsOn(Level level, BlockPos pos) {
        if (!level.isRaining()) {
            return false;
        }
        if (!level.canSeeSky(pos) || level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, pos).getY() > pos.getY()) {
            return false;
        }
        Holder<Biome> biome = com.immersive_nature.util.TickingChunk.biome(level, pos);
        return biome.value().hasPrecipitation() && isCold(level, pos, biome);
    }

    /** The season part of snow melting for the whole world (the snow memory of unloaded chunks). */
    public static float snowMeltSeason(Level level) {
        if (!SeasonNow.hasSeasons(level)) {
            return (float) CommonConfigs.Hot.snowMeltSpeed;
        }
        Season season = SeasonNow.season(level);
        float speed = (float) CommonConfigs.Hot.snowMeltSpeed;
        if (season == Season.SPRING) {
            speed *= (float) CommonConfigs.Hot.springSnowMelt;
        } else if (season == Season.SUMMER) {
            speed *= (float) CommonConfigs.Hot.summerSnowMelt;
        }
        return speed;
    }

    /** How many times faster farmland dries out here now: faster in summer (config). */
    public static float farmlandDrying(Level level, BlockPos pos) {
        return season(level, com.immersive_nature.util.TickingChunk.biome(level, pos)) == Season.SUMMER
                ? (float) CommonConfigs.Hot.summerFarmlandDrying : 1;
    }

    /** The season here; tropical biomes: dry season = summer, wet season = spring. Null without seasons. */
    @org.jetbrains.annotations.Nullable
    public static Season season(Level level, Holder<Biome> biome) {
        if (!SeasonNow.hasSeasons(level) || biome.is(ModTags.Biomes.BLACKLISTED_BIOMES)) {
            return null;
        }
        if (biome.is(ModTags.Biomes.TROPICAL_BIOMES)) {
            Season.TropicalSeason t = SeasonNow.tropicalSeason(level);
            return t == Season.TropicalSeason.EARLY_DRY || t == Season.TropicalSeason.MID_DRY || t == Season.TropicalSeason.LATE_DRY
                    ? Season.SUMMER : Season.SPRING;
        }
        return SeasonNow.season(level);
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
            if (isShore(level, pos.relative(d))) {
                return true;
            }
        }
        // the rim grows wider as the winter goes on: 2 blocks in mid winter, 3 in late winter
        int reach = shoreIceReach(level, biome);
        if (reach < 2) {
            return false;
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int r = 2; r <= reach; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue;
                    }
                    if (isShore(level, p.setWithOffset(pos, dx, 0, dz))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Land next to the sea: neither water nor ice (ice counts as water, so the rim doesn't creep over the whole sea). */
    private static boolean isShore(LevelReader level, BlockPos p) {
        return level.hasChunkAt(p) && !level.getFluidState(p).is(net.minecraft.tags.FluidTags.WATER)
                && !(level.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.IceBlock);
    }

    /** How far from the shore oceans and rivers freeze now: 1 block, 2 in mid winter, 3 in late winter. */
    private static int shoreIceReach(LevelReader level, Holder<Biome> biome) {
        // (Serene Seasons leaves oceans and rivers out of its seasons, but the calendar still counts for this rim)
        if (!(level instanceof Level l) || !SeasonNow.hasSeasons(l) || biome.is(ModTags.Biomes.TROPICAL_BIOMES)) {
            return 1;
        }
        Season.SubSeason s = SeasonNow.subSeason(l);
        return s == Season.SubSeason.LATE_WINTER ? 3 : s == Season.SubSeason.MID_WINTER ? 2 : 1;
    }

    /** Cold enough for snow and frost here in the current season. */
    public static boolean isCold(LevelReader level, BlockPos pos, Holder<Biome> biome) {
        if (level instanceof Level l && l.dimensionType().ultraWarm()) {
            return false;
        }
        // in a chunk tick the same block is often asked about again (Serene Seasons' temperature is one of the most
        // expensive parts of these ticks): the answer of this chunk tick is kept
        com.immersive_nature.util.TickingChunk.Memo memo = com.immersive_nature.util.TickingChunk.coldMemo(level);
        if (memo == null) {
            return SeasonHooks.coldEnoughToSnowSeasonal(level, biome, pos);
        }
        long p = pos.asLong();
        Object known = memo.get(p, biome);
        if (known == null) {
            known = level instanceof Level l ? seasonalCold(l, pos, biome) : SeasonHooks.coldEnoughToSnowSeasonal(level, biome, pos);
            memo.put(p, biome, known);
        }
        return (Boolean) known;
    }

    /**
     * Immersive Nature: up to y 80 a biome without a temperature modifier (all but frozen oceans) has its base
     * temperature everywhere, and Serene Seasons adds the same amount for the whole sub-season, so the answer is the
     * same for the whole biome. It is kept per biome until the sub-season changes (and at most a minute, so edited
     * Serene Seasons settings apply). Higher up the temperature changes from place to place and is worked out each time.
     * Used only by chunk ticks (the server thread).
     */
    private static final class ColdByBiome {
        Season.SubSeason subSeason;
        long until = Long.MIN_VALUE;
        final java.util.IdentityHashMap<Biome, Boolean> cold = new java.util.IdentityHashMap<>();
    }

    private static final java.util.Map<Level, ColdByBiome> COLD_BY_BIOME = new java.util.WeakHashMap<>();

    private static boolean seasonalCold(Level level, BlockPos pos, Holder<Biome> biome) {
        Biome b = biome.value();
        if (pos.getY() > 80 || b.getModifiedClimateSettings().temperatureModifier() != Biome.TemperatureModifier.NONE) {
            return SeasonHooks.coldEnoughToSnowSeasonal(level, biome, pos);
        }
        ColdByBiome c = COLD_BY_BIOME.computeIfAbsent(level, l -> new ColdByBiome());
        Season.SubSeason sub = SeasonNow.subSeason(level);
        long time = level.getGameTime();
        if (sub != c.subSeason || time >= c.until || time < c.until - 1200) {
            c.cold.clear();
            c.subSeason = sub;
            c.until = time + 1200;
        }
        Boolean known = c.cold.get(b);
        if (known == null) {
            known = SeasonHooks.coldEnoughToSnowSeasonal(level, biome, pos);
            c.cold.put(b, known);
        }
        return known;
    }

    public static boolean isCold(Level level, BlockPos pos) {
        return isCold(level, pos, com.immersive_nature.util.TickingChunk.biome(level, pos));
    }
}
