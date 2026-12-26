package com.zeyad.monkeybomb;

/**
 * The two secrets of a round: the electrician's number and the keyholder's lock code.
 * Both come from the round seed, so a replay of the same puzzle keeps them.
 */
public final class RoundSecrets {

    private final int number;
    private final String code;

    private RoundSecrets(int number, String code) {
        this.number = number;
        this.code = code;
    }

    public static RoundSecrets fromSeed(long seed) {
        long s = Math.abs(seed);
        int number = 3 + (int) (s % 7);
        int a = (int) ((s / 7) % 10);
        int b = (int) ((s / 70) % 10);
        int c = (int) ((s / 700) % 10);
        return new RoundSecrets(number, "" + a + b + c);
    }

    /** Rebuilds the secrets a client phone was told over the wire. */
    public static RoundSecrets of(int number, String code) {
        int n = Math.max(3, Math.min(9, number));
        String c = code == null || code.isEmpty() ? "000" : code;
        return new RoundSecrets(n, c);
    }

    /** The electrician's number. */
    public int number() {
        return number;
    }

    public boolean even() {
        return number % 2 == 0;
    }

    public String parityWord() {
        return even() ? "زوجي" : "فردي";
    }

    /** The three digits the blind player has to type before the bomb opens. */
    public String code() {
        return code;
    }

    public boolean matchesCode(String entered) {
        return entered != null && entered.trim().equals(code);
    }
}
