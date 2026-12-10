package com.anisub.runtime;

import org.junit.Test;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import static org.junit.Assert.*;

/** Keeps the NativeActivity label inherited from the application, without a lint warning. */
public class ManifestLintSourceTest {
    @Test public void gpuiNativeActivityUsesApplicationLabel() throws Exception {
        String manifest = new String(Files.readAllBytes(Paths.get("src/main/AndroidManifest.xml")), StandardCharsets.UTF_8);
        Matcher activity = Pattern.compile("<activity\\s+android:name=\\\"android\\.app\\.NativeActivity\\\"[^>]*>")
                .matcher(manifest);
        assertTrue("GPUI NativeActivity must remain declared", activity.find());
        assertFalse("NativeActivity must inherit the application label", activity.group().contains("android:label="));
    }
}
