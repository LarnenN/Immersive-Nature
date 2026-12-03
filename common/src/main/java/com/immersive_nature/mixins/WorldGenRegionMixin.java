package com.immersive_nature.mixins;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Biomes O' Plenty: its own leaf piles (biomesoplenty:*_leaf_pile) become Immersive Nature leaf piles in world
 * generation, whatever feature places them. See also {@link ProtoChunkMixin}, which catches the ones written
 * straight into the chunk.
 */
@Mixin(WorldGenRegion.class)
public abstract class WorldGenRegionMixin {

    @Inject(method = "setBlock", at = @At("HEAD"), cancellable = true)
    private void immersiveNature$bopLeafPiles(BlockPos pos, BlockState state, int flags, int recursionLeft, CallbackInfoReturnable<Boolean> cir) {
        BlockState pile = com.immersive_nature.integrations.BopLeafPiles.replacement(state);
        if (pile == null) return;
        cir.setReturnValue(!pile.isAir() && ((WorldGenRegion) (Object) this).setBlock(pos, pile, flags, recursionLeft));
    }
}
