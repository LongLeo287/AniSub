package com.anisub.runtime.voice;

import org.junit.Test;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import static org.junit.Assert.*;

/** The debug benchmark candidate must remain a real, validated Piper pack descriptor. */
public class VoiceCatalogCandidateTest {
    @Test public void vivosLowCandidateIsCataloguedForBenchmarking() throws Exception {
        String json = new String(Files.readAllBytes(Paths.get("src/main/assets/voice-catalog.json")), StandardCharsets.UTF_8);
        VoiceCatalog.Pack pack = VoiceCatalog.parse(json).find("vi-vivos-x-low");
        assertNotNull("benchmark candidate must be explicit, not an ad-hoc path", pack);
        assertEquals("vi", pack.language);
        assertEquals("sherpa-onnx-vits", pack.engine);
        assertEquals(16000, pack.sampleRate);
        assertEquals(1, pack.voices.size());
        assertEquals(0, pack.voices.get(0).speakerId);
        assertTrue(pack.totalBytes < 64L * 1024 * 1024);
    }
}
