package com.immersive_nature.events;

import com.immersive_nature.configs.ConfigCommand;
import com.immersive_nature.fluids.RainWater;
import com.immersive_nature.seasons.SeasonClock;
import com.immersive_nature.snow.memory.SnowMemory;
import com.immersive_nature.util.NatureSaves;
import com.immersive_nature.util.Stats;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/**
 * Everything Immersive Nature does in each tick of the server and of each world, in one place and in this order:
 * <ul>
 *     <li>server tick, start and end: the clock of /immersive_nature stats;</li>
 *     <li>world tick, start: the snow memory of unloaded chunks;</li>
 *     <li>world tick, end: rain water, then the season clock (the season follows the time of the world).</li>
 * </ul>
 * The chunk ticks (random ticks, snow weather, growths) are in ServerLevelChunkTickMixin. Each part is measured by
 * /immersive_nature stats.
 */
public final class NatureTick {
    private NatureTick() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(NatureTick::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(NatureTick::onLevelTick);
    }

    private static void onServerTick(TickEvent.ServerTickEvent event) {
        ConfigCommand.serverTick(event.phase == TickEvent.Phase.START);
    }

    private static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (!(event.level instanceof ServerLevel level)) return;
        if (event.phase == TickEvent.Phase.START) {
            long t = Stats.start();
            NatureSaves.nature(level, () -> SnowMemory.levelTick(level));
            Stats.end(Stats.Part.SNOW_MEMORY, t);
        } else {
            // (rain water measures itself: only the chunks it visits count)
            NatureSaves.nature(level, () -> RainWater.levelTick(level));
            long t = Stats.start();
            SeasonClock.levelTick(level);
            Stats.end(Stats.Part.SEASON_CLOCK, t);
        }
    }
}
