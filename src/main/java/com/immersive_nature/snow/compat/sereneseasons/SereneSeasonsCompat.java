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
	 * Immersive Nature: whether the world counts as warm for the snow memory of unloaded chunks: a temperate biome
	 * (plains, 0.8) with the Serene Seasons temperature change of the current sub-season is too warm for snow.
	 * Cold biomes keep their snow anyway: the memory never melts a column that is still cold.
	 */
	public static boolean isWarmSeason(Level level) {
		if (!ModConfig.seasons.isDimensionWhitelisted(level.dimension())) {
			return false;
		}
		Season.SubSeason s = SeasonHelper.getSeasonState(level).getSubSeason();
		SeasonsConfig.SeasonProperties p = ModConfig.seasons.getSeasonProperties(s);
		return p == null || 0.8f + p.biomeTempAdjustment() >= 0.15f;
	}

	/** Snow and ice melt wherever Serene Seasons says it is too warm for snow now (the biome in the current season). */
	public static boolean shouldMelt(Level level, BlockPos pos, Holder<Biome> biome) {
		return snowAndIceMeltInWarmBiomes(level.dimension(), biome) && !coldEnoughToSnow(level, pos, biome);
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

	/** Cold enough for snow here in the current season: the same answer as everywhere else in the mod (Climate). */
	public static boolean coldEnoughToSnow(LevelReader level, BlockPos pos, Holder<Biome> biome) {
		return com.immersive_nature.seasons.Climate.isCold(level, pos, biome);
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
		// we assume that winter is always snowy, so it ticks as often as it can; in the other seasons Serene Seasons'
		// melt settings decide how often
		if (subSeason.getSeason() == Season.WINTER) {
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