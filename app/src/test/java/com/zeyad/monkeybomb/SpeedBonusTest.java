package com.zeyad.monkeybomb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The speed bonus, the round lengths and the boss stages. */
public class SpeedBonusTest {

    @Test
    public void aModuleSolvedInLessThanHalfItsTimeEarnsTheBonus() {
        long allotted = SpeedBonus.allottedMs(300, 3);
        assertEquals(100_000L, allotted);
        assertTrue(SpeedBonus.earned(30_000, allotted));
        assertFalse("exactly half is not fast enough", SpeedBonus.earned(allotted / 2, allotted));
        assertFalse(SpeedBonus.earned(allotted, allotted));
        assertFalse(SpeedBonus.earned(0, allotted));
    }

    @Test
    public void roundLengthsAreNinetyFiveAndTen() {
        assertEquals(90, StageTime.secondsFor(StageTime.QUICK, 3));
        assertEquals(90, StageTime.secondsFor(StageTime.QUICK, 7));
        assertEquals(300, StageTime.secondsFor(StageTime.NORMAL, 3));
        assertEquals(420, StageTime.secondsFor(StageTime.NORMAL, 7));
        assertEquals(600, StageTime.secondsFor(StageTime.MARATHON, 4));
    }

    @Test
    public void everyFifthCampaignStageIsABoss() {
        for (int stage = 1; stage <= Campaign.STAGES; stage++) {
            StagePlan plan = Campaign.campaign(stage);
            assertEquals("stage " + stage, stage % 5 == 0, plan.boss);
            if (plan.boss) {
                assertTrue("a boss needs three modules", plan.modules.size() >= 3);
                assertTrue("a boss is never easier than its stage",
                        plan.difficulty >= Campaign.campaign(Math.max(1, stage - 1)).difficulty - 1);
            }
        }
    }

    @Test
    public void endlessAndCustomAreNotBossStages() {
        StagePlan custom = Campaign.custom(1, java.util.Arrays.asList(Module.ID_WIRES), 5, 3, 3);
        assertFalse(custom.boss);
        StagePlan endless = Campaign.endless(5, new java.util.Random(3));
        assertFalse(endless.boss);
    }
}
