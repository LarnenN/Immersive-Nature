package com.immersive_nature.snow;

import com.immersive_nature.configs.CommonConfigs.Snow;
import com.immersive_nature.seasons.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.network.NetworkHooks;
import sereneseasons.api.season.Season;
import sereneseasons.api.season.SeasonHelper;
import sereneseasons.config.SeasonsConfig;
import sereneseasons.init.ModConfig;
import sereneseasons.init.ModTags;

/**
 * The rules of snow (based on Snow! Real Magic): when it piles up and when it melts. Cold and warm always come from the
 * Serene Seasons temperature of the biome in the current season ({@link Climate}).
 */
public final class SnowRules {

	private SnowRules() {
	}

	/** placing snow by hand (right click with snow on snow and snow-coverable blocks) */
	public static void init() {
		MinecraftForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock event) -> {
			InteractionResult result = GameEvents.onItemUse(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec());
			if (result.consumesAction()) {
				event.setCanceled(true);
				event.setCancellationResult(result);
			}
		});
	}

	public static boolean isHot(FluidState fluidState, Level level, BlockPos pos) {
		return fluidState.getType().getFluidType().getTemperature(fluidState, level, pos) > 380 || fluidState.is(FluidTags.LAVA);
	}

	public static Packet<ClientGamePacketListener> getAddEntityPacket(Entity entity) {
		return NetworkHooks.getEntitySpawningPacket(entity);
	}

	/**
	 * Runs the snowfall/melting action of a chunk as often as the season says: in winter once in weather_tick_slowness
	 * ticks, in the other seasons by the melt settings of Serene Seasons; never in dimensions without seasons.
	 */
	public static void weatherTick(ServerLevel level, net.minecraft.world.level.chunk.LevelChunk chunk) {
		if (!com.immersive_nature.seasons.SeasonNow.hasSeasons(level)) {
			return;
		}
		Season.SubSeason subSeason = com.immersive_nature.seasons.SeasonNow.subSeason(level);
		// we assume that winter is always snowy, so it ticks as often as it can
		if (subSeason.getSeason() == Season.WINTER) {
			if (level.random.nextInt(Snow.weatherTickSlowness) == 0) {
				WorldTickHandler.tick(level, chunk); // (called directly: no new object for every chunk every tick)
			}
			return;
		}
		SeasonsConfig.SeasonProperties meltInfo = ModConfig.seasons.getSeasonProperties(subSeason);
		if (meltInfo == null) {
			WorldTickHandler.tick(level, chunk);
			return;
		}
		int meltRolls = meltInfo.meltRolls();
		float meltChance = meltInfo.meltChance() * 0.01f;
		if (meltRolls == 0 || meltChance == 0) {
			return;
		}
		for (int i = 0; i < meltRolls; i++) {
			if (level.random.nextFloat() < meltChance) {
				WorldTickHandler.tick(level, chunk);
			}
		}
	}

	public static boolean snowAccumulationNow(Level level, BlockPos pos) {
		// Weather2 snowstorms count as snowfall too
		if (!com.immersive_nature.util.NatureWeather.snowsAt(level, pos)) {
			return false;
		}
		// Serene Seasons has no thunderstorms in winter, so "during snowstorms" means during any snowfall
		return Snow.snowAccumulationDuringSnowfall || Snow.snowAccumulationDuringSnowstorm;
	}

	public static boolean shouldMeltByTemperature(Level level, BlockPos pos) {
		return shouldMeltByTemperature(level, pos, com.immersive_nature.util.TickingChunk.biome(level, pos), 1);
	}

	/** too warm for snow here now (Serene Seasons) in a world where snow and ice melt */
	public static boolean shouldMeltByTemperature(Level level, BlockPos pos, Holder<Biome> biome, int layers) {
		if (Snow.snowNeverMelt) {
			return false;
		}
		return snowAndIceMeltInWarmBiomes(level.dimension(), biome) && !coldEnoughToSnow(level, pos, biome);
	}

	/** snow and ice can melt here at all: Serene Seasons makes snow and ice, the biome and dimension have seasons */
	public static boolean snowAndIceMeltInWarmBiomes(ResourceKey<Level> dimension, Holder<Biome> biome) {
		return ModConfig.seasons.generateSnowAndIce && com.immersive_nature.seasons.SeasonNow.seasonalBiome(dimension, biome, true);
	}

	public static boolean skyLightEnoughToMelt(Level level, BlockPos pos, int layers) {
		return level.getBrightness(LightLayer.SKY, layers == 8 ? pos.above() : pos) > 2;
	}

	public static boolean blockLightEnoughToMelt(Level level, BlockPos pos) {
		return level.getBrightness(LightLayer.BLOCK, pos) > Snow.snowPersistMaxLightLevel;
	}

	public static boolean shouldMeltInGeneral(Level level, BlockPos pos, int layers) {
		return shouldMeltByTemperature(level, pos, com.immersive_nature.util.TickingChunk.biome(level, pos), layers) || blockLightEnoughToMelt(level, pos);
	}

	public static boolean shouldMeltInGeneral(Level level, BlockPos pos) {
		return shouldMeltInGeneral(level, pos, 1);
	}

	/** cold enough for snow here in the current season: the same answer as everywhere else in the mod */
	public static boolean coldEnoughToSnow(LevelReader level, BlockPos pos, Holder<Biome> biome) {
		return Climate.isCold(level, pos, biome);
	}

	public static boolean isWinter(Level level, BlockPos pos, Holder<Biome> biome) {
		return isSeasonal(level.dimension(), biome) && com.immersive_nature.seasons.SeasonNow.season(level) == Season.WINTER;
	}

	public static boolean isSeasonal(ResourceKey<Level> dimension, Holder<Biome> biome) {
		return com.immersive_nature.seasons.SeasonNow.seasonalBiome(dimension, biome, false);
	}

	/**
	 * Whether the world counts as warm for the snow memory of unloaded chunks: a temperate biome (plains, 0.8) with the
	 * Serene Seasons temperature change of the current sub-season is too warm for snow. Cold biomes keep their snow
	 * anyway: the memory never melts a column that is still cold.
	 */
	public static boolean isWarmSeason(Level level) {
		if (!com.immersive_nature.seasons.SeasonNow.hasSeasons(level)) {
			return false;
		}
		Season.SubSeason s = com.immersive_nature.seasons.SeasonNow.subSeason(level);
		SeasonsConfig.SeasonProperties p = ModConfig.seasons.getSeasonProperties(s);
		return p == null || 0.8f + p.biomeTempAdjustment() >= 0.15f;
	}
}
