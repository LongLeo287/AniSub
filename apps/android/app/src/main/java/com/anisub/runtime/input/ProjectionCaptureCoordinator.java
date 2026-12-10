package com.anisub.runtime.input;

/** Small lifecycle gate preventing an unbounded OCR backlog. */
public final class ProjectionCaptureCoordinator {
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

    public synchronized boolean active() { return active; }
}
