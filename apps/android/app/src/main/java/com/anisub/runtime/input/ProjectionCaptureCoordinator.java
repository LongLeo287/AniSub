package com.anisub.runtime.input;

/** Small lifecycle gate preventing an unbounded OCR backlog. */
public final class ProjectionCaptureCoordinator {
    public interface Admission<T> { T run(); }

    private boolean active = true;
    private boolean ocrInFlight;

    public synchronized void start() { active = true; ocrInFlight = false; }

    public synchronized void stop() { active = false; ocrInFlight = false; }

    public synchronized boolean tryBeginOcr() {
        if (!active || ocrInFlight) return false;
        ocrInFlight = true;
        return true;
    }

    public synchronized void finishOcr() { ocrInFlight = false; }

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

    public synchronized boolean active() { return active; }
}
