package com.zeyad.monkeybomb;

import org.json.JSONObject;

import java.util.Random;

/**
 * العدّاد: the mute player holds the number, the blind player has to press the
 * button exactly that many times and then confirm. Wrong count, wrong answer.
 */
public class CounterModule extends Module {

    private int target = 4;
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
        int spread = 3 + Math.min(3, Math.max(1, difficulty));
        target = 3 + random.nextInt(spread);
        pressed = 0;
        solved = false;
    }

    /** The deaf player sees the button, never the number. */
    @Override
    public ViewSpec deafView() {
        ViewSpec s = spec("القنبلة — العدّاد");
        chip(s, "دوس", 0xFF45B6FF, "⬤");
        chip(s, "خلصت", 0xFF4ADE80, "✔");
        s.lines.add("في زرار «دوس» وزرار «خلصت». متلمسش حاجة.");
        return s;
    }

    /** The mute player is the only one who knows how many presses are needed. */
    @Override
    public ViewSpec muteView() {
        ViewSpec s = spec("الدليل — العدّاد");
        s.lines.add("الرقم المطلوب: " + target);
        s.lines.add("خلّي الأعمى يدوس «دوس» " + target + " مرات بالظبط، وبعدها «خلصت».");
        s.lines.add("الغلط في العدد غلطة.");
        return s;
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
    public String progress() {
        return solved ? "خلص" : "دوس " + pressed + " من " + target;
    }

    /** The number the mute player reads out. */
    public int target() {
        return target;
    }
}
