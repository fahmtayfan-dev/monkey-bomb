package com.zeyad.monkeybomb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The switches order comes from the lamps, not from a printed answer. */
public class SwitchesTest {

    private static JSONObject toggle(int index, boolean value) {
        JSONObject a = new JSONObject();
        try {
            a.put(Protocol.K_TYPE, Protocol.ACTION);
            a.put(Protocol.K_KIND, Module.KIND_TOGGLE);
            a.put(Protocol.K_INDEX, index);
            a.put(Protocol.K_VALUE, value);
        } catch (Exception ignored) {
        }
        return a;
    }

    /** The order the manual describes: lit lamps first, then the dark ones. */
    private static List<Integer> expected(boolean[] states, int difficulty) {
        List<Integer> seq = new ArrayList<>();
        for (int i = 0; i < states.length; i++) {
            if (states[i]) {
                seq.add(i);
            }
        }
        for (int i = 0; i < states.length; i++) {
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
        return seq;
    }

    private static boolean[] lampsOf(SwitchesModule module) {
        boolean[] states = new boolean[4];
        for (String line : module.deafView().lines) {
            int index = line.indexOf("المفتاح ") + 8;
            int number = Integer.parseInt(line.substring(index, index + 1)) - 1;
            states[number] = line.contains("منوّر");
        }
        return states;
    }

    @Test
    public void theOrderFollowsTheLampsAtEveryDifficulty() {
        for (int difficulty = 1; difficulty <= 8; difficulty++) {
            for (long seed = 0; seed < 30; seed++) {
                SwitchesModule module = new SwitchesModule();
                module.generate(new Random(seed), difficulty);
                boolean[] lamps = lampsOf(module);
                List<Integer> want = expected(lamps, difficulty);
                // flipping each switch once in that order proves the order
                boolean[] now = lamps.clone();
                for (int index : want) {
                    boolean next = !now[index];
                    assertEquals("difficulty " + difficulty + " seed " + seed,
                            Module.CORRECT, module.apply(toggle(index, next)));
                    now[index] = next;
                }
                assertTrue(module.isSolved());
            }
        }
    }

    @Test
    public void aWrongSwitchIsAMistake() {
        SwitchesModule module = new SwitchesModule();
        module.generate(new Random(4), 3);
        boolean[] lamps = lampsOf(module);
        int wrong = -1;
        for (int i = 0; i < 4; i++) {
            if (!lamps[i]) {
                wrong = i;
                break;
            }
        }
        if (wrong >= 0) {
            assertEquals(Module.WRONG, module.apply(toggle(wrong, !lamps[wrong])));
            assertFalse(module.isSolved());
        }
    }

    @Test
    public void theManualGivesTheRuleNotTheAnswer() {
        SwitchesModule module = new SwitchesModule();
        module.generate(new Random(9), 6);
        String manual = String.join(" | ", module.muteView().lines);
        assertTrue(manual.contains("منوّرة"));
        assertTrue(manual.contains("مطفية"));
        assertFalse("the manual must not print the order", manual.contains("←"));
    }
}
