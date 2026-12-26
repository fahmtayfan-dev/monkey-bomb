package com.zeyad.monkeybomb;

/**
 * Solving a module in less than half of its share of the clock earns a bonus module
 * and points. It rewards speed without ever taking time away from the team.
 */
public final class SpeedBonus {

    public static final int POINTS = 50;

    private SpeedBonus() {
    }

    /** Time a single module is expected to take, from the stage clock. */
    public static long allottedMs(int totalSeconds, int modules) {
        int count = Math.max(1, modules);
        return Math.max(1, totalSeconds) * 1000L / count;
    }

    public static boolean earned(long elapsedMs, long allottedMs) {
        return elapsedMs > 0 && allottedMs > 0 && elapsedMs * 2 < allottedMs;
    }
}
