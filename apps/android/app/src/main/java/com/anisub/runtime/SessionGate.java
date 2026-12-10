package com.anisub.runtime;

import java.util.LinkedHashMap;

/** Pure Java monotonic admission; closed session IDs cannot reopen in this service lifetime. */
public final class SessionGate {
    private static final class Entry { long revision, seq; boolean closed; }
    private final LinkedHashMap<String, Entry> entries = new LinkedHashMap<>();
    private String current;
    /** Checks an OPEN without consuming its id or retiring the current session. */
    public boolean preflightOpen(String session, long revision, long seq) {
        return valid(session, revision, seq) && !entries.containsKey(session) && entries.size() < 256;
    }
    /** Commits a previously preflighted OPEN after its runtime residency is acquired. */
    public boolean commitOpen(String session, long revision, long seq) {
        if (!preflightOpen(session, revision, seq)) return false;
        closeCurrent();
        Entry e = new Entry(); e.revision = revision; e.seq = seq;
        entries.put(session, e); current = session;
        return true;
    }
    public boolean accept(String type, String session, long revision, long seq) {
        if (!valid(session, revision, seq)) return false;
        Entry e = entries.get(session);
        if ("OPEN".equals(type)) {
            return commitOpen(session, revision, seq);
        } else {
            if (e == null || e.closed || !session.equals(current) || revision < e.revision
                    || seq <= e.seq || requiresRevisionAdvance(type, revision, e.revision)) return false;
        }
        e.revision = revision; e.seq = seq;
        if ("CLOSE".equals(type)) { e.closed = true; current = null; }
        return true;
    }
    private static boolean valid(String session, long revision, long seq) {
        return session != null && session.length() > 0 && session.length() <= 80
                && revision >= 0 && seq > 0;
    }
    /** Playback discontinuities must open a new generation for capture and inference work. */
    private static boolean requiresRevisionAdvance(String type, long revision, long previousRevision) {
        if (revision > previousRevision) return false;
        return "PAUSE".equals(type) || "SEEK".equals(type) || "STOP".equals(type)
                || "PLAYBACK_SPEED".equals(type) || "EPISODE_CHANGE".equals(type)
                || "SOURCE_CHANGE".equals(type);
    }
    public void closeCurrent() { if (current != null) entries.get(current).closed = true; current = null; }
}
