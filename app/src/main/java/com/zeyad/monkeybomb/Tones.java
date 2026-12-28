package com.zeyad.monkeybomb;

/**
 * Every sound the game makes, synthesised in code. No audio files, no libraries:
 * a few envelopes and tones are enough for clicks, snips and a proper explosion.
 */
public final class Tones {

    public static final int RATE = 22050;

    public enum Kind {
        UI, CUT, SWITCH, SYMBOL, MEMORY, SUCCESS, MODULE, WRONG, EXPLOSION, WIN, TICK, TICK_FAST
    }

    private Tones() {
    }

    /** 16-bit mono PCM for one sound. */
    public static short[] build(Kind kind) {
        switch (kind) {
            case CUT:
                return mix(noise(0.18, 900, 0.55), sine(0.18, 1400, 0.25, 0.9));
            case SWITCH:
                return concat(click(0.045, 1800, 0.5), silence(0.02), click(0.04, 1200, 0.45));
            case SYMBOL:
                return sweep(0.12, 880, 1320, 0.4);
            case MEMORY:
                return sine(0.14, 620, 0.35, 0.7);
            case SUCCESS:
                return concat(sine(0.09, 523, 0.4, 0.8), sine(0.09, 659, 0.4, 0.8),
                        sine(0.14, 784, 0.45, 0.9));
            case MODULE:
                return concat(sine(0.1, 659, 0.4, 0.9), sine(0.1, 784, 0.4, 0.9),
                        sine(0.18, 988, 0.45, 1.0));
            case WRONG:
                return sweep(0.26, 320, 150, 0.5);
            case EXPLOSION:
                return mix(noise(0.75, 220, 0.85), sine(0.75, 60, 0.5, 0.4));
            case WIN:
                return concat(sine(0.12, 523, 0.45, 0.9), sine(0.12, 659, 0.45, 0.9),
                        sine(0.12, 784, 0.5, 0.9), sine(0.3, 1046, 0.55, 1.0));
            case TICK:
                return click(0.03, 1500, 0.35);
            case TICK_FAST:
                return click(0.025, 1900, 0.45);
            case UI:
            default:
                return click(0.035, 1000, 0.3);
        }
    }

    public static int samples(Kind kind) {
        return build(kind).length;
    }

    private static short[] silence(double seconds) {
        return new short[(int) (seconds * RATE)];
    }

    private static short[] click(double seconds, double hz, double amp) {
        int n = Math.max(1, (int) (seconds * RATE));
        short[] out = new short[n];
        for (int i = 0; i < n; i++) {
            double t = i / (double) RATE;
            double env = Math.exp(-18 * t);
            out[i] = (short) (Math.sin(2 * Math.PI * hz * t) * env * amp * Short.MAX_VALUE);
        }
        return out;
    }

    private static short[] sine(double seconds, double hz, double amp, double decay) {
        int n = Math.max(1, (int) (seconds * RATE));
        short[] out = new short[n];
        for (int i = 0; i < n; i++) {
            double t = i / (double) RATE;
            double env = Math.exp(-decay * 6 * t);
            out[i] = (short) (Math.sin(2 * Math.PI * hz * t) * env * amp * Short.MAX_VALUE);
        }
        return out;
    }

    private static short[] sweep(double seconds, double from, double to, double amp) {
        int n = Math.max(1, (int) (seconds * RATE));
        short[] out = new short[n];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / (double) n;
            double hz = from + (to - from) * t;
            phase += 2 * Math.PI * hz / RATE;
            double env = Math.exp(-3 * t);
            out[i] = (short) (Math.sin(phase) * env * amp * Short.MAX_VALUE);
        }
        return out;
    }

    private static short[] noise(double seconds, double lowPassHz, double amp) {
        int n = Math.max(1, (int) (seconds * RATE));
        short[] out = new short[n];
        java.util.Random random = new java.util.Random(7);
        double last = 0;
        double alpha = Math.min(1.0, 2 * Math.PI * lowPassHz / RATE);
        for (int i = 0; i < n; i++) {
            double t = i / (double) n;
            double white = random.nextDouble() * 2 - 1;
            last = last + alpha * (white - last);
            double env = Math.exp(-4.5 * t);
            out[i] = (short) (last * env * amp * Short.MAX_VALUE);
        }
        return out;
    }

    private static short[] concat(short[]... parts) {
        int total = 0;
        for (short[] part : parts) {
            total += part.length;
        }
        short[] out = new short[total];
        int at = 0;
        for (short[] part : parts) {
            System.arraycopy(part, 0, out, at, part.length);
            at += part.length;
        }
        return out;
    }

    private static short[] mix(short[] a, short[] b) {
        int n = Math.max(a.length, b.length);
        short[] out = new short[n];
        for (int i = 0; i < n; i++) {
            int value = (i < a.length ? a[i] : 0) + (i < b.length ? b[i] : 0);
            out[i] = (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, value));
        }
        return out;
    }
}
