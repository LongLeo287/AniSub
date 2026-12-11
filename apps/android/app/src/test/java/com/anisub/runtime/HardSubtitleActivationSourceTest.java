package com.anisub.runtime;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.Assert.assertTrue;

/** Source seam for truthful production hardsub activation state. */
public class HardSubtitleActivationSourceTest {
    private static String service() throws Exception {
        Path path = Paths.get("src/main/java/com/anisub/runtime/AniSubService.java");
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String settings() throws Exception {
        Path path = Paths.get("src/main/java/com/anisub/runtime/SettingsActivity.java");
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test public void servicePublishesLiveCaptureStateAndSettingsUsesIt() throws Exception {
        String service = service();
        String settings = settings();
        assertTrue(service.contains("isHardSubtitleCaptureActive"));
        assertTrue(service.contains("hardCaptureActive = true"));
        assertTrue(service.contains("hardCaptureActive = false"));
        assertTrue(settings.contains("AniSubService.isHardSubtitleCaptureActive()"));
        assertTrue(settings.contains("root.postDelayed(this::render"));
    }
}
