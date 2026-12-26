package com.zeyad.monkeybomb;

import org.json.JSONObject;

import java.util.Random;

/**
 * Four switches with lamps. The deaf player reads the lamps, the mute player
 * reads the required flip order, the blind player flips them in that order.
 */
public class SwitchesModule extends Module {

    private static final int COUNT = 4;

    private final boolean[] states = new boolean[COUNT];
    private final int[] order = new int[COUNT];
    private int step;

    @Override
    public String id() {
        return ID_SWITCHES;
    }

    @Override
    public String title() {
        return "المفاتيح الأربعة";
    }

    @Override
    public void generate(Random random) {
        step = 0;
        for (int i = 0; i < COUNT; i++) {
            states[i] = random.nextBoolean();
            order[i] = i;
        }
        for (int i = COUNT - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int tmp = order[i];
            order[i] = order[j];
            order[j] = tmp;
        }
    }

    @Override
    public ViewSpec deafView() {
        ViewSpec s = spec("القنبلة — المفاتيح");
        for (int i = 0; i < COUNT; i++) {
            s.lines.add("المفتاح " + (i + 1) + ": " + (states[i] ? "منوّر" : "مطفي"));
        }
        return s;
    }

    @Override
    public ViewSpec muteView() {
        ViewSpec s = spec("الدليل — المفاتيح");
        s.lines.add("اسأل: أنهي لمبات منوّرة وأنهي مطفيّة؟");
        s.lines.add("الترتيب المطلوب: " + (order[0] + 1) + " ← " + (order[1] + 1) + " ← "
                + (order[2] + 1) + " ← " + (order[3] + 1));
        s.lines.add("يعني: قلّب المفتاح ده، وبعدين اللي بعده، بالترتيب. ممنوع تقلب مفتاح مرتين.");
        return s;
    }

    @Override
    public ViewSpec blindView() {
        ViewSpec s = spec("");
        s.controls = COUNT;
        s.controlKind = KIND_TOGGLE;
        s.states = new boolean[COUNT];
        System.arraycopy(states, 0, s.states, 0, COUNT);
        return s;
    }

    @Override
    public int apply(JSONObject action) {
        if (isSolved()) {
            return IGNORED;
        }
        int index = action.optInt("i", -1);
        boolean value = action.optBoolean("v", false);
        if (index < 0 || index >= COUNT) {
            return IGNORED;
        }
        if (index != order[step] || value == states[index]) {
            return WRONG;
        }
        states[index] = value;
        step++;
        return CORRECT;
    }

    @Override
    public boolean isSolved() {
        return step >= COUNT;
    }

    @Override
    public String progress() {
        return isSolved() ? "خلص" : "قلّب " + step + " من " + COUNT;
    }
}
