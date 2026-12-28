package com.zeyad.monkeybomb;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The original wire module: 3 to 6 coloured wires, one of them is the answer. */
public class WiresModule extends Module {

    private final List<Wires.Wire> wires = new ArrayList<>();
    private boolean electrician;
    private boolean twistEven;

    @Override
    public String id() {
        return ID_WIRES;
    }

    @Override
    public String title() {
        return "الأسلاك";
    }

    @Override
    public void generate(Random random, int difficulty) {
        wires.clear();
        int max = difficulty <= 2 ? 4 : (difficulty >= 6 ? Wires.MAX_WIRES : 5);
        int count = Wires.MIN_WIRES + random.nextInt(max - Wires.MIN_WIRES + 1);
        wires.addAll(Wires.generate(count, random));
        // On the harder stages a layout that only one rule explains is too easy:
        // keep drawing until at least two rules apply, so the team has to weigh them.
        if (difficulty >= 4) {
            for (int attempt = 0; attempt < 40 && Wires.applicableRules(wires) < 3; attempt++) {
                wires.clear();
                wires.addAll(Wires.generate(count, random));
            }
        }
    }

    @Override
    public ViewSpec deafView() {
        ViewSpec s = spec("القنبلة — أسلاك");
        for (Wires.Wire w : wires) {
            chip(s, Wires.arabicName(w.color), Wires.argb(w.color), "");
        }
        return s;
    }

    @Override
    public ViewSpec muteView() {
        ViewSpec s = spec("الدليل — الأسلاك");
        for (String line : Manual.WIRE_RULES.split("\n")) {
            s.lines.add(line);
        }
        if (electrician) {
            s.lines.add("الكهربجي معانا: اسأله رقمه زوجي ولا فردي؟");
            s.lines.add("زوجي ← ابدأ من القاعدة ٤ (اتخطى ١ و٢ و٣).");
            s.lines.add("فردي ← القواعد زي ما هي من الأول.");
        }
        return s;
    }

    private static final String[] SHORT_RULES = {
            "لو فيه أكتر من أحمر غامق؟ قص آخر أزرق فاتح.",
            "لو آخر سلك أصفر؟ قص أول أحمر.",
            "لو الأزرق أكتر من اتنين؟ قص آخر أزرق غامق.",
            "لو مفيش أبيض؟ قص السلك التاني.",
            "لو أحمر واحد وأصفر واحد؟ قص الأصفر.",
            "لو مفيش حاجة من دي؟ قص آخر سلك."
    };

    /**
     * The page keeps the rules in their real order. It shows enough of them to reach
     * the one that applies, so the reader cannot know the answer before the reader of
     * the bomb describes it, and every line above the answer really does not match.
     */
    /** Which rule of the page decides this layout, 1 based. */
    public int ruleUsed() {
        return Wires.ruleUsed(wires, Wires.startRule(electrician, twistEven));
    }

    @Override
    public java.util.List<String> manualLines(int level) {
        java.util.List<String> out = new java.util.ArrayList<>();
        out.add("أول سطر ينطبق هو الحل.");
        int start = Wires.startRule(electrician, twistEven);
        if (electrician && twistEven) {
            out.add("لو رقم الكهربجي زوجي؟ ابدأ من «مفيش أبيض».");
        }
        int used = Wires.ruleUsed(wires, start);
        int need = Math.max(used, ModuleManual.maxLines(level));
        for (int i = 0; i < SHORT_RULES.length && i < need; i++) {
            out.add(SHORT_RULES[i]);
        }
        return out;
    }

    @Override
    public ViewSpec blindView() {
        ViewSpec s = spec("");
        s.controls = wires.size();
        s.controlKind = KIND_TAP;
        s.states = new boolean[wires.size()];
        for (int i = 0; i < wires.size(); i++) {
            s.states[i] = wires.get(i).cut;
        }
        return s;
    }

    @Override
    public void setElectrician(boolean present, boolean even) {
        this.electrician = present;
        this.twistEven = even;
    }

    /** The rules the judge actually uses: the electrician's number can skip the first three. */
    private int answer() {
        return Wires.correctIndex(wires, Wires.startRule(electrician, twistEven));
    }

    @Override
    public int apply(JSONObject action) {
        if (isSolved()) {
            return IGNORED;
        }
        int index = action.optInt(Protocol.K_INDEX, -1);
        if (index < 0 || index >= wires.size()) {
            return IGNORED;
        }
        if (index == answer()) {
            wires.get(index).cut = true;
            return CORRECT;
        }
        return WRONG;
    }

    @Override
    public boolean isSolved() {
        for (Wires.Wire w : wires) {
            if (w.cut) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String solution() {
        int index = answer();
        if (index < 0 || index >= wires.size()) {
            return "";
        }
        return "كان المفروض تقص السلك " + (index + 1) + " — "
                + Wires.arabicName(wires.get(index).color) + ".";
    }

    @Override
    public String progress() {
        return isSolved() ? "خلص" : wires.size() + " أسلاك";
    }
}
