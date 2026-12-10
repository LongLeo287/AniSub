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
        int allSuccess = source.indexOf("Tasks.whenAllSuccess(");
        int callback = source.indexOf("addOnSuccessListener", allSuccess);
        assertTrue(allSuccess >= 0);
        assertTrue(callback > allSuccess);
        assertTrue(source.indexOf("latinTask", allSuccess) < callback);
        assertTrue(source.indexOf("chineseTask", allSuccess) < callback);
        assertTrue(source.indexOf("japaneseTask", allSuccess) < callback);
        assertTrue(source.indexOf("koreanTask", allSuccess) < callback);
        assertTrue(source.contains("japanese.close()"));
        assertTrue(source.contains("korean.close()"));
    }
}
