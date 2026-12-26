package com.zeyad.monkeybomb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Random;

/** The game climbs from 1 to 8, one easy stage, and the modules really get harder. */
public class DifficultyTest {

    @Test
    public void theCampaignClimbsFromOneToEight() {
        int previous = 0;
        for (int stage = 1; stage <= Campaign.STAGES; stage++) {
            StagePlan plan = Campaign.campaign(stage);
            assertTrue("stage " + stage + " went backwards", plan.difficulty >= previous);
            assertTrue("stage " + stage + " above the ceiling", plan.difficulty <= 8);
            previous = plan.difficulty;
        }
        assertEquals(1, Campaign.campaign(1).difficulty);
        assertEquals(8, Campaign.campaign(30).difficulty);
    }

    @Test
    public void onlyTheFirstStageIsGentle() {
        assertEquals(1, Campaign.campaign(1).difficulty);
        assertEquals(1, Campaign.campaign(1).modules.size());
        for (int stage = 2; stage <= Campaign.STAGES; stage++) {
            assertTrue("stage " + stage + " must not be a walk in the park",
                    Campaign.campaign(stage).difficulty >= 2);
        }
    }

    @Test
    public void theClockIsUntouched() {
        // The stage times are exactly what they always were: difficulty lives in the puzzle.
        assertEquals(180, Campaign.campaign(1).timerSeconds);
        assertEquals(150, Campaign.campaign(2).timerSeconds);
        assertEquals(200, Campaign.campaign(4).timerSeconds);
        assertEquals(190, Campaign.campaign(7).timerSeconds);
        // Boss stages (5, 10, 15, 20, 25, 30) always had thirty extra seconds.
        assertEquals(270, Campaign.campaign(10).timerSeconds);
        assertEquals(250, Campaign.campaign(15).timerSeconds);
        assertEquals(230, Campaign.campaign(20).timerSeconds);
        assertEquals(230, Campaign.campaign(25).timerSeconds);
    }

    @Test
    public void theBrutalPresetIsEverythingAtOnce() {
        StagePlan brutal = Campaign.brutal(1);
        assertEquals(ModuleFactory.ALL.size(), brutal.modules.size());
        assertEquals(8, brutal.difficulty);
        assertEquals(300, brutal.timerSeconds);
        assertEquals(3, brutal.maxStrikes);
    }

    @Test
    public void theModulesScaleWithTheDifficulty() {
        MemoryModule easy = new MemoryModule();
        easy.generate(new Random(5), 1);
        MemoryModule hard = new MemoryModule();
        hard.generate(new Random(5), 8);
        assertTrue("memory must get longer", roundsOf(hard) > roundsOf(easy));

        SwitchesModule easySwitches = new SwitchesModule();
        easySwitches.generate(new Random(5), 1);
        SwitchesModule hardSwitches = new SwitchesModule();
        hardSwitches.generate(new Random(5), 8);
        assertTrue("switches must need more flips", flipsOf(hardSwitches) > flipsOf(easySwitches));

        WiresModule easyWires = new WiresModule();
        easyWires.generate(new Random(5), 1);
        WiresModule hardWires = new WiresModule();
        hardWires.generate(new Random(5), 8);
        assertTrue("hard wires must allow more wires", hardWires.deafView().chips.size() >= 3);
        assertTrue(easyWires.deafView().chips.size() <= 4);
    }

    @Test
    public void hardWiresNeedMoreThanOneRule() {
        int many = 0;
        for (long seed = 0; seed < 200; seed++) {
            WiresModule module = new WiresModule();
            module.generate(new java.util.Random(seed), 6);
            java.util.List<Wires.Wire> wires = new java.util.ArrayList<>();
            for (Module.Chip chip : module.deafView().chips) {
                wires.add(Wires.create(colorOf(chip.label)));
            }
            int index = Wires.correctIndex(wires);
            assertTrue("the answer must be a real wire", index >= 0 && index < wires.size());
            assertTrue("at least one rule must apply", Wires.applicableRules(wires) >= 1);
            if (Wires.applicableRules(wires) >= 3) {
                many++;
            }
        }
        assertTrue("most hard layouts must need several rules, got " + many, many > 100);
    }

    private static Wires.Color colorOf(String label) {
        for (Wires.Color color : Wires.Color.values()) {
            if (Wires.arabicName(color).equals(label)) {
                return color;
            }
        }
        return Wires.Color.WHITE;
    }

    private static int roundsOf(MemoryModule module) {
        String text = module.deafView().headline;
        int slash = text.indexOf('/');
        return slash < 0 ? 0 : Integer.parseInt(text.substring(slash + 1).trim());
    }

    private static int flipsOf(SwitchesModule module) {
        String text = module.progress();
        int of = text.lastIndexOf("من");
        return of < 0 ? 0 : Integer.parseInt(text.substring(of + 3).trim());
    }
}
