package com.anisub.runtime;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.*;

public class SettingsActivitySourceTest {
    @Test public void voiceDownloadRendersTheRuntimeAdmissionError() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/SettingsActivity.java")), StandardCharsets.UTF_8);
        assertTrue(source.contains("host.downloadPackError(pack.id)"));
        assertTrue(source.contains("packError(error, pack)"));
    }
}
