package com.immersive_nature.forge.mixins;

import com.immersive_nature.events.ModEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LightningBolt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lightning strikes a block: growths that come from lightning (fulgurite, magma...), ModEvents.onLightningHit. */
@Mixin(LightningBolt.class)
public abstract class LightningBoltMixin {

    @Shadow
    protected abstract BlockPos getStrikePosition();

    @Inject(method = "powerLightningRod", at = @At("HEAD"))
    private void immersiveNature$lightningHit(CallbackInfo ci) {
        LightningBolt bolt = (LightningBolt) (Object) this;
        if (bolt.level() instanceof ServerLevel level) {
            ModEvents.onLightningHit(level, getStrikePosition());
        }
    }
}
