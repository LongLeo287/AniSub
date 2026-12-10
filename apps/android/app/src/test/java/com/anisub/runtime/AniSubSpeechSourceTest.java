package com.anisub.runtime;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.*;

/** The system voice must receive the same normalized subtitle text as the AI path. */
public final class AniSubSpeechSourceTest {
    @Test public void systemSpeechUsesCleanedTextNotTransportMarkup() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8);
        assertTrue(source.contains("accepted = engine.speak(active.spoken, active.utterance);"));
        assertFalse(source.contains("accepted = engine.speak(active.text, active.utterance);"));
    }

    @Test public void ownerStartedEventUsesCleanedSubtitleText() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8);
        assertTrue(source.contains("job.clean, reason, recipient.ownerUi"));
        assertFalse(source.contains("job.text, reason, recipient.ownerUi"));
    }
}
