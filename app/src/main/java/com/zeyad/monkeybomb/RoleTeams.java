package com.zeyad.monkeybomb;

import java.util.ArrayList;
import java.util.List;

/**
 * Spreads 3 to 6 players over the three roles, as evenly as possible, and
 * rotates them stage by stage so everybody plays every role.
 */
public final class RoleTeams {

    private RoleTeams() {
    }

    /** Role of a player index for a stage. Each stage shifts everybody one role over. */
    public static String roleOf(int playerIndex, int stage, int offset) {
        return Roles.ALL[Math.floorMod(playerIndex + offset + (stage - 1), Roles.ALL.length)];
    }

    public static int nextOffset(int current) {
        return (current + 1) % Roles.ALL.length;
    }

    /** Players holding one role, in roster order. */
    public static List<Integer> team(String role, int players, int stage, int offset) {
        List<Integer> team = new ArrayList<>();
        for (int i = 0; i < players; i++) {
            if (roleOf(i, stage, offset).equals(role)) {
                team.add(i);
            }
        }
        return team;
    }

    /** True when the distribution really changes, so nobody keeps the same role twice in a row. */
    public static boolean changesForEveryone(int players, int stage, int oldOffset, int newOffset) {
        for (int i = 0; i < players; i++) {
            if (roleOf(i, stage, oldOffset).equals(roleOf(i, stage + 1, newOffset))) {
                return false;
            }
        }
        return true;
    }
}
