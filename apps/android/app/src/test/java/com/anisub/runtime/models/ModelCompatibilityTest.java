package com.anisub.runtime.models;

import java.security.MessageDigest;
import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class ModelCompatibilityTest {
    private static final String DIGEST =
            "ca978112ca1bbdcafac231b39a23dc4da786eff8147c4e72b9807785afee48bb";

    private ModelManifest manifest(String provider, int providerMin, int providerMax,
                                   int androidMin, int androidMax, String... abis) {
        return new ModelManifest.Builder("voice", "1")
                .provider(provider, providerMin, providerMax)
                .compatibility(androidMin, androidMax, Arrays.asList(abis))
                .assets(Arrays.asList(new ModelManifest.Asset(
                        "weights.bin", 1, DIGEST, "weights", "test", "ref")))
                .build();
    }

    @Test public void exactRuntimeIsCompatible() {
        ModelCompatibility.Result result = ModelCompatibility.check(
                manifest("sherpa", 2, 3, 23, 35, "arm64-v8a"),
                34, "arm64-v8a", "sherpa", 2);
        assertEquals(ModelCompatibility.Reason.COMPATIBLE, result.reason);
        assertTrue(result.compatible());
    }

    @Test public void everyCompatibilityDimensionFailsClosed() {
        ModelManifest bounded = manifest("sherpa", 2, 3, 23, 35, "arm64-v8a");
        assertTrue(ModelCompatibility.check(bounded, 23, "arm64-v8a", "sherpa", 2).compatible());
        assertTrue(ModelCompatibility.check(bounded, 35, "arm64-v8a", "sherpa", 3).compatible());
        assertReason(ModelCompatibility.Reason.ANDROID_API,
                ModelCompatibility.check(manifest("sherpa", 1, 1, 23, 33, "arm64-v8a"),
                        34, "arm64-v8a", "sherpa", 1));
        assertReason(ModelCompatibility.Reason.ANDROID_API,
                ModelCompatibility.check(bounded, 22, "arm64-v8a", "sherpa", 2));
        assertReason(ModelCompatibility.Reason.ABI,
                ModelCompatibility.check(manifest("sherpa", 1, 1, 23, 35, "arm64-v8a"),
                        34, "armeabi-v7a", "sherpa", 1));
        assertReason(ModelCompatibility.Reason.PROVIDER,
                ModelCompatibility.check(manifest("sherpa", 1, 1, 23, 35, "arm64-v8a"),
                        34, "arm64-v8a", "other", 1));
        assertReason(ModelCompatibility.Reason.PROVIDER_API,
                ModelCompatibility.check(manifest("sherpa", 2, 3, 23, 35, "arm64-v8a"),
                        34, "arm64-v8a", "sherpa", 1));
        assertReason(ModelCompatibility.Reason.PROVIDER_API,
                ModelCompatibility.check(manifest("sherpa", 2, 3, 23, 35, "arm64-v8a"),
                        34, "arm64-v8a", "sherpa", 4));
    }

    @Test public void missingInputsAndPortableAbiAreExplicit() {
        assertReason(ModelCompatibility.Reason.INVALID_INPUT,
                ModelCompatibility.check(null, 34, "arm64-v8a", "sherpa", 1));
        assertReason(ModelCompatibility.Reason.INVALID_INPUT,
                ModelCompatibility.check(manifest("sherpa", 1, 1, 23, 35, "arm64-v8a"),
                        34, "", "sherpa", 1));
        assertReason(ModelCompatibility.Reason.INVALID_INPUT,
                ModelCompatibility.check(manifest("sherpa", 1, 1, 23, 35, "arm64-v8a"),
                        34, null, "sherpa", 1));
        assertReason(ModelCompatibility.Reason.INVALID_INPUT,
                ModelCompatibility.check(manifest("sherpa", 1, 1, 23, 35, "arm64-v8a"),
                        34, "arm64-v8a", null, 1));
        assertReason(ModelCompatibility.Reason.INVALID_INPUT,
                ModelCompatibility.check(manifest("sherpa", 1, 1, 23, 35, "arm64-v8a"),
                        34, "arm64-v8a", "", 1));
        assertReason(ModelCompatibility.Reason.INVALID_INPUT,
                ModelCompatibility.check(manifest("sherpa", 1, 1, 23, 35, "arm64-v8a"),
                        34, "arm64-v8a", "sherpa", 0));
        assertReason(ModelCompatibility.Reason.INVALID_INPUT,
                ModelCompatibility.check(manifest("sherpa", 1, 1, 23, 35, "arm64-v8a"),
                        0, "arm64-v8a", "sherpa", 1));
        ModelCompatibility.Result portable = ModelCompatibility.check(
                manifest("sherpa", 1, 1, 23, 35), 34, "arm64-v8a", "sherpa", 1);
        assertEquals(ModelCompatibility.Reason.COMPATIBLE, portable.reason);
    }

    @Test public void abiSelectionUsesRuntimeOrderAndFailsClosed() {
        ModelManifest nativeOnly = manifest("sherpa", 1, 1, 23, 35, "arm64-v8a", "x86");
        assertEquals("x86", ModelCompatibility.selectAbi(nativeOnly,
                new String[]{"x86_64", "x86"}));
        assertNull(ModelCompatibility.selectAbi(nativeOnly, new String[]{"x86_64"}));

        ModelManifest portable = manifest("sherpa", 1, 1, 23, 35);
        assertEquals("x86_64", ModelCompatibility.selectAbi(portable,
                new String[]{"x86_64", "x86"}));
        assertNull(ModelCompatibility.selectAbi(nativeOnly, null));
    }

    private static void assertReason(ModelCompatibility.Reason expected,
                                     ModelCompatibility.Result actual) {
        assertEquals(expected, actual.reason);
        assertFalse(actual.compatible());
    }
}
