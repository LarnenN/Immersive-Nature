package com.immersive_nature.fluids;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

/**
 * Immersive Nature: the biome and the sky light of a water block for its random tick, looked up only if and when
 * one of its checks gets that far (most ticks fail their random chance first and never need them).
 */
public final class FFLazyLookup {
    private final Level level;
    private final BlockPos pos;
    private byte infiniteBiome = -1;
    private byte skyLight = -1;

    public FFLazyLookup(Level level, BlockPos pos) {
        this.level = level;
        this.pos = pos;
    }

    /** An ocean, river or swamp-like biome: its water doesn't evaporate, extra water above sea level goes away (FFFluidUtils.matchInfiniteBiomes). */
    public boolean isInfBiome() {
        if (infiniteBiome < 0) infiniteBiome = (byte) (FFFluidUtils.matchInfiniteBiomes(com.immersive_nature.util.TickingChunk.biome(level, pos)) ? 1 : 0);
        return infiniteBiome == 1;
    }

    /** The block gets any sky light. */
    public boolean hasSkyLight() {
        if (skyLight < 0) skyLight = (byte) (level.getBrightness(LightLayer.SKY, pos) > 0 ? 1 : 0);
        return skyLight == 1;
    }
}
