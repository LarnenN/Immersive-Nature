package com.immersive_nature.mixin.saving;

import com.immersive_nature.util.NatureSaves;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Chunks in which only nature changed something wait before they are written again (see NatureSaves). */
@Mixin(ChunkMap.class)
public abstract class ChunkMapMixin {
    @Inject(method = "saveChunkIfNeeded", cancellable = true, require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ChunkMap;save(Lnet/minecraft/world/level/chunk/ChunkAccess;)Z"))
    private void immersiveNature$natureWaits(ChunkHolder holder, CallbackInfoReturnable<Boolean> cir, @Local ChunkAccess chunk) {
        if (NatureSaves.canWait(chunk)) cir.setReturnValue(false);
    }
}
