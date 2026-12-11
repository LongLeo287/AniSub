package com.anisub.runtime;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.Assert.assertTrue;

/** Source seam for script-aware selection among local hardsub OCR results. */
public class HardSubtitleSelectorSourceTest {
    private static String source() throws Exception {
        Path path = Paths.get("src/main/java/com/anisub/runtime/input/HardSubtitleOcr.java");
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test public void selectorUsesScriptEvidenceBeforeConfidenceAndLength() throws Exception {
        String source = source();
        assertTrue(source.contains("expectedScriptEvidence"));
        assertTrue(source.contains("recognizer.equals(\"chinese\")"));
        assertTrue(source.contains("recognizer.equals(\"japanese\")"));
        assertTrue(source.contains("recognizer.equals(\"korean\")"));
        assertTrue(source.contains("new Recognition(\"\", 0f, \"\")"));
        assertTrue(source.indexOf("evidence > bestEvidence")
                < source.indexOf("candidate.confidence > best.confidence"));
        assertTrue(source.contains("confidence > best.confidence"));
        assertTrue(source.contains("current.text.length() > best.text.length()"));
    }
}
