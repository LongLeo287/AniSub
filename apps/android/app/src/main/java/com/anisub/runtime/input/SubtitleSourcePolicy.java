package com.anisub.runtime.input;

/**
 * Per-session source selection for direct text and burned-in subtitle input.
 *
 * <p>OCR is the fallback while no accepted text cue has been observed. An
 * empty snapshot is deliberately not treated as proof that a text track is
 * absent: AniBox may send it before its provider resolves a track. Once a
 * direct cue is accepted, direct text is authoritative and OCR is no longer
 * admitted for that session/revision.</p>
 */
public final class SubtitleSourcePolicy {
    public enum Source { UNKNOWN, SOFTSUB }

    private String sessionId;
    private long generation = -1L;
    private Source source = Source.UNKNOWN;

    public void start(String sessionId, long generation) {
        if (sessionId == null || sessionId.trim().isEmpty() || generation < 0L) {
            throw new IllegalArgumentException("session");
        }
        this.sessionId = sessionId;
        this.generation = generation;
        this.source = Source.UNKNOWN;
    }

    /** Empty snapshots are intentionally informational only. */
    public void observeEmptySnapshot() {
        // Keep UNKNOWN so OCR remains the automatic fallback.
    }

    /**
     * Marks direct text authoritative and reports whether this call changed the
     * source. The transition is intentionally one-shot so the service can clean
     * up OCR work exactly once when a provider track appears late.
     */
    public boolean observeAcceptedSoftsub() {
        requireStarted();
        boolean transitioned = source != Source.SOFTSUB;
        source = Source.SOFTSUB;
        return transitioned;
    }

    /** Advances the playback generation without changing the discovered input source. */
    public void advance(String sessionId, long generation) {
        requireStarted();
        if (!this.sessionId.equals(sessionId) || generation < this.generation) {
            throw new IllegalArgumentException("generation");
        }
        this.generation = generation;
    }

    public boolean allowHardsub() { return source != Source.SOFTSUB; }

    public boolean softsubObserved() { return source == Source.SOFTSUB; }

    public String sessionId() { return sessionId; }

    public long generation() { return generation; }

    private void requireStarted() {
        if (sessionId == null) throw new IllegalStateException("not started");
    }
}
