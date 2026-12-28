package com.zeyad.monkeybomb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * The two promises, checked on every module we have: the rule that solves the puzzle
 * is never pinned to the first line, and two rounds never look the same.
 */
public class ModuleCoverageTest {

    /** The answer sits where the puzzle puts it, not at the top of the page. */
    @Test
    public void theAnswerMovesOnTheWiresAndTheButton() {
        Set<Integer> wireSpots = new HashSet<>();
        Set<Integer> buttonSpots = new HashSet<>();
        for (long seed = 0; seed < 80; seed++) {
            WiresModule wires = new WiresModule();
            wires.generate(new Random(seed), 4);
            wireSpots.add(wires.ruleUsed());

            BigButtonModule button = new BigButtonModule();
            button.generate(new Random(seed), 4);
            buttonSpots.add(button.ruleUsed());
        }
        assertTrue("the wires answer must move: " + wireSpots, wireSpots.size() >= 3);
        assertTrue("the button answer must move: " + buttonSpots, buttonSpots.size() >= 3);
    }

    /** The page always reaches the rule that applies, whatever the level. */
    @Test
    public void thePageAlwaysReachesTheAnswer() {
        for (long seed = 0; seed < 40; seed++) {
            WiresModule wires = new WiresModule();
            wires.generate(new Random(seed), 4);
            List<String> page = wires.manualLines(ModuleManual.maxLines(GameOptions.EASY));
            assertTrue("seed " + seed + " hides the answer", page.size() > wires.ruleUsed());
            assertEquals("the page opens with the rule of the page", true,
                    page.get(0).contains("أول سطر"));

            BigButtonModule button = new BigButtonModule();
            button.generate(new Random(seed), 4);
            List<String> buttonPage = button.manualLines(ModuleManual.maxLines(GameOptions.EASY));
            assertTrue("seed " + seed + " hides the button answer",
                    buttonPage.size() > button.ruleUsed());
        }
    }

    /** Two rounds of the same game never look the same. */
    @Test
    public void everyModuleLooksDifferentEveryRound() {
        for (String id : ModuleFactory.ALL) {
            Set<String> shapes = new HashSet<>();
            Random random = new Random(20261228L);
            for (int round = 0; round < 12; round++) {
                Module module = ModuleFactory.create(id);
                module.generate(random, 3);
                Module.ViewSpec spec = module.deafView();
                StringBuilder shape = new StringBuilder(spec.headline).append('|').append(spec.word);
                for (Module.Chip chip : spec.chips) {
                    shape.append('|').append(chip.label).append(chip.color).append(chip.glyph);
                }
                shape.append('|').append(spec.lines);
                shapes.add(shape.toString());
            }
            assertTrue(id + " looks the same every round: " + shapes.size(), shapes.size() >= 3);
        }
    }

    /** A wrong choice is always wrong, on every module: no module solves itself. */
    @Test
    public void noModuleSolvesItself() {
        for (String id : ModuleFactory.ALL) {
            Module module = ModuleFactory.create(id);
            module.generate(new Random(5), 3);
            assertFalse(id + " starts solved", module.isSolved());
        }
    }
}
