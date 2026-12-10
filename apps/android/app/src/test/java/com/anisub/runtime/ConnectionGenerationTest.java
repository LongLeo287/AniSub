package com.anisub.runtime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Field;
import org.junit.Test;

public final class ConnectionGenerationTest {
    @Test public void advancingInvalidatesOlderReplies() {
        ConnectionGeneration gate = new ConnectionGeneration();
        long first = gate.advance();
        assertTrue(gate.accepts(first));

        long second = gate.advance();
        assertFalse(gate.accepts(first));
        assertTrue(gate.accepts(second));
    }

    @Test public void invalidationMakesThePreviousGenerationStale() {
        ConnectionGeneration gate = new ConnectionGeneration();
        long generation = gate.advance();
        gate.invalidate();
        assertFalse(gate.accepts(generation));
    }

    @Test public void exhaustionFailsClosedWithoutWrappingToOne() throws Exception {
        ConnectionGeneration gate = new ConnectionGeneration();
        Field current = ConnectionGeneration.class.getDeclaredField("current");
        current.setAccessible(true);
        current.setLong(gate, Long.MAX_VALUE);

        assertEquals(0L, gate.advance());
        assertFalse(gate.accepts(Long.MAX_VALUE));
        assertFalse(gate.accepts(1L));
        assertEquals(0L, gate.advance());
    }
}
