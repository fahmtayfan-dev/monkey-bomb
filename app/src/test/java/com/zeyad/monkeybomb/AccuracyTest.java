package com.zeyad.monkeybomb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

/** Accuracy per player, the best player of a stage, and the speeding clock. */
public class AccuracyTest {

    @Test
    public void accuracyIsTheShareOfRightActions() {
        assertEquals(100, Accuracy.percent(5, 0));
        assertEquals(80, Accuracy.percent(5, 1));
        assertEquals(0, Accuracy.percent(3, 3));
        assertEquals(0, Accuracy.percent(0, 0));
        assertEquals(0, Accuracy.percent(2, 9));
        assertTrue(Accuracy.line("زياد", 5, 1).contains("80%"));
        assertTrue(Accuracy.line("زياد", 5, 1).contains("4 صح من 5"));
    }

    @Test
    public void theBestPlayerIsTheMostAccurateWithActions() {
        List<String> names = Arrays.asList("أ", "ب", "ج");
        List<int[]> numbers = Arrays.asList(new int[]{10, 1}, new int[]{4, 0}, new int[]{0, 0});
        assertEquals("ب", Accuracy.best(names, numbers));
        assertNull(Accuracy.best(Arrays.asList("أ"), Arrays.asList(new int[]{0, 0})));
    }

    @Test
    public void theClockDoublesOnlyAfterHalfTheModules() {
        assertEquals(1, Speed.tickCost(true, 1, 0));
        assertEquals(1, Speed.tickCost(true, 3, 0));
        assertEquals(1, Speed.tickCost(true, 3, 1));
        assertEquals(2, Speed.tickCost(true, 3, 2));
        assertEquals(1, Speed.tickCost(false, 3, 2));
    }
}
