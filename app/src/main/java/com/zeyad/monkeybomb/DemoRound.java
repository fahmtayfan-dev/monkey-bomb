package com.zeyad.monkeybomb;

/**
 * The one minute demo round: two wires and one rule. No clock, no strikes, and the
 * player can skip it whenever he likes.
 */
public final class DemoRound {

    public static final int RED = 0;
    public static final int BLUE = 1;

    public static final String TITLE = "جولة تجريبية";
    public static final String RULE = "فيه سلكين: أحمر وأزرق. القاعدة: اقص السلك الأزرق.";
    public static final String HINT = "دي كل الحكاية: حد بيقرا القاعدة، وحد تاني بينفّذ.";

    private DemoRound() {
    }

    public static boolean correct(int pick) {
        return pick == BLUE;
    }

    public static String feedback(int pick) {
        if (correct(pick)) {
            return "تمام! كده الشغل: القاعدة بتتقري، والتنفيذ بيحصل على القنبلة.";
        }
        return "لأ، القاعدة قالت الأزرق. جرّب تاني أو اضغط «تخطي».";
    }

    public static String[] labels() {
        return new String[]{"السلك الأحمر", "السلك الأزرق"};
    }
}
