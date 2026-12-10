package com.anibox.contract;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Test-only same-signer client for the major-1 Messenger boundary. It deliberately lives under the
 * exact debug client package accepted by a DEBUG AniSub build; a release AniSub must reject it.
 * It sends HELLO and a bounded synthetic session, never user subtitle text.
 */
public final class ContractActivity extends Activity {
    private final Handler main = new Handler(Looper.getMainLooper());
    private final String[] samples = {
            "Where are you going?", "We have to leave before the storm reaches the village.",
            "I told you, I'm not afraid of him.", "Thank you for saving my life."
    };
    private TextView out;
    private Messenger service;
    private ServiceConnection connection;
    private Messenger replies;
    private long seq;
    private String session;
    private long sessionStart;
    private final ContractClock clock = new ContractClock();
    private Runnable initialPlay;
    private Runnable closePoll;
    private boolean sessionAborted;
    private String holdSession;
    private long holdRevision;
    private String holdCue;
    private String sessionLanguage = "en";
    private static final long CLOSE_GRACE_MS = 30_000L;
    private final Map<String, Long> expectedStarts = new HashMap<>();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        out = new TextView(this);
        out.setTextColor(Color.WHITE); out.setTextSize(14); out.setPadding(32, 32, 32, 32);
        ScrollView scroll = new ScrollView(this); scroll.setBackgroundColor(0xFF101820); scroll.addView(out);
        setContentView(scroll);
        connect(getIntent());
    }

    private void connect(Intent input) {
        final String from = value(input, "from", "en");
        final String to = value(input, "to", "vi");
        sessionLanguage = from;
        sessionAborted = false;
        final int count = Math.max(1, Math.min(32, input == null ? 12 : input.getIntExtra("cues", 12)));
        session = "contract-" + android.os.SystemClock.elapsedRealtime();
        replies = new Messenger(new Handler(Looper.getMainLooper()) {
            @Override public void handleMessage(Message message) {
                Bundle data = message.getData();
                String payload = data == null ? null : data.getString("payload");
                if (payload == null || payload.length() > 16384) { log("<- malformed reply"); return; }
                try {
                    JSONObject result = new JSONObject(payload);
                    String type = result.optString("type", "?");
                    String cue = result.optString("cueId", "");
                    if ("STARTED".equals(type) && !cue.isEmpty()) {
                        long media = mediaPosition();
                        Long expected = expectedStarts.get(cue);
                        log("<- STARTED " + cue + " media=" + media + "ms expected=" + expected
                                + "ms mediaDelta=" + (expected == null ? "?" : (media - expected)) + "ms");
                    } else if ("FINISHED".equals(type) && !cue.isEmpty()) {
                        log("<- FINISHED " + cue + " media=" + mediaPosition() + "ms");
                    } else if ("SYNC_HOLD".equals(type)) {
                        String eventSession = result.optString("session", "");
                        long eventRevision = result.optLong("revision", -1L);
                        long now = android.os.SystemClock.elapsedRealtime();
                        if (!sessionAborted && clock.beginHold(eventSession, eventRevision, cue, now)) {
                            holdSession = eventSession; holdRevision = eventRevision; holdCue = cue;
                            try { sendClockPause(clock.positionAt(now)); } catch (RemoteException | JSONException e) { abortSession("hold pause failed"); }
                        }
                    } else if ("PREROLL_READY".equals(type)) {
                        String eventSession = result.optString("session", "");
                        long eventRevision = result.optLong("revision", -1L);
                        long now = android.os.SystemClock.elapsedRealtime();
                        if (clock.resumeIfMatching(eventSession, eventRevision, holdCue, now)) {
                            log("<- PREROLL_READY");
                            try { sendClockPlay(clock.positionAt(now)); } catch (RemoteException | JSONException e) { abortSession("hold resume failed"); }
                        }
                    } else {
                        log("<- " + type + (result.has("code") ? " " + result.optString("code") : "")
                                + (cue.isEmpty() ? "" : " cue=" + cue));
                    }
                } catch (JSONException badReply) { log("<- malformed JSON reply"); }
            }
        });
        connection = new ServiceConnection() {
            public void onServiceConnected(ComponentName name, IBinder binder) {
                service = new Messenger(binder);
                try {
                    send(new JSONObject().put("type", "HELLO").put("major", 1).put("minor", 2));
                    send(command("OPEN", from, 0).put("mode", "ai").put("voiceLang", to).put("playing", false));
                    sendCues(from, count);
                    initialPlay = () -> { try { sessionStart = android.os.SystemClock.elapsedRealtime(); sendClockPlay(0); } catch (Exception e) { abortSession("PLAY failed"); } };
                    main.postDelayed(initialPlay, 1000);
                    closeWhenMediaReaches(from, 8000 + count * 3000L + 4000);
                } catch (Exception e) { abortSession("session setup failed"); }
            }
            public void onServiceDisconnected(ComponentName name) { service = null; log("service disconnected"); }
        };
        Intent target = new Intent().setComponent(new ComponentName("com.anisub.runtime", "com.anisub.runtime.AniSubService"));
        if (!bindService(target, connection, BIND_AUTO_CREATE)) log("AniSub service unavailable");
    }

    private void sendCues(String language, int count) throws JSONException, RemoteException {
        org.json.JSONArray batch = new org.json.JSONArray();
        for (int i = 0; i < count; i++) {
            long start = 8000 + 3000L * i;
            batch.put(new JSONObject().put("id", "c" + i).put("text", samples[i % samples.length])
                    .put("startMs", start).put("endMs", start + 2500).put("role", "dialogue"));
            expectedStarts.put("c" + i, start);
            if (batch.length() == 16 || i == count - 1) {
                send(command("CUES", language, 0).put("timeline", true).put("cues", batch));
                batch = new org.json.JSONArray();
            }
        }
        log(String.format(Locale.ROOT, "-> HELLO/OPEN/CUES sent; sessionStart=%d", sessionStart));
    }

    private JSONObject command(String type, String language, long position) throws JSONException {
        return new JSONObject().put("type", type).put("major", 1).put("session", session)
                .put("revision", 1).put("seq", ++seq).put("positionMs", position).put("speed", 1)
                .put("language", language);
    }

    private void send(JSONObject payload) throws RemoteException {
        if (service == null) throw new RemoteException("service unavailable");
        Message message = Message.obtain(null, 1);
        Bundle data = new Bundle(); data.putString("payload", payload.toString()); message.setData(data); message.replyTo = replies;
        service.send(message);
    }

    /** Returns the bounded synthetic media position; wall time is only an implementation clock. */
    private long mediaPosition() {
        return clock.positionAt(android.os.SystemClock.elapsedRealtime());
    }

    private void sendClockPause(long position) throws RemoteException, JSONException {
        send(command("PAUSE", sessionLanguage, position).put("playing", false));
        log("<- SYNC_HOLD acknowledged");
    }

    private void sendClockPlay(long position) throws RemoteException, JSONException {
        long now = android.os.SystemClock.elapsedRealtime();
        send(command("PLAY", sessionLanguage, position).put("playing", true));
        clock.play(position, now);
        holdSession = null; holdCue = null; holdRevision = 0L;
    }

    /** The synthetic client must not end a session while a SYNC_HOLD has stopped media time. */
    private void closeWhenMediaReaches(final String language, final long endPosition) {
        final long closeDeadline = android.os.SystemClock.elapsedRealtime() + endPosition + CLOSE_GRACE_MS;
        closePoll = () -> {
            try {
                long current = mediaPosition();
                if (current < endPosition && android.os.SystemClock.elapsedRealtime() < closeDeadline) {
                    main.postDelayed(closePoll, 1000L);
                    return;
                }
                if (current < endPosition) log("<- CLOSE_TIMEOUT");
                send(command("CLOSE", language, current));
                sessionAborted = true;
            } catch (Exception e) { abortSession("CLOSE failed"); }
        };
        main.postDelayed(closePoll, 1000L);
    }

    private void abortSession(String marker) {
        if (sessionAborted) return;
        sessionAborted = true;
        if (initialPlay != null) main.removeCallbacks(initialPlay);
        if (closePoll != null) main.removeCallbacks(closePoll);
        log(marker);
        if (connection != null) {
            try { unbindService(connection); } catch (IllegalArgumentException ignored) { }
        }
        service = null;
    }

    private static String value(Intent input, String key, String fallback) {
        String value = input == null ? null : input.getStringExtra(key);
        return value == null ? fallback : value;
    }

    private void log(String line) {
        if (out != null) out.append(line + "\n");
    }

    @Override protected void onDestroy() {
        sessionAborted = true;
        if (initialPlay != null) main.removeCallbacks(initialPlay);
        if (closePoll != null) main.removeCallbacks(closePoll);
        if (connection != null) { try { unbindService(connection); } catch (IllegalArgumentException ignored) { } }
        super.onDestroy();
    }
}
