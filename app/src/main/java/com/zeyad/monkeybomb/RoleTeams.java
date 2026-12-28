package com.zeyad.monkeybomb;

import java.util.ArrayList;
import java.util.List;

/**
 * Spreads 3 to 7 players over their roles, one role each, and rotates them stage by
 * stage so nobody keeps the same job twice in a row.
 */
public final class RoleTeams {

    private RoleTeams() {
    }

    /** Role of a player index for a stage. Each stage shifts everybody one role over. */
    public static String roleOf(int players, int playerIndex, int stage, int offset, boolean saboteur) {
        return Roles.forSeat(players, playerIndex, stage, offset, saboteur);
    }

    public static String roleOf(int playerIndex, int stage, int offset) {
        return roleOf(3, playerIndex, stage, offset, false);
    }

    public static int nextOffset(int current, int players) {
        return (current + 1) % Roles.rolesFor(players, true).length;
    }

    public static int nextOffset(int current) {
        return nextOffset(current, 3);
    }

    /** Players holding one role, in roster order. */
    public static List<Integer> team(String role, int players, int stage, int offset, boolean saboteur) {
        List<Integer> team = new ArrayList<>();
        for (int i = 0; i < players; i++) {
            if (roleOf(players, i, stage, offset, saboteur).equals(role)) {
                team.add(i);
            }
        }
        return team;
    }

    /** True when the distribution really changes, so nobody keeps the same role twice in a row. */
    public static boolean changesForEveryone(int players, int stage, int oldOffset, int newOffset, boolean saboteur) {
        for (int i = 0; i < players; i++) {
            if (roleOf(players, i, stage, oldOffset, saboteur)
                    .equals(roleOf(players, i, stage + 1, newOffset, saboteur))) {
                return false;
            }
        }
        return true;
    }
}
