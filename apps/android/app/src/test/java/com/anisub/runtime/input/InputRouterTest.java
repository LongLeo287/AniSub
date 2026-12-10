package com.anisub.runtime.input;

import org.junit.Test;

import static org.junit.Assert.*;

public class InputRouterTest {
    @Test public void directTextAlwaysWinsOverOptionalRecognition() {
        InputRouter.Decision decision = InputRouter.select(new InputRouter.Availability(
                true, true, true, true, true));
        assertEquals(InputRouter.Source.DIRECT_TEXT, decision.source);
        assertEquals(InputRouter.Reason.DIRECT_TEXT_AVAILABLE, decision.reason);
    }

    @Test public void authorizedOcrIsTheFirstFallback() {
        InputRouter.Decision decision = InputRouter.select(new InputRouter.Availability(
                false, true, true, true, true));
        assertEquals(InputRouter.Source.OCR, decision.source);
        assertEquals(InputRouter.Reason.OCR_FALLBACK, decision.reason);
    }

    @Test public void asrIsUsedOnlyWhenTextAndOcrAreUnavailable() {
        InputRouter.Decision decision = InputRouter.select(new InputRouter.Availability(
                false, false, false, true, true));
        assertEquals(InputRouter.Source.ASR, decision.source);
        assertEquals(InputRouter.Reason.ASR_FALLBACK, decision.reason);
    }

    @Test public void unavailableOrUnauthorizedSourcesFailClosed() {
        InputRouter.Decision decision = InputRouter.select(new InputRouter.Availability(
                false, true, false, true, false));
        assertEquals(InputRouter.Source.NONE, decision.source);
        assertEquals(InputRouter.Reason.NO_AUTHORIZED_SOURCE, decision.reason);
        assertEquals(InputRouter.Source.NONE, InputRouter.select(null).source);
    }
}
