package com.anisub.runtime;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Source seam for privacy-safe exact OCR verification of the fixed debug fixture. */
public class DebugHarnessOcrExactSourceTest {
    private static String source() throws Exception {
        Path path = Paths.get("src/debug/java/com/anisub/runtime/DebugHarnessActivity.java");
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test public void comparesTheFixedFixtureWithoutLoggingSubtitleText() throws Exception {
        String source = source();
        assertTrue(source.contains("expectedText = \"你好，世界\""));
        assertTrue(source.contains("fixtureComparable"));
        assertTrue(source.contains("fixtureMatchesExpected"));
        assertTrue(source.contains("expectedText.equals(text)"));
        assertTrue(source.contains("ocr-fixture accepted="));
        assertTrue(source.contains("verbatimMatch"));
        assertTrue(source.contains("normalizedMatch"));
        assertFalse(source.contains("\" exact=\""));
        assertFalse(source.contains("ocr-fixture accepted=true text="));
        assertFalse(source.contains("Log.i(TAG, text"));
    }
}
