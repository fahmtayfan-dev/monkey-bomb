package com.zeyad.monkeybomb;

/** What one mistake costs: time off the clock and five seconds of silence. */
public final class Mistake {

    public static final int PENALTY_SECONDS = 5;
    public static final int SILENCE_SECONDS = 5;

    private Mistake() {
    }

    /** The clock after a mistake: five seconds shorter, never below zero. */
    public static int afterPenalty(int secondsLeft) {
        return Math.max(0, secondsLeft - PENALTY_SECONDS);
    }

    public static long silenceUntil(long nowMs) {
        return nowMs + SILENCE_SECONDS * 1000L;
    }

    /** Whole seconds still to serve, rounded up, never negative. */
    public static int silenceLeft(long nowMs, long untilMs) {
        if (untilMs <= nowMs) {
            return 0;
        }
        return (int) Math.ceil((untilMs - nowMs) / 1000.0);
    }
}
