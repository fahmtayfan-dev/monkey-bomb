package com.zeyad.monkeybomb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** The manual page of a module: short, level-sized, and never contradicting the game. */
public class ModuleManualTest {

    @Test
    public void everyModuleExplainsWhatEachRoleDoes() {
        for (String id : ModuleFactory.ALL) {
            List<String> play = ModuleManual.play(id);
            assertEquals(id + " must explain the three roles", 3, play.size());
            assertTrue(id, play.get(0).startsWith("الوصّاف"));
            assertTrue(id, play.get(1).startsWith("صاحب الدليل"));
            assertTrue(id, play.get(2).startsWith("المنفّذ"));
            for (String line : play) {
                assertTrue(id + " line too long: " + line, line.length() <= 60);
            }
        }
    }

    @Test
    public void theLevelDecidesHowManyRulesShow() {
        assertEquals(2, ModuleManual.maxLines(GameOptions.EASY));
        assertEquals(3, ModuleManual.maxLines(GameOptions.NORMAL));
        assertEquals(4, ModuleManual.maxLines(GameOptions.HARD));
        for (String id : ModuleFactory.ALL) {
            Module module = ModuleFactory.create(id);
            module.generate(new Random(7), 3);
            assertTrue(id, ModuleManual.solution(module, GameOptions.EASY).size() <= 2);
            assertTrue(id, ModuleManual.solution(module, GameOptions.NORMAL).size() <= 3);
            assertTrue(id, ModuleManual.solution(module, GameOptions.HARD).size() <= 4);
            assertFalse(id + " shows nothing", ModuleManual.solution(module, GameOptions.EASY).isEmpty());
        }
    }

    /** The page is built from the module's own rules, so it can never disagree with them. */
    @Test
    public void thePageNeverInventsARule() {
        for (String id : ModuleFactory.ALL) {
            Module module = ModuleFactory.create(id);
            module.generate(new Random(11), 4);
            List<String> real = new ArrayList<>();
            for (String line : module.muteView().lines) {
                real.add(line.trim());
            }
            for (String line : ModuleManual.solution(module, GameOptions.HARD)) {
                assertTrue(id + " invented: " + line, real.contains(line));
            }
        }
    }

    @Test
    public void theSameLineIsNeverSaidTwice() {
        for (String id : ModuleFactory.ALL) {
            Module module = ModuleFactory.create(id);
            module.generate(new Random(3), 3);
            Set<String> seen = new HashSet<>();
            for (String line : ModuleManual.solution(module, GameOptions.HARD)) {
                assertTrue(id + " repeats: " + line, seen.add(line));
            }
        }
    }

    @Test
    public void aColourWordCarriesItsColour() {
        assertEquals(0xFFE03131, ModuleManual.colorOf("فيه أحمر واحد"));
        assertEquals(0xFF1C7ED6, ModuleManual.colorOf("قص آخر سلك أزرق"));
        assertEquals(0xFFF5C518, ModuleManual.colorOf("آخر سلك أصفر"));
        assertEquals("أحمر غامق is its own colour", 0xFF8B1A1A, ModuleManual.colorOf("أحمر غامق"));
        assertEquals(0, ModuleManual.colorOf("مفيش لون هنا"));
    }
}
