package com.immersive_nature.seasons;

import com.immersive_nature.configs.CommonConfigs;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import sereneseasons.api.season.Season;
import sereneseasons.api.season.SeasonHelper;
import sereneseasons.init.ModConfig;
import sereneseasons.init.ModTags;

/**
 * How the season speeds up nature (the idea of Serene Seasons Plus, our own code):
 * plants on grass grow faster from late spring to early autumn (in tropical biomes: in the wet season),
 * and leaves fall into leaf piles more often in autumn. Biomes without seasons are not changed.
 */
public final class SeasonalGrowth {

    private SeasonalGrowth() {
    }

    private static boolean seasonal(Level level, Holder<Biome> biome) {
        return ModConfig.seasons.isDimensionWhitelisted(level.dimension()) && !biome.is(ModTags.Biomes.BLACKLISTED_BIOMES);
    }

    /** How many times faster plants on grass grow here now (1 = normal). */
    public static float plantGrowth(Level level, Holder<Biome> biome) {
        if (!seasonal(level, biome)) {
            return 1;
        }
        if (biome.is(ModTags.Biomes.TROPICAL_BIOMES)) {
            Season.TropicalSeason t = SeasonHelper.getSeasonState(level).getTropicalSeason();
            boolean wet = t == Season.TropicalSeason.EARLY_WET || t == Season.TropicalSeason.MID_WET || t == Season.TropicalSeason.LATE_WET;
            return wet ? CommonConfigs.TROPICAL_WET_SEASON_PLANT_GROWTH.get().floatValue() : 1;
        }
        Season.SubSeason s = SeasonHelper.getSeasonState(level).getSubSeason();
        boolean warm = s == Season.SubSeason.LATE_SPRING || s.getSeason() == Season.SUMMER || s == Season.SubSeason.EARLY_AUTUMN;
        return warm ? CommonConfigs.SUMMER_PLANT_GROWTH.get().floatValue() : 1;
    }

    /** How many times more often leaves fall here now (1 = normal). */
    public static float leafFall(Level level, Holder<Biome> biome) {
        if (!seasonal(level, biome) || biome.is(ModTags.Biomes.TROPICAL_BIOMES)) {
            return 1;
        }
        return SeasonHelper.getSeasonState(level).getSeason() == Season.AUTUMN ? CommonConfigs.AUTUMN_LEAF_FALL.get().floatValue() : 1;
    }
}
