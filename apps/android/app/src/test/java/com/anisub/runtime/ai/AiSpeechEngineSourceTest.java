package com.anisub.runtime.ai;

import org.junit.Test;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import static org.junit.Assert.*;

/** Guards the native-load deadline from regressing to a non-cancellable warm-up. */
public class AiSpeechEngineSourceTest {
    @Test public void speakerMismatchIsClassifiedAsModelIncompatible() {
        assertEquals("MODEL_INCOMPATIBLE", AiSpeechEngine.classifyLoadFailure(
                new IllegalArgumentException("MODEL_SPEAKER_MISMATCH")));
        Throwable deep = new IllegalArgumentException("MODEL_SPEAKER_MISMATCH");
        for (int i = 0; i < 24; i++) deep = new RuntimeException("native wrapper", deep);
        assertEquals("MODEL_INCOMPATIBLE", AiSpeechEngine.classifyLoadFailure(deep));
        Throwable cycleStart = new RuntimeException("cycle-start");
        Throwable cycleEnd = new IllegalArgumentException("MODEL_SPEAKER_MISMATCH");
        cycleStart.initCause(cycleEnd);
        cycleEnd.initCause(cycleStart);
        assertEquals("MODEL_INCOMPATIBLE", AiSpeechEngine.classifyLoadFailure(cycleStart));
    }

