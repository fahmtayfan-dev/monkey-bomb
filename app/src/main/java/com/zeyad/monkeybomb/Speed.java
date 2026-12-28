package com.zeyad.monkeybomb;

/** How fast the clock runs: normal, then double once half the modules are done. */
public final class Speed {

    private Speed() {
    }

    public static int tickCost(boolean accelerating, int modules, int active) {
        if (!accelerating || modules < 2) {
            return 1;
        }
        int half = Math.max(1, (modules + 1) / 2);
        return active >= half ? 2 : 1;
    }
}
