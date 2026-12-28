package com.zeyad.monkeybomb;

/** The score shown after a stage: what the team earned and why. */
public final class Score {

    public static final int CLEAN_BONUS = 50;

    private Score() {
    }

    public static int base(int modules, int stage) {
        return Math.max(1, modules) * Math.max(1, stage) * 100;
    }

    public static int timeBonus(int secondsLeft) {
        return Math.max(0, secondsLeft);
    }

    public static int cleanBonus(int strikes) {
        return strikes == 0 ? CLEAN_BONUS : 0;
    }

    public static int total(int modules, int stage, int secondsLeft, int strikes, int speedPoints) {
        return base(modules, stage) + timeBonus(secondsLeft) + cleanBonus(strikes) + Math.max(0, speedPoints);
    }
}
