package com.anisub.gpui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public final class ServiceEventDecoderTest {
    @Test public void decodesBoundedStartedEvent() {
        ServiceEventDecoder.Decoded event = ServiceEventDecoder.decode(
                "{\"type\":\"STARTED\",\"major\":1,\"session\":\"s1\",\"revision\":4,\"cueId\":\"c1\"}");
        assertEquals(ServiceEventDecoder.Kind.STARTED, event.kind);
        assertEquals("s1", event.session);
        assertEquals(4L, event.revision);
        assertEquals("c1", event.cueId);
    }

    @Test public void rejectsWrongMajorUnknownTypeAndOversizedPayload() {
        assertNull(ServiceEventDecoder.decode(
                "{\"type\":\"STARTED\",\"major\":2,\"session\":\"s1\",\"revision\":1,\"cueId\":\"c1\"}"));
        assertNull(ServiceEventDecoder.decode(
                "{\"type\":\"FUTURE\",\"major\":1,\"session\":\"s1\",\"revision\":1}"));
        assertNull(ServiceEventDecoder.decode(new String(new char[16385])));
    }

    @Test public void keepsFailureCodeButDoesNotAcceptUnboundedIds() {
        ServiceEventDecoder.Decoded event = ServiceEventDecoder.decode(
                "{\"type\":\"ERROR\",\"major\":1,\"session\":\"s1\",\"revision\":1,\"cueId\":\"c1\",\"code\":\"EXPIRED\"}");
        assertEquals(ServiceEventDecoder.Kind.ERROR, event.kind);
        assertEquals("EXPIRED", event.code);
        StringBuilder oversized = new StringBuilder("{\"type\":\"ERROR\",\"major\":1,\"session\":\"");
        for (int i = 0; i < 129; i++) oversized.append('s');
        oversized.append("\",\"revision\":1}");
        assertNull(ServiceEventDecoder.decode(oversized.toString()));
    }

    @Test public void acceptsSessionlessCapabilitiesButRejectsEmptyCueId() {
        ServiceEventDecoder.Decoded capabilities = ServiceEventDecoder.decode(
                "{\"type\":\"CAPABILITIES\",\"major\":1,\"minor\":2}");
        assertEquals(ServiceEventDecoder.Kind.CAPABILITIES, capabilities.kind);
        assertNull(capabilities.session);
        assertNull(ServiceEventDecoder.decode(
                "{\"type\":\"ERROR\",\"major\":1,\"session\":\"s1\",\"revision\":1,\"cueId\":\"\"}"));
    }
}
