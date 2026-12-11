package com.anisub.runtime.input;

/**
 * Local playback epoch used when burned-in subtitles are captured without an
 * AniBox subtitle session. It is deliberately small: one bounded identity,
 * generation zero, and a monotonic media clock anchored at capture start.
 */
public final class HardSubtitleSession {
    private static final String PREFIX = "hardsub-local-";
    private final String sessionId;
    private final MediaProjectionSubtitleProducer.FrameContext context;

    private HardSubtitleSession(long anchorElapsedMs, long sequence) {
        sessionId = PREFIX + Long.toUnsignedString(sequence);
        context = new MediaProjectionSubtitleProducer.FrameContext(
                sessionId, 0L, 0L, anchorElapsedMs, 1.0, true);
    }

    public static HardSubtitleSession start(long anchorElapsedMs, long sequence) {
        if (anchorElapsedMs < 0L) throw new IllegalArgumentException("anchor");
        return new HardSubtitleSession(anchorElapsedMs, sequence);
    }

    public String sessionId() { return sessionId; }
    public MediaProjectionSubtitleProducer.FrameContext context() { return context; }
}
