package com.zeyad.monkeybomb;

import org.json.JSONObject;

import java.util.Random;

/**
 * Four buttons with symbols and a five column guide. The deaf player reads the
 * symbols, the mute player finds the matching column, the blind player presses
 * positions in that order.
 */
public class SymbolsModule extends Module {

    private static final String[] POOL = {"▲", "●", "■", "◆", "✚", "★", "✖", "⬟"};

    /** One fixed press order per possible first symbol, so every symbol has its column. */
    private static final int[][] COLUMNS = {
            {0, 3, 1, 2},
            {2, 0, 3, 1},
            {1, 2, 3, 0},
            {3, 1, 0, 2},
            {2, 3, 0, 1},
            {1, 0, 3, 2},
            {3, 2, 0, 1},
            {0, 1, 2, 3}
    };

    private final String[] symbols = new String[4];
    private final int[] order = new int[4];
    private int step;

    @Override
    public String id() {
        return ID_SYMBOLS;
    }

    @Override
    public String title() {
        return "الرموز";
    }

    @Override
    public void generate(Random random, int difficulty) {
        step = 0;
        // Easy uses the five guide symbols; harder stages pull from the wider pool.
        int poolSize = difficulty >= 4 ? POOL.length : 5;
        int[] picks = new int[poolSize];
        for (int i = 0; i < picks.length; i++) {
            picks[i] = i;
        }
        for (int i = picks.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int tmp = picks[i];
            picks[i] = picks[j];
            picks[j] = tmp;
        }
        for (int i = 0; i < 4; i++) {
            symbols[i] = POOL[picks[i]];
        }
        int column = picks[0];
        System.arraycopy(COLUMNS[column], 0, order, 0, 4);
    }

    @Override
    public ViewSpec deafView() {
        ViewSpec s = spec("القنبلة — الرموز");
        for (int i = 0; i < 4; i++) {
            chip(s, "", 0xFF8A8A8A, symbols[i]);
        }
        s.lines.add("اقرا الرموز بالترتيب من الشمال لليمين.");
        return s;
    }

    @Override
    public ViewSpec muteView() {
        ViewSpec s = spec("الدليل — الرموز");
        s.lines.add("اسأل: الرمز اللي في أول زرار إيه؟ وبعدين دوّر على عموده.");
        for (int i = 0; i < POOL.length; i++) {
            int[] col = COLUMNS[i];
            s.lines.add("لو أول رمز " + POOL[i] + " ← الترتيب: "
                    + (col[0] + 1) + "، " + (col[1] + 1) + "، " + (col[2] + 1) + "، " + (col[3] + 1));
        }
        return s;
    }

    /**
     * The page lists the order of every symbol in the puzzle, in the pool's own order,
     * so the reader can never tell which one comes first: only the guide's description
     * picks the row.
     */
    @Override
    public java.util.List<String> manualLines(int level) {
        java.util.List<String> out = new java.util.ArrayList<>();
        out.add("لو أول رمز كذا؟ دوس بالأرقام اللي قصاده.");
        for (int i = 0; i < POOL.length; i++) {
            boolean used = false;
            for (String symbol : symbols) {
                if (POOL[i].equals(symbol)) {
                    used = true;
                }
            }
            if (!used) {
                continue;
            }
            int[] col = COLUMNS[i];
            out.add("لو أول رمز " + POOL[i] + "؟ دوس " + (col[0] + 1) + "، " + (col[1] + 1)
                    + "، " + (col[2] + 1) + "، " + (col[3] + 1) + ".");
        }
        out.add("الترتيب من فوق لتحت في عمود الرمز الأول.");
        return out;
    }

    @Override
    public ViewSpec blindView() {
        ViewSpec s = spec("");
        s.controls = 4;
        s.controlKind = KIND_TAP;
        s.states = new boolean[4];
        for (int i = 0; i < 4; i++) {
            s.states[i] = i < step;
        }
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
        if (index != order[step]) {
            return WRONG;
        }
        step++;
        return CORRECT;
    }

    @Override
    public boolean isSolved() {
        return step >= 4;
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
        return isSolved() ? "خلص" : "ضغط " + step + " من 4";
    }
}
