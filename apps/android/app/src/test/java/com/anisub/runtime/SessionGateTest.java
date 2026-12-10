package com.anisub.runtime;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SessionGateTest {
    @Test public void openPreflightDoesNotRetireCurrentSessionOrConsumeCandidate() {
        SessionGate gate = new SessionGate();
        assertTrue(gate.accept("OPEN", "current", 0, 1));

        assertTrue(gate.preflightOpen("candidate", 0, 1));
        assertTrue("preflight must leave the current gate entry usable",
                gate.accept("PLAY", "current", 0, 2));
        assertTrue("preflight must not consume the candidate id",
                gate.preflightOpen("candidate", 0, 1));
    }

    @Test public void rejectedOpenPreflightDoesNotMutateCurrentSession() {
        SessionGate gate = new SessionGate();
        assertTrue(gate.accept("OPEN", "current", 0, 1));

        assertFalse(gate.preflightOpen("", 0, 1));
        assertTrue(gate.accept("PLAY", "current", 0, 2));
    }

    @Test public void seekMustAdvanceRevisionBeforeCaptureCanMoveBackward() {
        SessionGate gate = new SessionGate();
        assertTrue(gate.accept("OPEN", "current", 3, 1));
        assertFalse(gate.accept("SEEK", "current", 3, 2));
        assertTrue(gate.accept("SEEK", "current", 4, 3));
    }
}
