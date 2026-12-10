package com.anisub.runtime;

import com.anisub.runtime.translate.CueTimeline;
import java.util.ArrayList;
import java.util.List;

/**
 * Where an incoming cue goes, and the guarantee that one cue id is spoken at most once per
 * playback epoch even when AniBox sends it both in a timeline batch and in an active snapshot.
 * Pure Java (JVM-tested); the service owns the instance and calls it on its main thread.
 */
public final class CueIntake {
    public static final long HORIZON_MS = 5000;
    /** Paused startup may admit a bounded translation/TTS window, never the whole timeline. */
    public static final long PREROLL_HORIZON_MS = 90_000;
    public enum Route { TIMELINE, QUEUE, DUPLICATE }

    private final RecentCueIds seen;
    private final CueTimeline timeline;

    public CueIntake(RecentCueIds seen, CueTimeline timeline) { this.seen = seen; this.timeline = timeline; }

    /**
     * @param timelineBatch the CUES message carried {@code timeline:true}
     * @return TIMELINE (keep for later), QUEUE (speak from the queue; call {@link #queued}) or
     *     DUPLICATE (already queued/spoken this epoch, or owned by the timeline)
     */
    public Route route(String id, long startMs, long nowMs, boolean timelineBatch) {
        if (timelineBatch || startMs > nowMs + HORIZON_MS) return Route.TIMELINE;
        if (seen.contains(id) || timeline.get(id) != null) return Route.DUPLICATE;
        return Route.QUEUE;
    }

    /** A snapshot cue entered the speech queue. */
    public void queued(String id) { seen.add(id); }

    /**
     * Timeline cues due within the horizon (at most {@code room}), minus any already queued from a
     * snapshot this epoch; returned cues are marked seen. Missed ones go to {@code expired}.
     */
    public void promote(long nowMs, int room, List<CueTimeline.Entry> due, List<CueTimeline.Entry> expired) {
        promoteInternal(nowMs, room, due, expired, false);
    }

    /** Timeline mode: retain current-epoch cues while their subtitle window is still active. */
    public void promoteLate(long nowMs, int room, List<CueTimeline.Entry> due, List<CueTimeline.Entry> expired) {
        promoteLate(nowMs, HORIZON_MS, room, due, expired);
    }

    /** Timeline promotion with an explicit bounded horizon for startup preroll. */
    public void promoteLate(long nowMs, long horizonMs, int room,
            List<CueTimeline.Entry> due, List<CueTimeline.Entry> expired) {
        if (horizonMs < 0) throw new IllegalArgumentException("horizonMs");
        promoteInternal(nowMs, horizonMs, room, due, expired, true);
    }

    private void promoteInternal(long nowMs, int room, List<CueTimeline.Entry> due,
            List<CueTimeline.Entry> expired, boolean retainLate) {
        promoteInternal(nowMs, HORIZON_MS, room, due, expired, retainLate);
    }

    private void promoteInternal(long nowMs, long horizonMs, int room,
            List<CueTimeline.Entry> due, List<CueTimeline.Entry> expired, boolean retainLate) {
        if (room <= 0) {
            List<CueTimeline.Entry> ignored = new ArrayList<>();
            if (retainLate) timeline.collectLate(nowMs, horizonMs, 0, ignored, expired);
            else timeline.collect(nowMs, horizonMs, 0, ignored, expired);
            return;
        }
        List<CueTimeline.Entry> raw = new ArrayList<>();
        if (retainLate) timeline.collectLate(nowMs, horizonMs, room, raw, expired);
        else timeline.collect(nowMs, horizonMs, room, raw, expired);
        for (CueTimeline.Entry e : raw) {
            if (seen.contains(e.id)) continue;
            seen.add(e.id);
            due.add(e);
        }
    }

    /** Seek/pause/revision change: cues may be spoken again from {@code positionMs}. */
    public void restart(long positionMs) { seen.clear(); timeline.restart(positionMs); }
}
