package com.anisub.runtime;

import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.Test;

/** Source contract for safe asynchronous voice-store recovery. */
public class RuntimeHostSourceTest {
    private static String source() throws Exception {
        return new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/RuntimeHost.java")), StandardCharsets.UTF_8);
    }

    @Test public void resetWaitsForEngineReleaseAndRejectsDuplicates() throws Exception {
        String source = source();
        int reset = source.indexOf("boolean resetStore()");
        int end = source.indexOf("private static void deleteTree", reset);
        String method = source.substring(reset, end);
        int unload = method.indexOf("engine.releaseThen(");
        int delete = method.indexOf("deleteTree(root, 0)");
        assertTrue("reset must schedule unload completion before deleting the voice root", unload >= 0 && delete > unload);
        assertTrue("reset must guard another request while completion is pending",
                method.contains("storeResetting"));
    }

    @Test public void resetCompletionReopensBeforeNotifyingAndRejectsCatalogOrBusyRuntime() throws Exception {
        String source = source();
        int reset = source.indexOf("boolean resetStore()");
        int end = source.indexOf("private static void deleteTree", reset);
        String method = source.substring(reset, end);
        assertTrue("catalog apply/download must block a store reset",
                method.contains("catalogApplying") && method.contains("catalogs.busy()"));
        assertTrue("completion must reopen the store before listener notification",
                method.indexOf("openStore()") > method.indexOf("deleteTree(root, 0)")
                        && method.indexOf("changed()") > method.indexOf("openStore()"));
        assertTrue("reset admission must reject active pack work", method.contains("anyPackBusy()"));
    }

    @Test public void pendingResetBlocksEveryModelAndSessionAdmission() throws Exception {
        String source = source();
        int session = source.indexOf("boolean beginSession()");
        int preview = source.indexOf("boolean beginPreview(");
        int voice = source.indexOf("String downloadPackError(");
        int model = source.indexOf("boolean startModelDownload(");
        int catalog = source.indexOf("boolean refreshCatalog()");
        assertTrue("session admission must wait for reset completion",
                source.indexOf("storeResetting", session) < source.indexOf("residency.session()", session));
        assertTrue("preview admission must wait for reset completion",
                source.indexOf("storeResetting", preview) < source.indexOf("residency.preview()", preview));
        assertTrue("voice download admission must wait for reset completion",
                source.indexOf("storeResetting", voice) < source.indexOf("m.download", voice));
        assertTrue("translation model admission must wait for reset completion",
                source.indexOf("storeResetting", model) < source.indexOf("translation.download", model));
        assertTrue("catalog refresh admission must wait for reset completion",
                source.indexOf("storeResetting", catalog) < source.indexOf("catalogs.begin", catalog));
    }

    @Test public void resetAdmissionChecksShareRuntimeHostMonitor() throws Exception {
        String source = source();
        assertTrue(source.contains("public synchronized boolean startModelDownload("));
        assertTrue(source.contains("public synchronized boolean beginSession()"));
        assertTrue(source.contains("public synchronized boolean beginPreview("));
        assertTrue(source.contains("public synchronized String deletePack("));
        assertTrue(source.contains("public synchronized String downloadPackError("));
        assertTrue(source.contains("public synchronized boolean downloadPack("));
        assertTrue(source.contains("public synchronized String clearSafeCache()"));
        assertTrue(source.contains("public synchronized boolean refreshCatalog()"));
        assertTrue(source.contains("synchronized (RuntimeHost.this)"));
    }

    @Test public void packDownloadCannotEnterWhileMaintenanceOwnsResidency() throws Exception {
        String source = source();
        int start = source.indexOf("String downloadPackError(");
        int end = source.indexOf("public static final class StorageSnapshot", start);
        String method = source.substring(start, end);
        int gate = method.indexOf("synchronized(residency)");
        int owner = method.indexOf("residency.owner() != ResidencyGate.Owner.IDLE");
        int download = method.indexOf("m.download(true)");
        assertTrue("pack download must serialize admission with maintenance", gate >= 0 && owner >= 0);
        assertTrue("download must be admitted only after the residency check", owner < download);
    }

    @Test public void packDownloadExposesTheAdmissionErrorForSettings() throws Exception {
        String source = source();
        int start = source.indexOf("String downloadPackError(");
        int end = source.indexOf("public synchronized boolean downloadPack(", start);
        assertTrue("the detailed admission path must exist", start >= 0 && end > start);
        String method = source.substring(start, end);
        assertTrue("preflight failure must preserve the manager error", method.contains("m.status().error"));
        assertTrue("the legacy boolean API must delegate to the detailed path",
                source.substring(end).contains("downloadPackError(id)"));
    }

    @Test public void queuedCatalogApplyRechecksResetUnderHostMonitor() throws Exception {
        String source = source();
        int apply = source.indexOf("Runnable apply=()->main.post");
        int next = source.indexOf("if(storeResetting||sessionActive||previewActive()||anyPackBusy())", apply);
        String callback = source.substring(apply, next + 100);
        assertTrue(callback.contains("synchronized (RuntimeHost.this)"));
        assertTrue(callback.contains("storeResetting"));
    }

    @Test public void catalogReplacementAlsoRetiresTheOldEngineExecutor() throws Exception {
        String source = source();
        int apply = source.indexOf("private synchronized void applyCatalogWhenIdle()");
        int end = source.indexOf("/** True when AniBox", apply);
        String method = source.substring(apply, end);
        assertTrue("catalog replacement must wait for ordered engine retirement",
                method.contains("engine.releaseThen("));
        assertTrue("catalog replacement must not use the non-retiring unload seam",
                !method.contains("engine.unloadThen("));
    }

    @Test public void voiceManagersPreflightRuntimeCompatibilityBeforeDownload() throws Exception {
        String source = source();
        assertTrue("composition root must inject the compatibility gate",
                source.contains("this::packCompatible"));
        int gate = source.indexOf("private boolean packCompatible(");
        int end = source.indexOf("/** The Vietnamese", gate);
        String method = source.substring(gate, end);
        assertTrue("preflight must select an ABI from the runtime",
                method.contains("ModelCompatibility.selectAbi") && method.contains("Build.SUPPORTED_ABIS"));
        assertTrue("preflight must check the pack provider contract",
                method.contains("ModelCompatibility.check") && method.contains("pack.engine"));
    }
}
