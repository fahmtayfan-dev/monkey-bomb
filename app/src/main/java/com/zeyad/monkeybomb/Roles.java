package com.zeyad.monkeybomb;

/**
 * The seven roles. Three players use the first three; every extra player adds one
 * more job, and no two players ever hold the same role in the same stage.
 */
public final class Roles {

    /** لا يسمع: the only one who may talk. Sees the bomb with colours, never touches it. */
    public static final String DEAF = "DEAF";
    /** لا يتكلم: holds the manual, listens, and gestures with his hands. */
    public static final String MUTE = "MUTE";
    /** الأعمى: silent, grey screen with the tools only, does the cutting. */
    public static final String BLIND = "BLIND";
    /** الساعاتي: the only one who sees the clock and the strikes. */
    public static final String HOUR = "HOUR";
    /** الكهربجي: holds a secret even/odd number that flips one rule of the manual. */
    public static final String ELEC = "ELEC";
    /** صاحب المفتاح: holds the lock code the blind player has to type first. */
    public static final String KEY = "KEY";
    /** المخرب: secret, may give wrong signals. The team votes at the end of the stage. */
    public static final String SABOT = "SABOT";
    /** الشاهد: takes the saboteur's place when the saboteur is switched off. */
    public static final String WITNESS = "WITNESS";

    /** The three-player game, kept for the old three-phone protocol. */
    public static final String[] ALL = {DEAF, MUTE, BLIND};
    /** Every role in the order players get them. */
    public static final String[] EVERYONE = {DEAF, MUTE, BLIND, HOUR, ELEC, KEY, SABOT, WITNESS};

    public static final int MIN_PLAYERS = 3;
    public static final int MAX_PLAYERS = 7;

    /** From this stage the deaf player is also forbidden to talk or gesture. */
    public static final int SILENT_DEAF_FROM_STAGE = 10;

    private Roles() {
    }

    /**
     * The roles of one stage, one per player, never repeated. Four players add the
     * hourkeeper, five the electrician, six the keyholder, and seven the saboteur
     * (or the witness when the saboteur is switched off).
     */
    public static String[] rolesFor(int players, boolean saboteur) {
        int n = Math.max(MIN_PLAYERS, Math.min(MAX_PLAYERS, players));
        String last = saboteur ? SABOT : WITNESS;
        String[] base = {DEAF, MUTE, BLIND, HOUR, ELEC, KEY, last};
        String[] out = new String[n];
        System.arraycopy(base, 0, out, 0, n);
        return out;
    }

    /** Rotates every stage by one role, so nobody keeps the same job twice in a row. */
    public static String forSeat(int players, int seat, int stage, int offset, boolean saboteur) {
        String[] list = rolesFor(players, saboteur);
        return list[Math.floorMod(seat + offset + (stage - 1), list.length)];
    }

    /** Three-player helper kept for the three-phone mode. */
    public static String forSeat(int seat, int stage, int offset) {
        return forSeat(3, seat, stage, offset, false);
    }

