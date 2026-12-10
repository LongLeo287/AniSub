package com.anisub.runtime;

/**
 * Bounded admission gate for replies delivered through a Messenger connection.
 *
 * <p>The value is local to the owner bridge; it is not part of the AniSub wire
 * protocol. Advancing it retires every older reply channel, including after a
 * disconnect or unbind.
 */
public final class ConnectionGeneration {
    private long current;
    /** Once exhausted, zero is returned forever and no generation is accepted. */
    private boolean exhausted;

    public synchronized long advance() {
        if (exhausted || current == Long.MAX_VALUE) {
            exhausted = true;
            current = 0;
            return 0;
        }
        current++;
        return current;
    }

    public synchronized void invalidate() { advance(); }

    public synchronized boolean accepts(long generation) {
        return !exhausted && generation > 0 && generation == current;
    }
}
