package com.anisub.runtime;

import java.util.Set;

/**
 * Rules for reconciling a plain CUES message with work already admitted by the service.
 * A plain message is a visible snapshot; a timeline entry is independent future work.
 */
public final class SnapshotReconciliation {
    private SnapshotReconciliation() { }

    /** Returns whether a queued job disappeared from the current visible snapshot. */
    public static boolean shouldExpire(String cueId, boolean timeline, Set<String> visibleCueIds) {
        return !timeline && (visibleCueIds == null || !visibleCueIds.contains(cueId));
    }

}
