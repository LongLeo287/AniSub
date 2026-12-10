package com.anisub.runtime.input;

/** Session/generation and cadence gate shared by the MediaProjection producer. */
public final class ProjectionCaptureClock {
    public enum Decision { ACCEPT, REJECTED, STALE }

    private final String session;
    private final long generation;
    private long lastSampleElapsed = -1L;

    public ProjectionCaptureClock(String session, long generation) {
        if (session == null || session.trim().isEmpty() || generation < 0) {
            throw new IllegalArgumentException("capture identity");
        }
        this.session = session;
        this.generation = generation;
    }

    public synchronized Decision admit(long candidateGeneration, long mediaPositionMs,
                                       long elapsedMs) {
        if (candidateGeneration != generation) return Decision.STALE;
        if (mediaPositionMs < 0 || elapsedMs < 0
                || !ProjectionCapturePolicy.shouldSample(lastSampleElapsed, elapsedMs)) {
            return Decision.REJECTED;
        }
        lastSampleElapsed = elapsedMs;
        return Decision.ACCEPT;
    }

    public String session() { return session; }
    public long generation() { return generation; }

    public synchronized void resetCadence() { lastSampleElapsed = -1L; }
}
