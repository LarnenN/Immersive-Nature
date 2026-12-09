package com.immersive_nature.fluids;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartingEvent;

/**
 * Immersive Nature's automatic fluid performance: while the server's average tick time stays above the target, water
 * looks less far for a way down (the slope search, the most expensive part of a water flow step): water_flow_distance
 * is lowered 2 blocks per step, down to min_flow_distance, and raised again while the server's tick time is below 80%
 * of the target, up to the configured distance. The flow speed and every other setting stay as set; nothing is overwritten.
 */
public final class AutoPerformance {
    private AutoPerformance() {
    }

    private static final int STEP = 2;
    /** How many steps the distance is lowered now (0 = the configured distance). */
    private static int level = 0;
    private static long lastCheck = 0;

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener((ServerStartingEvent e) -> {
            level = 0;
            lastCheck = 0;
        });
        MinecraftForge.EVENT_BUS.addListener(AutoPerformance::onServerTick);
    }

    /** How far water looks for a way down right now. */
    public static int waterFlowDistance() {
        int configured = FlowingFluids.config.waterFlowDistance;
        if (level == 0) return configured;
        return Math.max(Math.min(configured, FlowingFluids.config.autoPerformanceMinFlowDistance), configured - level * STEP);
    }

    /** True while the distance is lowered. */
    public static boolean active() {
        return waterFlowDistance() < FlowingFluids.config.waterFlowDistance;
    }

    private static int maxLevel() {
        var config = FlowingFluids.config;
        int room = config.waterFlowDistance - config.autoPerformanceMinFlowDistance;
        return room <= 0 ? 0 : (room + STEP - 1) / STEP;
    }

    private static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var config = FlowingFluids.config;
        if (!config.enableMod || !config.autoPerformance) {
            if (level != 0) setLevel(0, 0);
            return;
        }
        long now = System.currentTimeMillis();
        // the first check comes 30 seconds after the server started (loading the world makes the first ticks slow)
        if (lastCheck == 0) lastCheck = now + 30_000L - config.autoPerformanceUpdateSeconds * 1000L;
        if (now - lastCheck < config.autoPerformanceUpdateSeconds * 1000L) return;
        lastCheck = now;

        float mspt = event.getServer().getAverageTickTime();
        float target = config.autoPerformanceTargetMspt;
        int newLevel = level;
        if (mspt >= target) {
            // the further over the target, the bigger the step
            newLevel += 1 + (int) Math.min(4, (mspt - target) / target * 2);
        } else if (mspt <= target * 0.8F) {
            // room again (below 80% of the target, so it doesn't jump back and forth around the target)
            newLevel -= mspt <= target * 0.5F ? 2 : 1;
        }
        newLevel = Math.max(0, Math.min(maxLevel(), newLevel));
        if (newLevel != level) setLevel(newLevel, mspt);
    }

    private static void setLevel(int newLevel, float mspt) {
        level = newLevel;
        if (FlowingFluids.config.autoPerformanceMessages) {
            FlowingFluids.LOG.info("[Immersive Nature] Server at {} ms/tick: water looks {} blocks for a way down{}",
                    String.format("%.1f", mspt), waterFlowDistance(), level == 0 ? " (as configured)" : "");
        }
    }
}
