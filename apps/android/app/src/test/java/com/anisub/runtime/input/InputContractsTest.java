package com.anisub.runtime.input;

import org.junit.Test;

import static org.junit.Assert.*;

public class InputContractsTest {
    @Test public void frameAdmissionRequiresConsentAndAuthorizedProducer() {
        InputContracts.Request request = InputContracts.Request.frame("session", 7L, 1000L,
                new InputContracts.Frame(640, 360, 128, true));
        assertEquals(InputContracts.Decision.ACCEPT, InputContracts.admit(request, 7L, true));
        assertEquals(InputContracts.Decision.REJECTED, InputContracts.admit(request, 7L, false));
        assertEquals(InputContracts.Decision.REJECTED, InputContracts.admit(
                InputContracts.Request.frame("session", 7L, 1000L,
                        new InputContracts.Frame(640, 360, 128, false)), 7L, true));
    }

    @Test public void frameFixtureIsBoundedAndDoesNotExposePayloadInToString() {
        InputContracts.Frame frame = new InputContracts.Frame(640, 360, 128, true);
        assertTrue(InputContracts.validFrame(frame));
        assertFalse(InputContracts.validFrame(new InputContracts.Frame(
                InputContracts.MAX_FRAME_WIDTH + 1, 360, 128, true)));
        assertFalse(InputContracts.validFrame(new InputContracts.Frame(
                640, 360, InputContracts.MAX_FRAME_BYTES + 1, true)));
        assertFalse(frame.toString().contains("payload"));
        assertFalse(frame.toString().contains("[0, 0"));
        assertTrue(frame.toString().contains("bytes=128"));
    }

    @Test public void asrAdmissionRejectsUnboundedOrInvalidAudio() {
        InputContracts.Request request = InputContracts.Request.audio("session", 4L, 2000L,
                new InputContracts.Audio(16000, 1, 2000, 32000, true));
        assertEquals(InputContracts.Decision.ACCEPT, InputContracts.admit(request, 4L, true));
        assertFalse(InputContracts.validAudio(new InputContracts.Audio(0, 1, 2000, 32000, true)));
        assertFalse(InputContracts.validAudio(new InputContracts.Audio(16000, 3, 2000, 96000, true)));
        assertFalse(InputContracts.validAudio(new InputContracts.Audio(
                16000, 1, InputContracts.MAX_AUDIO_MS + 1, 32000, true)));
        assertFalse(InputContracts.validAudio(new InputContracts.Audio(
                16000, 1, 2000, InputContracts.MAX_AUDIO_BYTES + 1, true)));
    }

    @Test public void staleGenerationAndMalformedRecognitionAreRejected() {
        InputContracts.Request request = InputContracts.Request.audio("session", 4L, 2000L,
                new InputContracts.Audio(16000, 1, 2000, 32000, true));
        assertEquals(InputContracts.Decision.STALE, InputContracts.admit(request, 5L, true));
        InputContracts.Result valid = new InputContracts.Result(
                "cue", "Hello", 2000L, 3500L, 0.9f, 4L);
        assertTrue(InputContracts.validResult(valid));
        assertTrue(InputContracts.validResult(valid, 4L));
        assertFalse(InputContracts.validResult(valid, 5L));
        assertFalse(InputContracts.validResult(new InputContracts.Result(
                "cue", "", 2000L, 3500L, 0.9f, 4L)));
        assertFalse(InputContracts.validResult(new InputContracts.Result(
                "cue", "Hello", 3500L, 2000L, 0.9f, 4L)));
        assertFalse(InputContracts.validResult(new InputContracts.Result(
                "cue", "Hello", 2000L, 3500L, 1.1f, 4L)));
        StringBuilder tooLong = new StringBuilder();
        for (int i = 0; i <= InputContracts.MAX_RESULT_TEXT_UNITS; i++) tooLong.append('x');
        assertFalse(InputContracts.validResult(new InputContracts.Result(
                "cue", tooLong.toString(), 0L, 1L, 0.5f, 4L)));
    }
}
