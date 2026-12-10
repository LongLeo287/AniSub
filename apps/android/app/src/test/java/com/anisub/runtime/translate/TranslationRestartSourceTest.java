package com.anisub.runtime.translate;

import org.junit.Test;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Source guards for the Android/ML Kit restart boundary; no native inference is exercised. */
public class TranslationRestartSourceTest {
    private static String source(String file) throws Exception {
        return new String(Files.readAllBytes(Paths.get("src/main/java/com/anisub/runtime/" + file)),
                StandardCharsets.UTF_8);
    }

    @Test public void persistedHintsCannotConfirmInstalledModelsAfterRestart() throws Exception {
        String translation = source("translate/MlKitTranslation.java");
        String constructor = translation.substring(translation.indexOf("public MlKitTranslation("),
                translation.indexOf("static String downloadProblem("));
        assertTrue("persisted names remain display hints", constructor.contains("PREF_MODELS"));
        assertFalse("preferences cannot promote a model to READY", constructor.contains("downloaded.add("));
        assertTrue("restart hints remain separate from verified models", constructor.contains("modelHints.add("));
    }

    @Test public void runtimeHostStartsReadOnlyReconciliationAfterTranslatorConstruction() throws Exception {
        String host = source("RuntimeHost.java");
        int create = host.indexOf("translation = new MlKitTranslation(");
        int refresh = host.indexOf("translation.refresh();", create);
        int controllers = host.indexOf("startAutoDownloads();", create);
        assertTrue("composition root must reconcile even when settings never opens",
                create >= 0 && refresh > create && controllers > refresh);
    }

    @Test public void onlySuccessfulProviderEnumerationReplacesVerifiedState() throws Exception {
        String translation = source("translate/MlKitTranslation.java");
        String refresh = translation.substring(translation.indexOf("public void refresh()"),
                translation.indexOf("public boolean download("));
        int successful = refresh.indexOf("if (task.isSuccessful() && task.getResult() != null)");
        assertTrue("failed enumeration must not promote stale preferences", successful >= 0);
        assertTrue("provider inventory replaces the verified set", refresh.indexOf("downloaded.clear();") > successful);
        assertFalse("reconciliation cannot download models", refresh.contains(".download("));
    }

    @Test public void refreshSnapshotIsRejectedAfterModelMutation() {
        MlKitTranslation.ReconciliationGate gate = new MlKitTranslation.ReconciliationGate();
        MlKitTranslation.ReconciliationGate.Token snapshot = gate.beginRefresh();
        gate.mutated();
        assertFalse("old provider snapshot must not overwrite a newer mutation", gate.accepts(snapshot));
    }

    @Test public void newerRefreshRejectsAnOlderProviderCallback() {
        MlKitTranslation.ReconciliationGate gate = new MlKitTranslation.ReconciliationGate();
        MlKitTranslation.ReconciliationGate.Token old = gate.beginRefresh();
        MlKitTranslation.ReconciliationGate.Token current = gate.beginRefresh();
        assertFalse("older refresh callback must be ignored", gate.accepts(old));
        assertTrue("latest refresh callback remains eligible", gate.accepts(current));
    }

    @Test public void newerModelMutationRejectsAnOlderDeleteCallback() {
        MlKitTranslation.ReconciliationGate gate = new MlKitTranslation.ReconciliationGate();
        MlKitTranslation.ReconciliationGate.Token old = gate.beginMutation();
        MlKitTranslation.ReconciliationGate.Token current = gate.beginMutation();
        assertFalse("older delete callback must be ignored", gate.accepts(old));
        assertTrue("current mutation remains eligible", gate.accepts(current));
    }

    @Test public void deleteCallbackMustRevalidateGenerationBeforeLocalCleanup() throws Exception {
        String source = source("translate/MlKitTranslation.java");
        int delete = source.indexOf("public void delete(String lang, Done done)");
        int token = source.indexOf("ReconciliationGate.Token token", delete);
        int cleanup = source.indexOf("removeLeftovers(lang)", delete);
        int accepted = source.indexOf("reconciliation.accepts(token)", token);
        int retirement = source.indexOf("downloaded.remove(lang)", delete);
        assertTrue("delete callback must capture a mutation token", token >= 0);
        assertTrue("delete callback must revalidate before cleanup", accepted >= 0 && accepted < cleanup);
        assertTrue("delete callback must revalidate before state retirement", accepted >= 0 && accepted < retirement);
    }

    @Test public void deleteSerializesAgainstAnyModelDownload() throws Exception {
        String source = source("translate/MlKitTranslation.java");
        int delete = source.indexOf("public void delete(String lang, Done done)");
        int work = source.indexOf("work.execute(() ->", delete);
        String admission = source.substring(delete, work);
        assertTrue("delete must reject while any model download is active",
                admission.contains("!downloading.isEmpty()"));
        assertFalse("delete must not only guard the same language",
                admission.contains("downloading.contains(lang)"));
    }

    @Test public void downloadCannotStartWhileDeleteMutationIsInFlight() throws Exception {
        String source = source("translate/MlKitTranslation.java");
        int download = source.indexOf("public boolean download(String lang, Done done)");
        int downloadEnd = source.indexOf("public long[] downloadProgress()", download);
        String downloadAdmission = source.substring(download, downloadEnd);
        int delete = source.indexOf("public void delete(String lang, Done done)");
        int deleteEnd = source.indexOf("public long installedBytes", delete);
        String deleteMethod = source.substring(delete, deleteEnd);
        assertTrue("download must observe the delete mutation marker",
                downloadAdmission.contains("deleteInFlight"));
        assertTrue("delete must reserve the single-flight mutation slot",
                deleteMethod.contains("deleteInFlight = true"));
        assertTrue("delete completion must release the mutation slot",
                deleteMethod.contains("deleteInFlight = false"));
    }

    @Test public void downloadCallbackMustRevalidateGenerationBeforeStateRetirement() throws Exception {
        String source = source("translate/MlKitTranslation.java");
        int download = source.indexOf("public boolean download(String lang, Done done)");
        int end = source.indexOf("public long[] downloadProgress()", download);
        String method = source.substring(download, end);
        int callback = method.indexOf("addOnCompleteListener");
        int remove = method.indexOf("downloading.remove(lang)", callback);
        int accepted = method.indexOf("reconciliation.acceptAndMutate(token)", callback);
        assertTrue("download callback must capture a mutation token", method.contains("ReconciliationGate.Token token"));
        assertTrue("download callback must validate its token before local state retirement",
                callback >= 0 && accepted >= 0 && accepted < remove);
    }

    @Test public void rejectedDownloadAdmissionMustReleaseTheReservedState() throws Exception {
        String source = source("translate/MlKitTranslation.java");
        int download = source.indexOf("public boolean download(String lang, Done done)");
        int end = source.indexOf("public long[] downloadProgress()", download);
        String method = source.substring(download, end);
        int execute = method.indexOf("work.execute(() ->");
        int executeEnd = method.lastIndexOf("\n        });\n");
        int rejection = method.indexOf("\n        } catch (RuntimeException e) {", executeEnd);
        assertTrue("download admission must handle executor rejection", rejection > executeEnd);
        String admissionFailure = method.substring(rejection);
        assertTrue("rejected admission must clear the downloading marker",
                admissionFailure.contains("downloading.remove(lang)"));
        assertTrue("rejected admission must report a failed download",
                admissionFailure.contains("done.done(false)"));
        assertTrue("rejected admission must notify observers",
                admissionFailure.contains("changed.run()"));
    }
}
