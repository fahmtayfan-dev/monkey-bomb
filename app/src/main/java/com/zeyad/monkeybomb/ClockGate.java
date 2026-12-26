package com.zeyad.monkeybomb;

/**
 * When the round clock is allowed to run. Seeing your role, reading the manual and
 * passing the phone are free; the clock only starts when the blind player starts
 * working on the bomb.
 */
public final class ClockGate {

    private ClockGate() {
    }

    public static boolean shouldRun(String role, boolean covering) {
        if (covering || role == null) {
            return false;
        }
        return Roles.BLIND.equals(role);
    }
}
