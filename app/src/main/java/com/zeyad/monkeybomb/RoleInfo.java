package com.zeyad.monkeybomb;

import java.util.ArrayList;
import java.util.List;

/**
 * What one role is allowed to see about the round. Every role gets its own lines and
 * nothing of anybody else's, so the secrets stay with the player who owns them.
 */
public final class RoleInfo {

    private RoleInfo() {
    }

    public static List<String> lines(String role, int players, int secondsLeft, int strikes,
                                     int maxStrikes, RoundSecrets secrets, String lastMistake) {
        List<String> out = new ArrayList<>();
        if (role == null) {
            return out;
        }
        if (Roles.HOUR.equals(role)) {
            out.add("الوقت الفاضل: " + mmss(secondsLeft));
            out.add("الغلطات: " + strikes + " من " + maxStrikes);
            out.add("إنت الوحيد اللي شايف الساعة والغلطات. شاورلهم بالوقت قبل ما يفوت.");
            return out;
        }
        if (Roles.ELEC.equals(role) && secrets != null) {
            out.add("رقمك السرّي: " + secrets.number() + " (" + secrets.parityWord() + ")");
            out.add("لو الرقم زوجي: قاعدة آخر سلك أصفر بتنعكس (لو آخر سلك أصفر، اقصه أول واحد).");
            out.add("لو الرقم فردي: القاعدة زي ما هي في الدليل.");
            out.add("ممنوع تتكلم: شاور بالرقم وبس، والفريق هو اللي يطبّق.");
            return out;
        }
        if (Roles.SABOT.equals(role)) {
            out.add("إنت المخرب. محدش يعرف. إشاراتك ممكن تبقى غلط عمداً.");
            out.add("آخر المرحلة الفريق هيصوّت مين المخرب. لو عرفوك، الفريق بياخد بونص.");
            return out;
        }
        return out;
    }

    private static String mmss(int seconds) {
        int s = Math.max(0, seconds);
        return String.format(java.util.Locale.US, "%02d:%02d", s / 60, s % 60);
    }
}
