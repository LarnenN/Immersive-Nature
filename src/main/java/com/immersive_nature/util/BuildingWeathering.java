package com.immersive_nature.util;

import com.immersive_nature.configs.CommonConfigs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;

/**
 * Lived-in places weather slower: a block lit by torches, lanterns and other light sources (block light, not the sun)
 * gets moss, cracks and rust less often, and no cobwebs appear in lit rooms.
 * Only looked up after the change already rolled, so it costs nothing on most ticks.
 */
public final class BuildingWeathering {

    private BuildingWeathering() {}

    /** The brightest block light on any side of the block (a solid block has none inside). */
    public static int blockLight(ServerLevel level, BlockPos pos) {
        int max = level.getBrightness(LightLayer.BLOCK, pos);
        for (Direction d : Direction.values()) {
            if (max >= 15) break;
            max = Math.max(max, level.getBrightness(LightLayer.BLOCK, pos.relative(d)));
        }
        return max;
    }

    public static boolean isLit(ServerLevel level, BlockPos pos) {
        return blockLight(level, pos) >= CommonConfigs.LIT_LIGHT_LEVEL.get();
    }

    /** true = skip this change: the block is lit and the slowdown roll failed. */
    public static boolean slowed(ServerLevel level, BlockPos pos, RandomSource random) {
        double f = CommonConfigs.LIT_WEATHERING.get();
        if (f >= 1 || !isLit(level, pos)) return false;
        return random.nextFloat() >= f;
    }
}
