package com.immersive_nature.seasons;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.TimeArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import sereneseasons.season.SeasonHandler;
import sereneseasons.season.SeasonTime;

/**
 * /immersive_nature season info | sync | set <time> | start <time> (in the dimension the command runs in).
 * Times take the /time units: 1d = one day, 20s = 20 seconds, 100 or 100t = ticks.
 */
public final class SeasonCommands {

    private SeasonCommands() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("season")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("info").executes(c -> info(c.getSource())))
                .then(Commands.literal("sync").executes(c -> {
                    ServerLevel level = c.getSource().getLevel();
                    if (!check(c.getSource())) return 0;
                    SeasonClock.setStart(level, 0);
                    c.getSource().sendSuccess(() -> Component.literal("Season time follows the world time again (start 0)"), true);
                    return 1;
                }))
                .then(Commands.literal("set").then(Commands.argument("time", TimeArgument.time()).executes(c -> {
                    ServerLevel level = c.getSource().getLevel();
                    if (!check(c.getSource())) return 0;
                    int t = c.getArgument("time", Integer.class);
                    SeasonClock.setSeasonTicks(level, t);
                    c.getSource().sendSuccess(() -> Component.literal("Season time set to " + t + " ticks"), true);
                    return 1;
                })))
                .then(Commands.literal("start").then(Commands.argument("time", TimeArgument.time()).executes(c -> {
                    ServerLevel level = c.getSource().getLevel();
                    if (!check(c.getSource())) return 0;
                    int t = c.getArgument("time", Integer.class);
                    SeasonClock.setStart(level, t);
                    c.getSource().sendSuccess(() -> Component.literal("Season start set to " + t + " ticks"), true);
                    return 1;
                })));
    }

    private static boolean check(CommandSourceStack source) {
        if (SeasonClock.hasSeasons(source.getLevel())) return true;
        source.sendFailure(Component.literal("Seasons are disabled in this dimension"));
        return false;
    }

    private static int info(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        boolean on = SeasonClock.hasSeasons(level);
        StringBuilder sb = new StringBuilder();
        sb.append("Dimension ").append(level.dimension().location()).append(on ? " has seasons" : " has no seasons");
        if (on) {
            int ticks = SeasonHandler.getSeasonSavedData(level).seasonCycleTicks;
            SeasonTime time = new SeasonTime(ticks);
            sb.append("\nSeason: ").append(time.getSubSeason().name().toLowerCase())
                    .append(", day ").append(time.getDay() + 1).append(" of ").append(time.getCycleDuration() / time.getDayDuration())
                    .append("\nSeason time: ").append(ticks).append(" of ").append(SeasonClock.yearLength()).append(" ticks")
                    .append("\nStart: ").append(SeasonClock.start(level).ticks())
                    .append("\nWorld time: ").append(level.getDayTime());
        }
        source.sendSuccess(() -> Component.literal(sb.toString()), false);
        return on ? 1 : 0;
    }
}
