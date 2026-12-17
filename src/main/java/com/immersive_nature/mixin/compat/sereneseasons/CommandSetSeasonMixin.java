package com.immersive_nature.mixin.compat.sereneseasons;

import com.immersive_nature.seasons.SeasonClock;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sereneseasons.command.CommandSetSeason;
import sereneseasons.api.season.Season;

/** /season set works only in dimensions with seasons, and the season clock goes on from the new season. */
@Mixin(value = CommandSetSeason.class, remap = false)
public abstract class CommandSetSeasonMixin {

    @Inject(method = "setSeason", at = @At("HEAD"), cancellable = true)
    private static void immersiveNature$onlyWithSeasons(CommandSourceStack source, Level level, Season.SubSeason season, CallbackInfoReturnable<Integer> cir) {
        if (!SeasonClock.hasSeasons(level)) {
            source.sendFailure(Component.literal("Seasons are disabled in this dimension"));
            cir.setReturnValue(0);
        }
    }

    @Inject(method = "setSeason", at = @At("RETURN"))
    private static void immersiveNature$restartClock(CommandSourceStack source, Level level, Season.SubSeason season, CallbackInfoReturnable<Integer> cir) {
        com.immersive_nature.seasons.SeasonNow.changed(level);
        SeasonClock.afterSeasonSet(level);
    }
}
