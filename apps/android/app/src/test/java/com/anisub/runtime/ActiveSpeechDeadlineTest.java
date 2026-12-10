package com.anisub.runtime;

import org.junit.Test;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** A subtitle end may expire queued work, but must not cut speech that already started. */
public class ActiveSpeechDeadlineTest {
    @Test public void startedSpeechIsNotExpiredAtSubtitleEnd() {
        assertFalse(AniSubService.shouldExpireActiveSpeech(true, 1_700, 2_200));
    }

    @Test public void unstartedSpeechStillExpiresAtKnownEnd() {
        assertTrue(AniSubService.shouldExpireActiveSpeech(false, 1_700, 2_200));
    }

    @Test public void unknownEndNeverExpiresFromDeadline() {
        assertFalse(AniSubService.shouldExpireActiveSpeech(false, -1, 2_200));
    }

    @Test public void lateTimelineSpeechIsNotExpiredBeforeItStarts() {
        assertFalse(AniSubService.shouldExpireActiveSpeech(false, true, 1_700, 2_200));
    }

    @Test public void queuedTimelineWorkExpiresAtKnownEndBeforeSpeechSubmission() {
        assertTrue(AniSubService.shouldExpireQueuedSpeech(1_700, 2_200));
        assertTrue(AniSubService.shouldExpireQueuedSpeech(2_200, 2_200));
    }

    @Test public void queuedWorkWithUnknownOrFutureEndIsRetained() {
        assertFalse(AniSubService.shouldExpireQueuedSpeech(-1, 2_200));
        assertFalse(AniSubService.shouldExpireQueuedSpeech(2_201, 2_200));
    }

    @Test public void startedTimelineSpeechIsNotExpiredAtSubtitleEnd() {
        assertFalse(AniSubService.shouldExpireActiveSpeech(true, true, 1_700, 2_200));
    }

    @Test public void pauseDoesNotRestoreTimelineCueAlreadyOwnedByTimelineEpoch() {
        assertFalse(AniSubService.shouldRequeueTimelineOnPause(true, false));
        assertFalse(AniSubService.shouldRequeueTimelineOnPause(true, true));
        assertFalse(AniSubService.shouldRequeueTimelineOnPause(false, false));
    }

    @Test public void readyAiMayPromoteTimelineWhilePlaybackIsPaused() {
        assertTrue(AniSubService.shouldPromoteTimelineForPreroll(false, true));
        assertTrue(AniSubService.shouldPromoteTimelineForPreroll(true, false));
        assertFalse(AniSubService.shouldPromoteTimelineForPreroll(false, false));
    }

    @Test public void prerollReadyRequiresPausedTimelineAndPreparedAudio() {
        assertTrue(AniSubService.shouldNotifyPrerollReady(false, true, true, true));
        assertFalse(AniSubService.shouldNotifyPrerollReady(true, true, true));
        assertFalse(AniSubService.shouldNotifyPrerollReady(false, false, true));
        assertFalse(AniSubService.shouldNotifyPrerollReady(false, true, false));
        assertFalse("do not release playback while another cue in the startup window is still synthesizing",
                AniSubService.shouldNotifyPrerollReady(false, true, true, false));
    }

    @Test public void prerollWindowDoesNotWaitForCuesOutsideThePreparedAheadLimit() {
        assertFalse(AniSubService.startupWindowPrepared(4, 8));
        assertTrue(AniSubService.startupWindowPrepared(8, 8));
        assertTrue(AniSubService.startupWindowPrepared(4, 4));
        assertFalse(AniSubService.startupWindowPrepared(7, 8));
    }

