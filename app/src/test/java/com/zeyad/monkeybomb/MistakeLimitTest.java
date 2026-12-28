package com.zeyad.monkeybomb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Random;

/** The mistake limit comes from the module itself, never from a fixed number. */
public class MistakeLimitTest {

    @Test
    public void theLimitComesFromTheChoices() {
        assertEquals("one choice still allows one mistake", 1, MistakeLimit.forModule(1));
        assertEquals(1, MistakeLimit.forModule(2));
        assertEquals(2, MistakeLimit.forModule(3));
        assertEquals(2, MistakeLimit.forModule(5));
        assertEquals(2, MistakeLimit.forModule(6));
        assertEquals("never more than two for one module", 2, MistakeLimit.forModule(9));
    }

    @Test
    public void theBombNeverAllowsMoreThanThree() {
        assertEquals(3, MistakeLimit.bombBudget(30, 0));
        assertEquals(3, MistakeLimit.bombBudget(3, 0));
        assertEquals(1, MistakeLimit.bombBudget(0, 0));
        assertEquals("the group can cap it lower", 2, MistakeLimit.bombBudget(30, 2));
        assertEquals("and never higher than three", 3, MistakeLimit.bombBudget(30, 9));
    }

    @Test
    public void everyModuleReportsARealNumberOfChoices() {
        for (String id : ModuleFactory.ALL) {
            Module module = ModuleFactory.create(id);
            module.generate(new Random(1), 3);
            int choices = module.choices();
            assertTrue(id + " reports " + choices + " choices", choices >= 2);
            int limit = MistakeLimit.forModule(choices);
            assertTrue(id + " allows " + limit, limit >= 1 && limit <= MistakeLimit.PER_MODULE_CAP);
        }
    }

    @Test
    public void theWiresGiveMoreRoomThanTheBigButton() {
        WiresModule wires = new WiresModule();
        wires.generate(new Random(4), 3);
        BigButtonModule button = new BigButtonModule();
        button.generate(new Random(4), 3);
        assertTrue("wires: " + wires.choices() + " button: " + button.choices(),
                wires.choices() > button.choices());
        assertEquals(2, MistakeLimit.forModule(wires.choices()));
        assertEquals(1, MistakeLimit.forModule(button.choices()));
    }

    @Test
    public void theNumbersReadRightInArabic() {
        assertEquals("مفيش", MistakeLimit.label(0));
        assertEquals("غلطة واحدة", MistakeLimit.label(1));
        assertEquals("غلطتين", MistakeLimit.label(2));
        assertEquals("3 غلطات", MistakeLimit.label(3));
    }
}
