package com.anisub.runtime;

/**
 * Bounded, clock-injected progress guard for one translation-model download.
 * It observes downloaded bytes, not wall-clock completion, so a slow but
 * progressing provider is never failed merely because the model is large.
 */
public final class ModelDownloadWatchdog {
    public enum Decision { PROGRESS, WAIT, STALLED, TELEMETRY_STALLED }

    private final long stallMs;
    private long lastBytes = Long.MIN_VALUE;
    private long lastChangeAt = -1L;
    private long unknownSince = -1L;

    public ModelDownloadWatchdog(long stallMs) {
        if (stallMs <= 0L) throw new IllegalArgumentException("stallMs");
        this.stallMs = stallMs;
    }

    public synchronized Decision observe(long downloadedBytes, long nowMs) {
        if (downloadedBytes < 0L || nowMs < 0L) throw new IllegalArgumentException("progress");
        unknownSince = -1L;
        if (lastChangeAt < 0L || downloadedBytes != lastBytes) {
            lastBytes = downloadedBytes;
            lastChangeAt = nowMs;
            return Decision.PROGRESS;
        }
        return nowMs - lastChangeAt >= stallMs ? Decision.STALLED : Decision.WAIT;
    }

    /** Keeps the last known timer when the provider cannot expose a matching row. */
    public synchronized Decision observeUnknown(long nowMs) {
        if (nowMs < 0L) throw new IllegalArgumentException("nowMs");
        if (unknownSince < 0L) unknownSince = nowMs;
        // The provider's clock is temporarily unobservable; do not carry an
        // old timestamp across that gap and fail immediately when the row
        // becomes visible again.
        lastChangeAt = nowMs;
        return nowMs - unknownSince >= stallMs ? Decision.TELEMETRY_STALLED : Decision.WAIT;
    }
}
