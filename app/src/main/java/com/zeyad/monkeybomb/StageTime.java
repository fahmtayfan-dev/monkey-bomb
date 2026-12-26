package com.zeyad.monkeybomb;

/** How long a stage lasts in Pass & Play: more players, more time. */
public final class StageTime {

    public static final int THREE = 300;
    public static final int FOUR_TO_FIVE = 360;
    public static final int SIX_TO_SEVEN = 420;

    private StageTime() {
    }

    /** 3 players = 5 minutes, 4-5 = 6 minutes, 6-7 = 7 minutes. */
    public static int secondsFor(int players) {
        if (players <= 3) {
            return THREE;
        }
        if (players <= 5) {
            return FOUR_TO_FIVE;
        }
        return SIX_TO_SEVEN;
    }

    public static String label(int players) {
        return (secondsFor(players) / 60) + " دقايق";
    }
}
