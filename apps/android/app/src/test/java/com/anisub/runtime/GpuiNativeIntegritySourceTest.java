package com.anisub.runtime;

import static org.junit.Assert.*;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

/** Source/packaging gate only; digest coverage is not runtime or release acceptance. */
public final class GpuiNativeIntegritySourceTest {
    private static String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }

    @Test public void manifestPinsBothLibrariesForEverySupportedAbi() throws Exception {
        Path manifest = Paths.get("../gpui-native-artifacts.json");
        assertTrue("Missing reviewed GPUI integrity manifest", Files.isRegularFile(manifest));
        JSONObject spec = new JSONObject(read(manifest.toString()));
        assertEquals(1, spec.getInt("schemaVersion"));
        JSONArray libraries = spec.getJSONArray("libraries");
        Set<String> expected = new HashSet<>();
        for (String abi : Arrays.asList("arm64-v8a", "armeabi-v7a", "x86", "x86_64")) {
            expected.add(abi + "/libanisub_gpui.so");
            expected.add(abi + "/libgpui_mobile.so");
        }
        assertEquals(8, libraries.length());
        for (int i = 0; i < libraries.length(); i++) {
            JSONObject lib = libraries.getJSONObject(i);
            String key = lib.getString("abi") + "/" + lib.getString("file");
            assertTrue("Unexpected or duplicate GPUI entry: " + key, expected.remove(key));
            Path binary = Paths.get("../../gpui-android/app/src/main/jniLibs", key);
            assertTrue("Missing GPUI binary: " + key, Files.isRegularFile(binary));
            assertTrue("Size must be positive: " + key, lib.getLong("bytes") > 0);
            assertEquals(key, lib.getLong("bytes"), Files.size(binary));
            assertTrue(key, lib.getString("sha256").matches("[0-9a-f]{64}"));
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream stream = Files.newInputStream(binary)) {
                byte[] buffer = new byte[65536];
                int count;
                while ((count = stream.read(buffer)) != -1) digest.update(buffer, 0, count);
            }
            StringBuilder hex = new StringBuilder();
            for (byte value : digest.digest()) hex.append(String.format("%02x", value & 0xff));
            assertEquals(key, lib.getString("sha256"), hex.toString());
        }
        assertTrue("All ABI/library pairs must be pinned", expected.isEmpty());
    }

    @Test public void gpuiGateChecksRequiredPairsAndSizeAndDigestForSelectedAbis() throws Exception {
        String gradle = read("build.gradle");
        int start = gradle.indexOf("tasks.register('verifyGpuiNativeLibs')");
        assertTrue("Missing GPUI verification task", start >= 0);
        int end = gradle.indexOf("tasks.named('preBuild')", start);
        assertTrue("GPUI gate must be registered before preBuild wiring", end > start);
        String gate = gradle.substring(start, end);
        assertTrue(gate.contains("gpui-native-artifacts.json"));
        assertTrue(gate.contains("packagedAbis"));
        assertTrue(gate.contains("libanisub_gpui.so"));
        assertTrue(gate.contains("libgpui_mobile.so"));
        assertTrue(gate.contains("isFile()"));
        assertTrue(gate.contains("length()"));
        assertTrue(gate.contains("lib.bytes as long"));
        assertTrue(gate.contains("MessageDigest.getInstance('SHA-256')"));
        assertTrue(gate.contains("lib.sha256"));
        assertTrue(gate.contains("throw new GradleException"));
        assertFalse("No opt-out for packaged GPUI libraries", gate.contains("onlyIf"));
    }

    @Test public void preBuildRetainsSherpaGateAndRequiresGpuiGate() throws Exception {
        String gradle = read("build.gradle");
        assertTrue("preBuild must require both native integrity gates", gradle.matches(
                "(?s).*tasks\\.named\\('preBuild'\\)\\s*\\{\\s*dependsOn\\s+'verifyNativeLibs',\\s*'verifyGpuiNativeLibs'\\s*}.*"));
        assertTrue(gradle.contains("tasks.register('verifyNativeLibs')"));
        assertTrue(gradle.contains("nativeSpec.libraries.findAll { packagedAbis.contains(it.abi) }"));
        assertTrue(gradle.contains("def packagedAbis = emulatorAbi ? releaseAbis + [emulatorAbi.toString()] : releaseAbis"));
        assertTrue(gradle.contains("ndk { abiFilters(*packagedAbis) }"));
    }

    @Test public void releaseSigningAndExternalCallerPolicyRemainRestricted() throws Exception {
        String gradle = read("build.gradle");
        assertTrue(gradle.contains("if (releaseSigningConfigured) signingConfig signingConfigs.release"));
        assertTrue(gradle.contains("enableV1Signing true; enableV2Signing true"));
        assertFalse(gradle.matches("(?s).*release\\s*\\{[^}]*signingConfig signingConfigs\\.debug.*"));
        assertEquals(Arrays.asList("com.anibox.tv"), CallerPolicy.clientPackages(false));
        assertFalse(CallerPolicy.trusted(123, new CallerPolicy.Packages() {
            public String[] packagesForUid(int uid) { return new String[]{"com.anibox.tv"}; }
            public boolean sameSignerAsSelf(String name) { return false; }
        }));
    }

    @Test public void releaseSigningSupportsOwnerEnvironmentWithoutEmbeddingSecrets() throws Exception {
        String gradle = read("build.gradle");
        assertTrue(gradle.contains("ANISUB_RELEASE_STORE_FILE"));
        assertTrue(gradle.contains("ANISUB_RELEASE_STORE_PASSWORD"));
        assertTrue(gradle.contains("ANISUB_RELEASE_KEY_ALIAS"));
        assertTrue(gradle.contains("ANISUB_RELEASE_KEY_PASSWORD"));
        assertTrue(gradle.contains("System.getenv"));
        assertTrue(gradle.contains("signingEnvRaw"));
        assertTrue(gradle.contains("signingEnvRaw.values().any { it != null }"));
        assertTrue(gradle.contains("signingEnvPresent"));
        assertTrue(gradle.contains("signingEnvComplete"));
        assertTrue(gradle.contains("signingEnvPresent ? signingEnvValues :"));
        assertTrue(gradle.contains("releaseSigningConfigured"));
        assertTrue(gradle.contains("if (releaseSigningConfigured) signingConfig signingConfigs.release"));
        assertFalse(gradle.contains("password123"));
    }
}
