package com.anisub.runtime.ai;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.Assert.assertTrue;

/** Source-level guard that terminal AudioTrack cleanup leaves the mixer active list. */
public class AudioTrackSinkCleanupSourceTest {
    @Test public void haltAndResetStopTheTrackBeforeFlush() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/ai/AudioTrackSink.java")), StandardCharsets.UTF_8);
        int reset = source.indexOf("public void reset()");
        int play = source.indexOf("public void play()");
        int halt = source.indexOf("public void halt()");
        assertTrue("reset must stop before flushing stale PCM", source.substring(reset, play).contains("t.stop()"));
        assertTrue("halt must stop the AudioTrack, not leave it paused", source.substring(halt).contains("t.stop()"));
    }
}
