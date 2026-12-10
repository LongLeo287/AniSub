package com.anisub.runtime;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Debug diagnostics retain timing/status but never dump subtitle or wire payload content. */
public class DebugHarnessPrivacySourceTest {
    private static String source() throws Exception {
        return new String(Files.readAllBytes(Paths.get(
                "src/debug/java/com/anisub/runtime/DebugHarnessActivity.java")),
                StandardCharsets.UTF_8);
    }

    @Test public void translationDiagnosticsDoNotFormatRawCueOrTranslationText() throws Exception {
        String source = source();
        assertFalse("translation logs must not format input/output text", source.contains("\"%s\" -> \"%s\""));
        assertFalse("translation logs must not pass cleaned cue text to log", source.contains("TextCleaner.clean(lines[k])"));
        assertTrue("translation logs retain a bounded outcome", source.contains("error == null ? \"ok\" : \"error=\" + error"));
    }

    @Test public void sessionDiagnosticsDoNotDumpTheWholeServicePayload() throws Exception {
        String source = source();
        assertFalse("session logs must not dump the raw reply payload", source.contains("log(\"<- \" + p)"));
        assertTrue("session diagnostics still parse the reply type", source.contains("String type = r.getString(\"type\")"));
    }

    @Test public void gpuiLaunchProbeIsDebugOnlyAndUsesAnExplicitOwnerComponent() throws Exception {
        String source = source();
        assertTrue("debug harness must expose the deterministic GPUI probe", source.contains("case \"open-gpui\""));
        assertTrue("probe must launch the owner NativeActivity explicitly",
                source.contains("new Intent(this, android.app.NativeActivity.class)"));
        assertFalse("probe must not add a service payload", source.contains("putExtra(\"payload\""));
    }

    @Test public void hardsubFixtureReportsOnlyBoundedOutcomeNotRecognizedText() throws Exception {
        String source = source();
        assertTrue(source.contains("case \"ocr-fixture\""));
        assertTrue(source.contains("ocr-fixture accepted="));
        assertFalse(source.contains("ocr-fixture text="));
    }

    @Test public void liveScreenFixtureIsDebugOnlyAndDoesNotLogSubtitleText() throws Exception {
        String source = source();
        assertTrue(source.contains("case \"screen-fixture\""));
        assertTrue(source.contains("screen-fixture rendered"));
        assertTrue(source.contains("postInvalidateDelayed(250L)"));
        assertFalse(source.contains("screen-fixture text="));
    }
}
