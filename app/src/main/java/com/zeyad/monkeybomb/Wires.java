package com.zeyad.monkeybomb;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The wire module. The host generates the wires and judges every cut;
 * the deaf player only ever sees the colours, the blind player only the slots.
 */
public final class Wires {

    public enum Color { RED, BLUE, YELLOW, WHITE }

    public static final int MIN_WIRES = 3;
    public static final int MAX_WIRES = 6;

    public static final class Wire {
        public final Color color;
        public boolean cut;

        Wire(Color color) {
            this.color = color;
        }
    }

    private Wires() {
    }

    /** Creates one wire of the given colour (used when a phone rebuilds what the host sent). */
    public static Wire create(Color color) {
        return new Wire(color);
    }

    /** Builds a random layout of {@code count} wires (clamped to 3..6). */
    public static List<Wire> generate(int count, Random random) {
        int n = Math.max(MIN_WIRES, Math.min(MAX_WIRES, count));
        Color[] palette = Color.values();
        List<Wire> wires = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            wires.add(new Wire(palette[random.nextInt(palette.length)]));
        }
        return wires;
    }

    /**
     * The one wire that must be cut, as a 0 based index. Rules are checked in order:
     * 1. no red at all -> the second wire
     * 2. more than one blue -> the last blue wire
     * 3. the last wire is yellow -> the first wire
     * 4. otherwise -> the last wire
     */
    public static int correctIndex(List<Wire> wires) {
        int size = wires.size();
        if (size == 0) {
            return -1;
        }
        if (count(wires, Color.RED) == 0) {
            return Math.min(1, size - 1);
        }
        if (count(wires, Color.BLUE) > 1) {
            return lastIndexOf(wires, Color.BLUE);
        }
        if (wires.get(size - 1).color == Color.YELLOW) {
            return 0;
        }
        return size - 1;
    }

    public static int count(List<Wire> wires, Color color) {
        int n = 0;
        for (Wire w : wires) {
            if (w.color == color) {
                n++;
            }
        }
        return n;
    }

    private static int lastIndexOf(List<Wire> wires, Color color) {
        for (int i = wires.size() - 1; i >= 0; i--) {
            if (wires.get(i).color == color) {
                return i;
            }
        }
        return -1;
    }

    /** Wire colour as the Arabic label used in the manual. */
    public static String arabicName(Color color) {
        switch (color) {
            case RED:
                return "أحمر";
            case BLUE:
                return "أزرق";
            case YELLOW:
                return "أصفر";
            default:
                return "أبيض";
        }
    }

    /** ARGB used to draw the wire on the deaf player's screen. */
    public static int argb(Color color) {
        switch (color) {
            case RED:
                return 0xFFE03131;
            case BLUE:
                return 0xFF2F6FED;
            case YELLOW:
                return 0xFFFFC400;
            default:
                return 0xFFF1F1F1;
        }
    }
}
