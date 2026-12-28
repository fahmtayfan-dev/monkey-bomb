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
        // The order is not a fixed rule: it comes out of which lamps are lit right now.
        java.util.List<Integer> seq = new java.util.ArrayList<>();
        for (int i = 0; i < COUNT; i++) {
            if (states[i]) {
                seq.add(i);
            }
        }
        for (int i = 0; i < COUNT; i++) {
            if (!states[i]) {
                seq.add(i);
            }
        }
        if (difficulty >= 5) {
            seq.add(seq.get(0));
        }
        if (difficulty >= 7) {
            seq.add(seq.get(seq.size() - 1));
        }
        order = new int[seq.size()];
        for (int i = 0; i < order.length; i++) {
            order[i] = seq.get(i);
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
        s.lines.add("القاعدة: ابدأ بالمفاتيح اللي لمبتها منوّرة، من ١ لـ٤.");
        s.lines.add("وبعدهم اللي لمبتها مطفية، من ١ لـ٤.");
        s.lines.add("اسأل الوصّاف: أنهي لمبات منوّرة وأنهي مطفية؟ الترتيب بيتحسب من إجابتهم.");
        s.lines.add("المفتاح اللي اتقلب بيرجع لحالته الأصلية، فلو طلبناه تاني بنقلبه تاني.");
        s.lines.add("في المراحل الصعبة بيطلب تكرار أول مفتاح، وبعدين آخر مفتاح.");
        return s;
    }

    private static final String[] SHORT_RULES = {
            "لو المفتاح اتقلب؟ أكّد بعده على طول.",
            "لو لمبة منوّرة؟ ابدأ بيها، من ١ لـ٤.",
            "لو خلصوا المنوّرين؟ كمّل بالمطفية.",
            "لو اتطلب مفتاح تاني؟ اقلبه تاني."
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
    public String solution() {
        StringBuilder b = new StringBuilder("الترتيب الصح كان: ");
        for (int i = 0; i < order.length; i++) {
            b.append(order[i] + 1);
            if (i < order.length - 1) {
                b.append(" ← ");
            }
        }
        return b.toString();
    }

    @Override
    public String progress() {
        return isSolved() ? "خلص" : "قلّب " + step + " من " + order.length;
    }
}
