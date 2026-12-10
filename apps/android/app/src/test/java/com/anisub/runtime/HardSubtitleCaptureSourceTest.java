package com.anisub.runtime;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.Assert.assertFalse;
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

    @Test public void debugTraceMarksAcceptedHardsubWithoutLoggingCueText() throws Exception {
        String source = source();
        assertTrue(source.contains("trace(\"hardsub accepted\")"));
        assertFalse(source.contains("trace(\"hardsub accepted \" + outcome.cue.text"));
    }
    @Test public void ocrBoundaryTraceIsBoundedAndDoesNotLogRecognizedText() throws Exception {
        String source = ocrSource();
        assertTrue(source.contains("hardsub ocr accepted"));
        assertTrue(source.contains("hardsub ocr empty"));
        assertTrue(source.contains("pipeline.hardSubAbsent(sample)"));
        assertTrue(source.contains("hardsub ocr failed"));
        assertTrue(source.contains("hardsub ocr pipeline-rejected"));
        assertTrue(source.contains("hardsub frame signal="));
        assertTrue(source.contains("hardsub roi signal="));
        assertFalse(source.contains("Log.i(\"AniSubOcr\", best"));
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
}
