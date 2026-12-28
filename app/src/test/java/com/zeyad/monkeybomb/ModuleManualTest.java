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
    public void everyPageIsShortEnoughForOneScreen() {
        assertEquals(2, ModuleManual.maxLines(GameOptions.EASY));
        assertEquals(3, ModuleManual.maxLines(GameOptions.NORMAL));
        assertEquals(4, ModuleManual.maxLines(GameOptions.HARD));
        for (String id : ModuleFactory.ALL) {
            for (String level : new String[]{GameOptions.EASY, GameOptions.NORMAL, GameOptions.HARD}) {
                Module module = ModuleFactory.create(id);
                module.generate(new Random(7), 4);
                java.util.List<String> page = ModuleManual.solution(module, level);
                assertFalse(id + "/" + level + " shows nothing", page.isEmpty());
                assertTrue(id + "/" + level + " is too long: " + page.size(), page.size() <= 8);
            }
        }
    }

    /** Every page is short, readable, and free of the words the brief rules out. */
    @Test
    public void everyLineIsShortAndPlain() {
        for (String id : ModuleFactory.ALL) {
            Module module = ModuleFactory.create(id);
            module.generate(new Random(11), 4);
            java.util.List<String> page = ModuleManual.solution(module, GameOptions.HARD);
            assertFalse(id + " has an empty page", page.isEmpty());
            for (String line : page) {
                assertTrue(id + " too long: " + line, line.length() <= 70);
                assertFalse(id + " uses إلا: " + line, line.contains("إلا"));
                assertFalse(id + " double negative: " + line, line.contains("مش مش"));
                assertFalse(id + " repeats: " + line, line.contains("،،"));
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
