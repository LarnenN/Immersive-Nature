package com.immersive_nature.fluids;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartingEvent;

/**
 * Immersive Nature's automatic fluid performance: while the server's average tick time stays above the target, water
 * looks less far for a way down (the slope search, the most expensive part of a water flow step): water_flow_distance
 * is lowered 2 blocks per check, down to min_flow_distance, and raised 1 block per check while the tick time is below
 * raise_below_mspt, up to the configured distance. The flow speed and every other setting stay as set; nothing is overwritten.
 */
public final class AutoPerformance {
    private AutoPerformance() {
    }

    /** Blocks taken off water_flow_distance per step while the server is overloaded. */
    private static final int STEP_DOWN = 2;
    /** How many blocks water_flow_distance is lowered now (0 = as configured). */
    private static int lowered = 0;
    private static long lastCheck = 0;

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener((ServerStartingEvent e) -> {
            lowered = 0;
            lastCheck = 0;
        });
        MinecraftForge.EVENT_BUS.addListener(AutoPerformance::onServerTick);
    }

    /** How far water looks for a way down right now. */
    public static int waterFlowDistance() {
        int configured = FlowingFluids.config.waterFlowDistance;
        if (lowered == 0) return configured;
        return Math.max(Math.min(configured, FlowingFluids.config.autoPerformanceMinFlowDistance), configured - lowered);
    }

    /** True while the distance is lowered. */
    public static boolean active() {
        return waterFlowDistance() < FlowingFluids.config.waterFlowDistance;
    }

    private static int maxLowered() {
        var config = FlowingFluids.config;
        return Math.max(0, config.waterFlowDistance - config.autoPerformanceMinFlowDistance);
    }

    private static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var config = FlowingFluids.config;
        if (!config.enableMod || !config.autoPerformance) {
            if (lowered != 0) setLowered(0, 0);
            return;
        }
        long now = System.currentTimeMillis();
        // the first check comes 30 seconds after the server started (loading the world makes the first ticks slow)
        if (lastCheck == 0) lastCheck = now + 30_000L - config.autoPerformanceUpdateSeconds * 1000L;
        if (now - lastCheck < config.autoPerformanceUpdateSeconds * 1000L) return;
        lastCheck = now;

        float mspt = event.getServer().getAverageTickTime();
        float target = config.autoPerformanceTargetMspt;
        int newLowered = Math.min(lowered, maxLowered());
        if (mspt >= target) {
            // overloaded: 2 blocks less, more when far over the target
            newLowered += STEP_DOWN * (1 + (int) Math.min(4, (mspt - target) / target * 2));
        } else if (mspt < config.autoPerformanceRaiseMspt) {
            // room again: one block more per check, up to the configured distance
            newLowered -= 1;
        }
        newLowered = Math.max(0, Math.min(maxLowered(), newLowered));
        if (newLowered != lowered) setLowered(newLowered, mspt);
    }

    private static void setLowered(int newLowered, float mspt) {
        lowered = newLowered;
        if (FlowingFluids.config.autoPerformanceMessages) {
            FlowingFluids.LOG.info("[Immersive Nature] Server at {} ms/tick: water looks {} blocks for a way down{}",
                    String.format("%.1f", mspt), waterFlowDistance(), lowered == 0 ? " (as configured)" : "");
        }
    }
}