    @Test public void prerollGateCountsTheWholeAdmittedWindow() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        assertTrue("PREROLL_READY must use the full admitted timeline window",
                source.contains("startupWindowPrepared(preparedJobs, timelineWindow.size())"));
    }

    @Test public void playingUnpreparedTimelineCueRequestsAPlaybackHold() {
        assertTrue(AniSubService.shouldRequestSyncHold(true, true, false));
        assertFalse(AniSubService.shouldRequestSyncHold(true, true, true));
        assertFalse(AniSubService.shouldRequestSyncHold(true, false, false));
        assertFalse(AniSubService.shouldRequestSyncHold(false, true, false));
    }

    @Test public void syncHoldStartsBeforeTheCueBoundary() {
        assertTrue(AniSubService.shouldRequestSyncHold(true, true, false, 1_000));
        assertFalse(AniSubService.shouldRequestSyncHold(true, true, false, 1_501));
        assertFalse(AniSubService.shouldRequestSyncHold(true, true, false, -1));
    }

    @Test public void syncHoldAlsoCoversLateCueWhileItsVisibleWindowIsActive() {
        assertTrue(AniSubService.shouldRequestSyncHold(true, true, false, -100, 900));
        assertFalse(AniSubService.shouldRequestSyncHold(true, true, false, -100, 0));
        assertFalse(AniSubService.shouldRequestSyncHold(true, true, false, 1_501, 2_000));
        assertFalse(AniSubService.shouldRequestSyncHold(false, true, false, 100, 900));
        assertFalse(AniSubService.shouldRequestSyncHold(true, false, false, 100, 900));
    }

    @Test public void preparedTimelineCueAtBoundaryUsesStartGate() {
        assertTrue(AniSubService.shouldRequestPreparedSyncHold(true, true, true, 0, 900));
        assertTrue(AniSubService.shouldRequestPreparedSyncHold(true, true, true, -100, 900));
        assertFalse(AniSubService.shouldRequestPreparedSyncHold(true, true, true, 1, 900));
        assertFalse(AniSubService.shouldRequestPreparedSyncHold(true, true, true, 0, 0));
        assertFalse(AniSubService.shouldRequestPreparedSyncHold(true, false, true, 0, 900));
        assertFalse(AniSubService.shouldRequestPreparedSyncHold(false, true, true, 0, 900));
        assertFalse(AniSubService.shouldRequestPreparedSyncHold(true, true, false, 0, 900));
    }

    @Test public void pendingTranslationChecksBoundedSyncHoldBeforeReturning() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8);
        int drain = source.indexOf("private void drain() {");
        int prefetch = source.indexOf("private void prefetch() {", drain);
        String drainBody = source.substring(drain, prefetch).replaceAll("\\s+", " ");
        int prepare = drainBody.indexOf("int state = prepare(job, true, failed);");
        int wait = drainBody.indexOf("if (state == WAIT)", prepare);
        int hold = drainBody.indexOf(
                "if (shouldRequestSyncHold(playing, job.timeline, prepared, remaining, endRemaining))"
                        + " { if (requestSyncHold(job)) return; }", prepare);
        assertTrue("translation WAIT must pass through the bounded sync-hold check before returning",
                prepare >= 0 && hold > prepare && wait > hold);
    }

    @Test public void revisionChangedPauseIsNotRetiredTwice() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        int revisionBlock = source.indexOf("if (newSession || rev != revision) {");
        int revisionPause = source.indexOf(
                "if (\"PAUSE\".equals(type)) { pausePending(pos, true); revisionControlHandled = true; }",
                revisionBlock);
        int controlBlock = source.indexOf(
                "else { if (\"PAUSE\".equals(type)) { if (!revisionControlHandled) pausePending(pos, true); }",
                revisionPause);
        assertTrue("revision-changed PAUSE must be handled once before the shared control path",
                revisionBlock >= 0 && revisionPause > revisionBlock && controlBlock > revisionPause);
    }

    @Test public void wakeupUsesAnEarlyGuardButNeverSchedulesNegativeDelay() {
        assertEquals(750L, AniSubService.wakeDelayMs(1_000L, 1.0));
        assertEquals(250L, AniSubService.wakeDelayMs(250L, 1.0));
        assertEquals(375L, AniSubService.wakeDelayMs(1_000L, 2.0));
        assertEquals(1L, AniSubService.wakeDelayMs(0L, 1.0));
    }

    @Test public void pauseOrSeekReopensThePrerollGate() {
        assertTrue(AniSubService.shouldResetPrerollOnControl("PAUSE"));
        assertTrue(AniSubService.shouldResetPrerollOnControl("SEEK"));
        assertFalse(AniSubService.shouldResetPrerollOnControl("PLAY"));
    }

    @Test public void pauseDoesNotReopenRetiredCueEpochButSeekDoes() {
        assertFalse(AniSubService.shouldRestartCueEpochOnControl("PAUSE"));
        assertTrue(AniSubService.shouldRestartCueEpochOnControl("SEEK"));
        assertFalse(AniSubService.shouldRestartCueEpochOnControl("PLAY"));
    }

    @Test public void speedChangeRetainsPendingWorkButOtherRetirementsDoNot() {
        assertTrue(AniSubService.shouldRetainPendingOnControl("PLAYBACK_SPEED"));
        assertFalse(AniSubService.shouldRetainPendingOnControl("SEEK"));
        assertFalse(AniSubService.shouldRetainPendingOnControl("STOP"));
    }

    @Test public void speedRetentionHonorsTheCombinedPendingQueueLimit() {
        assertEquals(1, AniSubService.pendingQueueCapacity(8, 0));
        assertEquals(0, AniSubService.pendingQueueCapacity(8, 1));
        assertEquals(0, AniSubService.pendingQueueCapacity(0, 9));
        assertEquals(0, AniSubService.pendingQueueCapacity(8, 0, true));
        assertEquals(0, AniSubService.pendingQueueCapacity(7, 1, true));
    }

    @Test public void pauseRetainsUnstartedCueButNeverReplaysStartedSpeech() {
        assertTrue(AniSubService.shouldRequeueAfterPause(false, 3_000, 2_000));
        assertTrue(AniSubService.shouldRequeueAfterPause(false, -1, 2_000));
        assertFalse(AniSubService.shouldRequeueAfterPause(true, 3_000, 2_000));
        assertFalse(AniSubService.shouldRequeueAfterPause(false, 2_000, 2_000));
        assertTrue(AniSubService.shouldRetainHeldCueAfterPause(false, true, 1_000, 2_000));
        assertFalse(AniSubService.shouldRetainHeldCueAfterPause(true, true, 1_000, 2_000));
    }

    @Test public void failedHeldCueMustReleaseTheClientPrerollGate() {
        assertTrue(AniSubService.shouldReleasePrerollAfterFailure(true, true));
        assertFalse(AniSubService.shouldReleasePrerollAfterFailure(false, true));
        assertFalse(AniSubService.shouldReleasePrerollAfterFailure(true, false));
    }

    @Test public void terminalEngineFailureReleasesAnUnreleasedPrerollGateOnce() {
        assertTrue(AniSubService.shouldReleasePrerollAfterEngineFailure(true, false));
        assertFalse(AniSubService.shouldReleasePrerollAfterEngineFailure(false, false));
        assertFalse(AniSubService.shouldReleasePrerollAfterEngineFailure(true, true));
    }

    @Test public void terminalEngineFailureIsHandledBeforePlaybackEarlyReturn() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8);
        int failure = source.indexOf("host.engine().state() == AiSpeechEngine.State.FAILED");
        int playbackGate = source.indexOf("if (!playing || active != null || session == null)");
        assertTrue("terminal engine failure must drain queued errors while playback is active",
                failure >= 0 && playbackGate >= 0 && failure < playbackGate);
    }

    @Test public void engineFailureReleaseUsesTheCurrentHoldStateOnly() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8);
        int call = source.indexOf("shouldReleasePrerollAfterEngineFailure(syncHoldCueId != null,");
        int end = source.indexOf("))", call);
        assertTrue("engine failure release must inspect the current hold, not an old ready flag",
                call >= 0 && end >= call && !source.substring(call, end).contains("prerollReadySent"));
    }

    @Test public void pauseKeepsAQueuedHoldIdentityUntilFailureCanReleaseIt() {
        assertTrue(AniSubService.shouldRetainSyncHoldOnPause(true, true));
        assertFalse(AniSubService.shouldRetainSyncHoldOnPause(true, false));
        assertFalse(AniSubService.shouldRetainSyncHoldOnPause(false, true));
    }

    @Test public void stalledPrerollHasADeadlineButUnknownStartDoesNotTimeout() {
        assertTrue(AniSubService.shouldFailStalledPreroll(1_000, 11_001));
        assertFalse(AniSubService.shouldFailStalledPreroll(1_000, 10_999));
        assertFalse(AniSubService.shouldFailStalledPreroll(0, 100_000));
    }

    @Test public void unacknowledgedSyncHoldExpiresOnlyWhileStillPlayingAfterDeadline() {
        assertTrue(AniSubService.shouldExpireUnacknowledgedSyncHold(true, true, 1_000, 11_000));
        assertFalse(AniSubService.shouldExpireUnacknowledgedSyncHold(true, true, 1_000, 10_999));
        assertFalse(AniSubService.shouldExpireUnacknowledgedSyncHold(true, false, 1_000, 11_000));
        assertFalse(AniSubService.shouldExpireUnacknowledgedSyncHold(false, true, 1_000, 11_000));
        assertFalse(AniSubService.shouldExpireUnacknowledgedSyncHold(true, true, 0, 100_000));
    }

    @Test public void timedOutSyncHoldSuppressesOnlyTheSameCueRevision() {
        java.util.Set<String> timedOut = new java.util.LinkedHashSet<>();
        timedOut.add(AniSubService.syncHoldIdentityKey("session-a", 7, "cue-a"));
        assertTrue(AniSubService.shouldSuppressTimedOutSyncHold(
                timedOut, "session-a", 7, "cue-a"));
        assertFalse(AniSubService.shouldSuppressTimedOutSyncHold(
                timedOut, "session-a", 7, "cue-b"));
        assertFalse(AniSubService.shouldSuppressTimedOutSyncHold(
                timedOut, "session-a", 8, "cue-a"));
        assertFalse(AniSubService.shouldSuppressTimedOutSyncHold(
                timedOut, "session-b", 7, "cue-a"));
        timedOut.add(AniSubService.syncHoldIdentityKey("session-b", 8, "cue-b"));
        assertTrue(AniSubService.shouldSuppressTimedOutSyncHold(
                timedOut, "session-a", 7, "cue-a"));
        assertTrue(AniSubService.shouldSuppressTimedOutSyncHold(
                timedOut, "session-b", 8, "cue-b"));
    }

    @Test public void stalledPrerollTimeoutRemovalRequiresPausedPlayback() {
        assertTrue(AniSubService.shouldExpireStalledPrerollWhilePaused(false, 1_000, 11_000));
        assertFalse(AniSubService.shouldExpireStalledPrerollWhilePaused(true, 1_000, 11_000));
        assertFalse(AniSubService.shouldExpireStalledPrerollWhilePaused(false, 1_000, 10_999));
        assertFalse(AniSubService.shouldExpireStalledPrerollWhilePaused(false, 0, 100_000));
    }

    @Test public void playingPlayDoesNotClearTimedOutHoldSuppression() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        int play = source.indexOf("else if (\"PLAY\".equals(type)) {");
        int clear = source.indexOf(
                "if (!playing) { clearTimedOutSyncHolds(); clearSyncHold(); }", play);
        int playing = source.indexOf("playing = true;", play);
        assertTrue("PLAY must clear timed-out suppression only when resuming paused playback",
                play >= 0 && clear > play && clear < playing);
    }

    @Test public void playingPlayDoesNotClearALiveSyncHold() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        int play = source.indexOf("else if (\"PLAY\".equals(type)) {");
        int guard = source.indexOf(
                "if (!playing) { clearTimedOutSyncHolds(); clearSyncHold(); }", play);
        int playing = source.indexOf("playing = true;", play);
        assertTrue("PLAY while already playing must not clear the live hold",
                play >= 0 && guard > play && guard < playing);
    }

    @Test public void syncHoldTimeoutSuppressionCoversTheTimelineCueBound() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8);
        assertTrue("timeout suppression must cover every possible timeline cue",
                source.contains("private static final int SYNC_HOLD_TIMEOUT_LIMIT = CueTimeline.MAX_CUES;"));
    }

    @Test public void drainReturnsOnlyWhenRequestSyncHoldReportsAnActiveHold() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        int drain = source.indexOf("private void drain()");
        int firstRequest = source.indexOf("shouldRequestSyncHold", drain);
        int firstGuard = source.indexOf("if (requestSyncHold(job)) return;", firstRequest);
        int secondRequest = source.indexOf("shouldRequestSyncHold", firstGuard);
        int secondGuard = source.indexOf("if (requestSyncHold(job)) return;", secondRequest);
        assertTrue("suppressed SYNC_HOLD must continue normal queue deadline processing",
                drain >= 0 && firstRequest > drain && firstGuard > firstRequest
                        && secondRequest > firstGuard && secondGuard > secondRequest);
    }

    @Test public void prerollReadyStallTimeoutUsesPausedOnlyGuard() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        int notify = source.indexOf("private void maybeNotifyPrerollReady()");
        int guard = source.indexOf("shouldExpireStalledPrerollWhilePaused(playing, startedAt,", notify);
        int timeout = source.indexOf("event(\"ERROR\", job, \"TIMEOUT\")", guard);
        assertTrue("preroll stall timeout must be disabled while playback is still running",
                notify >= 0 && guard > notify && timeout > guard);
    }

    @Test public void normalDrainRetiresProviderFailureBeforeRequestingAnotherHold() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        int drain = source.indexOf("private void drain()");
        int prepare = source.indexOf("int state = prepare(job, true, failed);", drain);
        int failure = source.indexOf("host.engine().failure(job.utterance)", prepare);
        int error = source.indexOf("event(\"ERROR\", job", failure);
        int hold = source.indexOf("if (shouldRequestSyncHold", failure);
        assertTrue("normal drain must retire provider failure before requesting SYNC_HOLD",
                drain >= 0 && prepare > drain && failure > prepare && error > failure && hold > error);
    }

    @Test public void heldCueCannotSubmitBeforePrerollReady() {
        assertTrue(AniSubService.shouldBlockHeldSyncSubmission(true));
        assertFalse(AniSubService.shouldBlockHeldSyncSubmission(false));
        assertTrue(AniSubService.shouldBlockHeldSyncSubmission(true, false));
        assertTrue("READY is not PLAY; keep the hold state until the resume command", 
                AniSubService.shouldBlockHeldSyncSubmission(true, true));
    }

    @Test public void readyFromAnOldRevisionCannotOpenTheNewRevision() {
        assertTrue(AniSubService.shouldInvalidatePrerollReady(true, true, false));
        assertFalse(AniSubService.shouldInvalidatePrerollReady(true, false, false));
        assertFalse(AniSubService.shouldInvalidatePrerollReady(true, true, true));
    }

    @Test public void snapshotWorkDoesNotBlockACompletedTimelineHandshake() {
        assertTrue(AniSubService.shouldReleaseHeldPrerollWithoutTimeline(true, false));
        assertFalse(AniSubService.shouldReleaseHeldPrerollWithoutTimeline(true, true));
        assertFalse(AniSubService.shouldReleaseHeldPrerollWithoutTimeline(false, false));
    }

    @Test public void rejectedHeldCueMustStillReleaseThePrerollGate() {
        assertTrue(AniSubService.shouldReleaseAfterRetainRejected(true, false));
        assertFalse(AniSubService.shouldReleaseAfterRetainRejected(false, false));
        assertFalse(AniSubService.shouldReleaseAfterRetainRejected(true, true));
    }

    @Test public void readyPrerollIsPreservedAcrossPauseWithoutActiveSpeech() {
        assertTrue(AniSubService.shouldPreservePreparedPrerollOnPause(true, false));
        assertFalse(AniSubService.shouldPreservePreparedPrerollOnPause(true, true));
        assertFalse(AniSubService.shouldPreservePreparedPrerollOnPause(false, false));
    }

    @Test public void syncHoldPausePreservesPendingPrerollWithoutStoppingEngine() throws Exception {
        assertTrue(AniSubService.shouldPreserveSyncHoldPrerollOnPause(true, false, false));
        assertFalse(AniSubService.shouldPreserveSyncHoldPrerollOnPause(true, true, false));
        assertFalse(AniSubService.shouldPreserveSyncHoldPrerollOnPause(true, false, true));
        assertTrue(AniSubService.shouldPreserveSyncHoldPrerollOnPause(true, true, true, false, false));
        assertFalse(AniSubService.shouldPreserveSyncHoldPrerollOnPause(true, false, true, false, false));
        assertFalse(AniSubService.shouldPreserveSyncHoldPrerollOnPause(true, true, false, false, false));
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8);
        assertTrue("SYNC_HOLD pause must retain pending work before stopEngines",
                source.contains("shouldPreserveSyncHoldPrerollOnPause(syncHoldCueId != null, sameHoldRevision,")
                        && source.contains("hasPendingHeldCue, active != null, syncHoldReady)"));
    }
}
