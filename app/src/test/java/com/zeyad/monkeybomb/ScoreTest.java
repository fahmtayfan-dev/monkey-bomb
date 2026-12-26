package com.zeyad.monkeybomb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The points shown on the win screen. */
public class ScoreTest {

    @Test
    public void theScoreAddsUpLikeTheMockup() {
        // 4 modules on stage 12, 47 seconds left, no mistakes, 0 speed points
        assertEquals(4800, Score.base(4, 12));
        assertEquals(47, Score.timeBonus(47));
        assertEquals(50, Score.cleanBonus(0));
        assertEquals(0, Score.cleanBonus(1));
        assertEquals(4897, Score.total(4, 12, 47, 0, 0));
    }

    @Test
    public void speedPointsAreAddedAndNothingGoesNegative() {
        assertEquals(500, Score.total(1, 1, 0, 3, 300));
        assertEquals(0, Score.timeBonus(-5));
        assertTrue(Score.total(1, 1, 0, 0, 0) > 0);
    }
}
