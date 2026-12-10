package com.anisub.runtime.input;

/** Small lifecycle gate preventing an unbounded OCR backlog. */
public final class ProjectionCaptureCoordinator {
    public interface Admission<T> { T run(); }

    private boolean active = true;
    private boolean ocrInFlight;
    private long nextToken;
    private long inFlightToken;

    public synchronized void start() { active = true; ocrInFlight = false; inFlightToken = 0L; }

    public synchronized void stop() { active = false; ocrInFlight = false; inFlightToken = 0L; }

    /** Starts one request and returns its identity, or zero when capture is stopped/busy. */
    public synchronized long beginOcr() {
        if (!active || ocrInFlight) return 0L;
        long token = ++nextToken;
        if (token <= 0L) { nextToken = 1L; token = 1L; }
        inFlightToken = token;
        ocrInFlight = true;
        return token;
    }

    public synchronized boolean tryBeginOcr() { return beginOcr() != 0L; }

    public synchronized void finishOcr() { ocrInFlight = false; }

    /** Finishes only the request identified by {@code token}; stale callbacks are harmless. */
    public synchronized boolean finishOcr(long token) {
        if (!ocrInFlight || token <= 0L || token != inFlightToken) return false;
        ocrInFlight = false;
        inFlightToken = 0L;
        return true;
    }

    /**
     * Completes the in-flight request and reports whether its result may be
     * delivered. The return value is the cancellation linearization point;
     * external listener code must be invoked outside this monitor.
     */
    public synchronized boolean finishOcrAndAccept() {
        if (!ocrInFlight) return false;
        boolean deliver = active;
        ocrInFlight = false;
        return deliver;
    }

    /** Runs pipeline admission atomically with the active-capture check. */
    public synchronized <T> T finishOcrAndAccept(Admission<T> admission) {
        if (!ocrInFlight || !active || admission == null) return null;
        try {
            return admission.run();
        } finally {
            ocrInFlight = false;
        }
    }

    /** Tokenized variant used by asynchronous OCR callbacks and deadlines. */
    public synchronized <T> T finishOcrAndAccept(long token, Admission<T> admission) {
        if (!ocrInFlight || !active || admission == null || token <= 0L || token != inFlightToken) return null;
        try {
            return admission.run();
        } finally {
            ocrInFlight = false;
            inFlightToken = 0L;
        }
    }

    public synchronized boolean active() { return active; }
}