    public static String title(String role) {
        if (DEAF.equals(role)) {
            return "اللي مبيسمعش";
        }
        if (MUTE.equals(role)) {
            return "اللي مبيتكلمش";
        }
        if (HOUR.equals(role)) {
            return "الساعاتي";
        }
        if (ELEC.equals(role)) {
            return "الكهربجي";
        }
        if (KEY.equals(role)) {
            return "صاحب المفتاح";
        }
        if (SABOT.equals(role)) {
            return "المخرب";
        }
        if (WITNESS.equals(role)) {
            return "الشاهد";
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
        if (HOUR.equals(role)) {
            return "إنت الوحيد اللي شايف الوقت وعدد الغلطات. ممنوع تتكلم، شاور بالساعة وبالغلطات.";
        }
        if (ELEC.equals(role)) {
            return "معاك رقم سرّي (زوجي ولا فردي) بيغيّر قاعدة واحدة في الدليل. شاور بالرقم من غير كلام.";
        }
        if (KEY.equals(role)) {
            return "معاك كود القفل. القنبلة مش هتشتغل غير لما الأعمى يكتب الكود الصح اللي إنت شايفه.";
        }
        if (SABOT.equals(role)) {
            return "إنت المخرب، ودي حاجة سرّية. مسموحلك تدّي إشارات غلط. آخر المرحلة الفريق بيصوّت مين فيهم المخرب.";
        }
        if (WITNESS.equals(role)) {
            return "إنت الشاهد: شايف آخر غلطة وسببها. ساعد الفريق يفهم غلطته، بس من غير كلام.";
        }
        return "إنت اللي بتنفّذ على القنبلة. ممنوع تتكلم، وشاشتك رمادي فيها أدوات التنفيذ بس.";
    }

    /** Two lines per role: the whole job, in Egyptian Arabic, no jargon. */
    public static String shortJob(String role) {
        if (DEAF.equals(role)) {
            return "إنت بس اللي تتكلم. وصّف القنبلة، ومتلمسش.";
        }
        if (MUTE.equals(role)) {
            return "معاك الدليل. اسمع، وشاور بالحل.";
        }
        if (HOUR.equals(role)) {
            return "إنت بس اللي شايف الوقت والغلطات. شاور بيهم.";
        }
        if (ELEC.equals(role)) {
            return "معاك زوجي ولا فردي. شاور بيه، وإلا القاعدة هتطلع غلط.";
        }
        if (KEY.equals(role)) {
            return "معاك كود القفل. شاور بيه للأعمى يكتبه.";
        }
        if (SABOT.equals(role)) {
            return "إنت المخرب. إشاراتك ممكن تبقى غلط، وحدش يعرف.";
        }
        if (WITNESS.equals(role)) {
            return "إنت شايف آخر غلطة. ساعدهم يفهموها من غير كلام.";
        }
        return "إنت اللي تنفذ. بص على الإشارة ودوس.";
    }

    /** The one line that explains the whole game. */
    public static final String ONE_LINE = "القنبلة هتنفجر! كل واحد معاه حتة من الحل. ٣ غلطات = بوم";

    /** One short line per role for the walkthrough: what he sees and what he may do. */
    public static String quick(String role) {
        if (DEAF.equals(role)) {
            return "بيشوف: القنبلة وألوانها. مسموح: الكلام. ممنوع: اللمس.";
        }
        if (MUTE.equals(role)) {
            return "بيشوف: الدليل وقواعد الموديول. مسموح: الإشارة. ممنوع: الكلام.";
        }
        if (HOUR.equals(role)) {
            return "بيشوف: الوقت وعدد الغلطات. مسموح: الإشارة. ممنوع: الكلام.";
        }
        if (ELEC.equals(role)) {
            return "بيشوف: رقمه السرّي زوجي ولا فردي. مسموح: الإشارة بالرقم. ممنوع: الكلام.";
        }
        if (KEY.equals(role)) {
            return "بيشوف: كود القفل. مسموح: الإشارة بالكود. ممنوع: الكلام.";
        }
        if (SABOT.equals(role)) {
            return "بيشوف: إنه المخرب. مسموح: إشارات غلط. ممنوع: إن حد يعرف.";
        }
        if (WITNESS.equals(role)) {
            return "بيشوف: آخر غلطة وسببها. مسموح: الإشارة للغلط. ممنوع: الكلام.";
        }
        return "بيشوف: أدوات التنفيذ بس. مسموح: اللمس والتنفيذ. ممنوع: الكلام.";
    }

    /** The three roles that share the phone. Everybody else works through «شوف دوري». */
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
     * From four players on the hourkeeper is the only one who sees the clock, so the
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

    public static boolean seesCode(String role) {
        return KEY.equals(role);
    }

    public static boolean seesParity(String role) {
        return ELEC.equals(role);
    }

    public static boolean seesMistake(String role) {
        return WITNESS.equals(role);
    }

    public static boolean isSaboteur(String role) {
        return SABOT.equals(role);
    }

    /** True for the roles that add nothing but their own secret: they get no manual and no tools. */
    public static boolean isSpecialist(String role) {
        return HOUR.equals(role) || ELEC.equals(role) || KEY.equals(role)
                || SABOT.equals(role) || WITNESS.equals(role);
    }

    public static boolean deafMustStaySilent(int stage) {
        return stage >= SILENT_DEAF_FROM_STAGE;
    }
}
