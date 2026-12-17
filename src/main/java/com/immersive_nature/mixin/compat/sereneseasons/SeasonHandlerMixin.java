package com.immersive_nature.mixin.compat.sereneseasons;

import com.immersive_nature.seasons.SeasonNow;
import glitchcore.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sereneseasons.season.SeasonHandler;

/** Serene Seasons moves its season on in its world tick: the season snapshot (SeasonNow) is read again after it. */
@Mixin(value = SeasonHandler.class, remap = false)
public abstract class SeasonHandlerMixin {

    @Inject(method = "onLevelTick", at = @At("TAIL"))
    private static void immersiveNature$seasonMoved(TickEvent.Level event, CallbackInfo ci) {
        SeasonNow.changed(event.getLevel());
    }
}
