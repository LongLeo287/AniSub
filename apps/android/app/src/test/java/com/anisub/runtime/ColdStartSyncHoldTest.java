package com.anisub.runtime;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** A cold AI model must stop playback before the first timeline cue can expire. */
public class ColdStartSyncHoldTest {
    @Test public void coldTimelineCueRequestsStartupHoldWhileItsWindowIsLive() {
        assertTrue(AniSubService.shouldRequestColdStartSyncHold(true, true, false, 4_000, 4_500));
        assertFalse(AniSubService.shouldRequestColdStartSyncHold(false, true, false, 4_000, 4_500));
        assertFalse(AniSubService.shouldRequestColdStartSyncHold(true, false, false, 4_000, 4_500));
        assertFalse(AniSubService.shouldRequestColdStartSyncHold(true, true, true, 4_000, 4_500));
        assertFalse(AniSubService.shouldRequestColdStartSyncHold(true, true, false, 4_000, 0));
    }

    @Test public void drainChecksColdTimelineBeforeModelReadyEarlyReturn() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        int drain = source.indexOf("private void drain() {");
        int notReady = source.indexOf("if (aiMode() && !host.engine().ready())", drain);
        int startup = source.indexOf("&& requestColdStartSyncHold()) return;", drain);
        assertTrue("cold-start hold must be attempted in drain", startup > drain);
        assertTrue("cold-start hold must run before the model-ready early return", startup < notReady);
    }

    @Test public void expiredHeldTimelineCueReleasesClientPreroll() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        int promote = source.indexOf("private void promote()");
        int expired = source.indexOf("event(\"ERROR\", job, \"EXPIRED\")", promote);
        int nextDueLoop = source.indexOf("for (CueTimeline.Entry e : due)", expired);
        int release = source.indexOf("releasePrerollGate(job)", expired);
        assertTrue("expired held timeline work must release the client playback gate",
                promote >= 0 && expired > promote && nextDueLoop > expired
                        && release > expired && release < nextDueLoop);
    }
}
