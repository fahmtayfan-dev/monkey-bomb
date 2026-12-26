package com.zeyad.monkeybomb;

import java.util.ArrayList;
import java.util.List;

/**
 * Whose turn it is in Pass & Play. Plain Java so the whole turn machine can be
 * tested without a phone: the information turns come first, the blind player keeps
 * executing, and the queue can never end up empty.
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
     * @param saboteur      true when the seventh player is the saboteur instead of
     *                      the witness.
     */
    public void build(int playerCount, int stage, int offset, int[] manualRoles,
                      int blindRotation, boolean saboteur) {
        turns.clear();
        List<Turn> blind = new ArrayList<>();
        for (String role : Roles.rolesFor(playerCount, saboteur)) {
            // The phone only travels between the three core roles. The specialists
            // (hourkeeper, electrician, keyholder, saboteur, witness) read their own
            // information from «شوف دوري» whenever they want.
            if (!Roles.isCore(role)) {
                continue;
            }
            for (int i = 0; i < playerCount; i++) {
                if (!role.equals(roleOf(i, stage, offset, manualRoles, playerCount, saboteur))) {
                    continue;
                }
                if (Roles.BLIND.equals(role)) {
                    blind.add(new Turn(i, role));
                } else {
                    turns.add(new Turn(i, role));
                }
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

    public List<Turn> turns() {
        return turns;
    }
}
