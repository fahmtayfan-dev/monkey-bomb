package com.zeyad.monkeybomb;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * One bomb module. The host owns the real state and judges every action;
 * each role only ever receives the view it is allowed to see.
 *
 * Views are plain data (ViewSpec) so the UI has one renderer and the rules
 * stay in the module, away from the screens.
 */
public abstract class Module {

    public static final String ID_WIRES = "WIRES";
    public static final String ID_BUTTON = "BIG_BUTTON";
    public static final String ID_SWITCHES = "SWITCHES";
    public static final String ID_SYMBOLS = "SYMBOLS";
    public static final String ID_MEMORY = "MEMORY";
    public static final String ID_COUNTER = "COUNTER";

    /** What a blind player's control does. */
    public static final String KIND_NONE = "NONE";
    public static final String KIND_TAP = "TAP";
    public static final String KIND_HOLD = "HOLD";
    public static final String KIND_TOGGLE = "TOGGLE";

    public static final int WRONG = 0;
    public static final int CORRECT = 1;
    public static final int IGNORED = -1;

    /** One coloured bar (a wire, a lamp, a big button). */
    public static final class Chip {
        public final String label;
        public final int color;
        public final String glyph;

        public Chip(String label, int color, String glyph) {
            this.label = label;
            this.color = color;
            this.glyph = glyph;
        }
    }

    /** Everything a screen needs to draw, and nothing more. */
    public static final class ViewSpec {
        public String headline = "";
        public String word = "";
        public final List<String> lines = new ArrayList<>();
        public final List<Chip> chips = new ArrayList<>();
        public int controls = 0;
        public String controlKind = KIND_NONE;
        public boolean[] states = new boolean[0];
        public boolean solved = false;
    }

    public abstract String id();

    public abstract String title();

    /** Host only: build a fresh puzzle. Higher difficulty means harder rules, not just less time. */
    public abstract void generate(Random random, int difficulty);

    /** What the player who cannot hear is allowed to see. */
    public abstract ViewSpec deafView();

    /** The manual the mute player reads out. */
    public abstract ViewSpec muteView();

    /** The blind player's screen: positions only, never colours or words. */
    public abstract ViewSpec blindView();

    /** Host only: judge one action from the blind player. */
    public abstract int apply(JSONObject action);

    public abstract boolean isSolved();

    /**
     * The short lines of this module's manual page, in the order they are tried.
     * Modules that can say it shorter override this.
     */
    public List<String> manualLines(int level) {
        List<String> out = new ArrayList<>();
        for (String line : muteView().lines) {
            String clean = line == null ? "" : line.trim();
            if (!clean.isEmpty() && !out.contains(clean)) {
                out.add(clean);
            }
        }
        return out;
    }

    /**
     * How many different choices the blind player has in front of him here. The
     * mistake limit of this module comes from this number: one less, never below one
     * and never above five.
     */
    public int choices() {
        return Math.max(2, blindView().controls);
    }

    /**
     * What the right answer was, in one line, for the screen after the bomb goes off.
     * Read only: it never changes the rules, it only explains them.
     */
    public String solution() {
        return "";
    }

    /** The hourkeeper's information: the clock's parity. Only modules that need it react. */
    public void setClockParity(boolean even) {
    }

    /**
     * The electrician's twist: one rule of the manual changes with his number.
     * Modules that use it say so in their manual.
     */
    public void setElectrician(boolean present, boolean even) {
    }

    /** Short line for the judge panel, e.g. "مرحلة 2 من 3". */
    public String progress() {
        return isSolved() ? "خلص" : "";
    }

    // ------------------------------------------------------------ helpers

    protected static ViewSpec spec(String headline) {
        ViewSpec s = new ViewSpec();
        s.headline = headline;
        return s;
    }

    protected static void chip(ViewSpec s, String label, int color, String glyph) {
        s.chips.add(new Chip(label, color, glyph));
    }

    // ------------------------------------------------------------ wire format

    public static JSONObject toJson(ViewSpec s) {
        JSONObject o = new JSONObject();
        try {
            o.put("h", s.headline);
            o.put("w", s.word);
            JSONArray lines = new JSONArray();
            for (String line : s.lines) {
                lines.put(line);
            }
            o.put("l", lines);
            JSONArray chips = new JSONArray();
            for (Chip c : s.chips) {
                JSONObject jc = new JSONObject();
                jc.put("t", c.label == null ? "" : c.label);
                jc.put("c", c.color);
                jc.put("g", c.glyph == null ? "" : c.glyph);
                chips.put(jc);
            }
            o.put("c", chips);
            o.put("n", s.controls);
            o.put("k", s.controlKind);
            JSONArray states = new JSONArray();
            for (boolean b : s.states) {
                states.put(b);
            }
            o.put("s", states);
            o.put("d", s.solved);
        } catch (JSONException ignored) {
        }
        return o;
    }

    public static ViewSpec fromJson(JSONObject o) {
        ViewSpec s = new ViewSpec();
        if (o == null) {
            return s;
        }
        s.headline = o.optString("h", "");
        s.word = o.optString("w", "");
        JSONArray lines = o.optJSONArray("l");
        if (lines != null) {
            for (int i = 0; i < lines.length(); i++) {
                s.lines.add(lines.optString(i, ""));
            }
        }
        JSONArray chips = o.optJSONArray("c");
        if (chips != null) {
            for (int i = 0; i < chips.length(); i++) {
                JSONObject jc = chips.optJSONObject(i);
                if (jc == null) {
                    continue;
                }
                s.chips.add(new Chip(jc.optString("t", ""), jc.optInt("c", 0xFF8A8A8A), jc.optString("g", "")));
            }
        }
        s.controls = o.optInt("n", 0);
        s.controlKind = o.optString("k", KIND_NONE);
        JSONArray states = o.optJSONArray("s");
        if (states != null) {
            s.states = new boolean[states.length()];
            for (int i = 0; i < states.length(); i++) {
                s.states[i] = states.optBoolean(i, false);
            }
        }
        s.solved = o.optBoolean("d", false);
        return s;
    }
}
