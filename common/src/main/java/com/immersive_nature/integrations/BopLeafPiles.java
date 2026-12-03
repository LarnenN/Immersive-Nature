package com.immersive_nature.integrations;

import com.immersive_nature.util.WeatheringHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Biomes O' Plenty's own leaf piles (biomesoplenty:*_leaf_pile) in world generation are replaced by the Immersive
 * Nature leaf pile of the same leaves (red, orange, yellow maple), so they behave like every other leaf pile.
 */
public final class BopLeafPiles {

    private static volatile java.util.Map<Block, BlockState> piles;

    private BopLeafPiles() {
    }

    /**
     * What world generation places instead of this block: the matching Immersive Nature leaf pile, air if the
     * leaves have none (blacklisted), or null if the block is not a Biomes O' Plenty leaf pile.
     */
    public static BlockState replacement(BlockState state) {
        var map = piles;
        if (map == null) {
            var found = new java.util.IdentityHashMap<Block, BlockState>();
            BuiltInRegistries.BLOCK.entrySet().forEach(e -> {
                var id = e.getKey().location();
                if (!id.getNamespace().equals("biomesoplenty") || !id.getPath().endsWith("_leaf_pile")) return;
                String leaves = id.getPath().substring(0, id.getPath().length() - "_leaf_pile".length()) + "_leaves";
                BlockState pile = BuiltInRegistries.BLOCK.getOptional(new ResourceLocation("biomesoplenty", leaves))
                        .flatMap(b -> WeatheringHelper.getFallenLeafPile(b.defaultBlockState()))
                        .map(Block::defaultBlockState)
                        .orElse(Blocks.AIR.defaultBlockState());
                found.put(e.getValue(), pile);
            });
            piles = map = found;
        }
        return map.isEmpty() ? null : map.get(state.getBlock());
    }
}
