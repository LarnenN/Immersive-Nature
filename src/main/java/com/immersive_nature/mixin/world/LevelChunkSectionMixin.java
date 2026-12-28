package com.immersive_nature.mixin.world;

import com.immersive_nature.util.RandomTicks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells its chunk which blocks change, so that it knows which ones do something with their random ticks (see RandomTicks). */
@Mixin(LevelChunkSection.class)
public abstract class LevelChunkSectionMixin implements RandomTicks.Section {
    @Unique
    private RandomTicks immersiveNature$chunk;
    @Unique
    private int immersiveNature$index;

    @Override
    public void immersiveNature$randomTicks(RandomTicks chunk, int index) {
        this.immersiveNature$chunk = chunk;
        this.immersiveNature$index = index;
    }

    @Inject(method = "setBlockState(IIILnet/minecraft/world/level/block/state/BlockState;Z)Lnet/minecraft/world/level/block/state/BlockState;", at = @At("RETURN"))
    private void immersiveNature$changed(int x, int y, int z, BlockState now, boolean lock, CallbackInfoReturnable<BlockState> cir) {
        if (this.immersiveNature$chunk != null) this.immersiveNature$chunk.changed(this.immersiveNature$index, x, y, z, cir.getReturnValue(), now);
    }

    /** Mods that write whole sections at once let the game count its blocks anew after that. */
    @Inject(method = "recalcBlockCounts", at = @At("HEAD"))
    private void immersiveNature$allChanged(CallbackInfo ci) {
        if (this.immersiveNature$chunk != null) this.immersiveNature$chunk.countAnew(this.immersiveNature$index);
    }
}
