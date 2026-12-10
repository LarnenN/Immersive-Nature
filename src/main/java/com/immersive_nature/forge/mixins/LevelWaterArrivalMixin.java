package com.immersive_nature.forge.mixins;

import com.immersive_nature.events.ModEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Water puts out what it touches when it arrives in a block (it was not water there before), not on every
 * change of its level: flowing water that keeps moving levels around costs nothing extra.
 */
@Mixin(Level.class)
public abstract class LevelWaterArrivalMixin {

    @Inject(method = "markAndNotifyBlock", at = @At("RETURN"), remap = false)
    private void immersiveNature$waterArrived(BlockPos pos, LevelChunk chunk, BlockState oldState, BlockState newState,
                                              int flags, int recursionLeft, CallbackInfo ci) {
        // this runs for every block change in the world: most of them have no fluid at all, so check that first
        FluidState arrived = newState.getFluidState();
        if (arrived.isEmpty() || !arrived.is(FluidTags.WATER)) return;
        FluidState before = oldState.getFluidState();
        if (!before.isEmpty() && before.is(FluidTags.WATER)) return;
        if (!((Object) this instanceof ServerLevel level)) return;
        if (level.getBlockState(pos) != newState) return; // something already changed it again
        ModEvents.waterTouches(level, pos, newState);
    }
}
