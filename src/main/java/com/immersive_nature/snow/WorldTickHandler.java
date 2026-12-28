package com.immersive_nature.snow;

import com.immersive_nature.blocks.frosted.Frosty;
import com.immersive_nature.reg.ModTags;
import net.minecraft.world.level.block.IceBlock;
import com.immersive_nature.configs.CommonConfigs.Snow;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import com.immersive_nature.snow.block.SnowVariant;
import com.immersive_nature.snow.SnowRules;
import com.immersive_nature.snow.memory.SnowMemory;
import com.immersive_nature.util.NatureWeather;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;

public class WorldTickHandler {

	// See ServerLevel.tickChunk
	public static void tick(ServerLevel level, LevelChunk chunk) {
		ChunkPos cp = chunk.getPos();
		int x = cp.getMinBlockX();
		int z = cp.getMinBlockZ();
		MutableBlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, level.getBlockRandomPos(x, 0, z, 15)).mutable();
		// Immersive Nature: in a Weather2 snowstorm and in a thunderstorm while it snows more snow falls (config)
		boolean weather2Snowstorm = NatureWeather.extraSnowstormAt.test(level, pos);
		float amount = 1;
		if (weather2Snowstorm) {
			amount = level.isRaining() ? Math.max(1, Snow.weather2SnowstormSnow) : Snow.weather2SnowstormSnow;
		} else if (NatureWeather.isBlizzardAt(level, pos)) {
			amount = Snow.blizzardMultiplier;
		}
		// Immersive Nature: the biome decides how much snow falls (wetter = more) and how fast it melts (warmer,
		// spring and summer = faster), config climate
		// (without rain or a weather mod nothing falls: no need to work out the biome)
		if (weather2Snowstorm || NatureWeather.weatherMod || level.isRaining()) {
			BlockPos at = pos.below();
			Holder<Biome> b = com.immersive_nature.util.TickingChunk.biome(level, at);
			// (melting speed is applied in doMelt, only where there is snow to melt)
			if ((weather2Snowstorm || NatureWeather.precipitatesAt(level, at)) && (weather2Snowstorm || SnowRules.coldEnoughToSnow(level, at, b))) {
				amount *= com.immersive_nature.seasons.Climate.snowfall(b) * Snow.snowfallAmount;
			}
		}
		int times = (int) amount;
		if (level.random.nextFloat() < amount - times) {
			times++;
		}
		for (int i = 0; i < times; i++) {
			if (i > 0) {
				pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, level.getBlockRandomPos(x, 0, z, 15)).mutable();
			}
			if (!column(level, chunk, pos, weather2Snowstorm)) {
				return;
			}
		}
	}

	/**
	 * Immersive Nature: no snow is put into a chunk whose neighbours are not loaded (it can drift into them, and it
	 * updates the blocks next to it). Asking loads nothing.
	 */
	public static boolean neighboursLoaded(ServerLevel level, ChunkPos cp) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if ((dx != 0 || dz != 0) && level.getChunkSource().getChunkNow(cp.x + dx, cp.z + dz) == null) {
					return false;
				}
			}
		}
		return true;
	}

	/** Snow or ice that the column can melt: a snow block or layers here or just above, ice here, or remembered ice in the chunk. */
	private static boolean hasSnowOrIce(ServerLevel level, LevelChunk chunk, BlockPos pos) {
		BlockState state = com.immersive_nature.util.TickingChunk.state(level, pos);
		if (state.getBlock() instanceof SnowVariant || state.getBlock() instanceof IceBlock) {
			return true;
		}
		if (com.immersive_nature.util.TickingChunk.state(level, pos.above()).getBlock() instanceof SnowVariant) {
			return true;
		}
		return SnowMemory.hasRememberedIce(chunk);
	}

	/** One column of the chunk; false if the rest of this chunk's weather tick is to be skipped (neighbours not loaded). */
	private static boolean column(ServerLevel level, LevelChunk chunk, MutableBlockPos pos, boolean weather2Snowstorm) {
		pos.move(Direction.DOWN);
		// Immersive Nature: without snowfall (no rain, no weather mod) the cold side does nothing (leaf piles under snow,
		// drifting and new snow all need snowfall) and the warm side only melts snow and ice: a column with neither is
		// left before the climate is worked out (the most expensive part). Same result, mostly in summer
		if (!NatureWeather.weatherMod && !level.isRaining() && !hasSnowOrIce(level, chunk, pos)) {
			return true;
		}
		Holder<Biome> biomeHolder = com.immersive_nature.util.TickingChunk.biome(level, pos);
		// a Weather2 snowstorm snows also outside cold biomes (that snow melts again there afterwards)
		boolean coldEnoughToSnow = SnowRules.coldEnoughToSnow(level, pos, biomeHolder)
				|| (weather2Snowstorm && NatureWeather.extraSnowstormAt.test(level, pos));
		if (coldEnoughToSnow) {
			// (no snow falls and none is blown about)
			if (!NatureWeather.weatherMod && !level.isRaining()) {
				return true;
			}
			// (melting stays inside the column: only snowfall needs the neighbours)
			if (!neighboursLoaded(level, chunk.getPos())) {
				return false;
			}
			if (Snow.drift) {
				drift(level, pos);
			}
			doSnow(level, pos);
		} else {
			doMelt(level, pos, biomeHolder);
		}
		return true;
	}

	/**
	 * Immersive Nature: the wind blows the snow sideways, also under roofs and overhangs: 50% it lands straight down,
	 * 25% one block away, 15% two and 10% three. Moves pos to the block the snow lands on; a wall in the way, a drop
	 * of more than 4 blocks or a warm spot keep it where it is.
	 */
	private static void drift(ServerLevel level, MutableBlockPos pos) {
		float r = level.random.nextFloat();
		int d = r < 0.5f ? 0 : r < 0.75f ? 1 : r < 0.9f ? 2 : 3;
		if (d == 0) {
			return;
		}
		Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(level.random);
		MutableBlockPos p = pos.mutable().move(Direction.UP);
		for (int i = 0; i < d; i++) {
			p.move(dir);
			BlockState s = level.getBlockState(p);
			if (s.blocksMotion() || !s.getFluidState().isEmpty()) {
				return;
			}
		}
		for (int i = 0; i < 5; i++) {
			p.move(Direction.DOWN);
			BlockState s = level.getBlockState(p);
			if (s.blocksMotion() || !s.getFluidState().isEmpty()) {
				if (SnowRules.coldEnoughToSnow(level, p, com.immersive_nature.util.TickingChunk.biome(level, p))) {
					pos.set(p);
				}
				return;
			}
		}
	}

	private static void doMelt(ServerLevel level, MutableBlockPos pos, Holder<Biome> biome) {
		// Immersive Nature: where Serene Seasons makes it too warm for snow, the frozen water thaws, the topmost first
		boolean warm = SnowRules.snowAndIceMeltInWarmBiomes(level.dimension(), biome) && !SnowRules.coldEnoughToSnow(level, pos, biome);
		if (warm && level.random.nextInt(4) == 0) {
			SnowMemory.meltTopIce(level, pos);
		}
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof IceBlock ice) {
			if (warm) {
				ice.melt(state, level, pos);
			}
			return;
		}
		BlockState stateAbove = level.getBlockState(pos.move(Direction.UP));
		if (!(stateAbove.getBlock() instanceof SnowVariant)) {
			pos.move(Direction.DOWN);
			if (!(state.getBlock() instanceof SnowVariant)) {
				return;
			}
		}
		// Immersive Nature: snow melts faster where and when it is warmer (config climate: temperature, season, biome)
		float speed = com.immersive_nature.seasons.Climate.snowMelt(level, pos, biome);
		int times = (int) speed;
		if (level.random.nextFloat() < speed - times) {
			times++;
		}
		BlockPos at = pos.immutable();
		for (int i = 0; i < times; i++) {
			BlockState s = level.getBlockState(at);
			if (!(s.getBlock() instanceof SnowVariant)) {
				// melted down to the block below (a stack of layers)
				BlockState below = level.getBlockState(at.below());
				if (!(below.getBlock() instanceof SnowVariant)) {
					return;
				}
				at = at.below();
				s = below;
			}
			Hooks.randomTick(s, level, at.mutable(), level.random, 1);
		}
	}

	private static void doSnow(ServerLevel level, MutableBlockPos pos) {
		// Immersive Nature: during snowfall leaf piles get replaced by snow
		if (LeafSnow.snowTick(level, pos)) {
			return;
		}
		// Immersive Nature: Weather2 snowstorms snow too
		if (!NatureWeather.snowsAt(level, pos)) {
			return;
		}
		BlockState state = level.getBlockState(pos);
		// Immersive Nature: during snowfall still water freezes all over, not only at its edges
		if (Snow.freezeDuringSnowfall && state.is(Blocks.WATER)
				&& com.immersive_nature.util.TickingChunk.biome(level, pos).value().shouldFreeze(level, pos, false)
				&& com.immersive_nature.seasons.Climate.mayFreezeHere(level, pos, com.immersive_nature.util.TickingChunk.biome(level, pos))) {
			level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
			SnowMemory.trackIce(level, pos);
			return;
		}
		// Immersive Nature: snowfall adds one layer on top of the snow already lying here (layers don't count in the
		// heightmap, so climb up to the top of the snow); there is no limit: a full layer gets a new one on top
		MutableBlockPos top = pos.mutable().move(Direction.UP);
		BlockState topState = level.getBlockState(top);
		if (topState.getBlock() instanceof SnowVariant topSnow && topSnow.layers(topState, level, top) > 0) {
			int layers = topSnow.layers(topState, level, top);
			while (layers >= 8) {
				BlockState up = level.getBlockState(top.above());
				if (up.getBlock() instanceof SnowVariant upSnow && upSnow.layers(up, level, top.above()) > 0) {
					top.move(Direction.UP);
					layers = upSnow.layers(up, level, top);
				} else {
					break;
				}
			}
			if (layers >= 8) {
				top.move(Direction.UP);
				if (!level.getBlockState(top).isAir()) {
					return;
				}
			}
			if (level.getBlockState(top.below()).is(ModTags.CANNOT_ACCUMULATE_ON)) {
				return;
			}
			BlockPos at = top.immutable();
			if (Hooks.placeLayersOn(level, at, 1, false, new DirectionalPlaceContext(level, at, Direction.UP, ItemStack.EMPTY, Direction.DOWN), false, Snow.placeSnowOnBlockNaturally)) {
				SnowMemory.checkHeat(level, at);
			}
			return;
		}
		if (!Hooks.canContainState(state)) {
			// (snow falls on frost and on frosted plants too: they left holes in it)
			state = Frosty.withoutFrost(level.getBlockState(pos.move(Direction.UP)));
			if (!state.isAir() && !Hooks.canContainState(state)) {
				return;
			}
		}

		// (also a plant needs ground for the snow: the top of one that stands in water has none, and the plant died)
		if ((state.isAir() || Hooks.isPlantInSnow(state)) && !Hooks.canSnowSurvive(Blocks.SNOW.defaultBlockState(), level, pos)) {
			return;
		}
		// Immersive Nature: snow also falls next to heat (torches, campfires, lava...), but melts again (SnowMemory.checkHeat)
		Hooks.convert(level, pos, state, 1, 3, Snow.placeSnowOnBlockNaturally);
		SnowMemory.checkHeat(level, pos);

		for (int i = 0; i < 5; i++) {
			if (state.is(BlockTags.SLABS) || state.is(BlockTags.STAIRS)) {
				break;
			}
			state = level.getBlockState(pos.move(Direction.DOWN));
			if (!state.isAir() && !Hooks.canContainState(state)) {
				break;
			}
			if (Hooks.canSnowSurvive(Blocks.SNOW.defaultBlockState(), level, pos)) {
				pos.move(Direction.UP);
				if (level.getBlockState(pos).getBlock() instanceof SnowLayerBlock) {
					break;
				}
				Hooks.convert(level, pos.move(Direction.DOWN), state, 1, 3, Snow.placeSnowOnBlockNaturally);
				SnowMemory.checkHeat(level, pos);
			}
		}
	}


}
