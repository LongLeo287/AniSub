package com.anisub.runtime.ai;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.Assert.assertTrue;

/** Source-level guards for AudioTrack startup and error propagation. */
public class AudioTrackSinkSourceTest {
    @Test public void api31PlusUsesSmallStartThresholdForShortSpeech() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/ai/AudioTrackSink.java")), StandardCharsets.UTF_8);
        assertTrue("API 31+ must configure the AudioTrack start threshold",
                source.contains("Build.VERSION.SDK_INT >= Build.VERSION_CODES.S"));
        assertTrue("short speech must be allowed to start after one frame",
                source.contains("setStartThresholdInFrames(1)"));
    }

    @Test public void playFailureMustReachNarrationPipeline() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/ai/AudioTrackSink.java")), StandardCharsets.UTF_8);
        int start = source.indexOf("public void play()");
        int end = source.indexOf("\n    @Override", start + 1);
        String method = source.substring(start, end);
        assertTrue("play must call AudioTrack.play", method.contains("t.play()"));
        assertTrue("play must not swallow IllegalStateException", !method.contains("catch (IllegalStateException"));
    }
}
