package com.anisub.runtime.voice;

import com.anisub.runtime.settings.AniSubPrefs;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class VoiceRegistrySelectionTest {
    private static AniSubPrefs prefs() {
        Map<String, String> values = new HashMap<>();
        return new AniSubPrefs(new AniSubPrefs.Store() {
            public String getString(String key, String def) { return values.containsKey(key) ? values.get(key) : def; }
            public void putString(String key, String value) { values.put(key, value); }
            public void remove(String key) { values.remove(key); }
        });
    }

    private static VoiceCatalog reorderedCatalog() throws Exception {
        String json = new String(Files.readAllBytes(Paths.get("src/main/assets/voice-catalog.json")), StandardCharsets.UTF_8);
        JSONObject root = new JSONObject(json).put("catalogVersion", 8);
        JSONArray packs = root.getJSONArray("packs");
        root.put("packs", new JSONArray()
                .put(packs.getJSONObject(2))
                .put(packs.getJSONObject(0))
                .put(packs.getJSONObject(1))
                .put(packs.getJSONObject(3)));
        return VoiceCatalog.parse(root.toString());
    }

    @Test public void unspecifiedVietnameseVoiceUsesVaisEvenWhenCatalogIsReordered() throws Exception {
        VoiceRegistry registry = new VoiceRegistry(reorderedCatalog(), id -> true,
                new ArrayList<VoiceRegistry.SystemVoice>(), prefs());
        VoiceRegistry.Entry chosen = registry.defaultVoice(VoiceRegistry.Kind.AI, "vi");
        assertNotNull(chosen);
        assertEquals("vi-vais1000-medium", chosen.packId);
        assertEquals("vais1000", chosen.id);
    }

    @Test public void explicitCakeSelectionRemainsHonored() throws Exception {
        AniSubPrefs prefs = prefs();
        prefs.setDefaultVoice("AI", "vi", "cake-quang-huy");
        VoiceRegistry.Entry chosen = new VoiceRegistry(reorderedCatalog(), id -> true,
                Collections.<VoiceRegistry.SystemVoice>emptyList(), prefs)
                .defaultVoice(VoiceRegistry.Kind.AI, "vi");
        assertEquals("cake-quang-huy", chosen.id);
    }

    @Test public void unavailablePreferredPackFallsBackToAnotherUsablePack() throws Exception {
        VoiceRegistry.Entry chosen = new VoiceRegistry(reorderedCatalog(),
                id -> !"vi-vais1000-medium".equals(id),
                Collections.<VoiceRegistry.SystemVoice>emptyList(), prefs())
                .defaultVoice(VoiceRegistry.Kind.AI, "vi");
        assertNotNull(chosen);
        assertEquals("vi-cake-piper-pgl-v4", chosen.packId);
    }
}
