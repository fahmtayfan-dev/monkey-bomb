package com.zeyad.monkeybomb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 3 to 7 players: one role each, nobody keeps a role twice, and each role sees only its own data. */
public class RolesTest {

    @Test
    public void everyPlayerGetsHisOwnRole() {
        for (int players = 3; players <= 7; players++) {
            for (int offset = 0; offset < players; offset++) {
                for (int stage = 1; stage <= players + 2; stage++) {
                    Set<String> seen = new HashSet<>();
                    for (int seat = 0; seat < players; seat++) {
                        String role = Roles.forSeat(players, seat, stage, offset, true);
                        assertNotNull(role);
                        assertTrue("duplicate role " + role + " with " + players + " players",
                                seen.add(role));
                    }
                    assertEquals(players, seen.size());
                }
            }
        }
    }

    @Test
    public void nobodyKeepsTheSameRoleTwiceInARow() {
        for (int players = 3; players <= 7; players++) {
            for (int stage = 1; stage <= 12; stage++) {
                for (int seat = 0; seat < players; seat++) {
                    String now = Roles.forSeat(players, seat, stage, 0, true);
                    String next = Roles.forSeat(players, seat, stage + 1, 1, true);
                    assertFalse("seat " + seat + " keeps " + now + " with " + players + " players",
                            now.equals(next));
                }
            }
        }
    }

    @Test
    public void theSeventhPlayerIsTheWitnessWhenTheSaboteurIsOff() {
        assertEquals(Roles.SABOT, Roles.rolesFor(7, true)[6]);
        assertEquals(Roles.WITNESS, Roles.rolesFor(7, false)[6]);
        assertEquals(Roles.KEY, Roles.rolesFor(6, true)[5]);
        assertEquals(Roles.ELEC, Roles.rolesFor(5, true)[4]);
        assertEquals(Roles.HOUR, Roles.rolesFor(4, true)[3]);
        assertEquals(3, Roles.rolesFor(3, true).length);
    }

    @Test
    public void onlyTheRightRoleSeesEachSecret() {
        for (int players = 3; players <= 7; players++) {
            for (int seat = 0; seat < players; seat++) {
                String role = Roles.forSeat(players, seat, 1, 0, true);
                assertEquals(role, Roles.BLIND.equals(role), Roles.canTouch(role));
                assertEquals(role, Roles.DEAF.equals(role), Roles.seesColors(role));
                assertEquals(role, Roles.MUTE.equals(role), Roles.seesManual(role));
                assertEquals(role, Roles.KEY.equals(role), Roles.seesCode(role));
                assertEquals(role, Roles.ELEC.equals(role), Roles.seesParity(role));
                assertEquals(role, Roles.WITNESS.equals(role), Roles.seesMistake(role));
                boolean timer = players < 4 || Roles.HOUR.equals(role);
                assertEquals(role + "/" + players, timer, Roles.seesTimer(role, players));
            }
        }
    }

    @Test
    public void eachRoleGetsItsOwnInformationAndNothingElse() {
        RoundSecrets secrets = RoundSecrets.fromSeed(123456789L);
        String number = String.valueOf(secrets.number());
        List<String> hour = RoleInfo.lines(Roles.HOUR, 5, 125, 1, 3, secrets, "قص السلك الغلط");
        List<String> elec = RoleInfo.lines(Roles.ELEC, 5, 125, 1, 3, secrets, "قص السلك الغلط");
        List<String> key = RoleInfo.lines(Roles.KEY, 6, 125, 1, 3, secrets, "قص السلك الغلط");
        List<String> witness = RoleInfo.lines(Roles.WITNESS, 7, 125, 1, 3, secrets, "قص السلك الغلط");
        List<String> saboteur = RoleInfo.lines(Roles.SABOT, 7, 125, 1, 3, secrets, "قص السلك الغلط");

        assertTrue("the hourkeeper must see the clock", joined(hour).contains("02:05"));
        assertFalse("the hourkeeper must not see the code", joined(hour).contains(secrets.code()));
        assertTrue("the electrician must see his number", joined(elec).contains(number));
        assertFalse("the electrician must not see the code", joined(elec).contains(secrets.code()));
        assertTrue("the keyholder must see the code", joined(key).replace(" ", "").contains(secrets.code()));
        assertFalse("the keyholder must not see the number", joined(key).contains("رقمك السرّي"));
        assertTrue("the witness must see the last mistake", joined(witness).contains("قص السلك الغلط"));
        assertFalse("the saboteur must not see the code", joined(saboteur).contains(secrets.code()));
        assertTrue("the saboteur must be told he is the saboteur", joined(saboteur).contains("المخرب"));
    }

