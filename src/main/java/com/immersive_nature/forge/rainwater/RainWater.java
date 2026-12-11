package com.immersive_nature.forge.rainwater;

import com.immersive_nature.configs.CommonConfigs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.server.level.ChunkHolder;
import com.immersive_nature.mixin.ChunkMapAccessor;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import java.util.ArrayList;
import java.util.List;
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

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(RainWater::onLevelTick);
    }

    private static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (!com.immersive_nature.util.NatureWeather.isRaining(level)) return;
        if (level.dimension() != Level.OVERWORLD && !CommonConfigs.RAIN_WATER_OTHER_DIMENSIONS.get()) return;
        // the active (block ticking) chunks; listed first, as vanilla does, so placing water cannot change the map
        List<LevelChunk> chunks = new ArrayList<>();
        for (ChunkHolder holder : ((ChunkMapAccessor) level.getChunkSource().chunkMap).immersiveNature$getChunks()) {
            LevelChunk chunk = holder.getTickingChunk();
            if (chunk != null && level.shouldTickBlocksAt(chunk.getPos().toLong())) chunks.add(chunk);
        }
        long t = com.immersive_nature.util.Stats.start();
        for (LevelChunk chunk : chunks) {
            tickChunk(level, chunk);
        }
        com.immersive_nature.util.Stats.end(com.immersive_nature.util.Stats.Part.RAIN_WATER, t);
    }

    private static void tickChunk(ServerLevel level, LevelChunk chunk) {
        RandomSource random = level.random;
        // Each try makes water with the base chance (1 in rain_water.chance_per_chunk) times the local amount:
        // 1 under normal rain, the storm's weather2.rain_water value under a Weather2 storm.
        // Amounts above 1 need several tries per tick (try i covers the part of the amount between i and i + 1).
        // the biome makes it more or less (config climate: wetter biomes get more rain)
        double max = Math.max(level.isRaining() ? 1 : 0, com.immersive_nature.util.NatureWeather.maxExtraRainWater.getAsDouble())
                * com.immersive_nature.seasons.Climate.maxRainfall();
        int tries = (int) Math.ceil(max);
        int chance = CommonConfigs.RAIN_WATER_CHANCE.get();
        for (int i = 0; i < tries; i++) {
            if (random.nextInt(chance) != 0) continue;
            tryRainWater(level, chunk, random, i);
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
