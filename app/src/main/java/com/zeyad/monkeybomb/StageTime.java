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

    /** Round lengths the group can pick: quick, normal, or a marathon. */
    public static final String QUICK = "QUICK";
    public static final String NORMAL = "NORMAL";
    public static final String MARATHON = "MARATHON";

    public static int secondsFor(String length, int players) {
        if (QUICK.equals(length)) {
            return 90;
        }
        if (MARATHON.equals(length)) {
            return 600;
        }
        return secondsFor(players);
    }

    public static String label(String length, int players) {
        return (secondsFor(length, players) / 60) + " دقايق";
    }

    public static String label(int players) {
        return (secondsFor(players) / 60) + " دقايق";
    }
}
