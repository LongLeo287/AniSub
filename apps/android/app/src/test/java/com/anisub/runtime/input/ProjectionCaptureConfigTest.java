package com.anisub.runtime.input;

import org.junit.Test;

import static org.junit.Assert.*;

public class ProjectionCaptureConfigTest {
    @Test public void defaultBottomRoiIsBoundedAndSubtitleSized() {
        SubtitleInputPipeline.Roi roi = ProjectionCaptureConfig.defaultRoi(1920, 1080);
        assertTrue(ProjectionCapturePolicy.validRoi(roi, 1920, 1080));
        assertEquals(0, roi.left);
        assertEquals(1920, roi.right);
        assertTrue(roi.top >= 500);
    }

    @Test public void frameClockRejectsStaleGenerationAndSamplesAtMostFourPerSecond() {
        ProjectionCaptureClock clock = new ProjectionCaptureClock("s", 7);
        assertEquals(ProjectionCaptureClock.Decision.ACCEPT, clock.admit(7, 0, 0));
        assertEquals(ProjectionCaptureClock.Decision.REJECTED, clock.admit(7, 100, 100));
        assertEquals(ProjectionCaptureClock.Decision.ACCEPT, clock.admit(7, 250, 250));
        assertEquals(ProjectionCaptureClock.Decision.STALE, clock.admit(6, 500, 500));
    }

    @Test public void frameClockRejectsBackwardMediaPositionWithoutPoisoningClock() {
        ProjectionCaptureClock clock = new ProjectionCaptureClock("s", 7);

        assertEquals(ProjectionCaptureClock.Decision.ACCEPT, clock.admit(7, 1000, 0));
        assertEquals(ProjectionCaptureClock.Decision.STALE, clock.admit(7, 900, 250));
        assertEquals(ProjectionCaptureClock.Decision.ACCEPT, clock.admit(7, 1100, 500));
    }
}
