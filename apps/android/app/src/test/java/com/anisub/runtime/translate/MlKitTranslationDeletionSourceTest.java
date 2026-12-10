package com.anisub.runtime.translate;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.Test;

import static org.junit.Assert.assertTrue;

/** Source contract for fail-closed ML Kit model deletion. */
public final class MlKitTranslationDeletionSourceTest {
    @Test public void failedProviderDeleteCannotRetireLocalModelState() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/translate/MlKitTranslation.java")),
                StandardCharsets.UTF_8);
        int callback = source.indexOf("addOnCompleteListener(work, task -> {");
        int cleanup = source.indexOf("removeLeftovers(lang)", callback);
        int success = source.indexOf("task.isSuccessful()", callback);
        int retire = source.indexOf("downloaded.remove(lang)", callback);
        assertTrue("delete callback must exist", callback >= 0);
        assertTrue("provider success must gate leftover cleanup", success >= 0 && success < cleanup);
        assertTrue("provider success must gate local state retirement", success >= 0 && success < retire);
    }

    @Test public void deleteFailureStillNotifiesStateObservers() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/translate/MlKitTranslation.java")),
                StandardCharsets.UTF_8);
        int delete = source.indexOf("public void delete(String lang, Done done)");
        int post = source.indexOf("main.post(() -> {", delete);
        int done = source.indexOf("if (done != null)", post);
        assertTrue("delete completion must exist", delete >= 0 && post >= 0 && done > post);
        String completion = source.substring(post, done);
        assertTrue("successful deletion still persists its verified state",
                completion.contains("if (result) persist();"));
        int notify = completion.indexOf("changed.run();");
        assertTrue("provider failure must also notify the observer", notify >= 0);
        assertTrue("observer notification must not be nested in success-only persistence",
                notify > completion.indexOf("if (result) persist();"));
    }
}
