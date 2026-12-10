package com.anisub.runtime;

import org.junit.Test;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** Source contract for the bounded asynchronous model-progress seam. */
public class AniSubServiceSourceTest {
    private static String source() throws Exception {
        return new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8);
    }

    @Test public void modelProgressSamplingIsGateBoundedAndGenerationAware() throws Exception {
        String source = source();
        assertTrue(source.contains("ModelProgressSampler progressSampler"));
        assertTrue(source.contains("progressSampler.sample(gen"));
        assertTrue(source.contains("tr::downloadProgress"));
        assertTrue(source.contains("progressSampler.invalidate()"));
    }

    @Test public void modelDownloadWaitHasAStallWatchdogAndVisibleFailure() throws Exception {
        String source = source();
        assertTrue(source.contains("ModelDownloadWatchdog modelWatchdog"));
        assertTrue(source.contains("ModelDownloadWatchdog.Decision.STALLED"));
        assertTrue(source.contains("ModelDownloadWatchdog.Decision.TELEMETRY_STALLED"));
        assertTrue(source.contains("p.length > 2 && p[2] > 0"));
        assertTrue(source.contains("DOWNLOAD_STALLED"));
        assertTrue(source.contains("DOWNLOAD_PROGRESS_UNAVAILABLE"));
        assertTrue(source.contains("modelGeneration++"));
    }

    @Test public void queueRetirementForgetsTranslationWork() throws Exception {
        assertTrue("speech admission retirement must release its translation item",
                source().contains("forgetTranslation(scheduler, job.id)"));
    }

    @Test public void startedFailureHasOneFinishedTerminalAndUnstartedFailureHasError() {
        assertEquals("FINISHED", AniSubService.terminalType(true, "TIMEOUT"));
        assertEquals("FAILED", AniSubService.terminalReason(true, "TIMEOUT"));
        assertEquals("ERROR", AniSubService.terminalType(false, "TIMEOUT"));
        assertEquals("TIMEOUT", AniSubService.terminalReason(false, "TIMEOUT"));
        assertEquals("FINISHED", AniSubService.terminalType(false, null));
        assertNull(AniSubService.terminalReason(false, null));
    }

    @Test public void cancellationOnlySendsTerminalForStartedSpeech() throws Exception {
        assertTrue("pre-STARTED cancellation must not emit FINISHED/CANCELLED",
                source().contains("if (cancelled != null && cancelled.started) event(\"FINISHED\", cancelled, \"CANCELLED\");"));
    }

    @Test public void openAcquiresRuntimeBeforeCommittingSessionGate() throws Exception {
        String source = source();
        int preflight = source.indexOf("gate.preflightOpen(id, rev, seq)");
        int begin = source.indexOf("host.beginSession()", preflight);
        int commit = source.indexOf("gate.commitOpen(id, rev, seq)", begin);
        assertTrue("OPEN must preflight before acquiring runtime residency", preflight >= 0 && begin > preflight);
        assertTrue("OPEN must commit its gate entry only after runtime admission", commit > begin);
        assertTrue("impossible gate commit failure must release acquired residency",
                source.contains("host.setSessionActive(false)"));
        assertTrue("non-OPEN commands retain their monotonic accept path",
                source.contains("!gate.accept(type, id, rev, seq)"));
    }

    @Test public void translationDeliveryDoesNotDiscardHandlerPostRejection() throws Exception {
        String source = source();
        int start = source.indexOf("scheduler = new TranslationScheduler");
        int end = source.indexOf("}, new TranslationScheduler.Listener", start);
        String block = source.substring(start, end);
        assertTrue("translation delivery must inspect Handler.post's result",
                block.contains("!handler.post(task)"));
        assertTrue("closed delivery must enter the scheduler rejection path",
                block.contains("RejectedExecutionException"));
    }

    @Test public void translationTimeoutDoesNotDiscardHandlerPostDelayedRejection() throws Exception {
        String source = source();
        int start = source.indexOf("scheduler = new TranslationScheduler");
        int end = source.indexOf("}, new TranslationScheduler.Listener", start);
        String block = source.substring(start, end);
        assertTrue("translation timeout must inspect Handler.postDelayed's result",
                block.contains("!handler.postDelayed(task, ms)"));
        assertTrue("closed timeout lane must enter the scheduler rejection path",
                block.contains("RejectedExecutionException(\"closed timeout lane\")"));
    }

    @Test public void malformedTimelineAdmissionIsReportedWithoutBeingBackpressure() throws Exception {
        String source = source();
        int start = source.indexOf("private void addToTimeline(Job job)");
        int end = source.indexOf("private void reconcileSnapshot", start);
        String block = source.substring(start, end);
        assertTrue(block.contains("CueTimeline.AddResult.INVALID"));
        assertTrue(block.contains("event(\"ERROR\", job, \"MALFORMED\")"));
        assertTrue(block.contains("event(\"ERROR\", job, \"BACKPRESSURE\")"));
    }

    @Test public void softsubKeepsLatestCallbackIdButAliasesAnExistingHardsubIdentity() throws Exception {
        String source = source();
        assertTrue(source.contains("outcome.replacedCueId"));
        assertTrue(source.contains("job.callbackId = job.id"));
        assertTrue(source.contains("job.id = outcome.replacedCueId"));
    }

    @Test public void crossSourceAliasIsGuardedByLiveOrAdmittedIdentity() throws Exception {
        String source = source();
        assertTrue(source.contains("seen.contains(outcome.replacedCueId)"));
        assertTrue(source.contains("isLiveCueIdentity(outcome.replacedCueId)"));
        assertTrue(source.contains("private boolean isLiveCueIdentity(String id)"));
    }

    @Test public void crossSourceAliasAlsoCoversTimelineBatches() throws Exception {
        String source = source();
        assertTrue(source.contains("if (outcome.replacedCueId != null)"));
        assertTrue(!source.contains("if (!timelineBatch && outcome.replacedCueId != null)"));
    }

    @Test public void timelinePromotionPreservesAliasedTransportCallbackId() throws Exception {
        String source = source();
        assertTrue(source.contains("timelineCallbackIds.put(job.id, job.callbackId)"));
        assertTrue(source.contains("job.callbackId = timelineCallbackIds.get(e.id)"));
        assertTrue(source.contains("timelineCallbackIds.clear()"));
    }

    @Test public void revisionChangingCueSnapshotRestartsTheInputEpochBeforeAdmission() throws Exception {
        String source = source();
        assertTrue(source.contains("shouldRestartInputEpochForCues(newSession, rev != revision)"));
        assertTrue(source.contains("restartInputEpoch(pos)"));
        assertTrue(source.contains("private void restartInputEpoch(long positionMs)"));
    }

    @Test public void hardsubCaptureUsesAnImmutablePublishedContextSnapshot() throws Exception {
        String source = source();
        assertTrue(source.contains("volatile MediaProjectionSubtitleProducer.FrameContext captureContext"));
        assertTrue(source.contains("() -> captureContext"));
        assertTrue(source.contains("finally { publishCaptureContext(); }"));
    }
}
