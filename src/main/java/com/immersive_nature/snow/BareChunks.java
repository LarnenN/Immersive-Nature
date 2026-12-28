package com.immersive_nature.snow;

import com.immersive_nature.seasons.Climate;
import com.immersive_nature.snow.block.SnowVariant;
import com.immersive_nature.snow.memory.ChunkSnow;
import com.immersive_nature.util.NatureWeather;
import com.immersive_nature.util.TickingChunk;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import sereneseasons.api.season.Season;

/**
 * Chunks in which the snow weather has nothing to do: they have no snow and no ice that could melt, and no place where
 * snow could fall now. For most of the year nearly all chunks are like that, and columns picked in them at random
 * showed nothing every time. Each chunk remembers it (ChunkSnow) and forgets it as soon as snow or ice comes.
 */
public final class BareChunks {
	/** Ticks until a chunk with snow is looked through again. */
	private static final int LOOK_AGAIN = 600;
	/** Ticks until what is known about a chunk is worked out anew. */
	private static final int KNOWN_FOR = 1200;
	/** The climate of at most so many chunks is worked out in a tick: when rain begins it is asked for all of them at once. */
	private static final int CLIMATES = 16;
	private static long climateTick;
	private static int climates;

	private BareChunks() {
	}

	private static boolean isFrozen(BlockState state) {
		return state.getBlock() instanceof SnowVariant || state.getBlock() instanceof IceBlock;
	}

	static boolean nothingToDo(ServerLevel level, LevelChunk chunk, Season.SubSeason season) {
		ChunkSnow data = ChunkSnow.get(chunk);
		if (data == null) {
			return false;
		}
		long time = level.getGameTime();
		if (time >= data.bareUntil) {
			if (time < data.lookAgain) {
				return false;
			}
			if (data.lookAgain == 0) { // a chunk just loaded, maybe with hundreds of others, or one that snow just came to
				data.lookAgain = time + level.random.nextInt(LOOK_AGAIN);
				return false;
			}
			data.lookAgain = soon(level, time, LOOK_AGAIN);
			if (!data.ice.isEmpty() || hasFrozen(chunk)) {
				return false;
			}
			data.bareUntil = soon(level, time, KNOWN_FOR);
		}
		// nothing melts here. Does snow fall?
		if (!NatureWeather.weatherMod && !level.isRaining()) {
			return true;
		}
		if (NatureWeather.extraSnowstormAt.test(level, chunk.getPos().getMiddleBlockPosition(level.getSeaLevel()))) {
			return false;
		}
		if (time >= data.climateUntil || data.climateSeason != season) {
			if (climateTick != time) {
				climateTick = time;
				climates = 0;
			}
			if (++climates > CLIMATES) {
				return false;
			}
			data.climateUntil = soon(level, time, KNOWN_FOR);
			data.climateSeason = season;
			data.warm = isWarm(level, chunk);
		}
		return data.warm;
	}

	/** Not for all chunks at once. */
	private static long soon(ServerLevel level, long time, int ticks) {
		return time + ticks + level.random.nextInt(ticks);
	}

	private static boolean hasFrozen(LevelChunk chunk) {
		// in winter it is nearly always on the ground: a few columns tell
		ChunkPos at = chunk.getPos();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int i = 0; i < 16; i++) {
			int x = i, z = i * 7 & 15, y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
			if (isFrozen(chunk.getBlockState(pos.set(at.getBlockX(x), y, at.getBlockZ(z)))) || isFrozen(chunk.getBlockState(pos.setY(y + 1)))) {
				return true;
			}
		}
		for (LevelChunkSection section : chunk.getSections()) {
			if (section.hasOnlyAir() || !section.maybeHas(BareChunks::isFrozen)) {
				continue;
			}
			// (a section still lists blocks that are gone: count them)
			boolean[] found = new boolean[1];
			section.getStates().count((state, count) -> found[0] |= count > 0 && isFrozen(state));
			if (found[0]) {
				return true;
			}
		}
		return false;
	}

	/** No column of the chunk is cold enough for snow. */
	private static boolean isWarm(ServerLevel level, LevelChunk chunk) {
		ChunkPos at = chunk.getPos();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = 0; x < 16; x++) {
			for (int z = 0; z < 16; z++) {
				pos.set(at.getBlockX(x), chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 1, at.getBlockZ(z));
				if (Climate.isCold(level, pos, TickingChunk.biome(level, pos))) {
					return false;
				}
			}
		}
		return true;
	}

	/** A block of this chunk changed (LevelChunkMixin). */
	public static void changed(LevelChunk chunk, BlockState now) {
		if (isFrozen(now)) {
			ChunkSnow data = ChunkSnow.get(chunk);
			if (data != null) {
				data.bareUntil = data.lookAgain = 0;
			}
		}
	}
}
