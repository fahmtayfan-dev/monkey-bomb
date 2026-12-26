package com.zeyad.monkeybomb;

import org.json.JSONObject;

import java.util.Random;

/**
 * Memory colours: three rounds of three colours. The deaf player reads the
 * colours, the mute player converts each colour to a button number, the blind
 * player presses those numbers in order.
 */
public class MemoryModule extends Module {

    private static final String[] NAMES = {"أحمر", "أزرق", "أصفر", "أبيض"};
    private static final int[] COLORS = {0xFFE03131, 0xFF2F6FED, 0xFFFFC400, 0xFFF1F1F1};

    /** One conversion table per round: colour index -> button number (0 based). */
    private static final int[][] TABLES = {
            {1, 3, 0, 2},
            {2, 0, 3, 1},
            {3, 1, 2, 0}
    };

    private static final int ROUNDS = 3;
    private static final int PER_ROUND = 3;

    private final int[][] sequence = new int[ROUNDS][PER_ROUND];
    private int round;
    private int step;

    @Override
    public String id() {
        return ID_MEMORY;
    }

    @Override
    public String title() {
        return "ذاكرة الألوان";
    }

    @Override
    public void generate(Random random) {
        round = 0;
        step = 0;
        for (int r = 0; r < ROUNDS; r++) {
            for (int i = 0; i < PER_ROUND; i++) {
                sequence[r][i] = random.nextInt(NAMES.length);
            }
        }
    }

    @Override
    public ViewSpec deafView() {
        ViewSpec s = spec("القنبلة — ذاكرة الألوان " + (Math.min(round, ROUNDS - 1) + 1) + "/" + ROUNDS);
        if (round >= ROUNDS) {
            s.lines.add("خلصت.");
            return s;
        }
        for (int i = 0; i < PER_ROUND; i++) {
            int c = sequence[round][i];
            chip(s, NAMES[c], COLORS[c], "");
        }
        s.lines.add("دي ألوان الجولة دي بالترتيب. قولها لللي مبيتكلمش.");
        return s;
    }

    @Override
    public ViewSpec muteView() {
        ViewSpec s = spec("الدليل — ذاكرة الألوان");
        s.lines.add("خد الألوان اللي بيقولها، وكل لون حوّله لرقم الزرار من جدول الجولة.");
        for (int r = 0; r < ROUNDS; r++) {
            StringBuilder line = new StringBuilder("الجولة " + (r + 1) + ": ");
            for (int c = 0; c < NAMES.length; c++) {
                line.append(NAMES[c]).append(" ← ").append(TABLES[r][c] + 1);
                if (c < NAMES.length - 1) {
                    line.append("، ");
                }
            }
            s.lines.add(line.toString());
        }
        s.lines.add("شاور للأعمى على أرقام الزراير بالترتيب، لون ورا لون.");
        return s;
    }

    @Override
    public ViewSpec blindView() {
        ViewSpec s = spec("");
        s.controls = 4;
        s.controlKind = KIND_TAP;
        s.states = new boolean[4];
        return s;
    }

    @Override
    public int apply(JSONObject action) {
        if (isSolved()) {
            return IGNORED;
        }
        int index = action.optInt("i", -1);
        if (index < 0 || index > 3) {
            return IGNORED;
        }
        int color = sequence[round][step];
        if (index != TABLES[round][color]) {
            return WRONG;
        }
        step++;
        if (step >= PER_ROUND) {
            step = 0;
            round++;
        }
        return CORRECT;
    }

    @Override
    public boolean isSolved() {
        return round >= ROUNDS;
    }

    @Override
    public String progress() {
        if (isSolved()) {
            return "خلص";
        }
        return "جولة " + (round + 1) + " من " + ROUNDS + "، ضغطة " + (step + 1) + " من " + PER_ROUND;
    }
}
