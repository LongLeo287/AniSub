package com.anisub.runtime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public final class NativeServiceEventDecoderTest {
    @Test public void missingLegacyVoicePackOverridesReadyWithoutExposingCapabilityData() {
        for (String state : new String[]{"MISSING", "missing"}) {
            NativeServiceEventDecoder.Decoded caps = NativeServiceEventDecoder.decode(
                    "{\"type\":\"CAPABILITIES\",\"major\":1,\"state\":\"ready\",\"tts\":true,"
                    + "\"aiEngine\":{\"state\":\"READY\"},\"voicePack\":{\"state\":\"" + state
                    + "\",\"error\":\"private detail\"},\"text\":\"private text\",\"spokenText\":\"private translation\"}");
            assertEquals("MODEL_MISSING", caps.code);
            assertNull(caps.session);
            assertNull(caps.cueId);
            assertNull(caps.text);
            assertNull(caps.spokenText);
        }
        assertEquals("MODEL_MISSING", capabilityCode("\"voicePack\":{\"state\":\"MISSING\"}"));
    }

    @Test public void missingLegacyPackPreservesErrorAndDownloadPrecedence() {
        String missing = "\"voicePack\":{\"state\":\"MISSING\"},";
        for (String error : new String[]{"\"state\":\"unavailable\"", "\"state\":\"engine-unavailable\"",
                "\"aiEngine\":{\"state\":\"FAILED\"}"}) {
            assertEquals("ERROR", capabilityCode(missing + error));
        }
        for (String download : new String[]{"\"aiEngine\":{\"state\":\"DOWNLOADING\"}",
                "\"voices\":{\"en\":{\"state\":\"DOWNLOADING\"}}",
                "\"translate\":{\"models\":{\"en\":\"downloading\"}}"}) {
            assertEquals("DOWNLOADING", capabilityCode(missing + download));
        }
        assertEquals("READY", capabilityCode("\"voicePack\":{\"state\":\"READY\"},\"tts\":true"));
        assertEquals("CONNECTING", capabilityCode("\"voicePack\":{\"state\":\"unknown\"}"));
        assertEquals("READY", capabilityCode("\"tts\":true"));
    }

    @Test public void missingVoiceEntryProjectsModelMissingWhenLegacyStoreStatusIsError() {
        assertEquals("MODEL_MISSING", capabilityCode(
                "\"state\":\"initializing\",\"voicePack\":{\"state\":\"ERROR\"},"
                + "\"voices\":{\"vi\":{\"state\":\"MISSING\"}}"));
    }

    @Test public void capabilitiesProjectVoiceUpdateWithoutForwardingRawPayload() {
        assertEquals("UPDATE_AVAILABLE", capabilityCode(
                "\"state\":\"ready\",\"tts\":true,\"voicePack\":"
                + "{\"state\":\"READY\",\"updateAvailable\":true,\"url\":\"private\"}"));
        assertEquals("UPDATE_AVAILABLE", capabilityCode(
                "\"state\":\"ready\",\"tts\":true,\"voices\":"
                + "{\"en\":{\"state\":\"ready\",\"updateAvailable\":true}}"));
    }

    @Test public void capabilitySafetyStatesOverrideVoiceUpdate() {
        assertEquals("ERROR", capabilityCode(
                "\"state\":\"unavailable\",\"voicePack\":{\"state\":\"READY\",\"updateAvailable\":true}"));
        assertEquals("DOWNLOADING", capabilityCode(
                "\"state\":\"ready\",\"voicePack\":{\"state\":\"DOWNLOADING\",\"updateAvailable\":true}"));
        assertEquals("MODEL_MISSING", capabilityCode(
                "\"state\":\"ready\",\"voicePack\":{\"state\":\"MISSING\",\"updateAvailable\":true}"));
    }

    private static String capabilityCode(String fields) {
        return NativeServiceEventDecoder.decode("{\"type\":\"CAPABILITIES\",\"major\":1," + fields + "}").code;
    }

    @Test public void acceptsBoundedStartedText() {
        NativeServiceEventDecoder.Decoded event = NativeServiceEventDecoder.decode(
                "{\"type\":\"STARTED\",\"major\":1,\"session\":\"s1\",\"revision\":4,\"cueId\":\"c1\",\"text\":\"Xin chào\"}");
        assertEquals(NativeServiceEventDecoder.Kind.STARTED, event.kind);
        assertEquals("Xin chào", event.text);
        assertNull(event.spokenText);
    }

    @Test public void acceptsOptionalBoundedSpokenText() {
        NativeServiceEventDecoder.Decoded event = NativeServiceEventDecoder.decode(
                "{\"type\":\"STARTED\",\"major\":1,\"session\":\"s1\",\"revision\":4,\"cueId\":\"c1\",\"text\":\"Hello\",\"spokenText\":\"Xin chào\"}");
        assertEquals("Xin chào", event.spokenText);
    }

    @Test public void rejectsMalformedOrOversizedSpokenText() {
        assertNull(NativeServiceEventDecoder.decode(
                "{\"type\":\"STARTED\",\"major\":1,\"session\":\"s1\",\"revision\":4,\"cueId\":\"c1\",\"text\":\"Hello\",\"spokenText\":12}"));
        StringBuilder json = new StringBuilder("{\"type\":\"STARTED\",\"major\":1,\"session\":\"s1\",\"revision\":4,\"cueId\":\"c1\",\"text\":\"Hello\",\"spokenText\":\"");
        for (int i = 0; i < 501; i++) json.append('x');
        json.append("\"}");
        assertNull(NativeServiceEventDecoder.decode(json.toString()));
    }

    @Test public void rejectsInvalidEventAndOversizedText() {
        assertNull(NativeServiceEventDecoder.decode(
                "{\"type\":\"STARTED\",\"major\":2,\"session\":\"s1\",\"revision\":1,\"cueId\":\"c1\"}"));
        StringBuilder json = new StringBuilder("{\"type\":\"STARTED\",\"major\":1,\"session\":\"s1\",\"revision\":1,\"cueId\":\"c1\",\"text\":\"");
        for (int i = 0; i < 501; i++) json.append('x');
        json.append("\"}");
        assertNull(NativeServiceEventDecoder.decode(json.toString()));
    }

    @Test public void capabilitiesAreSessionlessAndTerminalTextIsIgnored() {
        NativeServiceEventDecoder.Decoded caps = NativeServiceEventDecoder.decode(
                "{\"type\":\"CAPABILITIES\",\"major\":1,\"minor\":2,\"state\":\"ready\",\"tts\":true}");
        assertEquals(NativeServiceEventDecoder.Kind.CAPABILITIES, caps.kind);
        assertNull(caps.session);
        assertEquals("READY", caps.code);
        NativeServiceEventDecoder.Decoded finished = NativeServiceEventDecoder.decode(
                "{\"type\":\"FINISHED\",\"major\":1,\"session\":\"s1\",\"revision\":1,\"cueId\":\"c1\",\"text\":\"ignored\"}");
        assertNull(finished.text);
    }

    @Test public void capabilitiesMapDownloadStateWithoutForwardingRawPayload() {
        NativeServiceEventDecoder.Decoded caps = NativeServiceEventDecoder.decode(
                "{\"type\":\"CAPABILITIES\",\"major\":1,\"minor\":2,\"voicePack\":{\"state\":\"DOWNLOADING\",\"doneBytes\":10,\"sizeBytes\":20}}" );
        assertEquals(NativeServiceEventDecoder.Kind.CAPABILITIES, caps.kind);
        assertEquals("DOWNLOADING", caps.code);
        assertNull(caps.text);
    }

    @Test public void capabilitiesRejectWrongBooleanAndSuppressCueFields() {
        NativeServiceEventDecoder.Decoded wrongType = NativeServiceEventDecoder.decode(
                "{\"type\":\"CAPABILITIES\",\"major\":1,\"state\":\"initializing\",\"tts\":\"true\",\"cueId\":\"secret\"}");
        assertEquals("CONNECTING", wrongType.code);
        assertNull(wrongType.cueId);
        assertNull(wrongType.text);
    }

    @Test public void engineUnavailableCapabilityIsAnError() {
        NativeServiceEventDecoder.Decoded caps = NativeServiceEventDecoder.decode(
                "{\"type\":\"CAPABILITIES\",\"major\":1,\"state\":\"engine-unavailable\",\"tts\":false}");
        assertEquals("ERROR", caps.code);
    }

    @Test public void closeEventKeepsSessionAndRevisionForLifecycleReset() {
        NativeServiceEventDecoder.Decoded close = NativeServiceEventDecoder.decode(
                "{\"type\":\"CLOSE\",\"major\":1,\"session\":\"s1\",\"revision\":4}");
        assertEquals(NativeServiceEventDecoder.Kind.CLOSE, close.kind);
        assertEquals("s1", close.session);
        assertEquals(4, close.revision);
        assertNull(close.cueId);
        assertNull(close.text);
    }
}
