package com.anisub.runtime.input;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class HardSubtitleCandidatePolicyTest {
    @Test public void acceptsNormalTwoLineSubtitle() {
        assertTrue(HardSubtitleCandidatePolicy.accepts("Xin chào\nChúng ta đi thôi", 2, 22));
    }

    @Test public void rejectsLongSceneTextCandidate() {
        assertFalse(HardSubtitleCandidatePolicy.accepts(repeat('x', 190), 4, 60));
    }

    @Test public void rejectsOverlongSingleLineCandidate() {
        assertFalse(HardSubtitleCandidatePolicy.accepts(repeat('x', 101), 1, 101));
    }

    @Test public void rejectsTooManyLinesAndEmptyText() {
        assertFalse(HardSubtitleCandidatePolicy.accepts("a\nb\nc\nd", 4, 1));
        assertFalse(HardSubtitleCandidatePolicy.accepts("", 0, 0));
    }

    private static String repeat(char value, int count) {
        StringBuilder out = new StringBuilder(count);
        for (int i = 0; i < count; i++) out.append(value);
        return out.toString();
    }
}
