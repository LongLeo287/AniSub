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

    @Test public void failedStartCannotStopForegroundForAReplacementCapture() throws Exception {
        String source = source();
        assertTrue(source.contains("boolean currentCapture = hardCapture == capture"));
        assertTrue(source.contains("if (currentCapture) stopHardSubtitleForeground();"));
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
        assertTrue(source.contains("hardsub frame signal="));
        assertTrue(source.contains("hardsub roi signal="));
        assertFalse(source.contains("Log.i(\"AniSubOcr\", best"));
        assertFalse("OCR adapter must not mutate pipeline state before lifecycle admission",
                source.contains("pipeline.hardSub(") || source.contains("pipeline.hardSubAbsent("));
    }

    @Test public void producerGatesPipelineAdmissionThroughTheCaptureCoordinator() throws Exception {
        String source = producerSource();
        assertTrue(source.contains("coordinator.finishOcrAndAccept("));
        assertTrue(source.contains("pipeline.hardSub(sample, text, confidence)"));
        assertTrue(source.contains("pipeline.hardSubAbsent(sample)"));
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
