package com.anisub.runtime.input;

import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Deep input module shared by direct soft subtitles and hardsub OCR.
 *
 * <p>The interface accepts either already-timed text or a bounded OCR sample.
 * It owns normalization, generation checks, ROI validation and bounded
 * duplicate suppression so callers do not implement subtly different safety
 * rules for the two input paths. OCR pixels never enter this module.</p>
 */
public final class SubtitleInputPipeline {
    public static final int MAX_SESSION_UNITS = 80;
    public static final int MAX_CUE_ID_UNITS = 80;
    public static final int MAX_TEXT_UNITS = 512;
    public static final int MAX_FRAME_WIDTH = 1920;
    public static final int MAX_FRAME_HEIGHT = 1080;
    public static final int MAX_FRAME_BYTES = 2 * 1024 * 1024;
    public static final long MAX_MEDIA_MS = 1_000_000_000_000L;
    public static final long HARDSUB_WINDOW_MS = 1_500L;
    private static final int HARDSUB_EMPTY_FRAMES_TO_CLEAR = 2;
    private static final long DUPLICATE_BUCKET_MS = 500L;
    private static final int MAX_SEEN = 64;

    public enum Origin { SOFTSUB, HARDSUB }
    public enum Decision { ACCEPT, REJECTED, STALE, DUPLICATE }

    public static final class Roi {
        public final int left, top, right, bottom;

        public Roi(int left, int top, int right, int bottom) {
            this.left = left; this.top = top; this.right = right; this.bottom = bottom;
        }

        boolean fits(int width, int height) {
            return left >= 0 && top >= 0 && right > left && bottom > top
                    && right <= width && bottom <= height;
        }
    }

    /** Metadata only; a producer owns the actual MediaProjection/ImageReader buffer. */
    public static final class FrameSample {
        public final String sessionId;
        public final long generation;
        public final long mediaPositionMs;
        public final int width, height, bytes;
        public final Roi subtitleRoi;
        public final boolean consentGranted, trustedProducer;

        public FrameSample(String sessionId, long generation, long mediaPositionMs,
                           int width, int height, int bytes, Roi subtitleRoi,
                           boolean consentGranted, boolean trustedProducer) {
            this.sessionId = sessionId; this.generation = generation;
            this.mediaPositionMs = mediaPositionMs; this.width = width; this.height = height;
            this.bytes = bytes; this.subtitleRoi = subtitleRoi;
            this.consentGranted = consentGranted; this.trustedProducer = trustedProducer;
        }

        public FrameSample withConsent(boolean value) {
            return new FrameSample(sessionId, generation, mediaPositionMs, width, height, bytes,
                    subtitleRoi, value, trustedProducer);
        }

        public FrameSample withTrustedProducer(boolean value) {
            return new FrameSample(sessionId, generation, mediaPositionMs, width, height, bytes,
                    subtitleRoi, consentGranted, value);
        }

        public FrameSample withRoi(Roi value) {
            return new FrameSample(sessionId, generation, mediaPositionMs, width, height, bytes,
                    value, consentGranted, trustedProducer);
        }

        public FrameSample withGeneration(long value) {
            return new FrameSample(sessionId, value, mediaPositionMs, width, height, bytes,
                    subtitleRoi, consentGranted, trustedProducer);
        }
    }

    public static final class Cue {
        public final Origin origin;
        public final String sessionId, cueId, text;
        public final long generation, startMs, endMs;
        public final float confidence;

        private Cue(Origin origin, String sessionId, String cueId, String text,
                    long generation, long startMs, long endMs, float confidence) {
            this.origin = origin; this.sessionId = sessionId; this.cueId = cueId;
            this.text = text; this.generation = generation; this.startMs = startMs;
            this.endMs = endMs; this.confidence = confidence;
        }

        @Override public String toString() {
            return "Cue{origin=" + origin + ",cueId=" + cueId + ",generation=" + generation
                    + ",startMs=" + startMs + ",endMs=" + endMs
                    + ",confidence=" + confidence + "}";
        }
    }

    public static final class Outcome {
        public final Decision decision;
        public final Cue cue;
        /** Internal hardsub cue identity replaced by an equivalent direct softsub, if any. */
        public final String replacedCueId;

        private Outcome(Decision decision, Cue cue, String replacedCueId) {
            this.decision = decision; this.cue = cue; this.replacedCueId = replacedCueId;
        }

        static Outcome rejected(Decision decision) { return new Outcome(decision, null, null); }
        static Outcome accepted(Cue cue) { return accepted(cue, null); }
        static Outcome accepted(Cue cue, String replacedCueId) {
            return new Outcome(Decision.ACCEPT, cue, replacedCueId);
        }

