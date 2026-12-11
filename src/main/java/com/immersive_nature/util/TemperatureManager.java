package com.immersive_nature.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

import java.util.function.Supplier;

public class TemperatureManager {

    public static boolean snowGrowthCanGrowSnowyBlock(Level level, BlockPos pos, Supplier<Holder<Biome>> biome) {
        return com.immersive_nature.seasons.Climate.isCold(level, pos, biome.get());
    }

    public static boolean canSnowMelt(BlockPos pos, Level level) {
        // Immersive Nature: warm by the season (Serene Seasons), not by the plain biome temperature
        return !com.immersive_nature.seasons.Climate.isCold(level, pos);
    }

    public static boolean hasSandstorm(ServerLevel level, BlockPos pos) {
        return NatureWeather.isSandstormAt(level, pos);
    }

    /*
     * Use Cases:
     *
     * Snowy blocks melting
     * Snowy blocks forming
     * Icicle melting
     * Icicle forming
     *
     */

}
