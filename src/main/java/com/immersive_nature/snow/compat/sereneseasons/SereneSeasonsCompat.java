package com.immersive_nature.snow.compat.sereneseasons;

import com.immersive_nature.configs.CommonConfigs.Snow;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import sereneseasons.api.season.Season;
import sereneseasons.api.season.SeasonHelper;
import sereneseasons.config.SeasonsConfig;
import sereneseasons.init.ModConfig;
import sereneseasons.init.ModTags;
import sereneseasons.season.SeasonHooks;

public class SereneSeasonsCompat {

	/**
	 * Immersive Nature: the warm part of the year (late spring, summer, early autumn). Then all snow melts and the ice
	 * made by freezing thaws, also in cold biomes, and no snow piles up (config snow.accumulation.warm_season_melting).
	 */
	public static boolean isWarmSeason(Level level) {
		if (!Snow.warmSeasonMelting || !ModConfig.seasons.isDimensionWhitelisted(level.dimension())) {
			return false;
		}
		Season.SubSeason s = SeasonHelper.getSeasonState(level).getSubSeason();
		return s == Season.SubSeason.LATE_SPRING || s.getSeason() == Season.SUMMER || s == Season.SubSeason.EARLY_AUTUMN;
	}

	public static boolean isWarmSeasonAt(Level level, Holder<Biome> biome) {
		return isWarmSeason(level) && !biome.is(ModTags.Biomes.BLACKLISTED_BIOMES);
	}

	public static boolean shouldMelt(Level level, BlockPos pos, Holder<Biome> biome) {
		if (isWarmSeasonAt(level, biome)) {
			return true;
		}
		if (!snowAndIceMeltInWarmBiomes(level.dimension(), biome)) {
			return false;
		}
		Season.SubSeason subSeason = SeasonHelper.getSeasonState(level).getSubSeason();
		SeasonsConfig.SeasonProperties meltInfo = ModConfig.seasons.getSeasonProperties(subSeason);
		if (meltInfo == null) {
			return false;
		}
		return meltInfo.meltChance() > 0 && meltInfo.meltRolls() > 0 && !coldEnoughToSnow(level, pos, biome);
	}

	public static boolean snowAndIceMeltInWarmBiomes(ResourceKey<Level> dimension, Holder<Biome> biome) {
		if (!ModConfig.seasons.generateSnowAndIce) {
			return false;
		}
		if (biome.is(ModTags.Biomes.BLACKLISTED_BIOMES)) {
			return false;
		}
		if (!ModConfig.seasons.isDimensionWhitelisted(dimension)) {
			return false;
		}
		return true;
	}

	public static boolean coldEnoughToSnow(LevelReader level, BlockPos pos, Holder<Biome> biome) {
		return SeasonHooks.getPrecipitationAtTickIceAndSnowHook(level, biome.value(), pos) == Biome.Precipitation.SNOW;
	}

	public static boolean isWinter(Level level, BlockPos pos, Holder<Biome> biome) {
		if (!isSeasonal(level.dimension(), biome)) {
			return false;
		}
		return SeasonHelper.getSeasonState(level).getSeason() == Season.WINTER;
	}

	public static boolean isSeasonal(ResourceKey<Level> dimension, Holder<Biome> biome) {
		return !biome.is(ModTags.Biomes.BLACKLISTED_BIOMES) && !biome.is(ModTags.Biomes.TROPICAL_BIOMES) &&
				ModConfig.seasons.isDimensionWhitelisted(dimension);
	}

	public static void weatherTick(ServerLevel level, Runnable action) {
		if (!ModConfig.seasons.isDimensionWhitelisted(level.dimension())) {
			return;
		}
		Season.SubSeason subSeason = SeasonHelper.getSeasonState(level).getSubSeason();
		// we assume that winter is always snowy; in the warm season everything melts, so it ticks as often as winter
		if (subSeason.getSeason() == Season.WINTER || isWarmSeason(level)) {
			if (level.random.nextInt(Snow.weatherTickSlowness) == 0) {
				action.run();
			}
			return;
		}
		SeasonsConfig.SeasonProperties meltInfo = ModConfig.seasons.getSeasonProperties(subSeason);
		if (meltInfo == null) {
			action.run();
			return;
		}
		int meltRolls = meltInfo.meltRolls();
		if (meltRolls == 0) {
			return;
		}
		float meltChance = meltInfo.meltChance() * 0.01f;
		if (meltChance == 0) {
			return;
		}
		for (int i = 0; i < meltRolls; i++) {
			if (level.random.nextFloat() < meltChance) {
				action.run();
			}
		}
	}
}