    @Test
    public void theRoundSecretsAreStableAndReadable() {
        RoundSecrets a = RoundSecrets.fromSeed(4242L);
        RoundSecrets b = RoundSecrets.fromSeed(4242L);
        assertEquals(a.number(), b.number());
        assertEquals(a.code(), b.code());
        assertTrue(a.number() >= 3 && a.number() <= 9);
        assertEquals(3, a.code().length());
        assertTrue(a.matchesCode(a.code()));
        assertFalse(a.matchesCode("9999"));
        assertEquals(a.number() % 2 == 0, a.even());
    }

    @Test
    public void theVoteNeedsAClearMajority() {
        Vote caught = new Vote(7);
        for (int i = 0; i < 6; i++) {
            if (i != 6) {
                caught.cast(i, 6);
            }
        }
        assertTrue(caught.caught(6));

        Vote split = new Vote(7);
        split.cast(0, 6);
        split.cast(1, 6);
        split.cast(2, 5);
        split.cast(3, 5);
        assertFalse("a tie exposes nobody", split.caught(6));

        Vote wrong = new Vote(7);
        wrong.cast(0, 5);
        wrong.cast(1, 5);
        wrong.cast(2, 4);
        assertFalse(wrong.caught(6));
    }

    @Test
    public void theFirstLapShowsEveryonesRoleThenOnlyTheCoreThreeHoldThePhone() {
        for (int players = 3; players <= 7; players++) {
            // the opening screen gives every player his role, specialists included
            String[] roles = Roles.rolesFor(players, true);
            assertEquals(players, roles.length);
            assertEquals(players, new HashSet<>(java.util.Arrays.asList(roles)).size());

            // after that the phone only travels between the three core roles
            TurnQueue queue = new TurnQueue();
            queue.build(players, 1, 0, null, 0, true);
            assertEquals("players=" + players, 3, queue.size());
            assertEquals(Roles.DEAF, queue.turns().get(0).role);
            assertEquals(Roles.MUTE, queue.turns().get(1).role);
            assertEquals(Roles.BLIND, queue.turns().get(2).role);
            assertEquals(queue.firstBlindIndex(), queue.size() - 1);
            Set<Integer> seats = new HashSet<>();
            for (TurnQueue.Turn turn : queue.turns()) {
                assertTrue("seat " + turn.player + " twice", seats.add(turn.player));
                assertTrue(Roles.isCore(turn.role));
            }
        }
    }

    @Test
    public void everyRoleHasATwoLineExplanation() {
        String[] all = {Roles.DEAF, Roles.MUTE, Roles.BLIND, Roles.HOUR, Roles.ELEC, Roles.KEY,
                Roles.SABOT, Roles.WITNESS};
        Set<String> seen = new HashSet<>();
        for (String role : all) {
            String line = Roles.shortJob(role);
            assertNotNull(line);
            assertFalse("empty explanation for " + role, line.trim().isEmpty());
            assertTrue("too long for " + role, line.length() <= 70);
            assertTrue("duplicate explanation for " + role, seen.add(line));
        }
        assertTrue(Roles.ONE_LINE.contains("٣ غلطات"));
    }

    @Test
    public void theDemoRoundHasOneRuleAndTwoWires() {
        assertEquals(2, DemoRound.labels().length);
        assertTrue(DemoRound.correct(DemoRound.BLUE));
        assertFalse(DemoRound.correct(DemoRound.RED));
        assertTrue(DemoRound.feedback(DemoRound.BLUE).contains("تمام"));
        assertTrue(DemoRound.feedback(DemoRound.RED).contains("تخطي"));
    }

    private static String joined(List<String> lines) {
        StringBuilder b = new StringBuilder();
        for (String line : lines) {
            b.append(line).append('\n');
        }
        return b.toString();
    }
}
