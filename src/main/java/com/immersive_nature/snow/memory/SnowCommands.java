package com.immersive_nature.snow.memory;

import com.immersive_nature.snow.compat.sereneseasons.SereneSeasonsCompat;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/** /immersive_nature snow info | depth <layers> (in the dimension the command runs in). */
public final class SnowCommands {

    private SnowCommands() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("snow")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("info").executes(c -> info(c.getSource())))
                .then(Commands.literal("depth").then(Commands.argument("layers", FloatArgumentType.floatArg(0, 1000)).executes(c -> {
                    ServerLevel level = c.getSource().getLevel();
                    if (!SnowMemory.hasWeather(level)) {
                        c.getSource().sendFailure(Component.literal("This dimension has no weather"));
                        return 0;
                    }
                    float d = FloatArgumentType.getFloat(c, "layers");
                    SnowMemory.get(level).setDepth(d);
                    c.getSource().sendSuccess(() -> Component.literal("Snow depth set to " + d + " layers"), true);
                    return 1;
                })));
    }

    private static int info(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        if (!SnowMemory.hasWeather(level)) {
            source.sendFailure(Component.literal("This dimension has no weather"));
            return 0;
        }
        SnowMemory m = SnowMemory.get(level);
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Snow depth %.2f layers", m.depth));
        if (m.average >= 0) {
            sb.append(String.format(", measured around players %.2f", m.average));
        }
        sb.append("\nSnowfall #").append(m.stormId).append(m.storming ? " is falling (since " + (level.getGameTime() - m.stormStart) / 20 + " s)" : " is over");
        sb.append(", too warm for snow on plains: ").append(SereneSeasonsCompat.isWarmSeason(level) ? "yes" : "no");
        sb.append(", loaded chunks: ").append(m.loadedChunks(level));
        int n = 0;
        for (var it = m.storms.descendingIterator(); it.hasNext() && n < 3; n++) {
            long[] s = it.next();
            sb.append(String.format("\n  snowfall %d s long, %+.2f layers", (s[1] - s[0]) / 20, Float.intBitsToFloat((int) s[2])));
        }
        BlockPos pos = BlockPos.containing(source.getPosition());
        ChunkSnow data = ChunkSnow.get(level.getChunkAt(pos));
        if (data != null) {
            long ago = level.getGameTime() - data.lastLive;
            sb.append(String.format("\nThis chunk: depth %.2f, %d cleared spots, %d frozen water blocks, %s", data.synced, data.cleared.size(), data.ice.size(),
                    ago < 1_000_000 ? "near a player " + ago / 20 + " s ago" : "never near a player"));
        }
        source.sendSuccess(() -> Component.literal(sb.toString()), false);
        return 1;
    }
}
