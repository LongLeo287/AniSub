package com.anisub.runtime;

import org.json.JSONException;
import org.json.JSONObject;

/** Strict decoder at the owner APK's Messenger-to-JNI boundary. */
public final class NativeServiceEventDecoder {
    public static final int MAX_PAYLOAD_UNITS = 16_384;
    private static final int MAX_ID_UNITS = 128;

    public enum Kind { STARTED, FINISHED, ERROR, CLOSE, CAPABILITIES }

    public static final class Decoded {
        public final Kind kind;
        public final String session;
        public final long revision;
        public final String cueId;
        public final String code;
        public final String text;
        public final String spokenText;

        private Decoded(Kind kind, String session, long revision, String cueId, String code, String text,
                String spokenText) {
            this.kind = kind; this.session = session; this.revision = revision;
            this.cueId = cueId; this.code = code; this.text = text; this.spokenText = spokenText;
        }
    }

    private NativeServiceEventDecoder() { }

    public static Decoded decode(String payload) {
        if (payload == null || payload.length() > MAX_PAYLOAD_UNITS) return null;
        try {
            JSONObject object = new JSONObject(payload);
            if (strictLong(object, "major") != 1) return null;
            Kind kind = kind(object.optString("type", null));
            if (kind == null) return null;
            String session = null; long revision = -1;
            if (kind != Kind.CAPABILITIES) {
                session = bounded(object, "session", MAX_ID_UNITS);
                if (session == null) return null;
                revision = strictLong(object, "revision");
                if (revision < 0) return null;
            }
            String cueId = kind == Kind.CAPABILITIES || kind == Kind.CLOSE
                    ? null : optional(object, "cueId", MAX_ID_UNITS);
            if ((kind == Kind.STARTED || kind == Kind.FINISHED) && cueId == null) return null;
            String code = optional(object, "code", 64);
            if (kind == Kind.CAPABILITIES) code = capabilityState(object);
            String text = kind == Kind.STARTED ? bounded(object, "text", ServiceEventPayload.MAX_TEXT_UNITS) : null;
            if (kind == Kind.STARTED && text == null) return null;
            String spokenText = kind == Kind.STARTED
                    ? optional(object, "spokenText", ServiceEventPayload.MAX_TEXT_UNITS) : null;
            return new Decoded(kind, session, revision, cueId, code, text, spokenText);
        } catch (JSONException | ClassCastException e) { return null; }
    }

    private static Kind kind(String value) {
        if (value == null) return null;
        switch (value) {
            case "STARTED": return Kind.STARTED;
            case "FINISHED": return Kind.FINISHED;
            case "ERROR": return Kind.ERROR;
            case "CLOSE": return Kind.CLOSE;
            case "CAPABILITIES": return Kind.CAPABILITIES;
            default: return null;
        }
    }

    /** Projects capability JSON to a stable, bounded UI state; raw capability data never crosses JNI. */
    private static String capabilityState(JSONObject object) {
        String state = object.optString("state", "");
        if ("FAILED".equalsIgnoreCase(nestedState(object, "aiEngine"))
                || "unavailable".equalsIgnoreCase(state)
                || "engine-unavailable".equalsIgnoreCase(state)) return "ERROR";
        if (hasDownloading(object, "voicePack") || hasDownloading(object, "aiEngine")) return "DOWNLOADING";
        JSONObject voices = object.optJSONObject("voices");
        if (voices != null) {
            for (String key : new String[]{"vi", "en"}) if (hasDownloading(voices, key)) return "DOWNLOADING";
        }
        JSONObject translate = object.optJSONObject("translate");
        JSONObject models = translate == null ? null : translate.optJSONObject("models");
        if (models != null) {
            java.util.Iterator<String> keys = models.keys();
            while (keys.hasNext()) if ("downloading".equalsIgnoreCase(models.optString(keys.next(), ""))) return "DOWNLOADING";
        }
        if ("MISSING".equalsIgnoreCase(nestedState(object, "voicePack"))
                || voices != null && "MISSING".equalsIgnoreCase(nestedState(voices, "vi"))) return "MODEL_MISSING";
        if (hasUpdate(object, "voicePack")
                || voices != null && (hasUpdate(voices, "vi") || hasUpdate(voices, "en"))) {
            return "UPDATE_AVAILABLE";
        }
        if ("ready".equalsIgnoreCase(state)
                || "READY".equalsIgnoreCase(nestedState(object, "aiEngine"))
                || Boolean.TRUE.equals(object.opt("tts"))) return "READY";
        return "CONNECTING";
    }

    private static boolean hasDownloading(JSONObject parent, String key) {
        JSONObject child = parent.optJSONObject(key);
        return child != null && "DOWNLOADING".equalsIgnoreCase(child.optString("state", ""));
    }

    private static boolean hasUpdate(JSONObject parent, String key) {
        JSONObject child = parent.optJSONObject(key);
        return child != null && Boolean.TRUE.equals(child.opt("updateAvailable"));
    }

    private static String nestedState(JSONObject parent, String key) {
        JSONObject child = parent.optJSONObject(key);
        return child == null ? "" : child.optString("state", "");
    }

    private static long strictLong(JSONObject object, String key) throws JSONException {
        Object value = object.get(key);
        if (!(value instanceof Integer) && !(value instanceof Long)) throw new JSONException("integer required");
        return ((Number) value).longValue();
    }

    private static String bounded(JSONObject object, String key, int max) throws JSONException {
        if (!object.has(key) || object.isNull(key)) return null;
        Object value = object.get(key);
        if (!(value instanceof String)) throw new JSONException("string required");
        String text = (String) value;
        return text.isEmpty() || text.length() > max ? null : text;
    }

    private static String optional(JSONObject object, String key, int max) throws JSONException {
        if (!object.has(key) || object.isNull(key)) return null;
        String value = bounded(object, key, max);
        if (value == null) throw new JSONException("invalid string");
        return value;
    }
}
