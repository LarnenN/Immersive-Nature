package com.immersive_nature.mixin.compat.sereneseasons;

import com.immersive_nature.seasons.SeasonClock;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sereneseasons.command.CommandGetSeason;

/** /season get answers only in dimensions with seasons. */
@Mixin(value = CommandGetSeason.class, remap = false)
public abstract class CommandGetSeasonMixin {

    @Inject(method = "getSeason", at = @At("HEAD"), cancellable = true)
    private static void immersiveNature$onlyWithSeasons(CommandSourceStack source, Level level, CallbackInfoReturnable<Integer> cir) {
        if (!SeasonClock.hasSeasons(level)) {
            source.sendFailure(Component.literal("Seasons are disabled in this dimension"));
            cir.setReturnValue(0);
        }
    }
}
