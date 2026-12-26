package com.zeyad.monkeybomb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The hourkeeper and the electrician really decide the answer, they are not decoration. */
public class RolesMatterTest {

    private static JSONObject tap() {
        JSONObject a = new JSONObject();
        try {
            a.put(Protocol.K_TYPE, Protocol.ACTION);
            a.put(Protocol.K_KIND, Module.KIND_TAP);
        } catch (Exception ignored) {
        }
        return a;
    }

    private static JSONObject hold(long ms) {
        JSONObject a = new JSONObject();
        try {
            a.put(Protocol.K_TYPE, Protocol.ACTION);
            a.put(Protocol.K_KIND, Module.KIND_HOLD);
            a.put(Protocol.K_DURATION, ms);
        } catch (Exception ignored) {
        }
        return a;
    }

    @Test
    public void theHourkeeperDecidesTheYellowButton() {
        boolean found = false;
        for (long seed = 0; seed < 60 && !found; seed++) {
            BigButtonModule probe = new BigButtonModule();
            probe.generate(new Random(seed), 3);
            if (!"أصفر".equals(probe.colorName())) {
                continue;
            }
            found = true;
            BigButtonModule even = new BigButtonModule();
            even.generate(new Random(seed), 3);
            even.setClockParity(true);
            assertEquals("even clock: the button must be held", Module.CORRECT, even.apply(hold(4000)));

            BigButtonModule odd = new BigButtonModule();
            odd.generate(new Random(seed), 3);
            odd.setClockParity(false);
            assertEquals("odd clock: the button must be tapped", Module.CORRECT, odd.apply(tap()));
        }
        assertTrue("a yellow button must show up in 60 draws", found);
    }

    @Test
    public void theElectricianChangesTheWiresAnswer() {
        List<Wires.Wire> wires = new ArrayList<>();
        wires.add(Wires.create(Wires.Color.DARK_RED));
        wires.add(Wires.create(Wires.Color.DARK_RED));
        wires.add(Wires.create(Wires.Color.LIGHT_BLUE));
        wires.add(Wires.create(Wires.Color.WHITE));
        assertEquals(2, Wires.correctIndex(wires, Wires.startRule(false, false)));
        assertEquals("an even number skips the first three rules", 3,
                Wires.correctIndex(wires, Wires.startRule(true, true)));
        assertEquals("an odd number keeps the normal list", 2,
                Wires.correctIndex(wires, Wires.startRule(true, false)));
    }

    @Test
    public void theManualExplainsTheTwistOnlyWhenHePlays() {
        WiresModule plain = new WiresModule();
        plain.generate(new Random(8), 3);
        String without = String.join(" | ", plain.muteView().lines);
        assertFalse(without.contains("الكهربجي معانا"));

        WiresModule with = new WiresModule();
        with.generate(new Random(8), 3);
        with.setElectrician(true, true);
        String text = String.join(" | ", with.muteView().lines);
        assertTrue(text.contains("الكهربجي معانا"));
        assertTrue(text.contains("القاعدة ٤"));
    }

    @Test
    public void theBigButtonManualAsksTheHourkeeper() {
        BigButtonModule module = new BigButtonModule();
        module.generate(new Random(2), 3);
        String manual = String.join(" | ", module.muteView().lines);
        assertTrue("the manual must send the team to the hourkeeper", manual.contains("الساعاتي"));
    }
}
