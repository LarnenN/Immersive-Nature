package com.immersive_nature.util;

/**
 * Immersive Nature: how much server time each mechanic takes (/immersive_nature stats).
 * Measuring is off unless the command runs, and then only the server thread is counted; off, a measured spot costs
 * one boolean read. Some parts contain others (fluid interactions run inside fluid flow, erosion inside block random
 * ticks, everything in random ticks inside the chunk random ticks), so the lines are not meant to be added up.
 */
public final class Stats {
    public enum Part {
        CHUNK_RANDOM_TICKS,
        BLOCK_RANDOM_TICKS,
        FLUID_RANDOM_TICKS,
        FLUID_FLOW,
        FLUID_INTERACTIONS,
        EROSION,
        GROWTHS,
        SKY_GROWTHS,
        SNOW_WEATHER,
        RAIN_WATER,
        SNOW_MEMORY,
        SEASON_CLOCK,
        DESIRE_PATHS;

        public String key() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final Part[] PARTS = Part.values();
    private static volatile boolean on = false;
    private static Thread thread;
    private static final long[] NANOS = new long[PARTS.length];
    private static final long[] CALLS = new long[PARTS.length];

    private Stats() {
    }

    /** Starts a measurement (clears the previous one); only the calling thread (the server thread) is counted. */
    public static void begin() {
        java.util.Arrays.fill(NANOS, 0);
        java.util.Arrays.fill(CALLS, 0);
        thread = Thread.currentThread();
        on = true;
    }

    public static void finish() {
        on = false;
    }

    public static boolean running() {
        return on;
    }

    /** The time to pass to {@link #end}, or 0 when not measuring (or not on the server thread). */
    public static long start() {
        return on && Thread.currentThread() == thread ? System.nanoTime() : 0L;
    }

    public static void end(Part part, long start) {
        if (start != 0L) {
            NANOS[part.ordinal()] += System.nanoTime() - start;
            CALLS[part.ordinal()]++;
        }
    }

    public static long nanos(Part part) {
        return NANOS[part.ordinal()];
    }

    public static long calls(Part part) {
        return CALLS[part.ordinal()];
    }
}
