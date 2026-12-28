package com.zeyad.monkeybomb;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The wire module. The host generates the wires and judges every cut;
 * the deaf player only ever sees the colours, the blind player only the slots.
 */
public final class Wires {

    public enum Color { RED, DARK_RED, BLUE, LIGHT_BLUE, YELLOW, WHITE }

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
     * The one wire that must be cut, as a 0 based index. The rules are a priority
     * list: the first one that matches wins, and several of them usually match.
     * 1. more than one dark red -> the last light blue
     * 2. the last wire is yellow -> the first red
     * 3. more than two blues (light and dark together) -> the last dark blue
     * 4. no white at all -> the second wire
     * 5. exactly one red and exactly one yellow -> the yellow
     * 6. otherwise -> the last wire
     */
    /** Where the rule list starts: the electrician's even number skips the first three. */
    public static int startRule(boolean electricianPresent, boolean even) {
        return electricianPresent && even ? 3 : 0;
    }

    public static int correctIndex(List<Wire> wires) {
        return correctIndex(wires, 0);
    }

    public static int correctIndex(List<Wire> wires, int startRule) {
        int size = wires.size();
        if (size == 0) {
            return -1;
        }
        if (startRule <= 0 && count(wires, Color.DARK_RED) > 1) {
            int last = lastIndexOf(wires, Color.LIGHT_BLUE);
            if (last >= 0) {
                return last;
            }
        }
        if (startRule <= 1 && wires.get(size - 1).color == Color.YELLOW) {
            int firstRed = firstIndexOf(wires, Color.RED);
            if (firstRed >= 0) {
                return firstRed;
            }
        }
        if (startRule <= 2 && count(wires, Color.BLUE) + count(wires, Color.LIGHT_BLUE) > 2) {
            int lastDark = lastIndexOf(wires, Color.BLUE);
            if (lastDark >= 0) {
                return lastDark;
            }
        }
        if (count(wires, Color.WHITE) == 0) {
            return Math.min(1, size - 1);
        }
        if (count(wires, Color.RED) == 1 && count(wires, Color.YELLOW) == 1) {
            return lastIndexOf(wires, Color.YELLOW);
        }
        return size - 1;
    }

    /**
     * Which rule of the list decided the answer, as 1..6, so the manual can put that
     * rule first on the page. Never disagrees with {@link #correctIndex}.
     */
    public static int ruleUsed(List<Wire> wires, int startRule) {
        int size = wires.size();
        if (size == 0) {
            return 6;
        }
        if (startRule <= 0 && count(wires, Color.DARK_RED) > 1
                && lastIndexOf(wires, Color.LIGHT_BLUE) >= 0) {
            return 1;
        }
        if (startRule <= 1 && wires.get(size - 1).color == Color.YELLOW
                && firstIndexOf(wires, Color.RED) >= 0) {
            return 2;
        }
        if (startRule <= 2 && count(wires, Color.BLUE) + count(wires, Color.LIGHT_BLUE) > 2
                && lastIndexOf(wires, Color.BLUE) >= 0) {
            return 3;
        }
        if (count(wires, Color.WHITE) == 0) {
            return 4;
        }
        if (count(wires, Color.RED) == 1 && count(wires, Color.YELLOW) == 1) {
            return 5;
        }
        return 6;
    }

    /** How many rules of the list match this layout: more than one means real thinking. */
    public static int applicableRules(List<Wire> wires) {
        if (wires.isEmpty()) {
            return 0;
        }
        int n = 0;
        if (count(wires, Color.DARK_RED) > 1 && lastIndexOf(wires, Color.LIGHT_BLUE) >= 0) {
            n++;
        }
        if (wires.get(wires.size() - 1).color == Color.YELLOW && firstIndexOf(wires, Color.RED) >= 0) {
            n++;
        }
        if (count(wires, Color.BLUE) + count(wires, Color.LIGHT_BLUE) > 2) {
            n++;
        }
        if (count(wires, Color.WHITE) == 0) {
            n++;
        }
        if (count(wires, Color.RED) == 1 && count(wires, Color.YELLOW) == 1) {
            n++;
        }
        n++; // the fallback rule always matches
        return n;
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

    private static int firstIndexOf(List<Wire> wires, Color color) {
        for (int i = 0; i < wires.size(); i++) {
            if (wires.get(i).color == color) {
                return i;
            }
        }
        return -1;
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
            case DARK_RED:
                return "أحمر غامق";
            case BLUE:
                return "أزرق";
            case LIGHT_BLUE:
                return "أزرق فاتح";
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
            case DARK_RED:
                return 0xFF8E1B1B;
            case BLUE:
                return 0xFF2F6FED;
            case LIGHT_BLUE:
                return 0xFF8FC7FF;
            case YELLOW:
                return 0xFFFFC400;
            default:
                return 0xFFF1F1F1;
        }
    }
}
