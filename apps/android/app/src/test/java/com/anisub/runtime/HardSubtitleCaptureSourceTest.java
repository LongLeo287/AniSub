package com.anisub.runtime;

import com.anisub.runtime.input.MediaProjectionSubtitleProducer;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class HardSubtitleCaptureSourceTest {
    private static String source() throws Exception {
        Path path = Paths.get("src/main/java/com/anisub/runtime/AniSubService.java");
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String producerSource() throws Exception {
        Path path = Paths.get("src/main/java/com/anisub/runtime/input/MediaProjectionSubtitleProducer.java");
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String ocrSource() throws Exception {
        Path path = Paths.get("src/main/java/com/anisub/runtime/input/HardSubtitleOcr.java");
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test public void serviceHasExplicitProjectionStartStopActions() throws Exception {
        String source = source();
        assertTrue(source.contains("ACTION_START_HARDSUB_CAPTURE"));
        assertTrue(source.contains("ACTION_STOP_HARDSUB_CAPTURE"));
        assertTrue(source.contains("MediaProjectionSubtitleProducer"));
        assertTrue(source.contains("startForeground"));
        String producer = producerSource();
        assertTrue(producer.indexOf("registerCallback") < producer.indexOf("createVirtualDisplay"));
    }

    @Test public void serviceUsesOnePipelineForSoftsubAndHardsubIngress() throws Exception {
        String source = source();
        assertTrue(source.contains("inputPipeline.softSub"));
        assertTrue(source.contains("new MediaProjectionSubtitleProducer(inputPipeline)"));
        assertTrue(source.contains("inputPipeline.reset(id, rev)"));
    }

    @Test public void acceptedSoftsubDisablesOcrForTheCurrentEpoch() throws Exception {
        String source = source();
        assertTrue(source.contains("SubtitleSourcePolicy"));
        assertTrue(source.contains("sourcePolicy.observeAcceptedSoftsub()"));
        int accept = source.indexOf("private void acceptHardSubtitle(");
        assertTrue(accept >= 0);
        assertTrue("OCR must yield to an observed direct text cue",
                source.indexOf("if (!sourcePolicy.allowHardsub()) return;", accept) > accept);
    }

    @Test public void directCueRetiresQueuedMatchingOcrInsteadOfSilentlyDuplicating() throws Exception {
        String source = source();
        assertTrue(source.contains("boolean replacedPendingHardsub = retirePendingHardsub(outcome.replacedCueId)"));
        assertTrue(source.contains("job.hardsub = true"));
        int helper = source.indexOf("private boolean retirePendingHardsub");
        assertTrue(helper >= 0);
        assertTrue(source.indexOf("if (!job.hardsub || !cueId.equals(job.id)) continue;", helper) > helper);
    }

    @Test public void firstSoftsubAuthorityTransitionRetiresAllPendingOcrButNotActiveSpeech() throws Exception {
        String source = source();
        assertTrue(source.contains("if (sourcePolicy.observeAcceptedSoftsub()) retirePendingHardsubJobs();"));
        int helper = source.indexOf("private void retirePendingHardsubJobs()");
        assertTrue(helper >= 0);
        int next = source.indexOf("private String matchingHardSpeechIdentity", helper);
        assertTrue(next > helper);
        String cleanup = source.substring(helper, next);
        assertTrue(cleanup.contains("for (Iterator<Job> it = queue.iterator();"));
        assertTrue(cleanup.contains("for (Iterator<Job> it = pausedQueue.iterator();"));
        assertTrue(cleanup.contains("if (!job.hardsub) continue;"));
        assertTrue(cleanup.contains("if (held != null) releasePrerollGate(held);"));
        assertTrue("the cleanup must only operate on pending queues",
                !cleanup.contains("active = null"));
    }

    @Test public void speechTraceContainsOnlyLifecycleIdentityAndReason() throws Exception {
        String source = source();
        int event = source.indexOf("private void event(String type, Job job, String reason)");
        assertTrue(event >= 0);
        int next = source.indexOf("private void error(", event);
        assertTrue(next > event);
        String body = source.substring(event, next);
        int trace = body.indexOf("trace(\"speech event=\"");
        assertTrue(trace >= 0);
        int lineEnd = body.indexOf('\n', trace);
        String traceLine = body.substring(trace, lineEnd < 0 ? body.length() : lineEnd);
        assertTrue(traceLine.contains("reason="));
        assertFalse("speech tracing must not include subtitle text", traceLine.contains("job.clean"));
        assertFalse("speech tracing must not include spoken subtitle text", traceLine.contains("job.spoken"));
    }

    @Test public void lateSoftsubCannotDuplicateAnEvictedHardsubIdentity() throws Exception {
        String source = source();
        assertTrue("The service needs a bounded OCR speech identity ledger",
                source.contains("hardSpeechIdentities"));
        assertTrue("The direct path must compare against active/terminal OCR identities",
                source.contains("matchingHardSpeechIdentity"));
        assertTrue("A matched already-spoken OCR identity must be restored to dedupe history",
                source.contains("seen.add(matchedHardSpeech)"));
    }

    @Test public void startingCaptureDoesNotResetLiveSoftsubDedupeState() throws Exception {
        String source = source();
        int start = source.indexOf("private void startHardSubtitleCapture");
        int accept = source.indexOf("private void acceptHardSubtitle", start);
        assertTrue(start >= 0 && accept > start);
        assertFalse(source.substring(start, accept).contains("inputPipeline.reset"));
    }

    @Test public void queuedHardsubDeliveryIsBoundToItsCaptureInstance() throws Exception {
        String source = source();
        assertTrue(source.contains("acceptHardSubtitle(capture, outcome)"));
        assertTrue(source.contains("private void acceptHardSubtitle(MediaProjectionSubtitleProducer capture,"));
        assertTrue(source.contains("if (capture != hardCapture) return;"));
    }

    @Test public void standaloneHardsubDoesNotWaitForAniBoxSyncHoldAck() throws Exception {
        String source = source();
        int request = source.indexOf("private boolean requestSyncHold(Job job)");
        assertTrue(request >= 0);
        int localGuard = source.indexOf("if (localHardSession != null) return false;", request);
        assertTrue("A local hardsub session must speak without an AniBox SYNC_HOLD ACK",
                localGuard > request);
    }

    @Test public void standaloneHardsubLateOcrIsRebasedInsteadOfDropped() throws Exception {
        String source = source();
        int accept = source.indexOf("private void acceptHardSubtitle(");
        int queue = source.indexOf("job.start", accept);
        assertTrue(accept >= 0 && queue > accept);
        assertTrue("A slow local OCR result must be rebased to now within its bounded window",
                source.indexOf("hardsub late admission", accept) > accept);
        assertTrue(source.indexOf("start = now", accept) > accept);
    }

    @Test public void stoppingStandaloneHardsubRetiresQueuedAndActiveSpeech() throws Exception {
        String source = source();
        int end = source.indexOf("private void endLocalHardSubtitleSession()");
        int next = source.indexOf("private void finishHardSubtitleCapture", end);
        assertTrue(end >= 0 && next > end);
        assertTrue("Stopping local hardsub must cancel active and queued speech",
                source.substring(end, next).contains("cancel();"));
    }

    @Test public void standaloneLateOcrHasASeparateBoundedGracePeriod() throws Exception {
        String source = source();
        assertTrue(source.contains("HARDSUB_LATE_GRACE_MS = 3_000L"));
        int admission = source.indexOf("if (end <= now)");
        assertTrue(admission >= 0);
        assertTrue("Late OCR must be dropped after a bounded freshness grace",
                source.indexOf("now - end > HARDSUB_LATE_GRACE_MS", admission) > admission);
        assertFalse("The freshness rule must not silently differ by session kind",
                source.substring(admission, source.indexOf("CueIntake.Route", admission))
                        .contains("localHardSession == null"));
    }

    @Test public void failedStartCannotStopForegroundForAReplacementCapture() throws Exception {
        String source = source();
        assertTrue(source.contains("boolean currentCapture = hardCapture == capture"));
        int failure = source.indexOf("if (!started)");
        assertTrue(failure >= 0);
        assertTrue(source.indexOf("if (currentCapture) {", failure) > failure);
        assertTrue(source.indexOf("stopHardSubtitleForeground();", failure) > failure);
    }

    @Test public void debugTraceMarksAcceptedHardsubWithoutLoggingCueText() throws Exception {
        String source = source();
        assertTrue(source.contains("trace(\"hardsub accepted\")"));
        assertFalse(source.contains("trace(\"hardsub accepted \" + outcome.cue.text"));
    }
    @Test public void ocrBoundaryTraceIsBoundedAndDoesNotLogRecognizedText() throws Exception {
        String source = ocrSource();
        assertTrue(source.contains("hardsub ocr recognized"));
        assertTrue(source.contains("hardsub ocr empty"));
        assertTrue(source.contains("hardsub ocr failed"));
        assertTrue("OCR failure diagnosis must expose only a bounded failure code",
                source.contains("hardsub ocr latin status="));
        assertTrue(source.contains("hardsub frame signal="));
        assertTrue(source.contains("hardsub roi signal="));
        assertTrue("The production gate must expose only the bounded OCR decision",
                producerSource().contains("hardsub outcome="));
        assertFalse(source.contains("Log.i(\"AniSubOcr\", best"));
        assertFalse("OCR failure telemetry must not log exception messages",
                source.contains("getMessage()"));
        assertFalse("OCR adapter must not mutate pipeline state before lifecycle admission",
                source.contains("pipeline.hardSub(") || source.contains("pipeline.hardSubAbsent("));
    }

    @Test public void producerGatesPipelineAdmissionThroughTheCaptureCoordinator() throws Exception {
        String source = producerSource();
        assertTrue(source.contains("coordinator.finishOcrAndAccept("));
        assertTrue(source.contains("pipeline.hardSub(sample, text, confidence)"));
        assertTrue(source.contains("pipeline.hardSubAbsent(sample)"));
    }

    @Test public void optionalRecognizerFailureDoesNotAbortOtherOcrLanguages() throws Exception {
        String source = ocrSource();
        assertTrue("OCR must keep successful recognizers when an optional model is absent",
                source.contains("Tasks.whenAllComplete"));
        assertFalse("OCR must not require every language model to succeed",
                source.contains("Tasks.whenAllSuccess"));
    }

    @Test public void latinResultMustMatchLatinScriptBeforeCjkIsSkipped() throws Exception {
        String source = ocrSource();
        int latin = source.indexOf("latinText.text.isEmpty()");
        assertTrue(latin >= 0);
        assertTrue("A Latin recognizer hallucination must not suppress CJK recognizers",
                source.indexOf("expectedScriptEvidence(latinText)", latin) > latin);
    }

    @Test public void ocrCandidateMustPassBoundedSubtitleShapeBeforeAdmission() throws Exception {
        String source = ocrSource();
        assertTrue(source.contains("HardSubtitleCandidatePolicy.accepts"));
        assertTrue(source.contains("latinText.lineCount"));
        assertTrue(source.contains("candidate.longestLineUnits"));
    }

    @Test public void recognizedAdmissionRunsInsideFrameCleanupFinally() throws Exception {
        String source = producerSource();
        int callback = source.indexOf("public void onRecognized");
        int admission = source.indexOf("coordinator.finishOcrAndAccept(", callback);
        int cleanupTry = source.indexOf("try {", callback);
        assertTrue("recognized callback must have a cleanup try block", cleanupTry >= 0);
        assertTrue("pipeline admission must be inside frame cleanup", admission > cleanupTry);
    }

    @Test public void ocrRequestHasBoundedTokenizedTimeoutAndSyncFailureCleanup() throws Exception {
        String source = producerSource();
        assertTrue(source.contains("OCR_TIMEOUT_MS"));
        assertTrue("Cold ML Kit model startup needs a bounded 8 second OCR deadline",
                source.contains("OCR_TIMEOUT_MS = 8_000L"));
        assertTrue(source.contains("long ocrToken = coordinator.beginOcr()"));
        assertTrue(source.contains("handler.postDelayed"));
        assertTrue(source.contains("coordinator.finishOcr(requestToken)"));
        assertTrue(source.contains("releaseOcrFrame(requestToken)"));
    }

    @Test public void stopReleasesTheOwnedOcrFrameEvenAfterTokenInvalidation() throws Exception {
        String source = producerSource();
        assertTrue(source.contains("private Bitmap activeOcrFrame"));
        assertTrue(source.contains("releaseOcrFrame(requestToken)"));
        int stop = source.indexOf("private synchronized void stopInternal");
        int coordinatorStop = source.indexOf("coordinator.stop()", stop);
        int release = source.indexOf("releaseOcrFrame(activeOcrToken)", stop);
        assertTrue("stop must retire coordinator before releasing the owned frame",
                stop >= 0 && coordinatorStop > stop && release > coordinatorStop);
    }

    @Test public void timeoutCancelsTheOwnedOcrCropHandle() throws Exception {
        String producer = producerSource();
        String ocr = ocrSource();
        assertTrue(producer.contains("HardSubtitleOcr.Request activeOcrRequest"));
        assertTrue(producer.contains("request != null) request.cancel()"));
        assertTrue(ocr.contains("interface Request"));
        assertTrue(ocr.contains("Request recognize("));
        assertTrue(ocr.contains("implements Request"));
    }

    @Test public void timedOutOcrCannotFanOutToCjkRecognizers() throws Exception {
        String source = ocrSource();
        int latinCallback = source.indexOf("latinTask.addOnCompleteListener");
        int cjkFanout = source.indexOf("recognizeCjk(image", latinCallback);
        assertTrue(latinCallback >= 0 && cjkFanout > latinCallback);
        assertTrue("A timed-out Latin task must not start stale CJK work",
                source.indexOf("ownedRequest.cancelled()", latinCallback) > latinCallback
                        && source.indexOf("ownedRequest.cancelled()", latinCallback) < cjkFanout);
    }

    @Test public void ocrUpscalesOnlyTheBoundedRoiBeforeRecognition() throws Exception {
        String source = ocrSource();
        assertTrue(source.contains("Bitmap.createScaledBitmap"));
        assertTrue(source.contains("1600"));
        assertFalse(source.contains("Bitmap.createScaledBitmap(frame"));
    }

    @Test public void ocrRoiIsOpaqueBeforeMlKitReadsProjectionPixels() throws Exception {
        assertTrue(ocrSource().contains("ocrCrop.setHasAlpha(false)"));
    }

    @Test public void projectionThreadCannotResetSharedPipelineForAStaleContext() throws Exception {
        assertFalse(producerSource().contains("pipeline.reset(context.sessionId, context.generation)"));
    }

    @Test public void playingCaptureContextAdvancesPositionFromItsMonotonicAnchor() {
        MediaProjectionSubtitleProducer.FrameContext playing =
                new MediaProjectionSubtitleProducer.FrameContext(
                        "session", 2L, 1_000L, 5_000L, 2.0, true);
        assertEquals(1_000L, playing.mediaPositionAt(5_000L));
        assertEquals(1_200L, playing.mediaPositionAt(5_100L));

        MediaProjectionSubtitleProducer.FrameContext paused =
                new MediaProjectionSubtitleProducer.FrameContext(
                        "session", 2L, 1_000L, 5_000L, 2.0, false);
        assertEquals(1_000L, paused.mediaPositionAt(5_100L));
    }
}
