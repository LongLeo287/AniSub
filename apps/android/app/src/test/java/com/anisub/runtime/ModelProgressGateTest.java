package com.anisub.runtime;

import org.junit.Test;
import static org.junit.Assert.*;

/** Bounded admission for asynchronous model-progress samples. */
public class ModelProgressGateTest {
    @Test public void tokenExhaustionFailsClosedInsteadOfWrapping() {
        assertEquals(1, ModelProgressGate.advanceToken(0));
        assertEquals(Long.MAX_VALUE, ModelProgressGate.advanceToken(Long.MAX_VALUE - 1));
        assertEquals(0, ModelProgressGate.advanceToken(Long.MAX_VALUE));
    }

    @Test public void admitsOnlyOneSampleUntilTheCurrentOneFinishes() {
        ModelProgressGate gate = new ModelProgressGate();

        long first = gate.tryStart(7);
        assertTrue(first > 0);
        assertEquals(0, gate.tryStart(7));
        assertFalse(gate.finish(7, first + 1));
        assertTrue(gate.finish(7, first));
        assertTrue(gate.tryStart(7) > first);
    }

    @Test public void invalidationRejectsLateCompletionWithoutTouchingNewGeneration() {
        ModelProgressGate gate = new ModelProgressGate();

        long old = gate.tryStart(1);
        gate.invalidate();
        assertFalse(gate.finish(1, old));

        long current = gate.tryStart(2);
        assertTrue(current > old);
        assertFalse(gate.finish(1, old));
        assertEquals(0, gate.tryStart(2));
        assertTrue(gate.finish(2, current));
    }
}
