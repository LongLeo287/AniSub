package com.anisub.runtime;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Snapshot subtitles must pause the media clock while their first utterance is prepared. */
public class SnapshotSyncHoldTest {
    @Test public void dueUnpreparedSnapshotCueRequestsHoldWhileWindowIsLive() {
        assertTrue(AniSubService.shouldRequestSnapshotSyncHold(true, false, false, 0, 1_000));
        assertTrue(AniSubService.shouldRequestSnapshotSyncHold(true, false, false, -100, 900));
        assertTrue(AniSubService.shouldRequestSnapshotSyncHold(true, false, false, 1_000, 1_400));
        assertFalse(AniSubService.shouldRequestSnapshotSyncHold(true, true, false, 0, 1_000));
        assertFalse(AniSubService.shouldRequestSnapshotSyncHold(true, false, true, 0, 1_000));
        assertFalse(AniSubService.shouldRequestSnapshotSyncHold(true, false, false, 0, 0));
    }

    @Test public void drainChecksSnapshotHoldBeforeWaitingOrSubmitting() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        int drain = source.indexOf("private void drain()");
        int prepare = source.indexOf("int state = prepare(job, true, failed);", drain);
        int snapshot = source.indexOf("shouldRequestSnapshotSyncHold", prepare);
        int wait = source.indexOf("if (state == WAIT)", prepare);
        assertTrue("snapshot hold must be checked after prepare", snapshot > prepare);
        assertTrue("snapshot hold must be checked before WAIT returns", snapshot < wait);
    }

    @Test public void heldSnapshotCanReleaseWithoutTimeline() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        int notify = source.indexOf("private void maybeNotifyPrerollReady()");
        int empty = source.indexOf("if (timelineWindow.isEmpty())", notify);
        int release = source.indexOf("shouldReleaseHeldPrerollWithoutTimeline(held, false, heldSnapshotPrepared())", empty);
        assertTrue("a held snapshot must release the client even without timeline work",
                notify >= 0 && empty > notify && release > empty);
        assertFalse(AniSubService.shouldReleaseHeldPrerollWithoutTimeline(true, false, false));
        assertTrue(AniSubService.shouldReleaseHeldPrerollWithoutTimeline(true, false, true));
    }

    @Test public void coldEngineHoldsSnapshotBeforeModelNotReadyExpiry() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        int hold = source.indexOf("requestColdStartSnapshotSyncHold()) return;");
        int expire = source.indexOf("shouldExpireQueuedSpeech(j.end");
        assertTrue("cold snapshot must request a hold before model-not-ready expiry",
                hold >= 0 && expire > hold);
    }

    @Test public void heldSnapshotReadinessSurvivesPauseRebase() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        int helper = source.indexOf("private boolean heldSnapshotPrepared()");
        int cue = source.indexOf("Objects.equals(syncHoldCueId, job.id)", helper);
        int oldRevision = source.indexOf("Objects.equals(syncHoldSession, job.session)", helper);
        assertTrue("held snapshot lookup must use the immutable cue identity",
                helper >= 0 && cue > helper && oldRevision < 0);
    }

    @Test public void heldSnapshotKeepsReadinessTickAlive() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        int schedule = source.indexOf("private void scheduleTick()");
        int syncHold = source.indexOf("syncHoldCueId != null", schedule);
        int post = source.indexOf("handler.postDelayed(tick, TICK_MS)", schedule);
        assertTrue("a live snapshot hold must keep readiness polling scheduled",
                schedule >= 0 && syncHold > schedule && syncHold < post);
    }

    @Test public void onlyTheHeldNearIdenticalSnapshotMayReuseIdentity() throws Exception {
        assertTrue(AniSubService.shouldAliasHeldSnapshot(true, false, "same", 1_000, "same", 1_900));
        assertFalse(AniSubService.shouldAliasHeldSnapshot(true, false, "same", 1_000, "same", 2_001));
        assertFalse(AniSubService.shouldAliasHeldSnapshot(true, false, "same", 1_000, "other", 1_100));
        assertFalse(AniSubService.shouldAliasHeldSnapshot(true, true, "same", 1_000, "same", 1_100));
        assertFalse(AniSubService.shouldAliasHeldSnapshot(false, false, "same", 1_000, "same", 1_100));
    }

    @Test public void heldSnapshotAliasRunsBeforeSnapshotReconciliation() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        int cues = source.indexOf("if (\"CUES\".equals(type))");
        int alias = source.indexOf("aliasHeldSnapshotIdentity(incoming)", cues);
        int reconcile = source.indexOf("reconcileSnapshot(incoming)", cues);
        assertTrue("held snapshot identity must be normalized before reconciliation",
                cues >= 0 && alias > cues && reconcile > alias);
    }

    @Test public void rememberedSnapshotAliasSurvivesClearedHold() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        int alias = source.indexOf("private void aliasHeldSnapshotIdentity(List<Job> incoming)");
        int incomingGuard = source.indexOf("if (incoming == null) return;", alias);
        int holdGuard = source.indexOf("if (syncHoldCueId == null || incoming == null)", alias);
        assertTrue("the remembered identity path must remain available after PLAY clears the hold",
                alias >= 0 && incomingGuard > alias && holdGuard < 0);
    }

    @Test public void snapshotAliasKeepsInternalDedupeButRepliesWithLatestTransportId() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        int job = source.indexOf("String id, callbackId, text, clean, spoken, session, utterance;");
        int callback = source.indexOf("callbackId", job);
        int alias = source.indexOf("held.callbackId =", source.indexOf("aliasHeldSnapshotIdentity"));
        int event = source.indexOf("job.callbackId == null ? job.id : job.callbackId", source.indexOf("private void event("));
        assertTrue("a snapshot alias needs a separate callback identity",
                job >= 0 && callback > job && alias >= 0 && event >= 0);
    }

    @Test public void rememberedAliasRebindsPendingJobAfterPlayClearsHold() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        int alias = source.indexOf("private void aliasHeldSnapshotIdentity(List<Job> incoming)");
        int lookup = source.indexOf("lastSnapshotCueId", alias);
        int pending = source.indexOf("if (Objects.equals(lastSnapshotCueId, job.id))", lookup);
        assertTrue("after PLAY clears the hold, the retained job must receive the new callback id",
                alias >= 0 && lookup > alias && pending > lookup);
    }
}