    @Test public void loadWarmupUsesThePerLoadCancellationToken() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/ai/AiSpeechEngine.java")), StandardCharsets.UTF_8);
        assertTrue("deadline must signal the active load", source.contains("loadCancellation.set(true)"));
        assertTrue("unload must signal an active load", source.contains("loadCancellation = null"));
        assertTrue("native warm-up must observe cancellation", source.contains("loadCancelled::get"));
        assertTrue("cancelled warm-up must not be promoted", source.contains("LOAD_CANCELLED"));
        assertFalse("warm-up must not use an always-false cancellation callback",
                source.contains("warmUpText(pack.language), 1f, () -> false"));
    }

    @Test public void compatibilityGateRunsBeforeNativeModelPreparation() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/ai/AiSpeechEngine.java")), StandardCharsets.UTF_8);
        int gate = source.indexOf("ModelCompatibility.check");
        int prepare = source.indexOf("EspeakData.prepare");
        int construct = source.indexOf("new SherpaSynthesizer");
        assertTrue("native load must select an ABI", source.contains("ModelCompatibility.selectAbi"));
        assertTrue("incompatible model must be explicit", source.contains("MODEL_INCOMPATIBLE"));
        assertTrue("incompatible model must preserve its error code",
                source.contains("failure = classifyLoadFailure(t)")
                        && source.contains("message.contains(\"MODEL_INCOMPATIBLE\")"));
        assertTrue("compatibility gate must precede native preparation", gate >= 0 && gate < prepare && gate < construct);
    }

    @Test public void nativeVoiceLoadAndSmokeUseTheCatalogSampleRateContract() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/ai/AiSpeechEngine.java")), StandardCharsets.UTF_8);
        assertTrue("normal load must pass the declared sample rate",
                source.contains("v.speakerId, selectedSettings, pack.sampleRate"));
        int smoke = source.indexOf("public String smokeTest");
        assertTrue("smoke must pass the declared sample rate",
                smoke >= 0 && source.substring(smoke).contains("pack.voices.get(0).speakerId")
                        && source.substring(smoke).contains("pack.sampleRate"));
    }

    @Test public void smokeCompatibilityGateRunsBeforeNativeModelPreparation() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/ai/AiSpeechEngine.java")), StandardCharsets.UTF_8);
        int smoke = source.indexOf("public String smokeTest");
        int gate = source.indexOf("ModelCompatibility.check", smoke);
        int prepare = source.indexOf("EspeakData.prepare", smoke);
        int construct = source.indexOf("new SherpaSynthesizer", smoke);
        assertTrue("smoke must acquire a verified model before compatibility inspection", smoke >= 0);
        assertTrue("smoke must select the runtime ABI", source.indexOf("ModelCompatibility.selectAbi", smoke) >= smoke);
        assertTrue("smoke compatibility must be checked before native preparation",
                gate >= smoke && gate < prepare && gate < construct);
    }

    @Test public void warmupRejectsNullAndEmptyAudioBeforeReadyPromotion() {
        assertFalse(AiSpeechEngine.warmupAccepted(null));
        assertFalse(AiSpeechEngine.warmupAccepted(new float[0]));
        assertTrue(AiSpeechEngine.warmupAccepted(new float[]{0.1f}));
    }

    @Test public void hostReplacementHasAnOrderedExecutorRetirementSeam() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/ai/AiSpeechEngine.java")), StandardCharsets.UTF_8);
        int release = source.indexOf("public void releaseThen(Runnable after)");
        assertTrue("engine replacement must expose an ordered retirement seam", release >= 0);
        int end = source.indexOf("\n    }", release);
        String method = source.substring(release, end);
        assertTrue("retirement must invalidate and release resident resources first",
                method.contains("unload()") && method.contains("loader.execute"));
        assertTrue("retirement must close the old loader before continuation",
                method.contains("loader.shutdown()"));
        assertTrue("replacement continuation must be queued only after loader shutdown",
                method.indexOf("loader.shutdown()") < method.indexOf("after.run()"));
    }

    @Test public void loadDeadlineRejectionRetiresTheLoadBeforeNativeWork() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/ai/AiSpeechEngine.java")), StandardCharsets.UTF_8);
        int start = source.indexOf("final Runnable timeout");
        int end = source.indexOf("loader.execute(() ->", start);
        String block = source.substring(start, end);
        assertTrue("load deadline must inspect Handler.postDelayed's result",
                block.contains("!main.postDelayed(timeout, LOAD_DEADLINE_MS)"));
        assertTrue("deadline rejection must cancel the load before native work",
                block.contains("loadCancelled.set(true)") && block.contains("return;"));
    }

    @Test public void loaderAdmissionRejectionRetiresLoadingState() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/ai/AiSpeechEngine.java")), StandardCharsets.UTF_8);
        int start = source.indexOf("loader.execute(() ->");
        int end = source.indexOf("\n    /** Chooses the next load", start);
        String block = source.substring(start, end);
        assertTrue("loader shutdown race must be handled explicitly",
                block.contains("catch (RejectedExecutionException"));
        assertTrue("loader rejection must cancel the active load",
                block.contains("loadCancelled.set(true)"));
        assertTrue("loader rejection must retire the load generation",
                block.contains("state = State.FAILED"));
    }

    @Test public void unloadPreservesResidentReleaseWhenLoaderRejects() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/ai/AiSpeechEngine.java")), StandardCharsets.UTF_8);
        int start = source.indexOf("public void unload()");
        int end = source.indexOf("\n    /** Unloads, then runs", start);
        String block = source.substring(start, end);
        assertTrue("resident cleanup must handle a closed loader",
                block.contains("catch (RejectedExecutionException closed)"));
        assertTrue("rejected cleanup must run the same release task inline",
                block.contains("releaseResources.run()"));
        assertTrue("pipeline must stop before the release task is submitted",
                block.indexOf("fp.stop()") < block.indexOf("loader.execute"));
    }

    @Test public void unloadThenRunsItsContinuationWhenLoaderRejects() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/ai/AiSpeechEngine.java")), StandardCharsets.UTF_8);
        int start = source.indexOf("public void unloadThen(Runnable after)");
        int end = source.indexOf("Retires this engine in order", start);
        String block = source.substring(start, end);
        assertTrue("smoke continuation must handle a closed loader",
                block.contains("catch (RejectedExecutionException closed)"));
        assertTrue("closed-loader fallback must invoke the supplied continuation",
                block.contains("after.run()"));
    }

    @Test public void releaseThenPreservesHostContinuationWhenLoaderRejects() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/ai/AiSpeechEngine.java")), StandardCharsets.UTF_8);
        int start = source.indexOf("public void releaseThen(Runnable after)");
        int end = source.indexOf("A short phrase in the pack's language", start);
        String block = source.substring(start, end);
        assertTrue("engine retirement must handle a closed loader",
                block.contains("catch (RejectedExecutionException closed)"));
        assertTrue("retirement fallback must still run the host continuation",
                block.contains("after.run()"));
    }
}
