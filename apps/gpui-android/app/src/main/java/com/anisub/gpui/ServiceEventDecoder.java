package com.anisub.gpui;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Strict, UI-independent decoder for AniSub Messenger callback payloads.
 *
 * This class does not authorize callers, bind services, or attach subtitle
 * text. Those responsibilities stay with the Android owner and the Rust cue
 * snapshot boundary respectively.
 */
public final class ServiceEventDecoder {
    public static final int MAX_PAYLOAD_UNITS = 16_384;
    private static final int MAX_ID_UNITS = 128;
    private static final int MAX_CODE_UNITS = 64;

    public enum Kind { STARTED, FINISHED, ERROR, CAPABILITIES }

    public static final class Decoded {
        public final Kind kind;
        public final String session;
        public final long revision;
        public final String cueId;
        public final String code;

        private Decoded(Kind kind, String session, long revision, String cueId, String code) {
            this.kind = kind;
            this.session = session;
            this.revision = revision;
            this.cueId = cueId;
            this.code = code;
        }
    }

    private ServiceEventDecoder() { }

    public static Decoded decode(String payload) {
        if (payload == null || payload.length() > MAX_PAYLOAD_UNITS) return null;
        try {
            JSONObject object = new JSONObject(payload);
            if (strictLong(object, "major") != 1) return null;
            Kind kind = kind(object.optString("type", null));
            if (kind == null) return null;

            String session = null;
            long revision = -1;
            if (kind != Kind.CAPABILITIES) {
                session = boundedString(object, "session", MAX_ID_UNITS);
                if (session == null) return null;
                revision = strictLong(object, "revision");
                if (revision < 0) return null;
            }

            String cueId = optionalBoundedString(object, "cueId", MAX_ID_UNITS);
            if ((kind == Kind.STARTED || kind == Kind.FINISHED) && cueId == null) return null;
            String code = optionalBoundedString(object, "code", MAX_CODE_UNITS);
            return new Decoded(kind, session, revision, cueId, code);
        } catch (JSONException | ClassCastException e) {
            return null;
        }
    }

    private static Kind kind(String raw) {
        if (raw == null) return null;
        switch (raw) {
            case "STARTED": return Kind.STARTED;
            case "FINISHED": return Kind.FINISHED;
            case "ERROR": return Kind.ERROR;
            case "CAPABILITIES": return Kind.CAPABILITIES;
            default: return null;
        }
    }

    private static long strictLong(JSONObject object, String key) throws JSONException {
        Object value = object.get(key);
        if (!(value instanceof Integer) && !(value instanceof Long)) throw new JSONException("integer required");
        return ((Number) value).longValue();
    }

    private static String boundedString(JSONObject object, String key, int maxUnits) throws JSONException {
        if (!object.has(key) || object.isNull(key)) return null;
        Object value = object.get(key);
        if (!(value instanceof String)) throw new JSONException("string required");
        String text = (String) value;
        return text.isEmpty() || text.length() > maxUnits ? null : text;
    }

    private static String optionalBoundedString(JSONObject object, String key, int maxUnits) throws JSONException {
        if (!object.has(key) || object.isNull(key)) return null;
        String value = boundedString(object, key, maxUnits);
        if (value == null) throw new JSONException("invalid optional string");
        return value;
    }
}
