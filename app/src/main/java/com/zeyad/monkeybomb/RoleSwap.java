package com.zeyad.monkeybomb;

/**
 * Halfway through a stage two roles quietly change places. Nobody is told:
 * the team has to notice it from the handoff screens.
 */
public final class RoleSwap {

    private RoleSwap() {
    }

    public static int seatOf(String role, int players, int stage, int offset, boolean saboteur) {
        for (int seat = 0; seat < players; seat++) {
            if (role.equals(Roles.forSeat(players, seat, stage, offset, saboteur))) {
                return seat;
            }
        }
        return -1;
    }

    /** The two seats that change places: the deaf player and the mute player. */
    public static int[] pair(int players, int stage, int offset, boolean saboteur) {
        int deaf = seatOf(Roles.DEAF, players, stage, offset, saboteur);
        int mute = seatOf(Roles.MUTE, players, stage, offset, saboteur);
        if (deaf < 0 || mute < 0 || deaf == mute) {
            return null;
        }
        return new int[]{deaf, mute};
    }

    /** The role a seat really holds, once the swap is taken into account. */
    public static String roleAt(int seat, int players, int stage, int offset, boolean saboteur, int[] swap) {
        String base = Roles.forSeat(players, seat, stage, offset, saboteur);
        if (swap == null || swap.length < 2) {
            return base;
        }
        if (seat == swap[0]) {
            return Roles.forSeat(players, swap[1], stage, offset, saboteur);
        }
        if (seat == swap[1]) {
            return Roles.forSeat(players, swap[0], stage, offset, saboteur);
        }
        return base;
    }
}
