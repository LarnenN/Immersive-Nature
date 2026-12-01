package com.immersive_nature.integrations;

import com.immersive_nature.configs.CommonConfigs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Biomes O' Plenty's own leaf piles (biomesoplenty:*_leaf_pile), kept out of world generation by config. */
public final class BopLeafPiles {

    private static volatile java.util.Set<Block> piles;

    private BopLeafPiles() {
    }

    /** A Biomes O' Plenty leaf pile while the option leaf_piles.no_bop_leaf_piles is on. */
    public static boolean isBlocked(BlockState state) {
        var set = piles;
        if (set == null) {
            var found = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Block, Boolean>());
            BuiltInRegistries.BLOCK.entrySet().forEach(e -> {
                var id = e.getKey().location();
                if (id.getNamespace().equals("biomesoplenty") && id.getPath().endsWith("_leaf_pile")) found.add(e.getValue());
            });
            piles = set = found;
        }
        return !set.isEmpty() && set.contains(state.getBlock()) && CommonConfigs.NO_BOP_LEAF_PILES.get();
    }
}
