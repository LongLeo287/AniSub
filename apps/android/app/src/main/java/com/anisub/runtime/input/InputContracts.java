package com.anisub.runtime.input;

/**
 * Pure contracts for optional OCR/ASR producers.
 *
 * <p>This type deliberately carries only bounded metadata. A future authorized
 * producer owns its frame/audio buffer and must not put raw media into the
 * AniSub service payload, logs, or durable store. No Android capture API is
 * enabled by this contract.</p>
 */
public final class InputContracts {
    public static final int MAX_FRAME_WIDTH = 1920;
    public static final int MAX_FRAME_HEIGHT = 1080;
    public static final int MAX_FRAME_BYTES = 2 * 1024 * 1024;
    public static final int MIN_AUDIO_SAMPLE_RATE = 8000;
    public static final int MAX_AUDIO_SAMPLE_RATE = 48000;
    public static final int MAX_AUDIO_CHANNELS = 2;
    public static final long MAX_AUDIO_MS = 10_000L;
    public static final int MAX_AUDIO_BYTES = 2 * 1024 * 1024;
    public static final int MAX_ID_UNITS = 80;
    public static final int MAX_RESULT_TEXT_UNITS = 500;
    public static final long MAX_MEDIA_MS = 1_000_000_000_000L;

    private InputContracts() { }

    public enum Kind { FRAME, AUDIO }
    public enum Decision { ACCEPT, REJECTED, STALE }

    /** Metadata for a redacted frame fixture; raw pixels never cross this contract. */
    public static final class Frame {
        public final int width;
        public final int height;
        public final int bytes;
        public final boolean producerAuthorized;

        public Frame(int width, int height, int bytes, boolean producerAuthorized) {
            this.width = width;
            this.height = height;
            this.bytes = bytes;
            this.producerAuthorized = producerAuthorized;
        }

        @Override public String toString() {
            return "Frame{width=" + width + ",height=" + height + ",bytes=" + bytes
                    + ",authorized=" + producerAuthorized + "}";
        }
    }

    /** Metadata for a bounded audio segment; PCM remains owned by the producer. */
    public static final class Audio {
        public final int sampleRate;
        public final int channels;
        public final long durationMs;
        public final int bytes;
        public final boolean producerAuthorized;

        public Audio(int sampleRate, int channels, long durationMs, int bytes, boolean producerAuthorized) {
            this.sampleRate = sampleRate;
            this.channels = channels;
            this.durationMs = durationMs;
            this.bytes = bytes;
            this.producerAuthorized = producerAuthorized;
        }
    }

    public static final class Request {
        public final Kind kind;
        public final String sessionId;
        public final long generation;
        public final long capturedAtMs;
        public final Frame frame;
        public final Audio audio;

        private Request(Kind kind, String sessionId, long generation, long capturedAtMs,
                        Frame frame, Audio audio) {
            this.kind = kind;
            this.sessionId = sessionId;
            this.generation = generation;
            this.capturedAtMs = capturedAtMs;
            this.frame = frame;
            this.audio = audio;
        }

        public static Request frame(String sessionId, long generation, long capturedAtMs, Frame frame) {
            return new Request(Kind.FRAME, sessionId, generation, capturedAtMs, frame, null);
        }

        public static Request audio(String sessionId, long generation, long capturedAtMs, Audio audio) {
            return new Request(Kind.AUDIO, sessionId, generation, capturedAtMs, null, audio);
        }
    }

    public static final class Result {
        public final String cueId;
        public final String text;
        public final long startMs;
        public final long endMs;
        public final float confidence;
        public final long generation;

        public Result(String cueId, String text, long startMs, long endMs,
                      float confidence, long generation) {
            this.cueId = cueId;
            this.text = text;
            this.startMs = startMs;
            this.endMs = endMs;
            this.confidence = confidence;
            this.generation = generation;
        }
    }

    /** Future producer seam; implementations must call back only with a current request. */
    public interface OcrAdapter {
        void recognize(Request request, ResultCallback callback);
    }

    /** Future producer seam; implementations must call back only with a current request. */
    public interface AsrAdapter {
        void recognize(Request request, ResultCallback callback);
    }

    public interface ResultCallback {
        void onResult(Result result);
        void onRejected(Decision decision);
    }

    public static Decision admit(Request request, long currentGeneration, boolean consentGranted) {
        if (request == null || !validRequest(request)) return Decision.REJECTED;
        if (request.generation != currentGeneration) return Decision.STALE;
        if (!consentGranted || !authorized(request)) return Decision.REJECTED;
        return Decision.ACCEPT;
    }

    public static boolean validFrame(Frame frame) {
        return frame != null && frame.width > 0 && frame.width <= MAX_FRAME_WIDTH
                && frame.height > 0 && frame.height <= MAX_FRAME_HEIGHT
                && frame.bytes > 0 && frame.bytes <= MAX_FRAME_BYTES
                && frame.producerAuthorized;
    }

    public static boolean validAudio(Audio audio) {
        return audio != null && audio.sampleRate >= MIN_AUDIO_SAMPLE_RATE
                && audio.sampleRate <= MAX_AUDIO_SAMPLE_RATE
                && audio.channels > 0 && audio.channels <= MAX_AUDIO_CHANNELS
                && audio.durationMs > 0 && audio.durationMs <= MAX_AUDIO_MS
                && audio.bytes > 0 && audio.bytes <= MAX_AUDIO_BYTES
                && audio.producerAuthorized;
    }

    public static boolean validResult(Result result) {
        return result != null && boundedId(result.cueId)
                && result.text != null && !result.text.trim().isEmpty()
                && result.text.length() <= MAX_RESULT_TEXT_UNITS
                && result.startMs >= 0 && result.startMs <= MAX_MEDIA_MS
                && result.endMs > result.startMs && result.endMs <= MAX_MEDIA_MS
                && !Float.isNaN(result.confidence) && !Float.isInfinite(result.confidence)
                && result.confidence >= 0f && result.confidence <= 1f
                && result.generation >= 0;
    }

    /** Rejects a syntactically valid callback that belongs to a retired input session. */
    public static boolean validResult(Result result, long currentGeneration) {
        return validResult(result) && currentGeneration >= 0 && result.generation == currentGeneration;
    }

    private static boolean validRequest(Request request) {
        if (!boundedId(request.sessionId) || request.generation < 0
                || request.capturedAtMs < 0 || request.capturedAtMs > MAX_MEDIA_MS) return false;
        if (request.kind == Kind.FRAME) return request.audio == null && validFrame(request.frame);
        if (request.kind == Kind.AUDIO) return request.frame == null && validAudio(request.audio);
        return false;
    }

    private static boolean authorized(Request request) {
        return request.kind == Kind.FRAME ? request.frame.producerAuthorized : request.audio.producerAuthorized;
    }

    private static boolean boundedId(String value) {
        return value != null && !value.trim().isEmpty() && value.length() <= MAX_ID_UNITS;
    }
}
