package com.zeyad.monkeybomb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The clock of a Pass & Play stage follows the size of the group. */
public class StageTimeTest {

    @Test
    public void threePlayersGetFiveMinutes() {
        assertEquals(300, StageTime.secondsFor(3));
    }

    @Test
    public void fourAndFiveGetSixMinutes() {
        assertEquals(360, StageTime.secondsFor(4));
        assertEquals(360, StageTime.secondsFor(5));
    }

    @Test
    public void sixAndSevenGetSevenMinutes() {
        assertEquals(420, StageTime.secondsFor(6));
        assertEquals(420, StageTime.secondsFor(7));
    }

    @Test
    public void morePlayersNeverMeanLessTime() {
        int last = 0;
        for (int players = 3; players <= 7; players++) {
            int seconds = StageTime.secondsFor(players);
            assertTrue("players=" + players, seconds >= last);
            last = seconds;
        }
    }
}
