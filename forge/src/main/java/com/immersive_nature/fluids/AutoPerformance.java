package com.immersive_nature.fluids;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartingEvent;

/**
 * Immersive Nature's automatic fluid performance (inspired by Flowing Fluids' one): when the server's average tick
 * time stays above the target, water and lava flow more slowly, step by step (their tick delays from the config are
 * multiplied by 1.5, 2, 2.5... up to max_slowdown), and speed up again when the server has room. Unlike the old one
 * it only stretches the tick delays: it never overwrites any setting, so the config file and /immersive_nature config
 * always show what is set.
 */
public final class AutoPerformance {
    private AutoPerformance() {
    }

    /** 0 = normal speed; each step slows fluids down by another half of their normal delay. */
    private static int level = 0;
    private static long lastCheck = 0;

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener((ServerStartingEvent e) -> {
            level = 0;
            lastCheck = 0;
        });
        MinecraftForge.EVENT_BUS.addListener(AutoPerformance::onServerTick);
    }

    /** How many times slower fluids flow now (1 = normal). */
    public static float slowdown() {
        return 1 + level * 0.5F;
    }

    /** A fluid tick delay from the config, stretched by the current slowdown. */
    public static int delay(int configDelay) {
        return level == 0 ? configDelay : Math.round(configDelay * slowdown());
    }

    /** The random spread of the tick delay, a little wider when slowed down, so the slowed fluids don't move all at once. */
    public static int spread(int configSpread) {
        return configSpread + level / 2;
    }

    private static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var config = FlowingFluids.config;
        if (!config.enableMod || !config.autoPerformance) {
            if (level != 0) setLevel(0, event.getServer(), 0);
            return;
        }
        long now = System.currentTimeMillis();
        // the first check comes 30 seconds after the server started (loading the world makes the first ticks slow)
        if (lastCheck == 0) lastCheck = now + 30_000L - config.autoPerformanceUpdateSeconds * 1000L;
        if (now - lastCheck < config.autoPerformanceUpdateSeconds * 1000L) return;
        lastCheck = now;

        float mspt = event.getServer().getAverageTickTime();
        float target = config.autoPerformanceTargetMspt;
        int maxLevel = Math.max(0, (config.autoPerformanceMaxSlowdown - 1) * 2);
        int newLevel = level;
        if (mspt >= target) {
            // the further over the target, the bigger the step
            newLevel += 1 + (int) Math.min(4, (mspt - target) / target * 2);
        } else if (mspt <= target * 0.5F) {
            newLevel -= mspt <= target * 0.25F ? 2 : 1;
        }
        newLevel = Math.max(0, Math.min(maxLevel, newLevel));
        if (newLevel != level) setLevel(newLevel, event.getServer(), mspt);
    }

    private static void setLevel(int newLevel, MinecraftServer server, float mspt) {
        level = newLevel;
        if (FlowingFluids.config.autoPerformanceMessages) {
            if (level == 0) {
                FlowingFluids.LOG.info("[Immersive Nature] Server at {} ms/tick: fluids back to normal speed", String.format("%.1f", mspt));
            } else {
                FlowingFluids.LOG.info("[Immersive Nature] Server at {} ms/tick: fluids now flow {}x slower", String.format("%.1f", mspt), String.format("%.1f", slowdown()));
            }
        }
    }
}
