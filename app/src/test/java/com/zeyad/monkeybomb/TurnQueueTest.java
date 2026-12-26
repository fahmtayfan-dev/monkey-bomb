package com.zeyad.monkeybomb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

/**
 * The Pass & Play turn machine, run without a phone: every handoff has to land
 * on a real player, the information phase always comes first, and a stage can
 * always be walked to its end.
 */
public class TurnQueueTest {

    @Test
    public void thePhoneGoesToTheThreeCoreRolesOnly() {
        for (int players = 3; players <= 7; players++) {
            for (int offset = 0; offset < players; offset++) {
                TurnQueue queue = new TurnQueue();
                queue.build(players, 1, offset, null, 0, true);
                assertEquals("players=" + players, 3, queue.size());
                Set<String> roles = new HashSet<>();
                Set<Integer> seats = new HashSet<>();
                for (TurnQueue.Turn turn : queue.turns()) {
                    assertTrue("specialist " + turn.role + " must not hold the phone",
                            Roles.isCore(turn.role));
                    roles.add(turn.role);
                    seats.add(turn.player);
                }
                assertEquals(3, roles.size());
                assertEquals(3, seats.size());
            }
        }
    }

    /** The specialists are exactly the players who never hold the phone. */
    @Test
    public void specialistsUseThePeekInsteadOfATurn() {
        for (int players = 3; players <= 7; players++) {
            TurnQueue queue = new TurnQueue();
            queue.build(players, 1, 0, null, 0, true);
            Set<Integer> onPhone = new HashSet<>();
            for (TurnQueue.Turn turn : queue.turns()) {
                onPhone.add(turn.player);
            }
            int specialists = 0;
            for (int seat = 0; seat < players; seat++) {
                String role = Roles.forSeat(players, seat, 1, 0, true);
                if (Roles.isCore(role)) {
                    assertTrue("core role " + role + " must get a turn", onPhone.contains(seat));
                } else {
                    specialists++;
                    assertFalse("specialist " + role + " must not get a turn", onPhone.contains(seat));
                }
            }
            assertEquals(players - 3, specialists);
        }
    }

    @Test
    public void informationPhaseComesFirstAndBlindTurnIsAlwaysReachable() {
        for (int players = 3; players <= 7; players++) {
            for (int offset = 0; offset < 3; offset++) {
                TurnQueue queue = new TurnQueue();
                queue.build(players, 1, offset, null);
                assertEquals(Roles.DEAF, queue.current().role);
                int guard = 0;
                while (!queue.isBlindTurn() && guard++ < 20) {
                    queue.advance();
                }
                assertTrue("a blind turn must be reachable", queue.isBlindTurn());
                assertEquals(Roles.DEAF, queue.backToInfo().role);
            }
        }
    }

    /** Twelve handoffs in a row: never a null turn, never an empty queue. */
    @Test
    public void handoffsNeverStall() {
        for (int players = 3; players <= 7; players++) {
            TurnQueue queue = new TurnQueue();
            queue.build(players, 1, 0, null);
            for (int i = 0; i < 12; i++) {
                TurnQueue.Turn turn = queue.advance();
                assertNotNull(turn);
                assertNotNull(turn.role);
                assertTrue(turn.player >= 0 && turn.player < players);
                assertFalse(queue.isEmpty());
            }
        }
    }

    /** A whole stage of three modules: rebuild on every module, walk to the blind team each time. */
    @Test
    public void threeModuleStageRunsToTheEnd() {
        for (int players = 3; players <= 7; players++) {
            TurnQueue queue = new TurnQueue();
            int handoffs = 0;
            for (int module = 0; module < 3; module++) {
                queue.build(players, 1, 0, null);
                int guard = 0;
                while (!queue.isBlindTurn() && guard++ < players + 2) {
                    queue.advance();
                    handoffs++;
                }
                assertTrue(queue.isBlindTurn());
                // the blind player acts, the module is solved, and the next module starts at the info phase
                queue.advance();
                handoffs++;
            }
            assertTrue("stage finished with a sane number of handoffs", handoffs < players * 3 * 3);
        }
    }

    /** Manual assignment is respected, and the queue still covers everybody. */
    @Test
    public void manualRolesAreRespected() {
        // A hand written table only exists for the three-player game.
        int players = 3;
        int[] manual = {0, 1, 2};
        TurnQueue queue = new TurnQueue();
        queue.build(players, 1, 0, manual);
        assertEquals(players, queue.size());
        for (TurnQueue.Turn turn : queue.turns()) {
            assertEquals(Roles.ALL[manual[turn.player]], turn.role);
        }
        Set<String> roles = new HashSet<>();
        for (TurnQueue.Turn turn : queue.turns()) {
            roles.add(turn.role);
        }
        assertEquals(3, roles.size());
    }

    /** From four players on nobody shares a role, so the table is ignored. */
    @Test
    public void biggerGroupsNeverShareARole() {
        int players = 5;
        int[] manual = {0, 0, 1, 2, 2};
        TurnQueue queue = new TurnQueue();
        queue.build(players, 1, 0, manual);
        assertEquals(3, queue.size());
        Set<String> roles = new HashSet<>();
        for (TurnQueue.Turn turn : queue.turns()) {
            assertTrue("duplicate role " + turn.role, roles.add(turn.role));
            assertTrue(Roles.isCore(turn.role));
        }
        assertEquals(3, roles.size());
    }

    /** An empty roster can never produce an empty queue. */
    @Test
    public void emptyBuildStillProducesTurns() {
        TurnQueue queue = new TurnQueue();
        queue.build(3, 1, 0, null);
        assertFalse(queue.isEmpty());
        assertNotNull(queue.current());
    }
}
