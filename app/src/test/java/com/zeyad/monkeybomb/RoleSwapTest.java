package com.zeyad.monkeybomb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The quiet swap halfway through a stage. */
public class RoleSwapTest {

    @Test
    public void theDeafAndMuteSeatsChangePlaces() {
        for (int players = Roles.MIN_PLAYERS; players <= Roles.MAX_PLAYERS; players++) {
            for (int stage = 1; stage <= 6; stage++) {
                int[] pair = RoleSwap.pair(players, stage, 0, true);
                assertNotNull("players=" + players + " stage=" + stage, pair);
                assertEquals(2, pair.length);
                assertTrue(pair[0] != pair[1]);
                assertEquals(Roles.MUTE, RoleSwap.roleAt(pair[0], players, stage, 0, true, pair));
                assertEquals(Roles.DEAF, RoleSwap.roleAt(pair[1], players, stage, 0, true, pair));
            }
        }
    }

    @Test
    public void nobodyElseChangesRole() {
        int players = 5;
        int[] pair = RoleSwap.pair(players, 2, 0, true);
        for (int seat = 0; seat < players; seat++) {
            String base = Roles.forSeat(players, seat, 2, 0, true);
            String after = RoleSwap.roleAt(seat, players, 2, 0, true, pair);
            if (seat == pair[0] || seat == pair[1]) {
                assertTrue("the swapped seats must change", !base.equals(after));
            } else {
                assertEquals("seat " + seat + " must keep its role", base, after);
            }
        }
    }

    @Test
    public void withoutASwapNothingChanges() {
        for (int seat = 0; seat < 6; seat++) {
            assertEquals(Roles.forSeat(6, seat, 3, 0, true),
                    RoleSwap.roleAt(seat, 6, 3, 0, true, null));
        }
        assertNull(RoleSwap.pair(1, 1, 0, true));
    }

    @Test
    public void theSwapStillKeepsOneRoleEach() {
        for (int players = Roles.MIN_PLAYERS; players <= Roles.MAX_PLAYERS; players++) {
            int[] pair = RoleSwap.pair(players, 1, 0, true);
            java.util.Set<String> roles = new java.util.HashSet<>();
            for (int seat = 0; seat < players; seat++) {
                assertTrue("duplicate after swap", roles.add(
                        RoleSwap.roleAt(seat, players, 1, 0, true, pair)));
            }
            assertEquals(players, roles.size());
        }
    }
}
