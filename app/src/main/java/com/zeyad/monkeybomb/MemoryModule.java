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
            {3, 1, 2, 0},
            {0, 2, 3, 1},
            {3, 0, 2, 1},
            {1, 2, 0, 3}
    };

    private int rounds = 3;
    private int perRound = 3;

    private int[][] sequence = new int[rounds][perRound];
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
    public void generate(Random random, int difficulty) {
        // Difficulty 1-8: three to six rounds of three to five colours.
        rounds = 3 + Math.min(3, Math.max(0, (difficulty - 1) / 2));
        perRound = 3 + Math.min(2, Math.max(0, difficulty / 3));
        sequence = new int[rounds][perRound];
        round = 0;
        step = 0;
        for (int r = 0; r < rounds; r++) {
            for (int i = 0; i < perRound; i++) {
                sequence[r][i] = random.nextInt(NAMES.length);
            }
        }
    }

    /** The page shows the table of the round the team is in right now. */
    @Override
    public java.util.List<String> manualLines(int level) {
        java.util.List<String> out = new java.util.ArrayList<>();
        int r = Math.min(Math.max(round, 0), Math.max(0, rounds - 1));
        out.add("لو الجولة " + (r + 1) + "؟ " + row(r));
        out.add("دوس أرقام الزراير بالترتيب، لون ورا لون.");
        return out;
    }

    private String row(int r) {
        StringBuilder line = new StringBuilder();
        for (int c = 0; c < NAMES.length; c++) {
            line.append(NAMES[c]).append(" ← ").append(TABLES[r % TABLES.length][c] + 1);
            if (c < NAMES.length - 1) {
                line.append("، ");
            }
        }
        return line.toString();
    }

    @Override
    public ViewSpec deafView() {
        ViewSpec s = spec("القنبلة — ذاكرة الألوان " + (Math.min(round, rounds - 1) + 1) + "/" + rounds);
        if (round >= rounds) {
            s.lines.add("خلصت.");
            return s;
        }
        for (int i = 0; i < perRound; i++) {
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
        for (int r = 0; r < rounds; r++) {
            StringBuilder line = new StringBuilder("الجولة " + (r + 1) + ": ");
            for (int c = 0; c < NAMES.length; c++) {
                line.append(NAMES[c]).append(" ← ").append(TABLES[r % TABLES.length][c] + 1);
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
        int index = action.optInt(Protocol.K_INDEX, -1);
        if (index < 0 || index > 3) {
            return IGNORED;
        }
        int color = sequence[round][step];
        if (index != TABLES[round][color]) {
            return WRONG;
        }
        step++;
        if (step >= perRound) {
            step = 0;
            round++;
        }
        return CORRECT;
    }

    @Override
    public boolean isSolved() {
        return round >= rounds;
    }

    @Override
    public String solution() {
        if (sequence.length == 0 || round >= sequence.length) {
            return "التسلسل كان " + rounds + " جولات من " + perRound + " ألوان.";
        }
        StringBuilder b = new StringBuilder("الجولة " + (round + 1) + " كانت: ");
        for (int i = 0; i < sequence[round].length; i++) {
            b.append(NAMES[sequence[round][i]]);
            if (i < sequence[round].length - 1) {
                b.append("، ");
            }
        }
        return b.toString();
    }

    @Override
    public String progress() {
        if (isSolved()) {
            return "خلص";
        }
        return "جولة " + (round + 1) + " من " + rounds + "، ضغطة " + (step + 1) + " من " + perRound;
    }
}
