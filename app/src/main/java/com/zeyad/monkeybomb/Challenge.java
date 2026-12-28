package com.zeyad.monkeybomb;

import java.util.Random;

/** Role challenges: one extra restriction for one role, from stage 8 onwards. */
public final class Challenge {

    public static final String BLIND_SLOW = "BLIND_SLOW";
    public static final String MUTE_ONE_RULE = "MUTE_ONE_RULE";

    private static final String[] ALL = {BLIND_SLOW, MUTE_ONE_RULE};
    private static final int FROM_STAGE = 8;

    private Challenge() {
    }

    public static String pick(Random random, int stage) {
        if (stage < FROM_STAGE) {
            return "";
        }
        return ALL[random.nextInt(ALL.length)];
    }

    public static String roleOf(String id) {
        if (BLIND_SLOW.equals(id)) {
            return Roles.BLIND;
        }
        if (MUTE_ONE_RULE.equals(id)) {
            return Roles.MUTE;
        }
        return "";
    }

    public static String title(String id) {
        if (BLIND_SLOW.equals(id)) {
            return "تحدي المنفّذ: ضغطة كل ١.٥ ثانية";
        }
        if (MUTE_ONE_RULE.equals(id)) {
            return "تحدي اللي مبيتكلمش: الدليل مقطوع";
        }
        return "";
    }

    public static String detail(String id) {
        if (BLIND_SLOW.equals(id)) {
            return "لو ضغط مرتين في أقل من ١.٥ ثانية، دي غلطة.";
        }
        if (MUTE_ONE_RULE.equals(id)) {
            return "القواعد ظاهرة لك أول قاعدة بس.";
        }
        return "";
    }
}
