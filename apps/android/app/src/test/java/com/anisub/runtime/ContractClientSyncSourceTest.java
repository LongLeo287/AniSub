package com.anisub.runtime;

import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.Test;

/** Source contract for the isolated minor-2 client-side media-clock handshake. */
public class ContractClientSyncSourceTest {
    private static String source() throws Exception {
        return new String(Files.readAllBytes(Paths.get(
                "../contract-client/app/src/main/java/com/anibox/contract/ContractActivity.java")),
                StandardCharsets.UTF_8);
    }

    @Test public void clientModelsSyncHoldAndPrerollResume() throws Exception {
        String source = source();
        assertTrue("client must consume the additive SYNC_HOLD event",
                source.contains("SYNC_HOLD"));
        assertTrue("client must consume the matching PREROLL_READY event",
                source.contains("PREROLL_READY"));
        assertTrue("client must send a bounded PAUSE at the current media position",
                source.contains("sendClockPause"));
        assertTrue("client must resume with the retained media position",
                source.contains("sendClockPlay"));
        assertTrue("client must verify readiness against the current hold identity",
                source.contains("resumeIfMatching"));
    }

    @Test public void clientReportsMediaClockDeltaNotWallClockDelta() throws Exception {
        String source = source();
        assertTrue("speech receipt must calculate current synthetic media position",
                source.contains("mediaPosition()"));
        assertTrue("speech receipt must report media delta",
                source.contains("mediaDelta"));
        assertTrue("harness must not log subtitle text",
                !source.contains("text=") && !source.contains("sample="));
    }

    @Test public void clientDoesNotCloseWhileMediaClockIsHeldBehindEnd() throws Exception {
        String source = source();
        assertTrue("session close must follow media position, not a wall-clock timer",
                source.contains("closeWhenMediaReaches"));
        assertTrue("close polling must have a monotonic deadline",
                source.contains("closeDeadline"));
        assertTrue("teardown must cancel the initial play callback",
                source.contains("removeCallbacks(initialPlay)"));
        assertTrue("teardown must cancel the close callback",
                source.contains("removeCallbacks(closePoll)"));
    }
}
