package com.immersive_nature.mixin.saving;

import com.immersive_nature.util.NatureSaves;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A chunk was changed or is written now (see NatureSaves). */
@Mixin(ChunkAccess.class)
public abstract class ChunkAccessMixin {
    @Shadow
    protected volatile boolean unsaved;

    @Inject(method = "setUnsaved", at = @At("HEAD"))
    private void immersiveNature$changedOrWritten(boolean unsaved, CallbackInfo ci) {
        if (!((Object) this instanceof LevelChunk chunk)) return;
        if (unsaved) {
            NatureSaves.changed(chunk);
        } else {
            NatureSaves.written((NatureSaves.Chunk) chunk);
        }
    }

    /** The light of every chunk read from the disk is looked at, and the chunk counts as changed: nobody changed it. */
    @WrapOperation(method = "setLightCorrect", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkAccess;setUnsaved(Z)V"))
    private void immersiveNature$justRead(ChunkAccess chunk, boolean unsaved, Operation<Void> original) {
        if (chunk instanceof LevelChunk) {
            this.unsaved = unsaved;
        } else {
            original.call(chunk, unsaved);
        }
    }
}
