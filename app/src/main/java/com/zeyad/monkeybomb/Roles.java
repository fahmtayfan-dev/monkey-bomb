package com.zeyad.monkeybomb;

/** The three roles. These replace every earlier description of the roles. */
public final class Roles {

    /** لا يسمع: the only one who may talk. Sees the bomb with colours, never touches it. */
    public static final String DEAF = "DEAF";
    /** لا يتكلم: holds the manual, listens, and gestures with his hands. */
    public static final String MUTE = "MUTE";
    /** الأعمى: silent, grey screen with wire slots only, does the cutting. */
    public static final String BLIND = "BLIND";

    public static final String[] ALL = {DEAF, MUTE, BLIND};

    /** From this stage the deaf player is also forbidden to talk or gesture. */
    public static final int SILENT_DEAF_FROM_STAGE = 10;

    private Roles() {
    }

    /**
     * Roles rotate every stage: seat 0..2 with the host's random starting offset.
     */
    public static String forSeat(int seat, int stage, int offset) {
        int index = Math.floorMod(seat + offset + (stage - 1), ALL.length);
        return ALL[index];
    }

    public static String title(String role) {
        if (DEAF.equals(role)) {
            return "اللي مبيسمعش";
        }
        if (MUTE.equals(role)) {
            return "اللي مبيتكلمش";
        }
        return "الأعمى";
    }

    /** The one line a player reads about his own job. */
    public static String job(String role) {
        if (DEAF.equals(role)) {
            return "إنت الوحيد اللي بيتكلم. شايف القنبلة والأسلاك بألوانها، وممنوع تلمسها.";
        }
        if (MUTE.equals(role)) {
            return "معاك الدليل والقواعد. بتسمع، وممنوع تتكلم، شاور بإيدك بس.";
        }
        return "إنت اللي بتنفّذ على القنبلة. ممنوع تتكلم، وشاشتك رمادي فيها أدوات التنفيذ بس.";
    }

    public static boolean canTouch(String role) {
        return BLIND.equals(role);
    }

    public static boolean seesColors(String role) {
        return DEAF.equals(role);
    }

    public static boolean hasTalkButton(String role) {
        return MUTE.equals(role) || BLIND.equals(role);
    }

    public static boolean deafMustStaySilent(int stage) {
        return stage >= SILENT_DEAF_FROM_STAGE;
    }
}
