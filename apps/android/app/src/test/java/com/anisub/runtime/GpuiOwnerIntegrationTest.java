package com.anisub.runtime;

import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.Test;

/** The GPUI surface must be an explicit activity of the owner APK, not a trusted third-party package. */
public final class GpuiOwnerIntegrationTest {
    @Test public void ownerManifestDeclaresNativeActivityAndPinnedLibraryName() throws Exception {
        String manifest = new String(Files.readAllBytes(Paths.get("src/main/AndroidManifest.xml")), StandardCharsets.UTF_8);
        assertTrue(manifest.contains("android:name=\"android.app.NativeActivity\""));
        assertTrue(manifest.contains("android:name=\"android.app.lib_name\""));
        assertTrue(manifest.contains("android:value=\"anisub_gpui\""));
    }

    @Test public void ownerBuildUsesTheGPUIJniDirectoryWithoutChangingExternalTrust() throws Exception {
        String gradle = new String(Files.readAllBytes(Paths.get("build.gradle")), StandardCharsets.UTF_8);
        assertTrue(gradle.contains("gpui-android/app/src/main/jniLibs"));
        assertTrue(CallerPolicy.clientPackages(false).size() == 1);
    }

    @Test public void ownerBridgeIdentifiesItselfAsReadOnlyObserver() throws Exception {
        String bridge = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubNativeBridge.java")), StandardCharsets.UTF_8);
        assertTrue(bridge.contains("put(\"role\", \"owner-ui\")"));
    }

    @Test public void gpuiSettingsRouteIsLocalNavigationWithNoMessengerPayload() throws Exception {
        String bridge = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubNativeBridge.java")), StandardCharsets.UTF_8);
        assertTrue(bridge.contains("public static void openSettings(Context context)"));
        assertTrue(bridge.contains("new Intent(context, SettingsActivity.class)"));
        assertTrue(bridge.contains("context.startActivity(intent)"));
        int start = bridge.indexOf("openSettings(Context context)");
        int end = bridge.indexOf("    private void bind()", start);
        assertTrue(start >= 0 && end > start);
        assertTrue(!bridge.substring(start, end).contains("Messenger"));
        assertTrue(!bridge.substring(start, end).contains("payload"));
    }

    @Test public void gpuiHostStopsOwnerBridgeWhenNativeLoopReturns() throws Exception {
        String host = new String(Files.readAllBytes(Paths.get(
                "../../gpui-android/src/lib.rs")), StandardCharsets.UTF_8);
        assertTrue(host.contains("start_native_bridge();"));
        assertTrue(host.contains("stop_native_bridge();"));
    }

    @Test public void gpuiHostClearsTheProcessLocalBridgeQueueAtActivityBoundaries() throws Exception {
        String host = new String(Files.readAllBytes(Paths.get(
                "../../gpui-android/src/lib.rs")), StandardCharsets.UTF_8);
        assertTrue(host.contains("clear_bridge_event_queue();"));
        assertTrue(host.indexOf("clear_bridge_event_queue();")
                < host.indexOf("start_native_bridge();"));
        assertTrue(host.lastIndexOf("clear_bridge_event_queue();")
                > host.indexOf("stop_native_bridge();"));
    }

