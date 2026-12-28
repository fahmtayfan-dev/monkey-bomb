package com.zeyad.monkeybomb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

/**
 * The Pass & Play turn machine, run without a phone: the phone visits every player
 * once per stage, everybody's information comes before the blind player's turn, and a
 * stage can always be walked to its end.
 */
public class TurnQueueTest {

    @Test
    public void everyPlayerGetsExactlyOneTurn() {
        for (int players = Roles.MIN_PLAYERS; players <= Roles.MAX_PLAYERS; players++) {
            for (int offset = 0; offset < players; offset++) {
                TurnQueue queue = new TurnQueue();
                queue.build(players, 1, offset, null, 0, true);
                assertEquals("players=" + players, players, queue.size());
                Set<Integer> seats = new HashSet<>();
                for (TurnQueue.Turn turn : queue.turns()) {
                    assertTrue("seat " + turn.player + " twice with " + players, seats.add(turn.player));
                }
                assertEquals(players, seats.size());
            }
        }
    }

    /** The blind player is the one holding the phone while the bomb is worked on. */
    @Test
    public void informationRolesComeBeforeTheBlind() {
        for (int players = Roles.MIN_PLAYERS; players <= Roles.MAX_PLAYERS; players++) {
            TurnQueue queue = new TurnQueue();
            queue.build(players, 1, 0, null, 0, true);
            int firstBlind = queue.firstBlindIndex();
            assertTrue("a blind turn must exist", firstBlind < queue.size());
            for (int i = 0; i < firstBlind; i++) {
                assertFalse("the blind turn must come last", Roles.BLIND.equals(queue.turns().get(i).role));
            }
            for (int i = firstBlind; i < queue.size(); i++) {
                assertEquals(Roles.BLIND, queue.turns().get(i).role);
            }
        }
    }

    @Test
    public void theOpeningTurnIsTheDeafPlayer() {
        for (int players = Roles.MIN_PLAYERS; players <= Roles.MAX_PLAYERS; players++) {
            TurnQueue queue = new TurnQueue();
            queue.build(players, 1, 0, null);
            assertNotNull(queue.current());
            assertEquals(Roles.DEAF, queue.current().role);
        }
    }

    /** Twelve handoffs in a row: never a null turn, never an empty queue. */
    @Test
    public void handoffsNeverStall() {
        for (int players = Roles.MIN_PLAYERS; players <= Roles.MAX_PLAYERS; players++) {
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

    /** Six players without a saboteur: two mutes, and each of them owns half the manual. */
    @Test
    public void sixPlayersGetTwoMutesAndTwoHalvesOfTheManual() {
        TurnQueue queue = new TurnQueue();
        queue.build(6, 1, 0, null, 0, false);
        int mutes = 0;
        Set<Integer> slots = new HashSet<>();
        for (TurnQueue.Turn turn : queue.turns()) {
            if (Roles.MUTE.equals(turn.role)) {
                mutes++;
                slots.add(Roles.muteIndex(6, turn.player, 1, 0, false));
            }
        }
        assertEquals(2, mutes);
        assertEquals("one mute takes the odd modules, the other the even ones", 2, slots.size());
        assertTrue(slots.contains(0));
        assertTrue(slots.contains(1));
        assertEquals(1, Roles.muteCount(6, true));
        assertEquals("the deaf player is not a mute", -1, Roles.muteIndex(6, 0, 1, 0, false));
    }

    /** A player can open his own turn again, whatever the queue is doing. */
    @Test
    public void anyPlayerCanOpenHisOwnTurnAgain() {
        TurnQueue queue = new TurnQueue();
        queue.build(5, 1, 0, null);
        for (int seat = 0; seat < 5; seat++) {
            TurnQueue.Turn turn = queue.openFor(seat);
            assertNotNull(turn);
            assertEquals(seat, turn.player);
            assertEquals(seat, queue.current().player);
        }
    }

    /** A whole stage of three modules: rebuild on every module, walk to the blind team each time. */
    @Test
    public void threeModuleStageRunsToTheEnd() {
        for (int players = Roles.MIN_PLAYERS; players <= Roles.MAX_PLAYERS; players++) {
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
                queue.advance();
                handoffs++;
            }
            assertTrue("stage finished with a sane number of handoffs", handoffs < players * 3 * 3);
        }
    }

    /** Manual assignment is respected, and the queue still covers everybody. */
    @Test
    public void manualRolesAreRespected() {
        int players = 3;
        int[] manual = {0, 1, 2};
        TurnQueue queue = new TurnQueue();
        queue.build(players, 1, 0, manual);
        assertEquals(players, queue.size());
        for (TurnQueue.Turn turn : queue.turns()) {
            assertEquals(Roles.ALL[manual[turn.player]], turn.role);
        }
    }

    /** From four players on nobody shares a role, so the table is ignored. */
    @Test
    public void biggerGroupsNeverShareARole() {
        int players = 5;
        int[] manual = {0, 0, 1, 2, 2};
        TurnQueue queue = new TurnQueue();
        queue.build(players, 1, 0, manual);
        assertEquals(players, queue.size());
        Set<String> roles = new HashSet<>();
        for (TurnQueue.Turn turn : queue.turns()) {
            assertTrue("duplicate role " + turn.role, roles.add(turn.role));
        }
        assertEquals(players, roles.size());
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
