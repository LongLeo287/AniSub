package com.anisub.runtime;

import org.json.JSONException;
import org.json.JSONObject;

/** Bounded speech event serializer shared by the service and its internal UI bridge. */
public final class ServiceEventPayload {
    public static final int MAX_TEXT_UNITS = 500;
    public static final int MAX_PAYLOAD_UNITS = 16_384;

    private ServiceEventPayload() { }

    public static JSONObject close(String session, long revision) throws JSONException {
        return new JSONObject().put("type", "CLOSE").put("major", 1)
                .put("session", session).put("revision", revision);
    }

    public static JSONObject speech(String type, String session, long revision, String cueId,
            String text, String code) throws JSONException {
        return speech(type, session, revision, cueId, text, code, true, null);
    }

    public static JSONObject speech(String type, String session, long revision, String cueId,
            String text, String code, boolean includeText) throws JSONException {
        return speech(type, session, revision, cueId, text, code, includeText, null);
    }

    /**
     * Adds the translated spoken line only for the owner UI observer. External AniBox clients keep
     * receiving the unchanged major-1 event shape.
     */
    public static JSONObject speech(String type, String session, long revision, String cueId,
            String text, String code, boolean includeText, String spokenText) throws JSONException {
        JSONObject result = new JSONObject();
        result.put("type", type).put("major", 1).put("session", session)
                .put("revision", revision).put("cueId", cueId);
        if (includeText && "STARTED".equals(type) && text != null) {
            int end = Math.min(text.length(), MAX_TEXT_UNITS);
            // Do not leave a dangling high surrogate when a subtitle is capped.
            if (end > 0 && end < text.length() && Character.isHighSurrogate(text.charAt(end - 1))) end--;
            result.put("text", text.substring(0, end));
            if (spokenText != null && !spokenText.isEmpty() && !spokenText.equals(text)) {
                int spokenEnd = Math.min(spokenText.length(), MAX_TEXT_UNITS);
                if (spokenEnd > 0 && spokenEnd < spokenText.length()
                        && Character.isHighSurrogate(spokenText.charAt(spokenEnd - 1))) spokenEnd--;
                if (spokenEnd > 0) result.put("spokenText", spokenText.substring(0, spokenEnd));
            }
        }
        if (code != null) result.put("code", code);
        if (result.toString().length() > MAX_PAYLOAD_UNITS) throw new JSONException("payload too large");
        return result;
    }
}
