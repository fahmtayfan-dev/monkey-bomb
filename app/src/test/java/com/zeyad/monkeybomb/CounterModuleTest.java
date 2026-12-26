package com.zeyad.monkeybomb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;

import java.util.Random;

/** العدّاد: the right number of presses solves it, anything else is a mistake. */
public class CounterModuleTest {

    private static JSONObject tap(int index) {
        JSONObject a = new JSONObject();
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

    @Test
    public void theExactNumberOfPressesThenConfirmSolvesIt() {
        CounterModule module = new CounterModule();
        module.generate(new Random(11), 2);
        int target = module.target();
        assertTrue(target >= 3 && target <= 9);
        for (int i = 0; i < target; i++) {
            assertEquals(Module.CORRECT, module.apply(tap(0)));
        }
        assertEquals(Module.CORRECT, module.apply(tap(1)));
        assertTrue(module.isSolved());
    }

    @Test
    public void theWrongCountIsAMistakeAndResets() {
        CounterModule module = new CounterModule();
        module.generate(new Random(5), 2);
        int target = module.target();
        for (int i = 0; i < target - 1; i++) {
            module.apply(tap(0));
        }
        assertEquals(Module.WRONG, module.apply(tap(1)));
        assertFalse(module.isSolved());
        assertEquals("دوس 0 من " + target, module.progress());
    }

    @Test
    public void pressingFarTooManyIsAMistakeOnItsOwn() {
        CounterModule module = new CounterModule();
        module.generate(new Random(3), 1);
        int target = module.target();
        for (int i = 0; i < target + 2; i++) {
            module.apply(tap(0));
        }
        assertEquals(Module.WRONG, module.apply(tap(0)));
    }

    @Test
    public void theBlindPlayerNeverSeesTheNumber() {
        CounterModule module = new CounterModule();
        module.generate(new Random(7), 3);
        Module.ViewSpec blind = module.blindView();
        assertEquals(2, blind.controls);
        assertTrue(blind.chips.isEmpty());
        assertTrue(blind.word == null || blind.word.isEmpty());
        for (String line : blind.lines) {
            assertFalse("the number leaked to the blind player", line.contains(String.valueOf(module.target())));
        }
        // the manual gives the sum, not the answer
        String manual = String.join(" | ", module.muteView().lines);
        assertTrue(manual.contains("اللمبات"));
        assertTrue(manual.contains("×"));
        assertTrue(module.target() == Math.max(3, Math.min(9, module.lamps() * 2 - module.reds())));
    }

    @Test
    public void theFactoryKnowsTheNewModule() {
        assertTrue(ModuleFactory.ALL.contains(Module.ID_COUNTER));
        assertEquals(Module.ID_COUNTER, ModuleFactory.create(Module.ID_COUNTER).id());
        assertEquals("العدّاد", ModuleFactory.arabicName(Module.ID_COUNTER));
    }
}
