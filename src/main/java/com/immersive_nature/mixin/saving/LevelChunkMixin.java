package com.immersive_nature.mixin.saving;

import com.immersive_nature.snow.BareChunks;
import com.immersive_nature.util.NatureSaves;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Who changed the chunk since it was written (see NatureSaves), and whether snow came into it (see BareChunks). */
@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin implements NatureSaves.Chunk {
    @Unique
    private NatureSaves.State immersiveNature$saves;

    @Override
    public NatureSaves.State immersiveNature$saves() {
        if (this.immersiveNature$saves == null) this.immersiveNature$saves = new NatureSaves.State();
        return this.immersiveNature$saves;
    }

    @Inject(method = "setBlockState", at = @At(value = "FIELD", target = "Lnet/minecraft/world/level/chunk/LevelChunk;unsaved:Z", opcode = Opcodes.PUTFIELD))
    private void immersiveNature$blockChanged(BlockPos pos, BlockState state, boolean moved, CallbackInfoReturnable<BlockState> cir, @Local(ordinal = 1) BlockState old) {
        NatureSaves.changed((LevelChunk) (Object) this, pos, old, state);
        BareChunks.changed((LevelChunk) (Object) this, state);
    }

    /** The last step of making a new chunk (its water starts to flow...). It is done again if the chunk is read without it. */
    @WrapMethod(method = "postProcessGeneration")
    private void immersiveNature$newChunk(Operation<Void> original) {
        if (((LevelChunk) (Object) this).getLevel() instanceof ServerLevel level) {
            NatureSaves.nature(level, original::call);
        } else {
            original.call();
        }
    }
}
