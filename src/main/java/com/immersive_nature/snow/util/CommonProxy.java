package com.immersive_nature.snow.util;

import com.immersive_nature.configs.CommonConfigs.Snow;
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
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.network.NetworkHooks;
import com.immersive_nature.snow.GameEvents;
import com.immersive_nature.snow.SnowRealMagic;
import com.immersive_nature.snow.compat.sereneseasons.SereneSeasonsCompat;

/** Snow setup, called from ImmersiveNatureForge. */
public class CommonProxy {
	public static boolean terraforged;
	public static boolean sereneseasons;

	public CommonProxy() {
		MinecraftForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock event) -> {
			InteractionResult result = GameEvents.onItemUse(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec());
			if (result.consumesAction()) {
				event.setCanceled(true);
				event.setCancellationResult(result);
			}
		});
		sereneseasons = net.minecraftforge.fml.ModList.get().isLoaded("sereneseasons");
		if (sereneseasons) {
			SnowRealMagic.LOGGER.info("SereneSeasons detected. Overriding weather behavior.");
		}

		if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
			ClientProxy.init();
		}
	}

	public static boolean isHot(FluidState fluidState, Level level, BlockPos pos) {
		return fluidState.getType().getFluidType().getTemperature(fluidState, level, pos) > 380 || fluidState.is(FluidTags.LAVA);
	}

	public static Packet<ClientGamePacketListener> getAddEntityPacket(Entity entity) {
		return NetworkHooks.getEntitySpawningPacket(entity);
	}

	public static void weatherTick(ServerLevel level, Runnable action) {
		if (sereneseasons) {
			SereneSeasonsCompat.weatherTick(level, action);
			return;
		}

		if (level.random.nextInt(Snow.weatherTickSlowness) == 0) {
			action.run();
		}
	}

	public static boolean snowAccumulationNow(Level level, BlockPos pos) {
		// Immersive Nature: Weather2 snowstorms count as snowfall too
		if (!com.immersive_nature.util.NatureWeather.precipitatesAt(level, pos)) {
			return false;
		}
		if (Snow.snowAccumulationDuringSnowfall) {
			return true;
		}
		// there is no thundering in winter in Serene Seasons
		if (Snow.snowAccumulationDuringSnowstorm && (com.immersive_nature.util.NatureWeather.isBlizzardAt(level, pos) || sereneseasons)) {
			return true;
		}
		return false;
	}

	/**
	 * @deprecated use {@link #shouldMeltByTemperature(Level, BlockPos)}
	 */
	@Deprecated(forRemoval = true)
	public static boolean shouldMelt(Level level, BlockPos pos) {
		return shouldMeltByTemperature(level, pos);
	}

	/**
	 * @deprecated use {@link #shouldMeltByTemperature(Level, BlockPos, Holder, int)}
	 */
	@Deprecated(forRemoval = true)
	public static boolean shouldMelt(Level level, BlockPos pos, Holder<Biome> biome, int layers) {
		return shouldMeltByTemperature(level, pos, biome, layers);
	}

	public static boolean shouldMeltByTemperature(Level level, BlockPos pos) {
		return shouldMeltByTemperature(level, pos, com.immersive_nature.util.TickingChunk.biome(level, pos), 1);
	}

	public static boolean shouldMeltByTemperature(Level level, BlockPos pos, Holder<Biome> biome, int layers) {
		if (Snow.snowNeverMelt) {
			return false;
		}
		if (sereneseasons) {
			return SereneSeasonsCompat.shouldMelt(level, pos, biome);
		}
		if ((snowAndIceMeltInWarmBiomes(level.dimension(), biome) || Snow.snowMeltInWarmBiomes)
				&& biome.value().warmEnoughToRain(pos)
				&& skyLightEnoughToMelt(level, pos, layers)) {
			return true;
		}
		if (layers <= 1) {
			if (Snow.snowAccumulationMaxLayers < 9) {
				return false;
			}
			if (!(level.getBlockState(pos.below()).getBlock() instanceof SnowLayerBlock)) {
				return false;
			}
		}
		return Snow.snowNaturalMelt && skyLightEnoughToMelt(level, pos, layers);
	}

	public static boolean snowAndIceMeltInWarmBiomes(ResourceKey<Level> dimension, Holder<Biome> biome) {
		if (Snow.snowAndIceMeltInWarmBiomes) {
			return true;
		}
		if (sereneseasons) {
			return SereneSeasonsCompat.snowAndIceMeltInWarmBiomes(dimension, biome);
		}
		return false;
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

	public static boolean coldEnoughToSnow(LevelReader level, BlockPos pos, Holder<Biome> biome) {
		if (sereneseasons) {
			// Immersive Nature: in the warm season snow never piles up, it melts
			if (level instanceof Level l && SereneSeasonsCompat.isWarmSeasonAt(l, biome)) {
				return false;
			}
			return SereneSeasonsCompat.coldEnoughToSnow(level, pos, biome);
		}
		return biome.value().coldEnoughToSnow(pos);
	}

	public static boolean isWinter(Level level, BlockPos pos, Holder<Biome> biome) {
		if (sereneseasons) {
			return SereneSeasonsCompat.isWinter(level, pos, biome);
		}
		return false;
	}
}
