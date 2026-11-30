package com.immersive_nature.mixins;

import com.immersive_nature.integrations.BiomesOPlentyCompat;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Biomes O' Plenty compat: any leaf pile of Biomes O' Plenty placed during world generation (whatever feature places
 * it) becomes Immersive Nature's leaf pile of the same leaves.
 */
@Mixin(WorldGenRegion.class)
public abstract class WorldGenRegionMixin {

    @ModifyVariable(method = "setBlock", at = @At("HEAD"), argsOnly = true)
    private BlockState immersiveNature$ourLeafPiles(BlockState state) {
        return BiomesOPlentyCompat.replaceLeafPile(state, ((WorldGenRegion) (Object) this).getRandom());
    }
}
