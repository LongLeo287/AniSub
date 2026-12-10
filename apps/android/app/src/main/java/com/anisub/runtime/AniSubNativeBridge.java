package com.anisub.runtime;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;
import android.util.Log;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Owner-only Messenger client used by the Rust GPUI NativeActivity.
 *
 * The Android service remains authoritative. This bridge only validates bounded callback fields
 * and forwards a decoded event to the native queue; it never invents subtitle text.
 */
public final class AniSubNativeBridge {
    private static final String TAG = "AniSubNativeBridge";
    static {
        try {
            // NativeActivity loads the entry point, but Java's native-method resolver also needs
            // the library registered with the application classloader.
            System.loadLibrary("anisub_gpui");
        } catch (LinkageError error) {
            Log.w(TAG, "GPUI native library is not available", error);
        }
    }
    private static final Object LOCK = new Object();
    private static AniSubNativeBridge active;

    private final Context context;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Messenger replies;
    private final ConnectionGeneration connectionGeneration = new ConnectionGeneration();
    private final ServiceConnection connection = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder binder) {
            if (!isCurrent()) return;
            synchronized (LOCK) {
                if (active != AniSubNativeBridge.this) return;
                final long generation = connectionGeneration.advance();
                replies = new Messenger(new Handler(Looper.getMainLooper()) {
                    @Override public void handleMessage(Message message) { onReply(generation, message); }
                });
                service = new Messenger(binder);
            }
            send("HELLO");
        }
        @Override public void onServiceDisconnected(ComponentName name) {
            if (!isCurrent()) return;
            final long generation;
            synchronized (LOCK) {
                if (active != AniSubNativeBridge.this) return;
                generation = connectionGeneration.advance();
                service = null;
                replies = null;
            }
            emit(generation, "DISCONNECTED", null, -1, null, "SERVICE_DISCONNECTED", null, null);
        }
    };
    private Messenger service;
    private boolean bound;

    private AniSubNativeBridge(Context context) { this.context = context.getApplicationContext(); }

    /** Called by Rust after the NativeActivity and GPUI platform are initialized. */
    public static void start(Context context) {
        if (context == null) return;
        synchronized (LOCK) {
            if (active == null) active = new AniSubNativeBridge(context);
            active.bind();
        }
    }

    /** Idempotent shutdown for Activity destruction. */
    public static void stop() {
        synchronized (LOCK) {
            if (active == null) return;
            active.unbind();
            active = null;
        }
    }

    /**
     * Opens AniSub's local settings from the GPUI surface. This is an in-app
     * navigation seam, not an AniBox/service command and carries no payload.
     */
    public static void openSettings(Context context) {
        if (context == null) return;
        Intent intent = new Intent(context, SettingsActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    private void bind() {
        if (bound) return;
        Intent intent = new Intent(context, AniSubService.class);
        bound = context.bindService(intent, connection, Context.BIND_AUTO_CREATE);
        if (!bound) {
            emit(connectionGeneration.advance(), "DISCONNECTED", null, -1, null,
                    "SERVICE_BIND_FAILED", null, null);
        }
    }

    private void unbind() {
        if (!bound) return;
        bound = false;
        connectionGeneration.invalidate();
        service = null;
        replies = null;
        try { context.unbindService(connection); } catch (IllegalArgumentException ignored) { }
    }

    private boolean isCurrent() {
        synchronized (LOCK) { return active == this; }
    }

    private void send(String type) {
        synchronized (LOCK) {
            if (active != this) return;
            Messenger target = service;
            Messenger replyChannel = replies;
            if (target == null || replyChannel == null) return;
            try {
                JSONObject request = new JSONObject().put("type", type).put("major", 1).put("minor", 2);
                if ("HELLO".equals(type)) request.put("role", "owner-ui");
                Message message = Message.obtain(null, 1);
                Bundle data = new Bundle();
                data.putString("payload", request.toString());
                message.setData(data);
                message.replyTo = replyChannel;
                target.send(message);
            } catch (JSONException | RemoteException e) {
                Log.w(TAG, "bridge send failed", e);
            }
        }
    }

    private void onReply(long generation, Message message) {
        if (!isCurrent()) return;
        synchronized (LOCK) {
            if (!connectionGeneration.accepts(generation)) return;
        }
        if (message == null || message.what != 1) return;
        Bundle data = message.getData();
        String payload = data == null ? null : data.getString("payload");
        NativeServiceEventDecoder.Decoded decoded = NativeServiceEventDecoder.decode(payload);
        if (decoded == null) return;
        emit(generation, decoded.kind.name(), decoded.session, decoded.revision, decoded.cueId, decoded.code,
                decoded.text, decoded.spokenText);
    }

    private void emit(long generation, String kind, String session, long revision, String cueId, String code,
            String text, String spokenText) {
        synchronized (LOCK) {
            if (active != this) return;
            try {
                nativeServiceEvent(generation, kind, session, revision, cueId, code, text, spokenText);
            } catch (LinkageError error) {
                Log.w(TAG, "native callback unavailable", error);
            }
        }
    }

    private static native void nativeServiceEvent(long generation, String kind, String session, long revision,
            String cueId, String code, String text, String spokenText);
}