    @Test public void connectionGenerationFailsClosedAtExhaustion() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/ConnectionGeneration.java")), StandardCharsets.UTF_8);
        assertTrue(source.contains("current == Long.MAX_VALUE"));
        assertTrue(source.contains("private boolean exhausted"));
        assertTrue(source.contains("return 0;"));
        assertTrue(source.contains("!exhausted"));
    }

    @Test public void ownerBridgeProjectsCapabilitiesToTheReadOnlyUiObserver() throws Exception {
        String decoder = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/NativeServiceEventDecoder.java")), StandardCharsets.UTF_8);
        String host = new String(Files.readAllBytes(Paths.get(
                "../../gpui-android/src/lib.rs")), StandardCharsets.UTF_8);
        assertTrue(decoder.contains("Kind.CAPABILITIES"));
        assertTrue(decoder.contains("capabilityState(object)"));
        assertTrue(host.contains("event.kind == \"CAPABILITIES\""));
        assertTrue(host.contains("revision < 0 && kind != \"CAPABILITIES\" && kind != \"DISCONNECTED\""));
    }

    @Test public void gpuiJniCallbackUsesTheCallFrameStringConversionPath() throws Exception {
        String host = new String(Files.readAllBytes(Paths.get(
                "../../gpui-android/src/lib.rs")), StandardCharsets.UTF_8);
        assertTrue(host.contains(
                "raw: jni::sys::jstring"));
        assertTrue(host.contains(
                "jni::objects::JString::from_raw(env, raw)"));
        assertTrue(host.contains(".mutf8_chars(env)"));
        assertTrue(!host.contains(
                "gpui_mobile::android::jni::get_string(env, &object)"));
    }

    @Test public void ownerBridgeProjectsServiceDisconnectAsASeparateLocalLifecycleEvent() throws Exception {
        String bridge = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubNativeBridge.java")), StandardCharsets.UTF_8);
        String host = new String(Files.readAllBytes(Paths.get(
                "../../gpui-android/src/lib.rs")), StandardCharsets.UTF_8);
        assertTrue(bridge.contains("emit(generation, \"DISCONNECTED\", null, -1, null, \"SERVICE_DISCONNECTED\", null, null)"));
        assertTrue(bridge.contains("emit(connectionGeneration.advance(), \"DISCONNECTED\", null, -1, null,"));
        assertTrue(host.contains("kind != \"DISCONNECTED\""));
        assertTrue(host.contains("if generation <= 0"));
        assertTrue(host.contains("generation: generation as u64"));
        assertTrue(host.contains("pub fn disconnected()"));
    }

    @Test public void ownerBridgeUsesAReplyChannelGenerationToDropLateServiceReplies() throws Exception {
        String bridge = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubNativeBridge.java")), StandardCharsets.UTF_8);
        assertTrue(bridge.contains("private final ConnectionGeneration connectionGeneration"));
        assertTrue(bridge.contains("connectionGeneration.advance()"));
        assertTrue(bridge.contains("connectionGeneration.invalidate()"));
        assertTrue(bridge.contains("onReply(long generation, Message message)"));
        assertTrue(bridge.contains("connectionGeneration.accepts(generation)"));
        assertTrue(bridge.contains("emit(generation, decoded.kind.name()"));
        assertTrue(bridge.contains("nativeServiceEvent(long generation, String kind"));
        assertTrue(bridge.contains("new Messenger(new Handler(Looper.getMainLooper())"));
    }

    @Test public void ownerBridgeRejectsCallbacksFromInactiveInstances() throws Exception {
        String bridge = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubNativeBridge.java")), StandardCharsets.UTF_8);
        assertTrue(bridge.contains("private boolean isCurrent()"));
        assertTrue(bridge.contains("if (!isCurrent()) return;"));
        assertTrue(bridge.contains("if (active != this) return;"));
    }

    @Test public void externalPeerDeathNotifiesOwnerBeforeSessionReset() throws Exception {
        String service = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8);
        assertTrue(service.contains("ownerSessionClosed(session, revision)"));
        assertTrue(service.contains("private void disconnectExternalPeer()"));
    }

    @Test public void closeInvalidatesTheCapabilitySnapshotBeforeRebroadcast() throws Exception {
        String service = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8);
        assertTrue(service.contains("ownerSessionClosed(id, rev);"));
        assertTrue(service.contains("lastCapabilities = null; capabilities();"));
    }

    @Test public void serviceRestrictsOwnerRoleToItsOwnUid() throws Exception {
        String service = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/anisub/runtime/AniSubService.java")), StandardCharsets.UTF_8);
        assertTrue(service.contains("trustedOwner(message.sendingUid)"));
    }
}
