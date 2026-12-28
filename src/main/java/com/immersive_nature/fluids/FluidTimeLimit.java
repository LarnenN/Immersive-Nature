package com.immersive_nature.fluids;

import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.Fluid;

import java.util.function.BiConsumer;

/**
 * Flowing water and lava take at most this much time of a server tick (config fluids.general.time_limit_ms), all worlds
 * together. The steps that do not fit stay in the queue of their world and come first in the next ticks, the oldest of
 * them first: a big flood flows slower instead of slowing the whole server down.
 */
public final class FluidTimeLimit {
    /** So many steps are always made, also when another world used the time up: no fluid ever stands still. */
    private static final int MIN_STEPS = 64;

    /** What a step cost lately. It is measured all the time: from it follows how many steps fit into the time left. */
    private static double stepNanos = 10_000;
    private static int serverTick = -1;
    private static long used;
    private static int steps;
    private static boolean stopped;
    /** Ticks in which some steps had to wait, for /immersive stats. */
    public static int fullTicks;

    private FluidTimeLimit() {
    }

    /** Runs the flow steps of a world that are due: "run" makes at most as many of them as it is given. */
    public static void run(ServerLevel level, int max, BiConsumer<BlockPos, Fluid> step, Runner run) {
        int tick = level.getServer().getTickCount();
        if (tick != serverTick) {
            serverTick = tick;
            used = 0;
        }
        long limit = FiniteFluids.timeLimitMs * 1_000_000L;
        int most = limit == 0 ? max : (int) Math.min(max, Math.max(MIN_STEPS, (limit - used) / stepNanos));
        steps = 0;
        stopped = false;
        long start = System.nanoTime();
        run.steps(most, (pos, fluid) -> {
            FlowSteps.isDue(level, pos);
            // steps that suddenly cost much more than those before (a dam breaks, an option was changed): the rest waits
            if (!stopped && limit != 0 && steps >= MIN_STEPS && (steps & 7) == 0 && used + System.nanoTime() - start > limit) stopped = true;
            if (stopped) {
                level.scheduleTick(pos, fluid, 1);
                return;
            }
            steps++;
            step.accept(pos, fluid);
        });
        long time = System.nanoTime() - start;
        used += time;
        if (stopped || steps == most) fullTicks++;
        if (steps >= 16) {
            double cost = (double) time / steps;
            stepNanos += (cost - stepNanos) * (cost > stepNanos ? 0.3 : 0.1); // dearer steps count at once
        }
    }

    /** The queue of the world. */
    @FunctionalInterface
    public interface Runner {
        void steps(int most, BiConsumer<BlockPos, Fluid> step);
    }
}
