package com.zeyad.monkeybomb;

/** When the clock should tick: every five seconds, then every second, then faster. */
public final class ClockTicks {

    private ClockTicks() {
    }

    /** Last 30 seconds tick fast, the last minute every second, before that every fifth second. */
    public static boolean fast(int secondsLeft) {
        return secondsLeft > 0 && secondsLeft <= 30;
    }

    public static boolean shouldTick(int secondsLeft) {
        if (secondsLeft <= 0) {
            return false;
        }
        if (secondsLeft <= 60) {
            return true;
        }
        return secondsLeft % 5 == 0;
    }

    /** The gap between two ticks, in seconds: 1 in the last minute, 5 before that. */
    public static int gapSeconds(int secondsLeft) {
        return secondsLeft <= 60 ? 1 : 5;
    }
}
