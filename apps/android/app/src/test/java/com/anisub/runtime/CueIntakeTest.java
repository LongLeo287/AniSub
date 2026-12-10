package com.anisub.runtime;

import com.anisub.runtime.translate.CueTimeline;
import org.junit.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.Assert.*;

/** The service's cue routing: one cue id is spoken at most once per epoch (timeline vs. snapshot). */
public class CueIntakeTest {
    final RecentCueIds seen = new RecentCueIds();
    final CueTimeline timeline = new CueTimeline();
    final CueIntake intake = new CueIntake(seen, timeline);

    List<String> promote(long now) {
        List<CueTimeline.Entry> due = new ArrayList<>(), expired = new ArrayList<>();
        intake.promote(now, 8, due, expired);
        List<String> ids = new ArrayList<>();
        for (CueTimeline.Entry e : due) ids.add(e.id);
        return ids;
    }

    @Test public void farCuesAndTimelineBatchesGoToTheTimeline() {
        assertEquals(CueIntake.Route.TIMELINE, intake.route("a", 10_000, 0, false));
        assertEquals(CueIntake.Route.TIMELINE, intake.route("b", 1_000, 0, true));
        assertEquals(CueIntake.Route.QUEUE, intake.route("c", 4_000, 0, false));
    }

    @Test public void snapshotOfATimelineCueIsNotSpokenTwice() {
        timeline.add("x", "Hello", "", 1000, 3000);
        // The active snapshot for the same cue arrives before the timeline tick promotes it.
        assertEquals(CueIntake.Route.DUPLICATE, intake.route("x", 1000, 900, false));
        assertEquals(java.util.Collections.singletonList("x"), promote(1000));
        assertEquals(CueIntake.Route.DUPLICATE, intake.route("x", 1000, 1200, false));
        assertTrue(promote(1300).isEmpty());
    }

    @Test public void timelineCueAlreadyQueuedFromASnapshotIsSkipped() {
        assertEquals(CueIntake.Route.QUEUE, intake.route("y", 2000, 1000, false));
        intake.queued("y");
        timeline.add("y", "Late batch", "", 2000, 4000); // the file batch arrives afterwards
        assertTrue("already queued from the snapshot", promote(2000).isEmpty());
        assertEquals(CueIntake.Route.DUPLICATE, intake.route("y", 2000, 2100, false));
    }

    @Test public void seekAllowsSpeakingAgainOnce() {
        timeline.add("z", "Again", "", 1000, 3000);
        assertEquals(1, promote(1000).size());
        intake.restart(0); // seek back
        assertEquals(1, promote(1000).size());
        assertTrue(promote(1100).isEmpty());
    }

    @Test public void contentBoundaryStartsAFreshCueIdentityEpoch() {
        assertTrue(AniSubService.shouldRestartCueEpochOnControl("EPISODE_CHANGE"));
        assertTrue(AniSubService.shouldRestartCueEpochOnControl("SOURCE_CHANGE"));
        assertEquals(CueIntake.Route.QUEUE, intake.route("1", 1000, 0, false));
        intake.queued("1");
        assertEquals(CueIntake.Route.DUPLICATE, intake.route("1", 1000, 0, false));
        intake.restart(0); // content boundary: cue ids are local to the new episode/source
        assertEquals(CueIntake.Route.QUEUE, intake.route("1", 1000, 0, false));
    }

    @Test public void revisionChangingCueSnapshotStartsAFreshInputEpoch() {
        assertTrue(AniSubService.shouldRestartInputEpochForCues(false, true));
        assertFalse(AniSubService.shouldRestartInputEpochForCues(false, false));
        assertFalse(AniSubService.shouldRestartInputEpochForCues(true, true));
    }

    @Test public void fullQueueStillReportsMissedCues() {
        timeline.add("m", "missed", "", 1000, 2000);
        List<CueTimeline.Entry> due = new ArrayList<>(), expired = new ArrayList<>();
        intake.promote(5000, 0, due, expired);
        assertTrue(due.isEmpty());
        assertEquals(1, expired.size());
    }

    @Test public void lateTimelineCueAfterKnownEndIsExpiredBeforeSpeech() {
        timeline.add("late", "still speak", "", 1000, 2000);
        List<CueTimeline.Entry> due = new ArrayList<>(), expired = new ArrayList<>();
        intake.promoteLate(2500, 8, due, expired);
        assertTrue("an ended cue must never enter speech", due.isEmpty());
        assertEquals(1, expired.size());
        assertEquals("late", expired.get(0).id);
        due.clear(); expired.clear();
        intake.promoteLate(2500, 8, due, expired);
        assertTrue("an expired cue is reported once per epoch", due.isEmpty() && expired.isEmpty());
    }

    @Test public void lateTimelineCueStillInsideKnownWindowRemainsEligible() {
        timeline.add("running", "still active", "", 1000, 4000);
        List<CueTimeline.Entry> due = new ArrayList<>(), expired = new ArrayList<>();
        intake.promoteLate(2500, 8, due, expired);
        assertEquals(1, due.size());
        assertEquals("running", due.get(0).id);
        assertTrue(expired.isEmpty());
    }

    @Test public void startupPrerollUsesBoundedLongLookahead() {
        timeline.add("near", "near", "", 4000, 6000);
        timeline.add("far", "far", "", 12_000, 14_000);
        List<CueTimeline.Entry> due = new ArrayList<>(), expired = new ArrayList<>();
        intake.promoteLate(0, 8, due, expired);
        assertEquals("normal live horizon remains five seconds", 1, due.size());
        due.clear(); expired.clear();
        intake.restart(0);
        intake.promoteLate(0, CueIntake.PREROLL_HORIZON_MS, 8, due, expired);
        assertEquals(2, due.size());
        assertEquals("far", due.get(1).id);
    }
}
