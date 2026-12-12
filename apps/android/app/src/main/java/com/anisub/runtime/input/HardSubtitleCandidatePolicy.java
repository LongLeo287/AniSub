package com.anisub.runtime.input;

/** Bounded shape gate for OCR text before it can enter the narration pipeline. */
public final class HardSubtitleCandidatePolicy {
    public static final int MAX_LINES = 3;
    public static final int MAX_LINE_UNITS = 96;
    public static final int MAX_TEXT_UNITS = 180;

    private HardSubtitleCandidatePolicy() { }

    /**
     * Accepts the normal bounded shape of an on-screen subtitle. This is a
     * false-positive guard, not an OCR accuracy proof: script and confidence
     * are evaluated by the recognizer before this gate is called.
     */
    public static boolean accepts(String text, int lineCount, int longestLineUnits) {
        if (text == null || text.trim().isEmpty()) return false;
        if (lineCount < 1 || lineCount > MAX_LINES) return false;
        if (longestLineUnits < 1 || longestLineUnits > MAX_LINE_UNITS) return false;
        return text.length() <= MAX_TEXT_UNITS;
    }
}
