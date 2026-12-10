package com.anibox.contract;

import java.util.Objects;

/** Bounded, deterministic media-clock state used only by the isolated contract client. */
final class ContractClock {
    private static final long MAX_POSITION_MS = 1_000_000_000_000L;

    private long positionMs;
    private long anchorWallMs;
    private boolean playing;
    private boolean holding;
    private String holdSession;
    private long holdRevision;
    private String holdCue;

    void play(long position, long wallMs) {
        positionMs = clamp(position);
        anchorWallMs = wallMs;
        playing = true;
        holding = false;
        holdSession = null;
        holdCue = null;
        holdRevision = 0L;
    }

    long positionAt(long wallMs) {
        if (!playing) return positionMs;
        long elapsed = Math.max(0L, wallMs - anchorWallMs);
        return clamp(positionMs + elapsed);
    }

    boolean beginHold(String session, long revision, String cue, long wallMs) {
        if (!playing || holding || session == null || cue == null || revision < 0L) return false;
        positionMs = positionAt(wallMs);
        playing = false;
        holding = true;
        holdSession = session;
        holdRevision = revision;
        holdCue = cue;
        return true;
    }

    boolean resumeIfMatching(String session, long revision, String cue, long wallMs) {
        if (!holding || !Objects.equals(holdSession, session) || holdRevision != revision
                || !Objects.equals(holdCue, cue)) return false;
        anchorWallMs = wallMs;
        playing = true;
        holding = false;
        holdSession = null;
        holdCue = null;
        holdRevision = 0L;
        return true;
    }

    boolean isHolding() { return holding; }

    private static long clamp(long value) {
        return Math.max(0L, Math.min(MAX_POSITION_MS, value));
    }
}
