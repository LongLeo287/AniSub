package com.anisub.runtime.input;

import org.junit.Test;

import static org.junit.Assert.*;

public class ProjectionCapturePolicyTest {
    @Test public void projectionRequiresFreshUserConsentAndValidDisplay() {
        assertEquals(ProjectionCapturePolicy.Decision.ACCEPT,
                ProjectionCapturePolicy.admit(-1, true, 1920, 1080));
        assertEquals(ProjectionCapturePolicy.Decision.REJECTED,
                ProjectionCapturePolicy.admit(-1, false, 1920, 1080));
        assertEquals(ProjectionCapturePolicy.Decision.REJECTED,
                ProjectionCapturePolicy.admit(0, true, 1920, 1080));
        assertEquals(ProjectionCapturePolicy.Decision.REJECTED,
                ProjectionCapturePolicy.admit(-1, true, 0, 1080));
        assertEquals(ProjectionCapturePolicy.Decision.REJECTED,
                ProjectionCapturePolicy.admit(-1, true, 1921, 1080));
    }

    @Test public void roiMustBeInsideDisplayAndSamplingIsBounded() {
        assertTrue(ProjectionCapturePolicy.validRoi(
                new SubtitleInputPipeline.Roi(0, 720, 1920, 1080), 1920, 1080));
        assertFalse(ProjectionCapturePolicy.validRoi(
                new SubtitleInputPipeline.Roi(0, 700, 1921, 1080), 1920, 1080));
        assertFalse(ProjectionCapturePolicy.validRoi(
                new SubtitleInputPipeline.Roi(0, 0, 1920, 900), 1920, 1080));
        assertTrue(ProjectionCapturePolicy.shouldSample(0L, 250L));
        assertFalse(ProjectionCapturePolicy.shouldSample(0L, 249L));
    }
}
