package com.immersive_nature.util;

import com.immersive_nature.ImmersiveNature;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Warnings for code that keeps going when another mod's block or an optional mod fails: the first failure of each
 * kind goes to the log with its stack trace, later ones stay quiet so a broken block can't flood the log.
 */
public final class OnceLog {
    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

    private OnceLog() {
    }

    public static void warn(String key, String message, Throwable error) {
        if (SEEN.add(key)) ImmersiveNature.LOGGER.warn(message + " (shown once)", error);
    }

    public static String id(Block block) {
        return String.valueOf(BuiltInRegistries.BLOCK.getKey(block));
    }
}
