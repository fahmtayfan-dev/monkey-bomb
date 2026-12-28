package com.zeyad.monkeybomb;

import org.json.JSONObject;

import java.util.Random;

/**
 * The big button: a colour plus a word on it. The deaf player reads them out,
 * the mute player applies the table, and the blind player either taps or holds.
 */
public class BigButtonModule extends Module {

    private static final String[] WORDS = {"اضغط", "امسك", "سيب", "استنى", "بسرعة"};
    private static final int[] COLORS = {0xFFE03131, 0xFF2F6FED, 0xFFFFC400, 0xFF4ADE80, 0xFFF1F1F1};
    private static final String[] COLOR_NAMES = {"أحمر", "أزرق", "أصفر", "أخضر", "أبيض"};

    /** Hold windows, in milliseconds. */
    private static final long HOLD_MIN_MS = 3000;
    private static final long HOLD_MAX_MS = 6000;

    private long holdMaxMs = HOLD_MAX_MS;
    private boolean clockEven = true;
    private int colorIndex;
    private int wordIndex;
    private boolean solved;

    @Override
    public String id() {
        return ID_BUTTON;
    }

    @Override
    public String title() {
        return "الزرار الكبير";
    }

    @Override
    public void generate(Random random, int difficulty) {
        // The hold window gets tighter and more precise as the difficulty climbs.
        holdMaxMs = difficulty >= 7 ? 3500 : (difficulty >= 4 ? 5000 : HOLD_MAX_MS);
        colorIndex = random.nextInt(COLORS.length);
        wordIndex = random.nextInt(WORDS.length);
        solved = false;
    }

    /** True when the answer is to hold the button instead of tapping it. */
    public String colorName() {
        return COLOR_NAMES[colorIndex];
    }

    public String word() {
        return WORDS[wordIndex];
    }

    @Override
    public void setClockParity(boolean even) {
        this.clockEven = even;
    }

    private boolean mustHold() {
        String word = WORDS[wordIndex];
        String color = COLOR_NAMES[colorIndex];
        if ("امسك".equals(word)) {
            return true;
        }
        if ("أزرق".equals(color) && "سيب".equals(word)) {
            return false;
        }
        if ("أصفر".equals(color)) {
            // Yellow only works when the hourkeeper says the clock is on an even second.
            return clockEven;
        }
        if ("أحمر".equals(color)) {
            return true;
        }
        return false;
    }

    /** Which rule of the list decided this button. */
    public int ruleUsed() {
        String word = WORDS[wordIndex];
        String color = COLOR_NAMES[colorIndex];
        if ("امسك".equals(word)) {
            return 1;
        }
        if ("أزرق".equals(color) && "سيب".equals(word)) {
            return 2;
        }
        if ("أصفر".equals(color)) {
            return 3;
        }
        if ("أحمر".equals(color)) {
            return 4;
        }
        return 5;
    }

    private static final String[] SHORT_RULES = {
            "لو مكتوب «امسك»؟ امسك ٣–٦ ثواني.",
            "لو أزرق ومكتوب «سيب»؟ دوس ضغطة.",
            "لو أصفر؟ امسك لو الوقت زوجي، ودوس لو فردي.",
            "لو أحمر؟ امسك ٣–٦ ثواني.",
            "لو مفيش حاجة من دي؟ دوس ضغطة."
    };

    @Override
    public java.util.List<String> manualLines() {
        java.util.List<String> out = new java.util.ArrayList<>();
        int used = ruleUsed();
        out.add(SHORT_RULES[used - 1]);
        for (int i = 0; i < SHORT_RULES.length; i++) {
            if (i != used - 1 && !out.contains(SHORT_RULES[i])) {
                out.add(SHORT_RULES[i]);
            }
        }
        return out;
    }

    @Override
    public ViewSpec deafView() {
        ViewSpec s = spec("القنبلة — الزرار الكبير");
        chip(s, COLOR_NAMES[colorIndex], COLORS[colorIndex], "");
        s.word = WORDS[wordIndex];
        s.lines.add("الكلمة على الزرار: " + WORDS[wordIndex]);
        return s;
    }

    @Override
    public ViewSpec muteView() {
        ViewSpec s = spec("الدليل — الزرار الكبير");
        s.lines.add("اسأل: لون الزرار إيه، والكلمة المكتوبة إيه؟");
        s.lines.add("١) الكلمة «امسك» ← امسك الزرار (٣–٦ ثواني).");
        s.lines.add("٢) لون أزرق والكلمة «سيب» ← اضغط ضغطة عادية.");
        s.lines.add("٣) لون أصفر ← اسأل الساعاتي: الوقت زوجي ولا فردي؟");
        s.lines.add("   زوجي ← امسك الزرار (٣–٦ ثواني). فردي ← اضغط ضغطة عادية.");
        s.lines.add("٤) لون أحمر ← امسك الزرار (٣–٦ ثواني).");
        s.lines.add("٥) غير كده ← اضغط ضغطة عادية.");
        return s;
    }

    @Override
    public ViewSpec blindView() {
        ViewSpec s = spec("");
        s.controls = 1;
        s.controlKind = KIND_HOLD;
        s.states = new boolean[]{solved};
        return s;
    }

    @Override
    public int apply(JSONObject action) {
        if (solved) {
            return IGNORED;
        }
        String kind = action.optString(Protocol.K_KIND, "");
        long duration = action.optLong(Protocol.K_DURATION, 0);
        boolean hold = mustHold();
        if (KIND_HOLD.equals(kind)) {
            if (hold && duration >= HOLD_MIN_MS && duration <= holdMaxMs) {
                solved = true;
                return CORRECT;
            }
            return WRONG;
        }
        if (KIND_TAP.equals(kind)) {
            if (!hold) {
                solved = true;
                return CORRECT;
            }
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
        if (mustHold()) {
            return "الزرار كان بيتشال ممسوك (" + COLOR_NAMES[colorIndex] + " + " + WORDS[wordIndex] + ").";
        }
        return "الزرار كان بيتداس عادي (" + COLOR_NAMES[colorIndex] + " + " + WORDS[wordIndex] + ").";
    }

    @Override
    public String progress() {
        return solved ? "خلص" : (mustHold() ? "محتاج مسكة" : "محتاج ضغطة");
    }
}
