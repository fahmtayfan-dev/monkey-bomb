package com.zeyad.monkeybomb;

import java.util.ArrayList;
import java.util.List;

/**
 * Whose turn it is in Pass & Play. Plain Java so the whole turn machine can be
 * tested without a phone.
 *
 * <p>The phone visits every player once per stage: everybody opens his own screen,
 * reads it, presses «خلصت», and the phone is locked until the next player opens his.
 * The blind player comes last and keeps the phone while the bomb is being worked on.</p>
 */
public final class TurnQueue {

    public static final class Turn {
        public final int player;
        public final String role;

        Turn(int player, String role) {
            this.player = player;
            this.role = role;
        }
    }

    private final List<Turn> turns = new ArrayList<>();
    private int index;

    public void build(int playerCount, int stage, int offset, int[] manualRoles) {
        build(playerCount, stage, offset, manualRoles, 0, false);
    }

    public void build(int playerCount, int stage, int offset, int[] manualRoles, int blindRotation) {
        build(playerCount, stage, offset, manualRoles, blindRotation, false);
    }

    /**
     * @param blindRotation which member of the blind team starts executing, so a
     *                      stage with several blind players spreads the modules
     *                      between them instead of always the first one.
     * @param saboteur      true when the sixth player is the saboteur instead of a
     *                      second mute.
     */
    public void build(int playerCount, int stage, int offset, int[] manualRoles,
                      int blindRotation, boolean saboteur) {
        turns.clear();
        for (String role : Roles.TURN_ORDER) {
            for (int i = 0; i < playerCount; i++) {
                String seatRole = roleOf(i, stage, offset, manualRoles, playerCount, saboteur);
                if (role.equals(seatRole)) {
                    turns.add(new Turn(i, seatRole));
                }
            }
        }
        List<Turn> blind = new ArrayList<>();
        for (int i = 0; i < playerCount; i++) {
            String seatRole = roleOf(i, stage, offset, manualRoles, playerCount, saboteur);
            if (Roles.BLIND.equals(seatRole)) {
                blind.add(new Turn(i, seatRole));
            }
        }
        if (!blind.isEmpty()) {
            int shift = Math.floorMod(blindRotation, blind.size());
            for (int i = 0; i < blind.size(); i++) {
                turns.add(blind.get((i + shift) % blind.size()));
            }
        }
        if (turns.isEmpty()) {
            // Never stall: worst case the three core roles are handed out in roster order.
            for (int i = 0; i < playerCount; i++) {
                turns.add(new Turn(i, Roles.ALL[i % Roles.ALL.length]));
            }
        }
        index = 0;
    }

    public static String roleOf(int playerIndex, int stage, int offset, int[] manualRoles,
                                int players, boolean saboteur) {
        // A hand written role table only exists for the three-player game.
        if (manualRoles != null && players <= 3 && playerIndex < manualRoles.length) {
            int position = Math.floorMod(manualRoles[playerIndex] + (stage - 1), Roles.ALL.length);
            return Roles.ALL[position];
        }
        return RoleTeams.roleOf(players, playerIndex, stage, offset, saboteur);
    }

    public static String roleOf(int playerIndex, int stage, int offset, int[] manualRoles) {
        return roleOf(playerIndex, stage, offset, manualRoles, 3, false);
    }

    public boolean isEmpty() {
        return turns.isEmpty();
    }

    public int size() {
        return turns.size();
    }

    public int index() {
        return index;
    }

    public Turn current() {
        if (turns.isEmpty()) {
            return null;
        }
        return turns.get(Math.min(index, turns.size() - 1));
    }

    /** Next turn. After the blind team's last turn it wraps to the first blind turn. */
    public Turn advance() {
        if (turns.isEmpty()) {
            return null;
        }
        index++;
        if (index >= turns.size()) {
            index = firstBlindIndex();
        }
        return current();
    }

    /** The turn that comes next, without moving the queue. */
    public Turn peekNext() {
        if (turns.isEmpty()) {
            return null;
        }
        int next = index + 1;
        if (next >= turns.size()) {
            next = firstBlindIndex();
        }
        return turns.get(next);
    }

    /** Back to the first turn (the information phase), without restarting the stage. */
    public Turn backToInfo() {
        if (turns.isEmpty()) {
            return null;
        }
        index = 0;
        return current();
    }

    public int firstBlindIndex() {
        for (int i = 0; i < turns.size(); i++) {
            if (Roles.BLIND.equals(turns.get(i).role)) {
                return i;
            }
        }
        return 0;
    }

    /** Next blind member, so every executor takes actions and nobody sits out. */
    public Turn advanceBlind() {
        if (turns.isEmpty()) {
            return null;
        }
        Turn now = current();
        for (int step = 1; step <= turns.size(); step++) {
            int candidate = (index + step) % turns.size();
            if (Roles.BLIND.equals(turns.get(candidate).role)) {
                if (now != null && turns.get(candidate).player == now.player) {
                    // the same person is the only executor: no pointless handoff
                    return current();
                }
                index = candidate;
                return current();
            }
        }
        return current();
    }

    public boolean isBlindTurn() {
        Turn turn = current();
        return turn != null && Roles.BLIND.equals(turn.role);
    }

    /** Jumps the queue to a player's own turn, so he can open it again whenever he wants. */
    public Turn openFor(int player) {
        for (int i = 0; i < turns.size(); i++) {
            if (turns.get(i).player == player) {
                index = i;
                return turns.get(i);
            }
        }
        return current();
    }

    public List<Turn> turns() {
        return turns;
    }
}
