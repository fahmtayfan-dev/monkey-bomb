package com.zeyad.monkeybomb;

/**
 * The six roles of the game. Three players use the first three; every extra player
 * adds one more job, and no two players ever hold the same role in the same stage.
 *
 * <p>With six players and the saboteur switched off the sixth player is a second
 * mute, and the manual is split between the two of them: one holds the odd modules,
 * the other the even ones. Nobody ever has the whole answer alone.</p>
 */
public final class Roles {

    /** الوصّاف: the only one who may talk. Sees the bomb with colours, never touches it. */
    public static final String DEAF = "DEAF";
    /** صاحب الدليل: holds the manual, reads the rule and points at the answer. */
    public static final String MUTE = "MUTE";
    /** المنفّذ: silent, grey screen with the tools only. He holds the phone and does the work. */
    public static final String BLIND = "BLIND";
    /** أبو ساعة: the only one who sees the clock and the mistakes. */
    public static final String HOUR = "HOUR";
    /** الكهربجي: holds a secret even/odd number that flips one rule of the manual. */
    public static final String ELEC = "ELEC";
    /** المخرب: secret, may give wrong signals. The team votes at the end of the stage. */
    public static final String SABOT = "SABOT";

    /** The three-player game. */
    public static final String[] ALL = {DEAF, MUTE, BLIND};
    /** Every role, in the order players get them. */
    public static final String[] EVERYONE = {DEAF, MUTE, BLIND, HOUR, ELEC, SABOT};
    /** The order the phone travels in: everyone's own information first, the blind player last. */
    public static final String[] TURN_ORDER = {DEAF, MUTE, HOUR, ELEC, SABOT};

    public static final int MIN_PLAYERS = 3;
    public static final int MAX_PLAYERS = 6;

    /** The first two stages are training: everybody may talk, and nobody is counted. */
    public static final int TRAINING_STAGES = 2;

    /** From this stage the reader is also forbidden to talk or gesture. */
    public static final int SILENT_DEAF_FROM_STAGE = 10;

    /** The opening stages: talking is free for everybody. */
    public static boolean trainingStage(int stage) {
        return stage <= TRAINING_STAGES;
    }

    private Roles() {
    }

    /**
     * The roles of one stage, one per player, never repeated. Four players add
     * أبو ساعة, five the electrician, and six either the saboteur or a second mute
     * who takes half of the manual.
     */
    public static String[] rolesFor(int players, boolean saboteur) {
        int n = Math.max(MIN_PLAYERS, Math.min(MAX_PLAYERS, players));
        String sixth = saboteur ? SABOT : MUTE;
        String[] base = {DEAF, MUTE, BLIND, HOUR, ELEC, sixth};
        String[] out = new String[n];
        System.arraycopy(base, 0, out, 0, n);
        return out;
    }

    /** Rotates every stage by one role, so nobody keeps the same job twice in a row. */
    public static String forSeat(int players, int seat, int stage, int offset, boolean saboteur) {
        String[] list = rolesFor(players, saboteur);
        return list[Math.floorMod(seat + offset + (stage - 1), list.length)];
    }

    /** Three-player helper. */
    public static String forSeat(int seat, int stage, int offset) {
        return forSeat(3, seat, stage, offset, false);
    }

