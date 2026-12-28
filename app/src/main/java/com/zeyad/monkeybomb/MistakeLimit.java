package com.zeyad.monkeybomb;

/**
 * How many mistakes are allowed: three for the whole bomb, two at most for one
 * module, never less than one. The module's own number still comes from its choices
 * (one less than the choices it offers), so a wide module is never more forgiving
 * than a narrow one. One mistake past the number and the bomb goes off.
 */
public final class MistakeLimit {

    /** No single module may allow more than this. */
    public static final int PER_MODULE_CAP = 2;
    /** The whole bomb never allows more than this, whatever the modules add up to. */
    public static final int BOMB_CAP = 3;
    /** Every module allows at least one mistake. */
    public static final int FLOOR = 1;

    private MistakeLimit() {
    }

    /**
     * @param choices how many different things the blind player can pick in this module.
     * @return one less than the choices, kept between {@link #FLOOR} and {@link #PER_MODULE_CAP}.
     */
    public static int forModule(int choices) {
        int n = Math.max(2, choices);
        return Math.max(FLOOR, Math.min(PER_MODULE_CAP, n - 1));
    }

    /**
     * @param sumOfLimits what the modules of this bomb allow together.
     * @param override    0 to let the modules decide, 1..6 to cap the bomb yourself.
     */
    public static int bombBudget(int sumOfLimits, int override) {
        if (override > 0) {
            return Math.max(FLOOR, Math.min(BOMB_CAP, override));
        }
        return Math.max(FLOOR, Math.min(BOMB_CAP, sumOfLimits));
    }

    /** "غلطة واحدة" / "غلطتين" / "٣ غلطات", so a number never reads wrong in Arabic. */
    public static String label(int count) {
        if (count <= 0) {
            return "مفيش";
        }
        if (count == 1) {
            return "غلطة واحدة";
        }
        if (count == 2) {
            return "غلطتين";
        }
        return count + " غلطات";
    }
}