        @Override public String toString() {
            return "Outcome{decision=" + decision + ",cue=" + (cue == null ? "null" : cue) + "}";
        }
    }

    private final LinkedHashMap<String, String> hardCueIds = new LinkedHashMap<>();
    private final LinkedHashMap<String, Long> hardCueTimes = new LinkedHashMap<>();
    private final LinkedHashMap<String, String> hardCueLabels = new LinkedHashMap<>();
    private final LinkedHashMap<String, Long> releasedHardAt =
            new LinkedHashMap<String, Long>(MAX_SEEN, .75f, true) {
                @Override protected boolean removeEldestEntry(Map.Entry<String, Long> eldest) {
                    return size() > MAX_SEEN;
                }
            };
    private final LinkedHashMap<String, Origin> seen = new LinkedHashMap<String, Origin>(MAX_SEEN, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Origin> eldest) {
            if (size() > MAX_SEEN) {
                hardCueIds.remove(eldest.getKey());
                hardCueTimes.remove(eldest.getKey());
                hardCueLabels.remove(eldest.getKey());
            }
            return size() > MAX_SEEN;
        }
    };
    private String activeSession;
    private long activeGeneration = -1L;
    private String lastSoftText;
    private long lastSoftAt = -1L;
    private String lastHardText;
    private long lastHardAt = -1L;
    private long lastHardObservedAt = -1L;
    private long lastHardAbsentAt = -1L;
    private int hardEmptyFrames;

    public synchronized Outcome softSub(String sessionId, long generation, String cueId,
                                        String text, long startMs, long endMs) {
        if (!validIdentity(sessionId, cueId, generation) || !validSoftWindow(startMs, endMs))
            return Outcome.rejected(Decision.REJECTED);
        String normalized = normalize(text);
        if (normalized.isEmpty() || normalized.length() > MAX_TEXT_UNITS)
            return Outcome.rejected(Decision.REJECTED);
        Decision generationDecision = admitGeneration(sessionId, generation);
        if (generationDecision != Decision.ACCEPT) return Outcome.rejected(generationDecision);
        Long releasedAt = releasedHardAt.get(lineKey(sessionId, generation, normalized));
        if (releasedAt != null && startMs <= releasedAt) return Outcome.rejected(Decision.STALE);
        if (sessionId.equals(activeSession) && generation == activeGeneration
                && normalized.equals(lastSoftText) && startMs >= lastSoftAt
                && startMs - lastSoftAt < HARDSUB_WINDOW_MS) {
            return Outcome.rejected(Decision.DUPLICATE);
        }
        String key = key(Origin.SOFTSUB, sessionId, generation, normalized, startMs);
        Origin previous = seen.get(key);
        if (previous == Origin.SOFTSUB) return Outcome.rejected(Decision.DUPLICATE);
        String replacedKey = previous == Origin.HARDSUB
                ? key : matchingHardCueKey(sessionId, generation, normalized, startMs, endMs);
        String replacedCueId = replacedKey == null ? null : hardCueIds.get(replacedKey);
        // Direct text is authoritative even if an OCR frame arrived first.
        if (replacedKey != null) {
            seen.remove(replacedKey);
            hardCueIds.remove(replacedKey);
            hardCueTimes.remove(replacedKey);
            hardCueLabels.remove(replacedKey);
        }
        seen.put(key, Origin.SOFTSUB);
        hardCueIds.remove(key);
        hardCueTimes.remove(key);
        hardCueLabels.remove(key);
        lastSoftText = normalized;
        lastSoftAt = startMs;
        return Outcome.accepted(new Cue(Origin.SOFTSUB, sessionId, cueId, normalized,
                generation, startMs, endMs, 1f), replacedCueId);
    }

    /** Accepts OCR text after the frame producer has already performed OCR. */
    public synchronized Outcome hardSub(FrameSample sample, String recognizedText, float confidence) {
        if (!validSample(sample) || !finiteConfidence(confidence))
            return Outcome.rejected(Decision.REJECTED);
        String normalized = normalize(recognizedText);
        if (normalized.isEmpty() || normalized.length() > MAX_TEXT_UNITS)
            return Outcome.rejected(Decision.REJECTED);
        Decision generationDecision = admitGeneration(sample.sessionId, sample.generation);
        if (generationDecision != Decision.ACCEPT) return Outcome.rejected(generationDecision);
        hardEmptyFrames = 0;
        lastHardAbsentAt = -1L;
        if (sample.sessionId.equals(activeSession) && sample.generation == activeGeneration
                && normalized.equals(lastSoftText) && sample.mediaPositionMs >= lastSoftAt
                && sample.mediaPositionMs - lastSoftAt < HARDSUB_WINDOW_MS) {
            return Outcome.rejected(Decision.DUPLICATE);
        }
        // OCR has no reliable cue end marker. Keep a recognized burned-in line
        // suppressed for the whole visible run; the next distinct line (or a
        // session reset) is the only safe transition. A time-only window would
        // replay long subtitles or a paused frame after the window expires.
        if (sample.sessionId.equals(activeSession) && sample.generation == activeGeneration
                && normalized.equals(lastHardText)) {
            return Outcome.rejected(Decision.DUPLICATE);
        }
        // ML Kit callbacks can complete out of order. Once a frame at this
        // media position has been admitted, an older/equal callback is stale;
        // accepting it could narrate a subtitle that is already gone. The
        // identical-text duplicate check above must win for repeated callbacks
        // of the same frame, including after a visible-run reset.
        if (sample.sessionId.equals(activeSession) && sample.generation == activeGeneration
                && lastHardObservedAt >= 0L && sample.mediaPositionMs <= lastHardObservedAt
                && !normalized.equals(lastHardText)) {
            return Outcome.rejected(Decision.STALE);
        }
        String key = key(Origin.HARDSUB, sample.sessionId, sample.generation, normalized,
                sample.mediaPositionMs);
        if (seen.containsKey(key)) return Outcome.rejected(Decision.DUPLICATE);
        seen.put(key, Origin.HARDSUB);
        lastHardText = normalized;
        lastHardAt = sample.mediaPositionMs;
        lastHardObservedAt = sample.mediaPositionMs;
        long end = Math.min(MAX_MEDIA_MS, sample.mediaPositionMs + HARDSUB_WINDOW_MS);
        String cueId = "ocr-" + sample.mediaPositionMs;
        hardCueIds.put(key, cueId);
        hardCueTimes.put(key, sample.mediaPositionMs);
        hardCueLabels.put(key, sample.sessionId + "\u0000" + sample.generation + "\u0000"
                + normalized.toLowerCase(Locale.ROOT));
        return Outcome.accepted(new Cue(Origin.HARDSUB, sample.sessionId, cueId, normalized,
                sample.generation, sample.mediaPositionMs, end, confidence));
    }

    /**
     * Records one bounded empty OCR result. Two newer empty frames end the
     * current visible run; one miss is deliberately insufficient to re-admit a
     * repeated line. OCR failures do not call this method.
     */
    public synchronized void hardSubAbsent(FrameSample sample) {
        if (!validSample(sample)) return;
        Decision generationDecision = admitGeneration(sample.sessionId, sample.generation);
        if (generationDecision != Decision.ACCEPT
                || !sample.sessionId.equals(activeSession)
                || sample.generation != activeGeneration
                || lastHardText == null || lastHardAt < 0L
                || sample.mediaPositionMs <= lastHardAt
                || sample.mediaPositionMs <= lastHardAbsentAt) return;
        lastHardAbsentAt = sample.mediaPositionMs;
        lastHardObservedAt = sample.mediaPositionMs;
        if (++hardEmptyFrames >= HARDSUB_EMPTY_FRAMES_TO_CLEAR) {
            rememberReleasedHardLine();
            releaseLastHardKey();
            lastHardText = null;
            hardEmptyFrames = 0;
            lastHardAbsentAt = -1L;
        }
    }

    /** Release only the duplicate key owned by the hardsub path. */
    private void releaseLastHardKey() {
        if (activeSession == null || lastHardText == null || lastHardAt < 0L) return;
        String oldKey = key(Origin.HARDSUB, activeSession, activeGeneration,
                lastHardText, lastHardAt);
        if (seen.get(oldKey) == Origin.HARDSUB) {
            seen.remove(oldKey);
            hardCueIds.remove(oldKey);
            hardCueTimes.remove(oldKey);
            hardCueLabels.remove(oldKey);
        }
    }

    /** Finds the nearest still-live OCR cue whose bounded visible interval overlaps direct text. */
    private String matchingHardCueKey(String sessionId, long generation, String text,
                                      long startMs, long endMs) {
        long softEnd = endMs < 0 ? Math.min(MAX_MEDIA_MS, startMs + HARDSUB_WINDOW_MS) : endMs;
        String wanted = sessionId + "\u0000" + generation + "\u0000"
                + text.toLowerCase(Locale.ROOT);
        String best = null; long bestDistance = Long.MAX_VALUE;
        for (Map.Entry<String, Long> entry : hardCueTimes.entrySet()) {
            String candidate = entry.getKey();
            if (seen.get(candidate) != Origin.HARDSUB || hardCueIds.get(candidate) == null) continue;
            Long hardStart = entry.getValue();
            if (hardStart == null || !wanted.equals(hardCueLabels.get(candidate))) continue;
            long hardEnd = Math.min(MAX_MEDIA_MS, hardStart + HARDSUB_WINDOW_MS);
            if (hardStart >= softEnd || startMs >= hardEnd) continue;
            long distance = hardStart >= startMs ? hardStart - startMs : startMs - hardStart;
            if (distance < bestDistance) { best = candidate; bestDistance = distance; }
        }
        return best;
    }

    private void rememberReleasedHardLine() {
        if (activeSession == null || lastHardText == null || lastHardObservedAt < 0L) return;
        String id = lineKey(activeSession, activeGeneration, lastHardText);
        Long previous = releasedHardAt.get(id);
        if (previous == null || lastHardObservedAt > previous) {
            releasedHardAt.put(id, lastHardObservedAt);
        }
    }

    public synchronized void reset(String sessionId, long generation) {
        activeSession = sessionId;
        activeGeneration = generation;
        lastSoftText = null;
        lastSoftAt = -1L;
        lastHardText = null;
        lastHardAt = -1L;
        lastHardObservedAt = -1L;
        lastHardAbsentAt = -1L;
        hardEmptyFrames = 0;
        seen.clear();
        hardCueIds.clear();
        hardCueTimes.clear();
        hardCueLabels.clear();
        releasedHardAt.clear();
    }

    private Decision admitGeneration(String sessionId, long generation) {
        if (activeSession == null) {
            activeSession = sessionId; activeGeneration = generation;
            return Decision.ACCEPT;
        }
        if (!activeSession.equals(sessionId) || generation != activeGeneration) return Decision.STALE;
        return Decision.ACCEPT;
    }

    private static boolean validSample(FrameSample sample) {
        return sample != null && validIdentity(sample.sessionId, null, sample.generation)
                && sample.mediaPositionMs >= 0 && sample.mediaPositionMs <= MAX_MEDIA_MS
                && sample.width > 0 && sample.width <= MAX_FRAME_WIDTH
                && sample.height > 0 && sample.height <= MAX_FRAME_HEIGHT
                && sample.bytes > 0 && sample.bytes <= MAX_FRAME_BYTES
                && sample.subtitleRoi != null && sample.subtitleRoi.fits(sample.width, sample.height)
                && sample.consentGranted && sample.trustedProducer;
    }

    private static boolean validIdentity(String sessionId, String cueId, long generation) {
        return bounded(sessionId, MAX_SESSION_UNITS) && (cueId == null || bounded(cueId, MAX_CUE_ID_UNITS))
                && generation >= 0;
    }

    private static boolean validWindow(long startMs, long endMs) {
        return endMs > startMs && endMs <= MAX_MEDIA_MS;
    }

    private static boolean validSoftWindow(long startMs, long endMs) {
        return startMs >= 0 && startMs <= MAX_MEDIA_MS
                && (endMs == -1 || validWindow(startMs, endMs));
    }

    private static boolean finiteConfidence(float confidence) {
        return !Float.isNaN(confidence) && !Float.isInfinite(confidence)
                && confidence >= 0f && confidence <= 1f;
    }

    private static String normalize(String text) {
        if (text == null) return "";
        String value = Normalizer.normalize(text, Normalizer.Form.NFC);
        StringBuilder out = new StringBuilder(value.length());
        boolean whitespace = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (Character.isWhitespace(c)) { whitespace = true; continue; }
            if (Character.isISOControl(c)) continue;
            if (whitespace && out.length() > 0) out.append(' ');
            whitespace = false;
            out.append(c);
        }
        return out.toString().trim();
    }

    private static String key(Origin origin, String sessionId, long generation,
                              String text, long mediaMs) {
        long bucket = mediaMs / DUPLICATE_BUCKET_MS;
        // Softsub is authoritative when OCR sees the same visible line. Keep
        // one identity across origins so enabling hardsub capture cannot
        // double-narrate a cue already admitted from direct text.
        return sessionId + "|" + generation + "|" + bucket + "|"
                + text.toLowerCase(Locale.ROOT);
    }

    private static String lineKey(String sessionId, long generation, String text) {
        return sessionId + "|" + generation + "|" + text.toLowerCase(Locale.ROOT);
    }

    private static boolean bounded(String value, int max) {
        return value != null && !value.trim().isEmpty() && value.length() <= max;
    }
}
