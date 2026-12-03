package com.immersive_nature.mixins;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ProtoChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Biomes O' Plenty leaf piles: the safety net of {@link WorldGenRegionMixin} for any generation code that writes
 * blocks straight into a chunk that is still being generated (other mods, multithreaded world generation).
 */
@Mixin(ProtoChunk.class)
public abstract class ProtoChunkMixin {

    @Inject(method = "setBlockState", at = @At("HEAD"), cancellable = true)
    private void immersiveNature$bopLeafPiles(BlockPos pos, BlockState state, boolean isMoving, CallbackInfoReturnable<BlockState> cir) {
        BlockState pile = com.immersive_nature.integrations.BopLeafPiles.replacement(state);
        if (pile == null) return;
        ProtoChunk chunk = (ProtoChunk) (Object) this;
        cir.setReturnValue(pile.isAir() ? chunk.getBlockState(pos) : chunk.setBlockState(pos, pile, isMoving));
    }
}
