package com.immersive_nature.fluids;

import com.immersive_nature.configs.CommonConfigs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.server.level.ChunkHolder;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.world.level.ChunkPos;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.Fluids;
import com.immersive_nature.fluids.FFFluidUtils;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Rain water: while it rains, water slowly gathers on open ground in every loaded chunk where the rain falls,
 * whether a player is near or not: the active chunks around players, the spawn chunks and force-loaded chunks
 * (chunks that are only loaded at the edge of the view distance are frozen, so nothing happens there).
 * Immersive Nature's own implementation of the idea of the "Rain Water Fixed" mod by Link15.
 * With Flowing Fluids the water is finite, so it spreads into puddles and drains away.
 */
public final class RainWater {
    private RainWater() {
    }

    /** At the end of each tick of a world (NatureTick). */
    public static void levelTick(ServerLevel level) {
        if (!com.immersive_nature.util.NatureWeather.isRaining(level)) return;
        if (level.dimension() != Level.OVERWORLD && !CommonConfigs.RAIN_WATER_OTHER_DIMENSIONS.get()) return;
        long t = com.immersive_nature.util.Stats.start();
        rain(level);
        com.immersive_nature.util.Stats.end(com.immersive_nature.util.Stats.Part.RAIN_WATER, t);
    }

    /** The active (block ticking) chunks of a world, listed anew once a second. */
    private static final class Active {
        final LongArrayList chunks = new LongArrayList();
        long until;
    }

    private static final Map<ServerLevel, Active> ACTIVE = new WeakHashMap<>();

    private static LongArrayList activeChunks(ServerLevel level) {
        Active active = ACTIVE.computeIfAbsent(level, l -> new Active());
        long time = level.getGameTime();
        if (time >= active.until || active.until - time > 20) {
            active.until = time + 20;
            active.chunks.clear();
            for (ChunkHolder holder : level.getChunkSource().chunkMap.getChunks()) {
                if (holder.getTickingChunk() != null && level.shouldTickBlocksAt(holder.getPos().toLong())) active.chunks.add(holder.getPos().toLong());
            }
        }
        return active.chunks;
    }

    private static void rain(ServerLevel level) {
        RandomSource random = level.random;
        // Each try makes water with the base chance (1 in rain_water.chance_per_chunk) times the local amount:
        // 1 under normal rain, the storm's weather2.rain_water value under a Weather2 storm.
        // Amounts above 1 need several tries per tick (try i covers the part of the amount between i and i + 1).
        // the biome makes it more or less (config climate: wetter biomes get more rain)
        double max = Math.max(level.isRaining() ? 1 : 0, com.immersive_nature.util.NatureWeather.maxExtraRainWater.getAsDouble())
                * com.immersive_nature.seasons.Climate.maxRainfall();
        int tries = (int) Math.ceil(max);
        LongArrayList chunks = activeChunks(level);
        // Water comes to very few chunks in a tick. Instead of a roll for every chunk one roll tells how many of them get
        // nothing until the next one that gets some; the chance of each chunk is the same.
        double nothing = Math.log1p(-1.0 / CommonConfigs.RAIN_WATER_CHANCE.get());
        double next = -1, end = (double) chunks.size() * tries;
        while ((next += 1 + Math.floor(Math.log(1 - random.nextDouble()) / nothing)) < end) {
            long at = chunks.getLong((int) next / tries);
            LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(at), ChunkPos.getZ(at));
            if (chunk != null && level.shouldTickBlocksAt(at)) tryRainWater(level, chunk, random, (int) next % tries);
        }
    }

    private static void tryRainWater(ServerLevel level, LevelChunk chunk, RandomSource random, int tryIndex) {
        int x = chunk.getPos().getMinBlockX() + random.nextInt(16);
        int z = chunk.getPos().getMinBlockZ() + random.nextInt(16);

        BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        // must actually be raining here: open sky and a rainy (not snowy or dry) biome
        if (!level.isRainingAt(pos)) return;
        double part = com.immersive_nature.util.NatureWeather.rainWaterAt(level, pos)
                * com.immersive_nature.seasons.Climate.rainfall(com.immersive_nature.util.TickingChunk.biome(level, pos)) - tryIndex;
        if (part <= 0 || (part < 1 && random.nextDouble() >= part)) return;
        if (!level.getBlockState(pos).isAir()) return;
        BlockState below = level.getBlockState(pos.below());
        int amount = CommonConfigs.RAIN_WATER_AMOUNT.get();

        // Rain lands on water: add the levels to it (Flowing Fluids spreads what does not fit)
        if (below.getFluidState().is(FluidTags.WATER)) {
            // rain also raises lakes, rivers and oceans, which can flood their shores (config: floods)
            if (below.getFluidState().isSource() && !CommonConfigs.RAIN_WATER_FLOODS.get()) return;
            FFFluidUtils.addAmountToFluidAtPosWithRemainderAndTrySpreadIfFull(level, pos.below(), Fluids.WATER, amount);
            return;
        }
        if (below.isAir() || !below.getFluidState().isEmpty()) return;

        // Exactly "amount" levels of water (8 = full block); it then flows by Flowing Fluids physics
        level.setBlock(pos, FFFluidUtils.getBlockForFluidByAmount(Fluids.WATER, amount), 3);
    }
}
