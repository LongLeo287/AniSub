package com.anisub.runtime.models;

import java.util.List;

/**
 * Pure, fail-closed compatibility decision for a verified model manifest.
 *
 * This class does not load native code, inspect the filesystem or select a
 * fallback model. The host must complete this decision before handing a model
 * to a provider, and must treat every non-COMPATIBLE result as unavailable.
 */
public final class ModelCompatibility {
    public enum Reason {
        COMPATIBLE,
        INVALID_INPUT,
        ANDROID_API,
        ABI,
        PROVIDER,
        PROVIDER_API
    }

    public static final class Result {
        public final Reason reason;

        private Result(Reason reason) {
            this.reason = reason;
        }

        public boolean compatible() {
            return reason == Reason.COMPATIBLE;
        }
    }

    private ModelCompatibility() { }

    /**
     * Checks runtime identity and ranges exactly as declared by the manifest.
     * Missing identity values fail closed; an empty ABI list is an explicit
     * portable-model declaration and therefore imposes no ABI restriction.
     */
    public static Result check(ModelManifest manifest, int androidApi, String abi,
                               String providerId, int providerApi) {
        if (manifest == null || androidApi < 1 || empty(abi) || empty(providerId) || providerApi < 1)
            return result(Reason.INVALID_INPUT);
        if (androidApi < manifest.androidApiMin || androidApi > manifest.androidApiMax)
            return result(Reason.ANDROID_API);
        List<String> allowedAbis = manifest.nativeAbis;
        if (!allowedAbis.isEmpty() && !allowedAbis.contains(abi)) return result(Reason.ABI);
        if (!providerId.equals(manifest.providerId)) return result(Reason.PROVIDER);
        if (providerApi < manifest.providerApiMin || providerApi > manifest.providerApiMax)
            return result(Reason.PROVIDER_API);
        return result(Reason.COMPATIBLE);
    }

    /**
     * Selects the first runtime ABI accepted by the manifest. Android orders
     * {@code SUPPORTED_ABIS} by preference, so this preserves the platform's
     * deterministic choice while still allowing a secondary ABI such as x86
     * on an x86_64 emulator. Returns null when the inputs or intersection are
     * invalid.
     */
    public static String selectAbi(ModelManifest manifest, String[] supportedAbis) {
        if (manifest == null || supportedAbis == null) return null;
        for (String abi : supportedAbis) {
            if (!empty(abi)) {
                if (manifest.nativeAbis.isEmpty() || manifest.nativeAbis.contains(abi)) return abi;
            }
        }
        return null;
    }

    private static Result result(Reason reason) {
        return new Result(reason);
    }

    private static boolean empty(String value) {
        return value == null || value.isEmpty();
    }
}
