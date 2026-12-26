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
    private int[] order = new int[COUNT];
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
    public void generate(Random random, int difficulty) {
        step = 0;
        for (int i = 0; i < COUNT; i++) {
            states[i] = random.nextBoolean();
        }
        // Easy: flip every switch once. Harder: five or six flips, so one or two repeat.
        int flips = difficulty >= 5 ? 6 : (difficulty >= 3 ? 5 : 4);
        order = new int[flips];
        int[] base = {0, 1, 2, 3};
        for (int i = base.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int tmp = base[i];
            base[i] = base[j];
            base[j] = tmp;
        }
        for (int i = 0; i < flips; i++) {
            order[i] = base[i % COUNT];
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
        StringBuilder orderLine = new StringBuilder("الترتيب المطلوب: ");
        for (int i = 0; i < order.length; i++) {
            orderLine.append(order[i] + 1);
            if (i < order.length - 1) {
                orderLine.append(" ← ");
            }
        }
        s.lines.add(orderLine.toString());
        s.lines.add("يعني: قلّب المفتاح ده، وبعدين اللي بعده، بالترتيب. لو المفتاح اتكرر يبقى ترجّعه لحالته الأصلية.");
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
        int index = action.optInt(Protocol.K_INDEX, -1);
        boolean value = action.optBoolean(Protocol.K_VALUE, false);
        if (index < 0 || index >= COUNT) {
            return IGNORED;
        }
        if (step >= order.length || index != order[step] || value == states[index]) {
            return WRONG;
        }
        states[index] = value;
        step++;
        return CORRECT;
    }

    @Override
    public boolean isSolved() {
        return step >= order.length;
    }

    @Override
    public String progress() {
        return isSolved() ? "خلص" : "قلّب " + step + " من " + order.length;
    }
}
