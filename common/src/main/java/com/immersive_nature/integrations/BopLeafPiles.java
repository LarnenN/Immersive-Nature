package com.immersive_nature.integrations;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Biomes O' Plenty's own leaf piles (biomesoplenty:*_leaf_pile) are never placed in world generation: leaf piles
 * come only from leaves, the Immersive Nature way (they fall from the trees above).
 */
public final class BopLeafPiles {

    private static volatile java.util.Set<Block> piles;

    private BopLeafPiles() {
    }

    /** True for a Biomes O' Plenty leaf pile block. */
    public static boolean isBopLeafPile(BlockState state) {
        var set = piles;
        if (set == null) {
            var found = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Block, Boolean>());
            BuiltInRegistries.BLOCK.entrySet().forEach(e -> {
                var id = e.getKey().location();
                if (id.getNamespace().equals("biomesoplenty") && id.getPath().endsWith("_leaf_pile")) found.add(e.getValue());
            });
            piles = set = found;
        }
        return !set.isEmpty() && set.contains(state.getBlock());
    }
}
