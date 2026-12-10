package com.anisub.runtime.input;

/** Immutable display geometry for the user-selected subtitle crop. */
public final class ProjectionCaptureConfig {
    private ProjectionCaptureConfig() { }

    /** Conservative TV default: the lower 40% of a 16:9 display. */
    public static SubtitleInputPipeline.Roi defaultRoi(int width, int height) {
        if (!ProjectionCapturePolicy.validDisplay(width, height)) return null;
        int top = Math.max(0, height - Math.max(1, Math.round(height * .40f)));
        SubtitleInputPipeline.Roi roi = new SubtitleInputPipeline.Roi(0, top, width, height);
        return ProjectionCapturePolicy.validRoi(roi, width, height) ? roi : null;
    }
}
