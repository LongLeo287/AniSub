package com.anisub.runtime.input;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class HardSubtitleSessionTest {
    @Test public void localContextIsBoundedAndAdvancesWhilePlaying() {
        HardSubtitleSession session = HardSubtitleSession.start(10_000L, 7L);
        MediaProjectionSubtitleProducer.FrameContext context = session.context();

        assertTrue(session.sessionId().startsWith("hardsub-local-"));
        assertTrue(session.sessionId().length() <= SubtitleInputPipeline.MAX_SESSION_UNITS);
        assertEquals(0L, context.generation);
        assertEquals(0L, context.mediaPositionMs);
        assertTrue(context.playing);
        assertEquals(2_500L, context.mediaPositionAt(12_500L));
    }

    @Test public void sequenceMakesLocalSessionsDistinct() {
        HardSubtitleSession first = HardSubtitleSession.start(10_000L, 1L);
        HardSubtitleSession second = HardSubtitleSession.start(10_000L, 2L);

        assertTrue(!first.sessionId().equals(second.sessionId()));
    }
}