    /** How many mutes sit at this table: two when six players play without a saboteur. */
    public static int muteCount(int players, boolean saboteur) {
        int count = 0;
        for (String role : rolesFor(players, saboteur)) {
            if (MUTE.equals(role)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Which of the mutes this seat is: 0 takes the even modules, 1 the odd ones.
     * -1 when the seat is not a mute at all.
     */
    public static int muteIndex(int players, int seat, int stage, int offset, boolean saboteur) {
        if (!MUTE.equals(forSeat(players, seat, stage, offset, saboteur))) {
            return -1;
        }
        int index = 0;
        for (int i = 0; i < seat; i++) {
            if (MUTE.equals(forSeat(players, i, stage, offset, saboteur))) {
                index++;
            }
        }
        return index;
    }

    public static String title(String role) {
        if (DEAF.equals(role)) {
            return "الوصّاف";
        }
        if (MUTE.equals(role)) {
            return "صاحب الدليل";
        }
        if (BLIND.equals(role)) {
            return "المنفّذ";
        }
        if (HOUR.equals(role)) {
            return "أبو ساعة";
        }
        if (ELEC.equals(role)) {
            return "الكهربجي";
        }
        if (SABOT.equals(role)) {
            return "المخرب";
        }
        return "لاعب";
    }

    /** The one line a player reads about his own job. */
    public static String job(String role) {
        if (DEAF.equals(role)) {
            return "إنت الوحيد اللي بيتكلم. بتشوف القنبلة وبتقول فيها إيه، وممنوع تلمسها وممنوع تشوف الدليل.";
        }
        if (MUTE.equals(role)) {
            return "معاك الدليل. بتقرا القاعدة، وبتشاور بالحل للمنفّذ من غير كلام.";
        }
        if (BLIND.equals(role)) {
            return "إنت اللي ماسك التلفون وبتنفّذ. بتشوف القنبلة رمادي من غير ألوان، وبتدوس على اللي الفريق يقولك عليه.";
        }
        if (HOUR.equals(role)) {
            return "إنت الوحيد اللي شايف الوقت وعدد الغلطات. ممنوع تتكلم، شاور بالساعة قبل ما الوقت يخلص.";
        }
        if (ELEC.equals(role)) {
            return "معاك رقم سرّي (زوجي ولا فردي) بيغيّر قاعدة واحدة في الدليل. شاور بالرقم من غير كلام.";
        }
        if (SABOT.equals(role)) {
            return "إنت المخرب، ودي حاجة سرّية. مسموحلك تدّي إشارات غلط. آخر المرحلة الفريق بيصوّت مين فيكم.";
        }
        return "إنت لاعب في الفريق.";
    }

    /** Two lines per role: the whole job, in Egyptian Arabic, no jargon. */
    public static String shortJob(String role) {
        if (DEAF.equals(role)) {
            return "إنت بس اللي تتكلم. قول القنبلة فيها إيه، ومتلمسش.";
        }
        if (MUTE.equals(role)) {
            return "معاك الدليل. اقرا القاعدة، وشاور بالحل.";
        }
        if (BLIND.equals(role)) {
            return "إنت اللي ماسك التلفون وبتنفّذ. ممنوع تتكلم.";
        }
        if (HOUR.equals(role)) {
            return "إنت بس اللي شايف الوقت والغلطات. شاور بيهم.";
        }
        if (ELEC.equals(role)) {
            return "معاك زوجي ولا فردي. شاور بيه، وإلا القاعدة تطلع غلط.";
        }
        if (SABOT.equals(role)) {
            return "إنت المخرب. إشاراتك ممكن تبقى غلط، وحدش يعرف.";
        }
        return "إنت لاعب في الفريق.";
    }

    /** The one line that explains the whole game. */
    public static final String ONE_LINE = "كل واحد معاه حتة من الحل، ومحدش يعرف يحلها لوحده.";

    /** One short line per role for the walkthrough: what he sees and what he may do. */
    public static String quick(String role) {
        if (DEAF.equals(role)) {
            return "بيشوف: القنبلة وألوانها. مسموح: الكلام. ممنوع: اللمس.";
        }
        if (MUTE.equals(role)) {
            return "بيشوف: الدليل وقواعد الموديول. مسموح: الإشارة. ممنوع: الكلام.";
        }
        if (BLIND.equals(role)) {
            return "بيشوف: القنبلة رمادي وأدوات التنفيذ. مسموح: اللمس. ممنوع: الكلام.";
        }
        if (HOUR.equals(role)) {
            return "بيشوف: الوقت وعدد الغلطات. مسموح: الإشارة. ممنوع: الكلام.";
        }
        if (ELEC.equals(role)) {
            return "بيشوف: رقمه السرّي زوجي ولا فردي. مسموح: الإشارة بالرقم. ممنوع: الكلام.";
        }
        if (SABOT.equals(role)) {
            return "بيشوف: إنه المخرب. مسموح: إشارات غلط. ممنوع: إن حد يعرف.";
        }
        return "إنت لاعب في الفريق.";
    }

    public static boolean isCore(String role) {
        return DEAF.equals(role) || MUTE.equals(role) || BLIND.equals(role);
    }

    public static boolean canTouch(String role) {
        return BLIND.equals(role);
    }

    public static boolean canTalk(String role) {
        return DEAF.equals(role);
    }

    public static boolean seesColors(String role) {
        return DEAF.equals(role);
    }

    public static boolean seesManual(String role) {
        return MUTE.equals(role);
    }

    public static boolean seesTools(String role) {
        return BLIND.equals(role);
    }

    /** Everybody but the deaf player is silent, so everybody else gets the violation button. */
    public static boolean hasTalkButton(String role) {
        return !DEAF.equals(role);
    }

    /**
     * From four players on أبو ساعة is the only one who sees the clock, so the
     * rest of the table has to ask him. With three players everybody sees it.
     */
    public static boolean seesTimer(String role, int players) {
        if (players < 4) {
            return true;
        }
        return HOUR.equals(role);
    }

    public static boolean seesStrikes(String role, int players) {
        return seesTimer(role, players);
    }

    public static boolean seesParity(String role) {
        return ELEC.equals(role);
    }

    public static boolean isSaboteur(String role) {
        return SABOT.equals(role);
    }

    /** True for the roles that add nothing but their own secret: they get no manual and no tools. */
    public static boolean isSpecialist(String role) {
        return HOUR.equals(role) || ELEC.equals(role) || SABOT.equals(role);
    }

    public static boolean deafMustStaySilent(int stage) {
        return stage >= SILENT_DEAF_FROM_STAGE;
    }
}
