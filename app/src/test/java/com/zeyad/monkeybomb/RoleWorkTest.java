package com.zeyad.monkeybomb;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;
import java.util.Random;

/**
 * No decoration roles: in every module each of the three sitting roles has something
 * only he can see, and the two specialists each change something the team needs.
 */
public class RoleWorkTest {

    /** The guide, the manual and the hands each get real information in every module. */
    @Test
    public void everyRoleHasWorkInEveryModule() {
        for (String id : ModuleFactory.ALL) {
            Module module = ModuleFactory.create(id);
            module.generate(new Random(20261228L), 4);

            Module.ViewSpec deaf = module.deafView();
            boolean deafHasSomething = !deaf.chips.isEmpty() || !deaf.word.isEmpty()
                    || !deaf.lines.isEmpty() || !deaf.headline.isEmpty();
            assertTrue(id + ": the guide must see something to describe", deafHasSomething);

            List<String> manual = module.manualLines(ModuleManual.maxLines(GameOptions.HARD));
            assertFalse(id + ": the manual must have something to read", manual.isEmpty());

            Module.ViewSpec blind = module.blindView();
            // The big button is one control that is either tapped or held, so one is enough.
            assertTrue(id + ": the hands need something to act on", blind.controls >= 1);
            assertTrue(id + ": the hands need a real control", Module.KIND_TAP.equals(blind.controlKind)
                    || Module.KIND_HOLD.equals(blind.controlKind)
                    || Module.KIND_TOGGLE.equals(blind.controlKind));
            assertTrue(id + ": the hands must not be shown colours", blind.chips.isEmpty());
        }
    }

    /** The hands never get the answer written on their screen. */
    @Test
    public void theHandsAreNeverToldTheAnswer() {
        for (String id : ModuleFactory.ALL) {
            Module module = ModuleFactory.create(id);
            module.generate(new Random(7), 4);
            Module.ViewSpec blind = module.blindView();
            String text = blind.headline + " " + blind.word + " " + blind.lines;
            assertFalse(id + " tells the hands the answer", text.contains("الحل"));
            for (Module.Chip chip : blind.chips) {
                String label = chip.label == null ? "" : chip.label;
                assertFalse(id + " names a colour on the hands' screen", label.contains("أحمر"));
                assertFalse(id + " names a colour on the hands' screen", label.contains("أزرق"));
                assertFalse(id + " names a colour on the hands' screen", label.contains("أصفر"));
            }
        }
    }

    /** The two specialists change something the judge uses. */
    @Test
    public void theSpecialistsChangeTheAnswer() {
        // The hourkeeper decides the yellow button.
        boolean found = false;
        for (long seed = 0; seed < 80 && !found; seed++) {
            BigButtonModule probe = new BigButtonModule();
            probe.generate(new Random(seed), 3);
            if (!"أصفر".equals(probe.colorName())) {
                continue;
            }
            found = true;
            assertEquals(3, probe.ruleUsed());
        }
        assertTrue("the yellow button must show up", found);

        // The electrician's number changes the wire rule list.
        assertEquals(0, Wires.startRule(true, false));
        assertEquals(3, Wires.startRule(true, true));
        assertEquals(0, Wires.startRule(false, true));
    }

    private static void assertEquals(int expected, int actual) {
        org.junit.Assert.assertEquals(expected, actual);
    }
}
