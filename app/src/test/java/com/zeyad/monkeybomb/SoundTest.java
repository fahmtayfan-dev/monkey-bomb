package com.zeyad.monkeybomb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The generated sounds and the clock rhythm. */
public class SoundTest {

    @Test
    public void everySoundIsGeneratedAndNotSilent() {
        for (Tones.Kind kind : Tones.Kind.values()) {
            short[] pcm = Tones.build(kind);
            assertTrue(kind + " is empty", pcm.length > 0);
            int peak = 0;
            for (short sample : pcm) {
                peak = Math.max(peak, Math.abs(sample));
            }
            assertTrue(kind + " is silent", peak > 500);
        }
    }

    @Test
    public void theExplosionIsTheLongestSound() {
        int explosion = Tones.samples(Tones.Kind.EXPLOSION);
        int click = Tones.samples(Tones.Kind.UI);
        assertTrue(explosion > click * 5);
    }

    @Test
    public void theClockTicksEveryFiveSecondsThenEverySecond() {
        assertTrue(ClockTicks.shouldTick(120));
        assertFalse(ClockTicks.shouldTick(119));
        assertTrue(ClockTicks.shouldTick(60));
        assertTrue(ClockTicks.shouldTick(59));
        assertFalse(ClockTicks.shouldTick(0));
        assertEquals(5, ClockTicks.gapSeconds(120));
        assertEquals(1, ClockTicks.gapSeconds(45));
    }

    @Test
    public void theLastThirtySecondsTickFaster() {
        assertFalse(ClockTicks.fast(31));
        assertTrue(ClockTicks.fast(30));
        assertTrue(ClockTicks.fast(1));
        assertFalse(ClockTicks.fast(0));
    }

    @Test
    public void theCampaignStartsEasyAndGetsHard() {
        StagePlan first = Campaign.campaign(1);
        assertEquals(1, first.modules.size());
        assertEquals(1, first.difficulty);
        assertEquals(180, first.timerSeconds);

        StagePlan last = Campaign.campaign(30);
        assertTrue("the last stage must have more modules", last.modules.size() >= 3);
        assertTrue("the last stage must be harder", last.difficulty >= 7);

        for (int stage = 1; stage <= Campaign.STAGES; stage++) {
            StagePlan plan = Campaign.campaign(stage);
            assertTrue("stage " + stage + " has no module", !plan.modules.isEmpty());
            assertTrue("stage " + stage + " has no time", plan.timerSeconds >= 120);
            assertTrue("stage " + stage + " is too long", plan.timerSeconds <= 300);
            assertTrue("stage " + stage + " difficulty out of range",
                    plan.difficulty >= 1 && plan.difficulty <= 8);
        }
    }
}
