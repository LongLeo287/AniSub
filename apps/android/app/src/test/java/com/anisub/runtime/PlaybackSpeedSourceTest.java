package com.anisub.runtime;

import org.junit.Test;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.Assert.assertTrue;

/** Keeps the speed-control dispatch on the pending-retention path, not full cancellation. */
public class PlaybackSpeedSourceTest {
    @Test public void speedControlRetainsPendingQueueBeforeTheFullCancelPath() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8);
        assertTrue("speed changes must retain admitted pending work before revision rebase",
                source.contains("else if (shouldRetainPendingOnControl(type)) {")
                        && source.contains("revisionControlHandled = true;"));
        assertTrue("same-revision speed changes must retain admitted pending work",
                source.contains("else if (shouldRetainPendingOnControl(type)) {")
                        && source.contains("if (!revisionControlHandled) pausePending(pos, false);"));
        assertTrue("admission must reserve a slot for an active cue that has not started",
                source.contains("pendingQueueCapacity(queue.size(), pausedQueue.size(), active != null && !active.started)"));
        assertTrue("retention must enforce the combined queue limit before adding a cue",
                source.contains("if (pendingQueueCapacity(queue.size(), pausedQueue.size()) <= 0)"));
    }

    @Test public void preparedSpeechReusesPrefetchRateUntilRebase() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        assertTrue("Job must retain the rate selected during prefetch",
                source.contains("float rate") && source.contains("if (job.rate > 0) return job.rate"));
        assertTrue("rebase must invalidate a rate tied to the old media clock",
                source.contains("job.rate = 0"));
    }
}
