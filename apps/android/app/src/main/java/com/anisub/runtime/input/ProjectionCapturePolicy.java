package com.anisub.runtime.input;

import android.app.Activity;

/** Pure admission policy for the explicit MediaProjection producer. */
public final class ProjectionCapturePolicy {
    public static final long MIN_SAMPLE_INTERVAL_MS = 250L;
    private static final int MAX_DISPLAY_WIDTH = 1920;
    private static final int MAX_DISPLAY_HEIGHT = 1080;

    public enum Decision { ACCEPT, REJECTED }

    private ProjectionCapturePolicy() { }

    public static Decision admit(int resultCode, boolean consentTokenPresent,
                                 int width, int height) {
        return resultCode == Activity.RESULT_OK && consentTokenPresent
                && validDisplay(width, height) ? Decision.ACCEPT : Decision.REJECTED;
    }

    public static boolean validDisplay(int width, int height) {
        return width > 0 && width <= MAX_DISPLAY_WIDTH && height > 0 && height <= MAX_DISPLAY_HEIGHT;
    }

    /** The ROI must be bounded to at most half of the display; full-screen OCR is never admitted. */
    public static boolean validRoi(SubtitleInputPipeline.Roi roi, int width, int height) {
        if (roi == null || !validDisplay(width, height) || !roi.fits(width, height)) return false;
        long area = (long) (roi.right - roi.left) * (roi.bottom - roi.top);
        return area > 0 && area <= ((long) width * height) / 2L;
    }

    public static boolean shouldSample(long lastSampleElapsedMs, long nowElapsedMs) {
        return nowElapsedMs >= 0 && (lastSampleElapsedMs < 0
                || nowElapsedMs - lastSampleElapsedMs >= MIN_SAMPLE_INTERVAL_MS);
    }
}
