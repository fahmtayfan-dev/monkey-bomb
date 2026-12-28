package com.zeyad.monkeybomb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** No module twice in one bomb, and no two stages in a row with the same set. */
public class NoRepeatTest {

    @Test
    public void oneBombNeverRepeatsAModule() {
        for (int stage = 1; stage <= Campaign.STAGES; stage++) {
            StagePlan plan = Campaign.campaign(stage);
            Set<String> seen = new HashSet<>();
            for (String id : plan.modules) {
                assertTrue("stage " + stage + " repeats " + id, seen.add(id));
            }
        }
        StagePlan brutal = Campaign.brutal(1);
        assertEquals(ModuleFactory.ALL.size(), new HashSet<>(brutal.modules).size());
    }

    @Test
    public void twoStagesInARowNeverHaveTheSameSet() {
        for (int stage = 1; stage < Campaign.STAGES; stage++) {
            StagePlan now = Campaign.campaign(stage);
            StagePlan next = Campaign.campaign(stage + 1);
            assertFalse("stages " + stage + " and " + (stage + 1) + " have the same bomb",
                    new HashSet<>(now.modules).equals(new HashSet<>(next.modules)));
        }
    }

    @Test
    public void everyStageHasAtLeastOneModule() {
        for (int stage = 1; stage <= Campaign.STAGES; stage++) {
            List<String> modules = Campaign.campaign(stage).modules;
            assertTrue("stage " + stage, modules.size() >= 1);
            assertTrue("stage " + stage, modules.size() <= ModuleFactory.ALL.size());
        }
    }

    /** The answer is on the page, and where it sits changes from one bomb to the next. */
    @Test
    public void theAnswerMovesBetweenBombs() {
        Set<Integer> positions = new HashSet<>();
        for (long seed = 0; seed < 60; seed++) {
            WiresModule module = new WiresModule();
            module.generate(new Random(seed), 4);
            int answer = -1;
            for (int i = 0; i < module.choices(); i++) {
                WiresModule probe = new WiresModule();
                probe.generate(new Random(seed), 4);
                if (probe.apply(tap(i)) == Module.CORRECT) {
                    answer = i;
                }
            }
            assertTrue("seed " + seed + " has an answer", answer >= 0);
            java.util.List<String> page = module.manualLines(ModuleManual.maxLines(GameOptions.HARD));
            assertTrue("the page must open with the rule of the page", page.get(0).contains("أول سطر"));
            int used = module.ruleUsed();
            assertTrue("the page must reach the rule that applies", page.size() > used);
            positions.add(used);
        }
        assertTrue("the answer must not always sit in the same place: " + positions,
                positions.size() >= 3);
    }

    /** The wires always have exactly one answer: the first rule that matches. */    /** The wires always have exactly one answer: the first rule that matches. */
    @Test
    public void theWiresHaveExactlyOneAnswer() {
        for (long seed = 0; seed < 40; seed++) {
            WiresModule shape = new WiresModule();
            shape.generate(new Random(seed), 3);
            int choices = shape.choices();
            int correct = 0;
            for (int i = 0; i < choices; i++) {
                WiresModule probe = new WiresModule();
                probe.generate(new Random(seed), 3);
                if (probe.apply(tap(i)) == Module.CORRECT) {
                    correct++;
                }
            }
            assertEquals("seed " + seed + " must have one answer", 1, correct);
        }
    }

    private static org.json.JSONObject tap(int index) {
        org.json.JSONObject a = new org.json.JSONObject();
        try {
            a.put(Protocol.K_TYPE, Protocol.ACTION);
            a.put(Protocol.K_KIND, Module.KIND_TAP);
            a.put(Protocol.K_INDEX, index);
            a.put(Protocol.K_DURATION, 0);
            a.put(Protocol.K_VALUE, false);
        } catch (Exception ignored) {
        }
        return a;
    }
}
