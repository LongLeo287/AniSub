package com.anisub.runtime.input;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Regression seam for automatic softsub-first / OCR-fallback selection. */
public final class SubtitleSourcePolicyTest {
    @Test public void noSoftsubKeepsOcrFallbackAvailable() {
        SubtitleSourcePolicy policy = new SubtitleSourcePolicy();

        policy.start("episode-1", 3L);

        assertTrue(policy.allowHardsub());
        assertFalse(policy.softsubObserved());
    }

    @Test public void emptySnapshotDoesNotPretendSoftsubExists() {
        SubtitleSourcePolicy policy = new SubtitleSourcePolicy();

        policy.start("episode-1", 3L);
        policy.observeEmptySnapshot();

        assertTrue("empty snapshot is not proof that a text track exists", policy.allowHardsub());
        assertFalse(policy.softsubObserved());
    }

    @Test public void acceptedSoftsubDisablesOcrForTheSameEpoch() {
        SubtitleSourcePolicy policy = new SubtitleSourcePolicy();

        policy.start("episode-1", 3L);
        policy.observeAcceptedSoftsub();

        assertTrue(policy.softsubObserved());
        assertFalse("direct text is authoritative once observed", policy.allowHardsub());
    }

    @Test public void newSessionReopensOcrFallback() {
        SubtitleSourcePolicy policy = new SubtitleSourcePolicy();

        policy.start("episode-1", 3L);
        policy.observeAcceptedSoftsub();
        policy.start("episode-1", 4L);

        assertTrue(policy.allowHardsub());
        assertFalse(policy.softsubObserved());
    }

    @Test public void playbackRevisionKeepsTheKnownSoftsubSource() {
        SubtitleSourcePolicy policy = new SubtitleSourcePolicy();

        policy.start("episode-1", 3L);
        policy.observeAcceptedSoftsub();
        policy.advance("episode-1", 4L);

        assertTrue(policy.softsubObserved());
        assertFalse("PAUSE/PLAY or seek revision must not re-enable OCR beside softsub",
                policy.allowHardsub());
    }
}
