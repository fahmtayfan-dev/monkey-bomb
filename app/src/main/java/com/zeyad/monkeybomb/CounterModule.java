package com.zeyad.monkeybomb;

import org.json.JSONObject;

import java.util.Random;

/**
 * العدّاد: the mute player holds the number, the blind player has to press the
 * button exactly that many times and then confirm. Wrong count, wrong answer.
 */
public class CounterModule extends Module {

    private int target = 4;
    private int lamps = 3;
    private int reds = 1;
    private int pressed;
    private boolean solved;

    @Override
    public String id() {
        return ID_COUNTER;
    }

    @Override
    public String title() {
        return "العدّاد";
    }

    @Override
    public void generate(Random random, int difficulty) {
        // The number is never said out loud: it comes out of two facts the deaf player reads.
        lamps = 2 + random.nextInt(4);
        reds = 1 + random.nextInt(3);
        target = lamps * 2 - reds;
        if (target < 3) {
            target = 3;
        }
        if (target > 9) {
            target = 9;
        }
        pressed = 0;
        solved = false;
    }

    /** The deaf player sees the button, never the number. */
    @Override
    public ViewSpec deafView() {
        ViewSpec s = spec("القنبلة — العدّاد");
        chip(s, "لمبات: " + lamps, 0xFFFFC400, "☀");
        chip(s, "أسلاك حمرا: " + reds, 0xFFE03131, "—");
        chip(s, "دوس", 0xFF45B6FF, "⬤");
        chip(s, "خلصت", 0xFF4ADE80, "✔");
        s.lines.add("قول للفريق: اللمبات " + lamps + " والأسلاك الحمرا " + reds + ".");
        return s;
    }

    /** The mute player is the only one who knows how many presses are needed. */
    @Override
    public ViewSpec muteView() {
        ViewSpec s = spec("الدليل — العدّاد");
        s.lines.add("الرقم مش مكتوب هنا: احسبه = (عدد اللمبات × ٢) − عدد الأسلاك الحمرا.");
        s.lines.add("خد الرقمين من الوصّاف، احسب، وخلّي المنفّذ يدوس «دوس» بالعدد ده بالظبط.");
        s.lines.add("بعدها «خلصت». الغلط في العدد غلطة.");
        return s;
    }

    private static final String[] SHORT_RULES = {
            "لو عايز الرقم؟ (لمبات × ٢) − الأسلاك الحمرا.",
            "لو الرقم ظهر؟ دوس «دوس» بالعدد ده بالظبط.",
            "لو خلصت؟ دوس «خلصت»."
    };

    @Override
    public java.util.List<String> manualLines(int level) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String line : SHORT_RULES) {
            out.add(line);
        }
        return out;
    }

    @Override
    public ViewSpec blindView() {
        ViewSpec s = spec("");
        s.controls = 2;
        s.controlKind = KIND_TAP;
        s.states = new boolean[2];
        s.states[0] = solved;
        return s;
    }

    @Override
    public int apply(JSONObject action) {
        if (solved) {
            return IGNORED;
        }
        if (!KIND_TAP.equals(action.optString(Protocol.K_KIND, ""))) {
            return IGNORED;
        }
        int index = action.optInt(Protocol.K_INDEX, -1);
        if (index == 0) {
            pressed++;
            // Pressing far past the number is a mistake on its own.
            if (pressed > target + 2) {
                pressed = 0;
                return WRONG;
            }
            return CORRECT;
        }
        if (index == 1) {
            if (pressed == target) {
                solved = true;
                return CORRECT;
            }
            pressed = 0;
            return WRONG;
        }
        return IGNORED;
    }

    @Override
    public boolean isSolved() {
        return solved;
    }

    @Override
    public String solution() {
        return "الرقم كان " + target + " (" + lamps + " لمبة × ٢ − " + reds + " سلك أحمر).";
    }

    @Override
    public String progress() {
        return solved ? "خلص" : "دوس " + pressed + " من " + target;
    }

    public int lamps() {
        return lamps;
    }

    public int reds() {
        return reds;
    }

    /** The number the mute player has to work out. */
    public int target() {
        return target;
    }
}
