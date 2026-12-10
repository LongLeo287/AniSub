package com.anisub.runtime.input;

/**
 * Chooses one subtitle input path before a session starts.
 *
 * <p>Direct client text is authoritative. OCR and ASR are opt-in fallbacks
 * only when their producer is both available and authorized. This policy is
 * deliberately a pure decision; an in-flight provider failure must be handled
 * by the session generation gate, not by silently switching input sources.</p>
 */
public final class InputRouter {
    private InputRouter() { }

    public enum Source { DIRECT_TEXT, OCR, ASR, NONE }
    public enum Reason {
        DIRECT_TEXT_AVAILABLE,
        OCR_FALLBACK,
        ASR_FALLBACK,
        NO_AUTHORIZED_SOURCE
    }

    public static final class Availability {
        public final boolean directTextUsable;
        public final boolean ocrAvailable;
        public final boolean ocrAuthorized;
        public final boolean asrAvailable;
        public final boolean asrAuthorized;

        public Availability(boolean directTextUsable, boolean ocrAvailable, boolean ocrAuthorized,
                            boolean asrAvailable, boolean asrAuthorized) {
            this.directTextUsable = directTextUsable;
            this.ocrAvailable = ocrAvailable;
            this.ocrAuthorized = ocrAuthorized;
            this.asrAvailable = asrAvailable;
            this.asrAuthorized = asrAuthorized;
        }
    }

    public static final class Decision {
        public final Source source;
        public final Reason reason;

        private Decision(Source source, Reason reason) {
            this.source = source;
            this.reason = reason;
        }
    }

    public static Decision select(Availability availability) {
        if (availability == null) return none();
        if (availability.directTextUsable) {
            return new Decision(Source.DIRECT_TEXT, Reason.DIRECT_TEXT_AVAILABLE);
        }
        if (availability.ocrAvailable && availability.ocrAuthorized) {
            return new Decision(Source.OCR, Reason.OCR_FALLBACK);
        }
        if (availability.asrAvailable && availability.asrAuthorized) {
            return new Decision(Source.ASR, Reason.ASR_FALLBACK);
        }
        return none();
    }

    private static Decision none() {
        return new Decision(Source.NONE, Reason.NO_AUTHORIZED_SOURCE);
    }
}
