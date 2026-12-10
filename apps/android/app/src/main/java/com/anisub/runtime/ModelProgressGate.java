package com.anisub.runtime;

/**
 * Bounded admission for one asynchronous model-progress sample per generation.
 *
 * <p>The service polls on its main lane while the actual provider read runs on
 * a worker. The gate prevents a slow provider read from turning periodic polls
 * into an unbounded executor queue, and makes invalidation safe across session
 * or model-generation changes.</p>
 */
public final class ModelProgressGate {
    private long nextToken;
    private long activeToken;
    private long activeGeneration;

    /** Returns a positive token, or zero when a sample is already in flight. */
    public synchronized long tryStart(long generation) {
        if (generation <= 0 || activeToken != 0) return 0;
        long token = advanceToken(nextToken);
        if (token == 0) return 0;
        nextToken = token;
        activeToken = nextToken;
        activeGeneration = generation;
        return activeToken;
    }

    /** Advances a token without wrapping into a value that a stale callback may still hold. */
    static long advanceToken(long current) {
        return current == Long.MAX_VALUE ? 0 : current + 1;
    }

    /** Releases only the matching current sample; stale completion is harmless. */
    public synchronized boolean finish(long generation, long token) {
        if (token <= 0 || token != activeToken || generation != activeGeneration) return false;
        activeToken = 0;
        activeGeneration = 0;
        return true;
    }

    /** Invalidates a worker result and clears admission for the next generation. */
    public synchronized void invalidate() {
        activeToken = 0;
        activeGeneration = 0;
    }
}
