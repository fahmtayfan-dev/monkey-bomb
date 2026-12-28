package com.zeyad.monkeybomb;

import java.util.ArrayList;
import java.util.List;

/**
 * One page of the manual, for the module in front of the team.
 *
 * <p>The lines are taken from the very same rules the module judges with, so the page
 * can never disagree with the game. The only thing the level changes is how many of
 * them are shown: an easy round shows the first two, a normal one three, a hard one
 * four. The first line that matches is the answer.</p>
 */
public final class ModuleManual {

    /** How many rule lines a level shows. */
    public static final int EASY_LINES = 2;
    public static final int NORMAL_LINES = 3;
    public static final int HARD_LINES = 4;

    private ModuleManual() {
    }

    public static int maxLines(String level) {
        if (GameOptions.EASY.equals(level)) {
            return EASY_LINES;
        }
        if (GameOptions.HARD.equals(level)) {
            return HARD_LINES;
        }
        return NORMAL_LINES;
    }

    /** What each role does in this module, one short line each. */
    public static List<String> play(String moduleId) {
        List<String> out = new ArrayList<>();
        if (Module.ID_WIRES.equals(moduleId)) {
            out.add("الوصّاف: قول الألوان بالترتيب.");
            out.add("صاحب الدليل: اقرا القاعدة، وقول أنهي سلك.");
            out.add("المنفّذ: قص سلك واحد بس.");
        } else if (Module.ID_BUTTON.equals(moduleId)) {
            out.add("الوصّاف: قول لون الزرار والمكتوب عليه.");
            out.add("صاحب الدليل: حدّد تدوس ولا تمسك.");
            out.add("المنفّذ: دوس أو امسك زي ما قالوا.");
        } else if (Module.ID_SWITCHES.equals(moduleId)) {
            out.add("الوصّاف: قول أنهي لمبات نوّرت.");
            out.add("صاحب الدليل: رتّب المفاتيح بالقاعدة.");
            out.add("المنفّذ: قلّب المفتاح وبعدين أكّد.");
        } else if (Module.ID_SYMBOLS.equals(moduleId)) {
            out.add("الوصّاف: وصّف الأربع رسومات.");
            out.add("صاحب الدليل: دوّر على العمود وقول الترتيب.");
            out.add("المنفّذ: دوس الأزرار بالترتيب.");
        } else if (Module.ID_MEMORY.equals(moduleId)) {
            out.add("الوصّاف: قول اللي نوّر بالترتيب.");
            out.add("صاحب الدليل: حوّل كل لون لرقم من الجدول.");
            out.add("المنفّذ: دوس الأرقام بالترتيب.");
        } else {
            out.add("الوصّاف: قول اللمبات والأسلاك الحمرا.");
            out.add("صاحب الدليل: احسب الرقم بالقاعدة.");
            out.add("المنفّذ: دوس العدد بالظبط، وبعدها «خلصت».");
        }
        return out;
    }

    /**
     * The numbered rules of one module, cut to what the level shows. Never repeated:
     * a line that was already said is skipped.
     */
    public static List<String> solution(Module module, String level) {
        List<String> out = new ArrayList<>();
        if (module == null) {
            return out;
        }
        int max = maxLines(level);
        for (String line : module.muteView().lines) {
            String clean = line == null ? "" : line.trim();
            if (clean.isEmpty() || out.contains(clean)) {
                continue;
            }
            out.add(clean);
            if (out.size() >= max) {
                break;
            }
        }
        return out;
    }

    /** The colour a line talks about, so the page can show it next to the word. */
    public static int colorOf(String line) {
        if (line == null) {
            return 0;
        }
        if (line.contains("أزرق فاتح")) {
            return 0xFF7FC8FF;
        }
        if (line.contains("أحمر غامق")) {
            return 0xFF8B1A1A;
        }
        if (line.contains("أحمر")) {
            return 0xFFE03131;
        }
        if (line.contains("أخضر")) {
            return 0xFF2F9E44;
        }
        if (line.contains("أزرق")) {
            return 0xFF1C7ED6;
        }
        if (line.contains("أصفر")) {
            return 0xFFF5C518;
        }
        if (line.contains("أبيض")) {
            return 0xFFEDEDED;
        }
        if (line.contains("برتقالي")) {
            return 0xFFFF8A00;
        }
        if (line.contains("بنفسجي")) {
            return 0xFF9C36B5;
        }
        return 0;
    }
}
