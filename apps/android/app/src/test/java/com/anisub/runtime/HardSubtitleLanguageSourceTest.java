package com.anisub.runtime;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.Assert.assertTrue;

/** Source seam for the bundled script recognizers used by Android hardsub OCR. */
public class HardSubtitleLanguageSourceTest {
    private static String ocrSource() throws Exception {
        Path path = Paths.get("src/main/java/com/anisub/runtime/input/HardSubtitleOcr.java");
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String gradleSource() throws Exception {
        Path path = Paths.get("build.gradle");
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test public void bundlesJapaneseAndKoreanRecognizersAlongsideExistingScripts() throws Exception {
        String gradle = gradleSource();
        assertTrue(gradle.contains("com.google.mlkit:text-recognition-japanese:16.0.1"));
        assertTrue(gradle.contains("com.google.mlkit:text-recognition-korean:16.0.1"));
        String source = ocrSource();
        assertTrue(source.contains("JapaneseTextRecognizerOptions"));
        assertTrue(source.contains("KoreanTextRecognizerOptions"));
    }

    @Test public void allBundledRecognizersJoinTheSameBoundedRecognitionAndCloseLifecycle()
            throws Exception {
        String source = ocrSource();
        int allComplete = source.indexOf("Tasks.whenAllComplete(");
        int callback = source.indexOf("addOnSuccessListener", allComplete);
        assertTrue(allComplete >= 0);
        assertTrue(callback > allComplete);
        assertTrue(source.indexOf("chineseTask", allComplete) < callback);
        assertTrue(source.indexOf("japaneseTask", allComplete) < callback);
        assertTrue(source.indexOf("koreanTask", allComplete) < callback);
        assertTrue(source.contains("task.isSuccessful()"));
        assertTrue(source.contains("japanese.close()"));
        assertTrue(source.contains("korean.close()"));
    }
}
