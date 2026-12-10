package com.anisub.runtime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;

/** Event wire fields are bounded before they leave AniSubService. */
public final class ServiceEventPayloadTest {
    @Test public void closeEventCarriesOnlySessionIdentity() throws Exception {
        JSONObject event = ServiceEventPayload.close("s1", 4);
        assertEquals("CLOSE", event.getString("type"));
        assertEquals(1, event.getInt("major"));
        assertEquals("s1", event.getString("session"));
        assertEquals(4, event.getInt("revision"));
        assertFalse(event.has("cueId"));
        assertFalse(event.has("text"));
    }

    @Test public void startedCarriesTheOriginalBoundedCueText() throws Exception {
        JSONObject event = ServiceEventPayload.speech("STARTED", "s1", 4, "cue-1", "Xin chào", null);
        assertEquals("STARTED", event.getString("type"));
        assertEquals("Xin chào", event.getString("text"));
        assertTrue(event.toString().length() <= 16_384);
    }

    @Test public void terminalEventsDoNotRepeatSubtitleText() throws Exception {
        JSONObject event = ServiceEventPayload.speech("FINISHED", "s1", 4, "cue-1", "must-not-leak", null);
        assertFalse(event.has("text"));
    }

    @Test public void externalSpeechEventCanExplicitlyOmitOwnerOnlyText() throws Exception {
        JSONObject event = ServiceEventPayload.speech("STARTED", "s1", 4, "cue-1", "owner-only", null, false);
        assertFalse(event.has("text"));
    }

    @Test public void startedTextIsCappedWithoutBreakingTheWireLimit() throws Exception {
        StringBuilder longText = new StringBuilder();
        for (int i = 0; i < 2_000; i++) longText.append('x');
        JSONObject event = ServiceEventPayload.speech("STARTED", "s1", 4, "cue-1", longText.toString(), null);
        assertEquals(500, event.getString("text").length());
        assertTrue(event.toString().length() <= 16_384);
    }

    @Test public void ownerStartedMayCarryASecondBoundedSpokenLine() throws Exception {
        JSONObject event = ServiceEventPayload.speech("STARTED", "s1", 4, "cue-1",
                "Hello", null, true, "Xin chào");
        assertEquals("Hello", event.getString("text"));
        assertEquals("Xin chào", event.getString("spokenText"));
    }

    @Test public void externalStartedNeverCarriesTheOwnerOnlySpokenLine() throws Exception {
        JSONObject event = ServiceEventPayload.speech("STARTED", "s1", 4, "cue-1",
                "Hello", null, false, "Xin chào");
        assertFalse(event.has("spokenText"));
    }
}
