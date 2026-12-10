package com.anisub.runtime.voice;

import org.junit.Test;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import static org.junit.Assert.*;

/** The debug benchmark candidate must remain a real, validated Piper pack descriptor. */
public class VoiceCatalogCandidateTest {
    @Test public void cakePackExposesOnlyApprovedVietnameseSpeakers() throws Exception {
        String json = new String(Files.readAllBytes(Paths.get("src/main/assets/voice-catalog.json")), StandardCharsets.UTF_8);
        VoiceCatalog.Pack pack = VoiceCatalog.parse(json).find("vi-cake-piper-pgl-v4");
        assertNotNull("Cake benchmark pack must be explicit", pack);
        assertEquals(2, pack.voices.size());
        Set<String> ids = new HashSet<>();
        for (VoiceCatalog.Voice voice : pack.voices) ids.add(voice.id);
        assertEquals(new HashSet<>(Arrays.asList("cake-ngoc-lan", "cake-quang-huy")), ids);
        assertVoice(pack, "cake-ngoc-lan", 0, "female", "north");
        assertVoice(pack, "cake-quang-huy", 2, "male", "north");
        assertNull(pack.voice("cake-minh-anh"));
        assertNull(pack.voice("cake-thu-ha"));
        assertNull(pack.voice("cake-yen-nhi"));
    }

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

    @Test public void vaisRemainsLegacyDefaultWhenRemoteCatalogReordersPacks() throws Exception {
        String json = new String(Files.readAllBytes(Paths.get("src/main/assets/voice-catalog.json")), StandardCharsets.UTF_8);
        VoiceCatalog bundled = VoiceCatalog.parse(json);
        JSONObject root = new JSONObject(json).put("catalogVersion", 8);
        JSONArray packs = root.getJSONArray("packs");
        JSONArray reordered = new JSONArray()
                .put(packs.getJSONObject(2))
                .put(packs.getJSONObject(0))
                .put(packs.getJSONObject(1))
                .put(packs.getJSONObject(3));
        root.put("packs", reordered);

        VoiceCatalog updated = VoiceCatalog.update(root.toString(), bundled, bundled);
        assertEquals("vi-vais1000-medium", updated.defaultPack().id);
        assertEquals("vi-vais1000-medium", updated.forLanguage("vi").id);
    }

    private static void assertVoice(VoiceCatalog.Pack pack, String id, int speakerId,
                                    String gender, String accent) {
        VoiceCatalog.Voice voice = pack.voice(id);
        assertNotNull("missing Cake speaker " + id, voice);
        assertEquals(speakerId, voice.speakerId);
        assertEquals(gender, voice.gender);
        assertEquals(accent, voice.accent);
    }
}
