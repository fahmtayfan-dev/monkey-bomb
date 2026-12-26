package com.zeyad.monkeybomb;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The clock only runs while the blind player is working on the bomb. */
public class ClockGateTest {

    @Test
    public void theClockWaitsDuringRolesAndInformation() {
        for (int players = 3; players <= 7; players++) {
            for (int seat = 0; seat < players; seat++) {
                String role = Roles.forSeat(players, seat, 1, 0, true);
                if (Roles.BLIND.equals(role)) {
                    assertTrue("the blind player's turn runs the clock",
                            ClockGate.shouldRun(role, false));
                } else {
                    assertFalse("information turns are free: " + role,
                            ClockGate.shouldRun(role, false));
                }
            }
        }
    }

    @Test
    public void theCoverScreenIsAlwaysFree() {
        assertFalse(ClockGate.shouldRun(Roles.BLIND, true));
        assertFalse(ClockGate.shouldRun(Roles.DEAF, true));
        assertFalse(ClockGate.shouldRun(null, false));
    }

    @Test
    public void peekingAtYourRoleNeverCostsTime() {
        // «شوف دوري» is its own screen, so the clock is paused there by the same rule.
        assertFalse(ClockGate.shouldRun(Roles.HOUR, true));
        assertFalse(ClockGate.shouldRun(Roles.KEY, true));
    }
}
