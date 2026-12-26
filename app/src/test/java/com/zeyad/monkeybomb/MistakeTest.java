package com.zeyad.monkeybomb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** A mistake costs five seconds off the clock and five seconds of silence. */
public class MistakeTest {

    @Test
    public void aMistakeTakesFiveSecondsOffTheClock() {
        assertEquals(295, Mistake.afterPenalty(300));
        assertEquals(5, Mistake.afterPenalty(10));
        assertEquals(0, Mistake.afterPenalty(3));
        assertEquals(0, Mistake.afterPenalty(0));
    }

    @Test
    public void silenceLastsFiveSecondsAndNeverGoesNegative() {
        long now = 1_000_000L;
        long until = Mistake.silenceUntil(now);
        assertEquals(5, Mistake.silenceLeft(now, until));
        assertEquals(3, Mistake.silenceLeft(now + 2000, until));
        assertEquals(0, Mistake.silenceLeft(now + 5000, until));
        assertEquals(0, Mistake.silenceLeft(now + 9000, until));
    }

    @Test
    public void threeMistakesCostFifteenSeconds() {
        int left = 100;
        for (int i = 0; i < 3; i++) {
            left = Mistake.afterPenalty(left);
        }
        assertEquals(85, left);
        assertTrue(Mistake.PENALTY_SECONDS == 5 && Mistake.SILENCE_SECONDS == 5);
    }
}
