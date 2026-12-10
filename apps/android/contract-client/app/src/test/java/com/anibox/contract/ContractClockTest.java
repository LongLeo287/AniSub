package com.anibox.contract;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Behavior tests for the isolated client's synthetic media-clock handshake. */
public class ContractClockTest {
    @Test public void holdFreezesAndResumeKeepsMediaPosition() {
        ContractClock clock = new ContractClock();
        clock.play(0, 1_000L);
        assertEquals(1_500L, clock.positionAt(2_500L));
        assertTrue(clock.beginHold("s", 1L, "c", 2_500L));
        assertEquals(1_500L, clock.positionAt(9_000L));
        assertFalse(clock.resumeIfMatching("s", 2L, "c", 10_000L));
        assertFalse(clock.resumeIfMatching("other", 1L, "c", 10_000L));
        assertTrue(clock.resumeIfMatching("s", 1L, "c", 10_000L));
        assertEquals(2_500L, clock.positionAt(11_000L));
    }

    @Test public void staleReadyCannotResumeAReplacementHold() {
        ContractClock clock = new ContractClock();
        clock.play(0, 0L);
        assertTrue(clock.beginHold("s", 1L, "old", 100L));
        assertTrue(clock.resumeIfMatching("s", 1L, "old", 200L));
        assertTrue(clock.beginHold("s", 2L, "new", 300L));
        assertFalse(clock.resumeIfMatching("s", 1L, "old", 400L));
        assertTrue(clock.isHolding());
    }

    @Test public void positionsAreClampedToProtocolBound() {
        ContractClock clock = new ContractClock();
        clock.play(1_000_000_000_001L, 0L);
        assertEquals(1_000_000_000_000L, clock.positionAt(0L));
    }
}
