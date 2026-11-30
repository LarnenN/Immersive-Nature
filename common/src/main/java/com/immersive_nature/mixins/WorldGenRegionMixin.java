package com.immersive_nature.mixins;

import com.immersive_nature.configs.CommonConfigs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Biomes O' Plenty: its own leaf piles (biomesoplenty:*_leaf_pile) are not placed in world generation, whatever
 * feature places them (config leaf_piles.no_bop_leaf_piles).
 */
@Mixin(WorldGenRegion.class)
public abstract class WorldGenRegionMixin {

    @Inject(method = "setBlock", at = @At("HEAD"), cancellable = true)
    private void immersiveNature$noBopLeafPiles(BlockPos pos, BlockState state, int flags, int recursionLeft, CallbackInfoReturnable<Boolean> cir) {
        if (isBopLeafPile(state.getBlock()) && CommonConfigs.NO_BOP_LEAF_PILES.get()) cir.setReturnValue(false);
    }

    private static volatile java.util.Set<Block> bopLeafPiles;

    private static boolean isBopLeafPile(Block block) {
        var piles = bopLeafPiles;
        if (piles == null) {
            var found = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Block, Boolean>());
            BuiltInRegistries.BLOCK.entrySet().forEach(e -> {
                var id = e.getKey().location();
                if (id.getNamespace().equals("biomesoplenty") && id.getPath().endsWith("_leaf_pile")) found.add(e.getValue());
            });
            bopLeafPiles = piles = found;
        }
        return !piles.isEmpty() && piles.contains(block);
    }
}
