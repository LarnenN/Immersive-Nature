package com.immersive_nature.seasons;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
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

    /** The most evaporation speeds up in the heat. */
    public static final float MAX_EVAPORATION = 2.5f;

    /**
     * How many times faster than normal water evaporates here now (normal = plains in spring, temperature 0.8):
     * nothing where it is cold enough to snow, faster in the heat, at most {@link #MAX_EVAPORATION}.
     */
    public static float evaporation(Level level, BlockPos pos) {
        float t = temperature(level, pos, com.immersive_nature.util.TickingChunk.biome(level, pos));
        return Math.max(0, Math.min(MAX_EVAPORATION, (t - 0.15f) / 0.65f));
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
