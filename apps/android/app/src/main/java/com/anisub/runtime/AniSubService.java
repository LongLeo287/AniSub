package com.anisub.runtime;

import android.app.Activity;
import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.*;
import com.anisub.runtime.ai.AiSpeechEngine;
import com.anisub.runtime.ai.NarrationPipeline;
import com.anisub.runtime.ai.TextSplitter;
import com.anisub.runtime.input.MediaProjectionSubtitleProducer;
import com.anisub.runtime.input.ProjectionCaptureConfig;
import com.anisub.runtime.input.HardSubtitleSession;
import com.anisub.runtime.input.SubtitleInputPipeline;
import com.anisub.runtime.input.SubtitleSourcePolicy;
import com.anisub.runtime.translate.CueTimeline;
import com.anisub.runtime.translate.LanguageTags;
import com.anisub.runtime.translate.MlKitTranslation;
import com.anisub.runtime.translate.TextCleaner;
import com.anisub.runtime.translate.TranslationScheduler;
import com.anisub.runtime.voice.VoiceCatalog;
import com.anisub.runtime.voice.VoicePackManager;
import com.anisub.runtime.voice.VoiceRegistry;
import org.json.*;
import java.util.*;
import java.util.concurrent.RejectedExecutionException;

/**
 * Bounded, authenticated Binder host, protocol major 1 / minor 2.
 * mode "system": explicit system-TTS test (legacy, Vietnamese only). mode "ai": on-device
 * sherpa-onnx voice of the OPEN {@code voiceLang} pack ("vi" by default). Minor 2: cues in another
 * language are translated on the device (ML Kit) into the voice language, ahead of time for cues
 * sent in advance ("timeline"); "und" cues are language-identified first. No capture; network only
 * for consented downloads from the settings screen. Subtitle text is never logged.
 */
public final class AniSubService extends Service {
    public static final String ACTION_START_HARDSUB_CAPTURE = "com.anisub.runtime.action.START_HARDSUB_CAPTURE";
    public static final String ACTION_STOP_HARDSUB_CAPTURE = "com.anisub.runtime.action.STOP_HARDSUB_CAPTURE";
    public static final String EXTRA_RESULT_CODE = "resultCode";
    public static final String EXTRA_CONSENT_DATA = "consentData";
    private static final int HARDSUB_NOTIFICATION_ID = 187;
    private static final String HARDSUB_CHANNEL = "anisub_hardsub";
    private static final int LIMIT = 16384, QUEUE = 8, PENDING_LIMIT = QUEUE + 1;
    private static final long SYSTEM_WATCHDOG_MS = 30000, AI_WATCHDOG_CAP_MS = 120000;
    /** OCR may finish after the nominal 1.5 s cue window, but never revive an old frame indefinitely. */
    private static final long HARDSUB_LATE_GRACE_MS = 3_000L;
    static final long PREROLL_TIMEOUT_MS = 10000;
    static final long SYNC_HOLD_GUARD_MS = 1500;
    static final long SNAPSHOT_IDENTITY_TOLERANCE_MS = 1000;
    private static final int SYNC_HOLD_TIMEOUT_LIMIT = CueTimeline.MAX_CUES;
    /** Wake before a cue deadline so handler/inference scheduling jitter is rechecked at the edge. */
    static final long START_WAKE_GUARD_MS = 250;
    /** Cues starting further ahead than this are kept in the timeline, not the speech queue. */
    static final long HORIZON_MS = 5000;
    static final long TICK_MS = 500, DETECT_WAIT_MS = 1500, DETECT_TIMEOUT_MS = 10_000;
    static final int DETECT_UNITS = 300, DETECT_CUES = 6, LOOKAHEAD_BATCH = 64;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SessionGate gate = new SessionGate();
    private final ArrayDeque<Job> queue = new ArrayDeque<>();
    /** Bounded work retired by PAUSE but not yet started; restored once on the next PLAY. */
    private final ArrayDeque<Job> pausedQueue = new ArrayDeque<>();
    /** Bounded provider failures for prefetched ids; prevents a SYNC_HOLD wait with no callback path. */
    private final LinkedHashMap<String, String> providerFailures = new LinkedHashMap<>();
    /** First prefetch attempt by utterance; bounds paused preroll if a provider never returns. */
    private final LinkedHashMap<String, Long> prefetchStartedAt = new LinkedHashMap<>();
    private final RecentCueIds seen = new RecentCueIds();
    private final CueTimeline timeline = new CueTimeline();
    /** Bounded callback identity retained while an aliased timeline entry awaits promotion. */
    private final LinkedHashMap<String, String> timelineCallbackIds =
            new LinkedHashMap<String, String>(CueTimeline.MAX_CUES, .75f, true) {
                @Override protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                    return size() > CueTimeline.MAX_CUES;
                }
            };
    private final CueIntake intake = new CueIntake(seen, timeline);
    private TranslationScheduler scheduler;
    private SpeechEngine engine;
    private RuntimeHost host;
    private final ServicePeerRouter<Messenger> peers = new ServicePeerRouter<>();
    private Messenger messenger, peer, ownerPeer;
    private IBinder.DeathRecipient death, ownerDeath;
    private long peerGeneration, ownerPeerGeneration;
    private String session, mode = OpenRules.MODE_SYSTEM;
    private String voiceLang = LanguageTags.VI;
    private boolean explicitSystem;
    /** Translation for this session: on, the source ("und" until detected) and a fatal failure code. */
    private boolean translating;
    private List<String> openDownload;
    private final ArrayDeque<String> modelQueue = new ArrayDeque<>();
    private boolean modelWait;
    private String modelStarted;
    private long modelGeneration, lastProgress;
    private Runnable modelPoll = () -> { };
    private ModelDownloadWatchdog modelWatchdog;
    private final java.util.concurrent.ExecutorService progressWorker = java.util.concurrent.Executors.newSingleThreadExecutor();
    private final ModelProgressSampler progressSampler = new ModelProgressSampler(progressWorker::execute);
    static final long MODEL_POLL_MS = 2000;
    /** A paused DownloadManager task must not hold narration forever; progress resets this timer. */
    static final long MODEL_DOWNLOAD_STALL_MS = 10 * 60 * 1000L;
    /** The OPEN decision's translation setting, restored when the content changes (EPISODE/SOURCE_CHANGE). */
    private boolean openTranslate;
    private String openSource = LanguageTags.VI;
    private String translateFailure;
    private JSONObject translateFailureDetail;
    private boolean detecting, detectRequested;
    private final StringBuilder detectText = new StringBuilder();
    private int detectCues;
    private long detectGeneration;
    private long revision, position, anchor, counter;
    private double speed = 1;
    private float userRate = 1f;
    private boolean playing;
    private volatile MediaProjectionSubtitleProducer.FrameContext captureContext;
    /** One bounded ingress for direct softsub and consented hardsub OCR. */
    private final SubtitleInputPipeline inputPipeline = new SubtitleInputPipeline();
    /** Direct text wins once observed; OCR remains the fallback before that point. */
    private final SubtitleSourcePolicy sourcePolicy = new SubtitleSourcePolicy();
    /** Bounded OCR speech identities retained beyond the rolling transport-id history. */
    private final LinkedHashMap<String, Job> hardSpeechIdentities =
            new LinkedHashMap<String, Job>(64, .75f, true) {
                @Override protected boolean removeEldestEntry(Map.Entry<String, Job> eldest) {
                    return size() > 64;
                }
            };
    private MediaProjectionSubtitleProducer hardCapture;
    private HardSubtitleSession localHardSession;
    private long localHardSequence;
    private static volatile boolean hardCaptureActive;

    /** True only while this process owns a live MediaProjection OCR producer. */
    public static boolean isHardSubtitleCaptureActive() { return hardCaptureActive; }
    /** Timeline cue for which the client has already been asked to pause while PCM catches up. */
    private String syncHoldUtterance;
    private String syncHoldCueId;
    private String syncHoldSession;
    private long syncHoldRevision;
    private long syncHoldStartedAt;
    private boolean syncHoldReady;
    /** A prepared cue is being started at a paused media boundary; readiness follows STARTED. */
    private boolean syncHoldStartGate;
    private final LinkedHashSet<String> syncHoldTimeoutKeys = new LinkedHashSet<>();
    /** Last accepted visible snapshot identity; survives PAUSE/PLAY but is cleared on new content. */
    private String lastSnapshotCueId, lastSnapshotClean, lastSnapshotSession;
    private long lastSnapshotStart;
    private boolean prerollReadySent;
    private Job active;
    private String lastCapabilities;
    /** Stops a known-end cue that never started; started speech is allowed to finish cleanly. */
    private final Runnable activeExpiry = this::expireActive;
    private static final class Job {
        String id, callbackId, text, clean, spoken, session, utterance; long revision, start, end;
        float rate; boolean started, timeline, hardsub;
    }
    private final AiSpeechEngine.Listener aiListener = new AiSpeechEngine.Listener() {
        public void started(String id) {
            trace("speech started id=" + id);
            if (active != null && id.equals(active.utterance) && !active.started) {
                active.started = true;
                event("STARTED", active, null);
                if (syncHoldStartGate && Objects.equals(syncHoldCueId, active.id)) sendPrerollReady();
            }
        }
        public void finished(String id) { trace("speech finished id=" + id); terminal(id, null); }
        public void failed(String id, String code) {
            trace("speech failed id=" + id + " code=" + sanitizedProviderFailure(code));
            if (active != null && id.equals(active.utterance)) terminal(id, code == null ? "PROVIDER_FAILED" : code);
            else {
                providerFailures.put(id, code == null ? "PROVIDER_FAILED" : code);
                while (providerFailures.size() > 64) providerFailures.remove(providerFailures.keySet().iterator().next());
                drain();
            }
        }
        public void engineChanged(AiSpeechEngine.State state, String error) {
            if (state == AiSpeechEngine.State.FAILED && OpenRules.MODE_AI.equals(mode) && session != null) failQueued(error);
            drain();
        }
    };
    private final Runnable hostChanged = this::pushCapabilitiesIfChanged;

    private static void trace(String message) {
        if (BuildConfig.DEBUG) android.util.Log.i("AniSubService", message);
    }

    @Override public void onCreate() {
        super.onCreate();
        messenger = new Messenger(new Handler(Looper.getMainLooper()) {
            @Override public void handleMessage(Message message) { receive(message); }
        });
        host = RuntimeHost.get(this);
        host.addListener(hostChanged);
        host.addEngineListener(aiListener);
        scheduler = new TranslationScheduler(host.translation(), task -> {
            if (!handler.post(task)) throw new RejectedExecutionException("closed delivery lane");
        }, (task, ms) -> {
            if (!handler.postDelayed(task, ms)) throw new RejectedExecutionException("closed timeout lane");
            return () -> handler.removeCallbacks(task);
        }, new TranslationScheduler.Listener() {
            public void translated(String cueId) { drain(); }
            public void failed(String cueId, String code) { drain(); }
        });
        engine = new SystemTestSpeechEngine(this, host.systemVoices(), new SpeechEngine.Listener() {
            public void started(String id) { handler.post(() -> { if (active != null && id.equals(active.utterance) && !active.started) { active.started = true; event("STARTED", active, null); } }); }
            public void finished(String id) { handler.post(() -> terminal(id, null)); }
            public void failed(String id) { handler.post(() -> terminal(id, "PROVIDER_FAILED")); }
        }, () -> handler.post(this::capabilities));
    }
    @Override public IBinder onBind(Intent intent) { return messenger.getBinder(); }
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || intent.getAction() == null) return START_NOT_STICKY;
        if (ACTION_STOP_HARDSUB_CAPTURE.equals(intent.getAction())) {
            handler.post(() -> stopHardSubtitleCapture("user-stopped"));
            return START_NOT_STICKY;
        }
        if (ACTION_START_HARDSUB_CAPTURE.equals(intent.getAction())) {
            int resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Integer.MIN_VALUE);
            Intent consent = Build.VERSION.SDK_INT >= 33
                    ? intent.getParcelableExtra(EXTRA_CONSENT_DATA, Intent.class)
                    : (Intent) intent.getParcelableExtra(EXTRA_CONSENT_DATA);
            handler.post(() -> startHardSubtitleCapture(resultCode, consent));
        }
        return START_NOT_STICKY;
    }
    @Override public boolean onUnbind(Intent intent) { disconnect(); return false; }
    @Override public void onDestroy() {
        disconnect();
        progressWorker.shutdownNow();
        if (engine != null) engine.release();
        host.removeListener(hostChanged);
        host.removeEngineListener(aiListener);
        stopHardSubtitleCapture("service-destroyed");
        super.onDestroy();
    }

    private void startHardSubtitleCapture(int resultCode, Intent consent) {
        if (resultCode != Activity.RESULT_OK || consent == null) return;
        MediaProjectionManager manager = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        if (manager == null) return;
        stopHardSubtitleCapture("replaced");
        startHardSubtitleForeground();
        MediaProjection projection;
        try { projection = manager.getMediaProjection(resultCode, consent); }
        catch (RuntimeException denied) { stopHardSubtitleForeground(); return; }
        if (projection == null) { stopHardSubtitleForeground(); return; }
        android.util.DisplayMetrics metrics = new android.util.DisplayMetrics();
        android.view.WindowManager window = (android.view.WindowManager) getSystemService(WINDOW_SERVICE);
        if (window == null) { projection.stop(); stopHardSubtitleForeground(); return; }
        window.getDefaultDisplay().getRealMetrics(metrics);
        int width = Math.max(metrics.widthPixels, metrics.heightPixels);
        int height = Math.min(metrics.widthPixels, metrics.heightPixels);
        if (!com.anisub.runtime.input.ProjectionCapturePolicy.validDisplay(width, height)) {
            projection.stop(); stopHardSubtitleForeground(); return;
        }
        if (session == null) startLocalHardSubtitleSession();
        publishCaptureContext();
        final MediaProjectionSubtitleProducer capture = new MediaProjectionSubtitleProducer(inputPipeline);
        hardCapture = capture;
        boolean started = capture.start(projection, width, height,
                ProjectionCaptureConfig.defaultRoi(width, height),
                () -> captureContext,
                new MediaProjectionSubtitleProducer.Listener() {
                    public void onCue(SubtitleInputPipeline.Outcome outcome) {
                        handler.post(() -> acceptHardSubtitle(capture, outcome));
                    }
                    public void onStopped(String reason) {
                        handler.post(() -> finishHardSubtitleCapture(capture));
                    }
                });
        if (started) hardCaptureActive = true;
        if (!started) {
            boolean currentCapture = hardCapture == capture;
            if (currentCapture) hardCapture = null;
            capture.close();
            if (currentCapture) {
                endLocalHardSubtitleSession();
                stopHardSubtitleForeground();
            }
        }
    }

    private void acceptHardSubtitle(MediaProjectionSubtitleProducer capture,
                                    SubtitleInputPipeline.Outcome outcome) {
        if (capture == null || capture != hardCapture || outcome == null || outcome.cue == null
                || session == null || !playing
                || !session.equals(outcome.cue.sessionId) || revision != outcome.cue.generation) return;
        if (!sourcePolicy.allowHardsub()) return;
        long now = mediaNow();
        long start = outcome.cue.startMs;
        long end = outcome.cue.endMs;
        if (end <= now) {
            // ML Kit may finish after the subtitle's original visible window. Preserve a fresh
            // OCR line instead of dropping it, but rebase to the current media position and
            // retain the bounded window. The same rule applies with or without AniBox OPEN:
            // the capture clock is the only trustworthy observation for hardsub input.
            if (now - end > HARDSUB_LATE_GRACE_MS) return;
            start = now;
            end = Math.min(SubtitleInputPipeline.MAX_MEDIA_MS,
                    now + SubtitleInputPipeline.HARDSUB_WINDOW_MS);
            trace("hardsub late admission");
        }
        CueIntake.Route route = intake.route(outcome.cue.cueId, start, now, false);
        if (route != CueIntake.Route.QUEUE || queue.size() >= QUEUE) return;
        Job job = new Job();
        job.id = outcome.cue.cueId; job.callbackId = job.id; job.text = outcome.cue.text;
        job.clean = TextCleaner.clean(job.text); job.start = start; job.end = end;
        job.session = session; job.revision = revision; job.hardsub = true;
        job.utterance = "speech-" + (++counter);
        hardSpeechIdentities.put(job.id, job);
        intake.queued(job.id);
        PendingCueOrder.insert(queue, job, candidate -> candidate.start);
        trace("hardsub accepted");
        noteForDetection(job.clean);
        drain();
    }

    /** Starts hardsub as its own bounded epoch until AniBox supplies a real OPEN session. */
    private void startLocalHardSubtitleSession() {
        localHardSession = HardSubtitleSession.start(SystemClock.elapsedRealtime(), ++localHardSequence);
        session = localHardSession.sessionId();
        revision = 0L;
        sourcePolicy.start(session, revision);
        position = 0L;
        speed = 1.0;
        anchor = localHardSession.context().anchorElapsedMs;
        playing = true;
        inputPipeline.reset(session, revision);
        intake.restart(position);
        openTranslate = false;
        openDownload = null;
        translating = false;
        scheduler.clear();

        String selected = host.defaultVoice(LanguageTags.VI);
        if (selected != null && host.engine() != null && host.beginSession()) {
            mode = OpenRules.MODE_AI;
            voiceLang = LanguageTags.VI;
            explicitSystem = false;
            host.engine().configure(voiceLang, selected, host.settings().snapshot(selected));
            trace("hardsub local session ai");
        } else {
            mode = OpenRules.MODE_SYSTEM;
            voiceLang = LanguageTags.VI;
            explicitSystem = false;
            ((SystemTestSpeechEngine) engine).legacy();
            trace("hardsub local session system");
        }
    }

    private void endLocalHardSubtitleSession() {
        if (localHardSession == null) return;
        // Retire the local queue and stop both AI and system TTS before releasing the epoch.
        // This prevents a system-voice phrase from surviving a user stop into the next capture.
        cancel();
        localHardSession = null;
        session = null;
        playing = false;
        inputPipeline.reset(null, -1L);
        endAiSession();
        publishCaptureContext();
    }

    private void finishHardSubtitleCapture(MediaProjectionSubtitleProducer capture) {
        if (capture != hardCapture) return;
        hardCapture = null;
        hardCaptureActive = false;
        endLocalHardSubtitleSession();
        stopHardSubtitleForeground();
    }

    private void startHardSubtitleForeground() {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null && Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(new NotificationChannel(HARDSUB_CHANNEL,
                    "AniSub phụ đề in hình", NotificationManager.IMPORTANCE_LOW));
        }
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, HARDSUB_CHANNEL)
                : new Notification.Builder(this);
        builder.setSmallIcon(com.anisub.runtime.R.drawable.ic_anisub)
                .setContentTitle("AniSub đang đọc phụ đề in hình")
                .setContentText("OCR cục bộ trong vùng phụ đề đã chọn")
                .setOngoing(true);
        if (Build.VERSION.SDK_INT >= 29) startForeground(HARDSUB_NOTIFICATION_ID, builder.build(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
        else startForeground(HARDSUB_NOTIFICATION_ID, builder.build());
    }

    private void stopHardSubtitleForeground() {
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE);
        else stopForeground(true);
    }

    private void stopHardSubtitleCapture(String reason) {
        MediaProjectionSubtitleProducer capture = hardCapture;
        hardCapture = null;
        hardCaptureActive = false;
        if (capture != null) capture.close();
        endLocalHardSubtitleSession();
        stopHardSubtitleForeground();
    }

    /** UID -> exact package -> same signing certificate. No install-time permission involved. */
    private CallerPolicy.Packages callerPackages() {
        final PackageManager pm = getPackageManager();
        return new CallerPolicy.Packages() {
            public String[] packagesForUid(int u) { return pm.getPackagesForUid(u); }
            public boolean sameSignerAsSelf(String pkg) { return pm.checkSignatures(pkg, getPackageName()) == PackageManager.SIGNATURE_MATCH; }
        };
    }
    private boolean trustedOwner(int uid) {
        // The production GPUI/native bridge will live in this APK. Keep the external AniBox
        // allow-list unchanged while permitting only our own exact package/UID/signature.
        return CallerPolicy.trustedOwner(uid, android.os.Process.myUid(), getPackageName(), callerPackages());
    }
    private boolean trusted(int uid) {
        if (trustedOwner(uid)) return true;
        return CallerPolicy.trusted(uid, callerPackages(), BuildConfig.DEBUG);
    }

    private OpenRules.Env env() {
        final MlKitTranslation tr = host.translation();
        return new OpenRules.Env() {
            public boolean systemReady() { return engine.ready(); }
            public boolean packReady(String lang) { VoicePackManager.Status s = host.packStatus(lang); return s != null && s.ready() && host.engine() != null; }
            public Set<String> packVoices(String lang) { return voiceIds(host.packStatus(lang)); }
            public boolean knownAiVoice(String id,String lang){VoiceRegistry.Entry e=host.registry().find(id);return e!=null&&e.kind==VoiceRegistry.Kind.AI&&lang.equals(e.language);}
            public boolean voiceEnabled(String id){VoiceRegistry.Entry e=host.registry().find(id);return e!=null&&e.enabled;}
            public boolean aiVoiceReady(String id,String lang){VoiceRegistry.Entry e=host.registry().find(id);return e!=null&&e.kind==VoiceRegistry.Kind.AI&&lang.equals(e.language)&&e.usable()&&host.engine()!=null;}
            public String defaultAiVoice(String lang){return host.defaultVoice(lang);}
            public boolean systemVoiceReady(String id,String lang){VoiceRegistry.Entry e=host.registry().find(id);return e!=null&&e.kind==VoiceRegistry.Kind.SYSTEM&&lang.equals(e.language)&&e.usable();}
            public boolean translateAvailable() { return tr != null && tr.available(); }
            public String translateUnavailableReason() { return tr == null ? "NO_ENGINE" : tr.unavailableReason(); }
            public boolean modelReady(String lang) { return tr != null && tr.modelReady(lang); }
            public boolean detectAvailable() { return tr != null && tr.detectAvailable(); }
            public boolean autoDownloadModels() { return host.autoDownloadModels(); }
            public boolean canAutoDownload() { return tr != null && tr.available() && host.canAutoDownloadModel() || tr != null && tr.busy(); }
        };
    }

    private void receive(Message message) {
        // Caller is validated BEFORE unparcelling any Bundle or accepting replyTo.
        if (message.what != 1 || !trusted(message.sendingUid)) {
            trace("drop what=" + message.what + " uid=" + message.sendingUid);
            return;
        }
        try {
            Bundle data = message.getData();
            String payload = data.getString("payload");
            if (payload == null || payload.length() > LIMIT || message.replyTo == null) return;
            JSONObject input = new JSONObject(payload);
            if (strictLong(input, "major") != 1) return;
            String type = input.getString("type");
            trace("receive type=" + type + " uid=" + message.sendingUid);
            if ("HELLO".equals(type)) {
                if (input.has("role") && !(input.get("role") instanceof String)) return;
                String role = input.optString("role", "");
                if ("owner-ui".equals(role)) {
                    if (!trustedOwner(message.sendingUid)) return;
                    attachOwner(message.replyTo);
                    lastCapabilities = null; capabilities(); return;
                }
                if (!role.isEmpty()) return;
                if (peer == null || !peer.getBinder().equals(message.replyTo.getBinder())) {
                    disconnectExternalPeer(); peer = message.replyTo;
                    peers.attach(ServicePeerRouter.Role.EXTERNAL, peer);
                    final IBinder expectedBinder = peer.getBinder();
                    final long expectedGeneration = peerGeneration;
                    death = () -> handler.post(() -> {
                        if (peer != null && peerGeneration == expectedGeneration
                                && peer.getBinder().equals(expectedBinder)) disconnectExternalPeer();
                    });
                    try {
                        peer.getBinder().linkToDeath(death, 0);
                    } catch (RemoteException deadPeer) {
                        disconnectExternalPeer();
                        return;
                    }
                }
                lastCapabilities = null; capabilities(); return;
            }
            if (!peers.acceptsCommand(message.replyTo)) return;
            if ("GET_CAPABILITIES".equals(type)) { lastCapabilities = null; capabilities(); return; }
            Set<String> types = new HashSet<>(Arrays.asList("OPEN", "CUES", "PLAY", "PAUSE", "SEEK", "STOP", "EPISODE_CHANGE", "SOURCE_CHANGE", "PLAYBACK_SPEED", "CLOSE"));
            if (!types.contains(type)) { error("UNSUPPORTED", null); return; }
            String id = input.getString("session");
            long rev = strictLong(input, "revision"), seq = strictLong(input, "seq"), pos = strictLong(input, "positionMs");
            Object rawRate = input.get("speed");
            if (!(rawRate instanceof Number)) throw new JSONException("number required");
            double rate = ((Number)rawRate).doubleValue();
            String language = input.getString("language");
            if (!PayloadRules.session(pos, rate, language)) throw new JSONException("bounds");
            OpenRules.Decision decision = null;
            if ("OPEN".equals(type)) {
                decision = OpenRules.decide(input, language, env(), host.defaultRate());
                if (!decision.accepted()) { error(decision.error, null, decision.detail); return; }
            }
            if (input.has("playing") && !(input.get("playing") instanceof Boolean)) throw new JSONException("boolean required");
            boolean timelineBatch = false;
            if (input.has("timeline")) {
                Object raw = input.get("timeline");
                if (!(raw instanceof Boolean)) throw new JSONException("boolean required");
                timelineBatch = (Boolean) raw;
            }
            List<Job> incoming = "CUES".equals(type) ? parseCues(input, id, rev, language) : Collections.<Job>emptyList();
            if ("OPEN".equals(type)) {
                if (!gate.preflightOpen(id, rev, seq)) { error("STALE", null); return; }
                if (!host.beginSession()) { error("BACKPRESSURE", null); return; }
                if (!gate.commitOpen(id, rev, seq)) {
                    host.setSessionActive(false);
                    error("STALE", null);
                    return;
                }
                // A real AniBox session supersedes the temporary hardsub epoch.
                // Keep the capture alive, but never let its teardown clear this session.
                localHardSession = null;
            } else if (!gate.accept(type, id, rev, seq)) { error("STALE", null); return; }
            // The system-voice test stays Vietnamese-only; AI mode accepts any source language (minor 2).
            if ("CUES".equals(type) && Objects.equals(session, id) && !OpenRules.MODE_AI.equals(mode)
                    && !(explicitSystem?voiceLang.equals(LanguageTags.base(language)):"vi".equals(language))) throw new JSONException("cue language");
            boolean newSession = "OPEN".equals(type) || !Objects.equals(session, id);
            boolean revisionControlHandled = false;
            if (newSession || rev != revision) {
                if ("PAUSE".equals(type)) {
                    pausePending(pos, true);
                    revisionControlHandled = true;
                }
                else if ("PLAY".equals(type)) {
                    // PLAY may carry the revision created by PAUSE. Keep its prepared PCM and
                    // rebase the retained cue; only retire an unexpected live queue.
                    boolean heldStartAlreadyAudible = rev == revision && syncHoldReady && active != null && active.started
                            && Objects.equals(syncHoldCueId, active.id);
                    if (active != null && !heldStartAlreadyAudible) pausePending(pos, true);
                }
                else if ("CUES".equals(type)) {
                    if (shouldRestartInputEpochForCues(newSession, rev != revision)) {
                        restartInputEpoch(pos);
                    } else {
                        pausePending(pos, false);
                    }
                }
                else if (shouldRetainPendingOnControl(type)) {
                    pausePending(pos, false);
                    revisionControlHandled = true;
                }
                else {
                    cancel();
                    // A new subtitle snapshot or session starts a new cue epoch. PAUSE is
                    // different: it retires pending work but PLAY must not replay cues already
                    // admitted before the pause (protocol.md: PLAY resumes from a fresh anchor).
                    if (newSession || shouldRestartCueEpochOnControl(type)) {
                        intake.restart(pos);
                    }
                }
                if (newSession) { openTranslate = false; openDownload = null; resetContent(); }
            }
            if (newSession || (rev != revision && !"PLAY".equals(type))) prerollReadySent = false;
            if (shouldInvalidatePrerollReady(syncHoldReady, rev != revision, "PLAY".equals(type))) {
                syncHoldReady = false;
                syncHoldStartGate = false;
                syncHoldStartedAt = SystemClock.elapsedRealtime();
            }
            long previousRevision = revision;
            session = id; revision = rev; position = pos; speed = rate; anchor = SystemClock.elapsedRealtime();
            if (newSession || previousRevision != rev) {
                inputPipeline.reset(id, rev);
                if (newSession) {
                    sourcePolicy.start(id, rev);
                    hardSpeechIdentities.clear();
                }
                else sourcePolicy.advance(id, rev);
            }
            rebasePending();
            if ("CUES".equals(type)) {
                List<Job> admitted = new ArrayList<>();
                for (Job job : incoming) {
                    SubtitleInputPipeline.Outcome outcome = inputPipeline.softSub(
                            id, rev, job.id, job.text, job.start, job.end);
                    if (outcome.decision == SubtitleInputPipeline.Decision.REJECTED
                            || outcome.decision == SubtitleInputPipeline.Decision.STALE) continue;
                    if (outcome.cue != null) {
                        job.text = outcome.cue.text;
                        job.clean = TextCleaner.clean(job.text);
                        if (outcome.replacedCueId != null) {
                            // A direct cue that arrives after OCR is authoritative. If the OCR
                            // job is still pending, retire it and keep the direct transport id;
                            // otherwise alias to the live identity so an already audible OCR
                            // line is not spoken twice.
                            boolean replacedPendingHardsub = retirePendingHardsub(outcome.replacedCueId);
                            if (replacedPendingHardsub) {
                                // Keep job.id: it is the direct cue's own transport identity.
                            } else if (seen.contains(outcome.replacedCueId)) {
                                job.callbackId = job.id;
                                job.id = outcome.replacedCueId;
                            } else if (isLiveCueIdentity(outcome.replacedCueId)) {
                                // The rolling terminal history may have evicted an old id while
                                // its hardsub job is still live. Drop the softsub rather than
                                // admitting a second speech job under its transport id.
                                continue;
                            } else {
                                String matchedHardSpeech = matchingHardSpeechIdentity(job);
                                if (matchedHardSpeech != null) {
                                    seen.add(matchedHardSpeech);
                                    job.callbackId = job.id;
                                    job.id = matchedHardSpeech;
                                }
                            }
                        } else {
                            String matchedHardSpeech = matchingHardSpeechIdentity(job);
                            if (matchedHardSpeech != null) {
                                boolean replacedPendingHardsub = retirePendingHardsub(matchedHardSpeech);
                                if (!replacedPendingHardsub) {
                                    // Restore the bounded dedupe identity even when RecentCueIds
                                    // has evicted it; this direct cue has already been spoken by
                                    // the active/terminal OCR job and must not speak twice.
                                    seen.add(matchedHardSpeech);
                                    job.callbackId = job.id;
                                    job.id = matchedHardSpeech;
                                }
                            }
                        }
                    }
                    // Keep duplicate snapshots for reconciliation; CueIntake
                    // still owns transport-id dedupe and visible-snapshot state.
                    if (outcome.decision == SubtitleInputPipeline.Decision.ACCEPT) {
                        if (sourcePolicy.observeAcceptedSoftsub()) retirePendingHardsubJobs();
                    }
                    admitted.add(job);
                }
                incoming = admitted;
                // An empty active snapshot clears pending captions (not timeline cues, not a phrase already started).
                if (!timelineBatch) {
                    if (incoming.isEmpty()) {
                        clearLastSnapshotIdentity();
                        sourcePolicy.observeEmptySnapshot();
                    }
                    aliasHeldSnapshotIdentity(incoming);
                    reconcileSnapshot(incoming);
                }
                for (Job job : incoming) {
                    if (job == null) continue;
                    CueIntake.Route route = intake.route(job.id, job.start, mediaNow(), timelineBatch);
                    if (route == CueIntake.Route.TIMELINE) {
                        if (job.callbackId != null && !job.callbackId.equals(job.id)) {
                            timelineCallbackIds.put(job.id, job.callbackId);
                        }
                        addToTimeline(job); continue;
                    }
                    if (route == CueIntake.Route.DUPLICATE) continue; // queued/spoken already, or the timeline owns it
                    if (queue.size() >= QUEUE
                            || pendingQueueCapacity(queue.size(), pausedQueue.size(), active != null && !active.started) <= 0) {
                        event("ERROR", job, "BACKPRESSURE"); continue;
                    }
                    if (job.end >= 0 && job.end <= mediaNow()) { event("ERROR", job, "EXPIRED"); continue; }
                    if (aiMode() && !TextSplitter.speakable(job.clean)) continue;
                    intake.queued(job.id);
                    rememberLastSnapshotIdentity(job);
                    job.utterance = "speech-" + (++counter);
                    PendingCueOrder.insert(queue, job, candidate -> candidate.start);
                    noteForDetection(job.clean);
                }
            } else if ("PLAY".equals(type)) {
                if (!playing) {
                    clearTimedOutSyncHolds();
                    clearSyncHold();
                }
                playing = true;
                restorePaused();
            }
            else if ("OPEN".equals(type)) {
                playing = input.optBoolean("playing", true);
                mode = decision.mode; userRate = decision.rate; voiceLang = decision.voiceLang;
                boolean ai = OpenRules.MODE_AI.equals(mode);
                explicitSystem=!ai&&decision.voiceId!=null;
                String selected=ai?(decision.voiceId!=null?decision.voiceId:host.defaultVoice(voiceLang)):decision.voiceId;
                com.anisub.runtime.settings.AniSubPrefs.Snapshot snapshot=host.settings().snapshot(selected);
                if(!input.has("rate")&&selected!=null)userRate=snapshot.rate;
                if (ai) {
                    openTranslate = decision.translate; openSource = decision.source; openDownload = decision.download;
                    resetContent();
                    // A session without translation frees any translator/identifier a previous one left.
                    if (!openTranslate && host.translation() != null) host.translation().releaseClients();
                    host.engine().configure(voiceLang,selected,snapshot);
                }
                else {
                    SystemTestSpeechEngine system=(SystemTestSpeechEngine)engine;
                    if(explicitSystem){if(!system.select(host.registry().find(selected),snapshot)){error("UNAVAILABLE",null);session=null;host.setSessionActive(false);return;}}
                    else system.legacy();
                    if(host.engine()!=null)host.engine().scheduleIdleUnload();
                }
            }
            else {
                if ("PAUSE".equals(type)) {
                    if (!revisionControlHandled) pausePending(pos, true);
                }
                else if (shouldRetainPendingOnControl(type)) {
                    if (!revisionControlHandled) pausePending(pos, false);
                }
                else {
                    cancel();
                    if (shouldRestartCueEpochOnControl(type)) intake.restart(pos);
                }
                if (shouldResetPrerollOnControl(type)) prerollReadySent = false;
                if ("PAUSE".equals(type) || "STOP".equals(type) || "CLOSE".equals(type)
                        || "EPISODE_CHANGE".equals(type) || "SOURCE_CHANGE".equals(type)) playing = false;
                if ("EPISODE_CHANGE".equals(type) || "SOURCE_CHANGE".equals(type)) resetContent();
                if ("CLOSE".equals(type)) {
                    ownerSessionClosed(id, rev);
                    openTranslate = false; openDownload = null; resetContent(); session = null; endAiSession();
                    lastCapabilities = null; capabilities();
                }
            }
            scheduleTick();
            // A paused preroll can leave the first timeline cue inside the horizon. Promote it in the
            // same PLAY turn; waiting for the 500 ms tick can consume a short 1–2 s cue window.
            if ("PLAY".equals(type)) promote();
            drain();
        } catch (JSONException | BadParcelableException | ClassCastException e) {
            error("MALFORMED", null);
        } finally { publishCaptureContext(); }
    }

    private void publishCaptureContext() {
        String currentSession = session;
        captureContext = currentSession == null ? null
                : new MediaProjectionSubtitleProducer.FrameContext(
                        currentSession, revision, position, anchor, speed, playing);
    }

    /**
     * New session or new content (episode/source): timeline, translations and detection start over
     * with the OPEN decision's pair ("und" is detected again for the new content).
     */
    private void resetContent() {
        stopModelWait();
        timeline.clear();
        timelineCallbackIds.clear();
        clearLastSnapshotIdentity();
        providerFailures.clear();
        prefetchStartedAt.clear();
        clearTimedOutSyncHolds();
        translating = openTranslate;
        if (translating) scheduler.reset(openSource, voiceLang); else scheduler.clear();
        translateFailure = null; translateFailureDetail = null;
        detecting = translating && LanguageTags.UND.equals(openSource);
        detectRequested = false; detectText.setLength(0); detectCues = 0; detectGeneration++;
        handler.removeCallbacks(detectTimeout);
        if (translating && openDownload != null && !openDownload.isEmpty()) waitForModels(openDownload);
    }

    private void restartInputEpoch(long positionMs) {
        cancel();
        timeline.clear();
        timelineCallbackIds.clear();
        intake.restart(positionMs);
        if (scheduler != null) {
            if (translating) scheduler.reset(openSource, voiceLang);
            else scheduler.clear();
        }
        detecting = translating && LanguageTags.UND.equals(openSource);
        detectRequested = false;
        detectText.setLength(0);
        detectCues = 0;
        detectGeneration++;
        handler.removeCallbacks(detectTimeout);
    }

    private void rebasePending() {
        for (Job job : queue) { job.session = session; job.revision = revision; job.rate = 0; }
        for (Job job : pausedQueue) { job.session = session; job.revision = revision; job.rate = 0; }
    }

    /**
     * A paused visible snapshot may be emitted again with a new transport id when the producer has
     * no stable presentation timestamp. Keep the admitted cue identity only for the live hold and
     * only when text and media position prove that it is the same line.
     */
    private void aliasHeldSnapshotIdentity(List<Job> incoming) {
        if (incoming == null) return;
        Job held = null;
        for (Job job : pendingJobs()) {
            if (Objects.equals(syncHoldCueId, job.id)) { held = job; break; }
        }
        if (held == null && active != null && !active.timeline) held = active;
        if (held == null && Objects.equals(lastSnapshotSession, session) && lastSnapshotCueId != null) {
            for (Job job : pendingJobs()) {
                if (Objects.equals(lastSnapshotCueId, job.id)) { held = job; break; }
            }
        }
        if (held == null && Objects.equals(lastSnapshotSession, session)) {
            for (Job job : incoming) {
                if (shouldAliasHeldSnapshot(true, job.timeline, lastSnapshotClean, lastSnapshotStart,
                        job.clean, job.start)) {
                    trace("snapshot_alias source=remembered");
                    job.callbackId = job.id;
                    job.id = lastSnapshotCueId;
                }
            }
            return;
        }
        if (held == null) return;
        for (Job job : incoming) {
            if (shouldAliasHeldSnapshot(true, job.timeline, held.clean, held.start, job.clean, job.start)) {
                trace("snapshot_alias source=pending");
                held.callbackId = job.id;
                job.id = held.id;
            }
        }
    }

    private boolean isLiveCueIdentity(String id) {
        if (id == null) return false;
        if (active != null && id.equals(active.id)) return true;
        for (Job job : pendingJobs()) if (id.equals(job.id)) return true;
        return false;
    }

    private void rememberLastSnapshotIdentity(Job job) {
        if (job == null || job.timeline) return;
        lastSnapshotCueId = job.id;
        lastSnapshotClean = job.clean;
        lastSnapshotStart = job.start;
        lastSnapshotSession = job.session;
    }

    private void clearLastSnapshotIdentity() {
        lastSnapshotCueId = null;
        lastSnapshotClean = null;
        lastSnapshotSession = null;
        lastSnapshotStart = 0;
    }

    static boolean shouldAliasHeldSnapshot(boolean held, boolean timeline, String heldClean,
            long heldStart, String incomingClean, long incomingStart) {
        return held && !timeline && heldClean != null && !heldClean.isEmpty()
                && heldClean.equals(incomingClean)
                && Math.abs(incomingStart - heldStart) <= SNAPSHOT_IDENTITY_TOLERANCE_MS;
    }

    // ------------------------------------------------------------------ missing models: automatic download
    /**
     * "Tự tải gói dịch khi cần": the session's missing ML Kit models download one at a time through the
     * system DownloadManager; AniBox gets TRANSLATE_MODEL_DOWNLOADING (with progress) and then
     * TRANSLATE_MODEL_READY, and speech starts once they are installed. A failure ends translation for
     * the session with TRANSLATE_MODEL_MISSING {reason:"DOWNLOAD_FAILED"|"NO_SPACE"}.
     */
    private void waitForModels(List<String> langs) {
        modelQueue.clear(); modelQueue.addAll(langs); modelWait = true; modelStarted = null;
        modelWatchdog = new ModelDownloadWatchdog(MODEL_DOWNLOAD_STALL_MS);
        final long gen = ++modelGeneration;
        lastProgress = -2;
        handler.removeCallbacks(modelPoll);
        modelPoll = () -> pollModels(gen);
        handler.post(modelPoll);
    }
    private void stopModelWait() { modelWait = false; modelQueue.clear(); modelWatchdog = null; modelGeneration++; progressSampler.invalidate(); handler.removeCallbacks(modelPoll); }
    private void pollModels(final long gen) {
        if (gen != modelGeneration || !modelWait || session == null) return;
        final MlKitTranslation tr = host.translation();
        while (!modelQueue.isEmpty() && tr.modelReady(modelQueue.peek())) modelQueue.poll();
        if (modelQueue.isEmpty()) {
            modelWait = false;
            JSONObject ready = new JSONObject();
            try { send(ready.put("type", "TRANSLATE_MODEL_READY").put("major", 1).put("session", session).put("revision", revision)); } catch (JSONException ignored) { }
            drain();
            return;
        }
        final String lang = modelQueue.peek();
        if (!tr.busy()) {
            if (lang.equals(modelStarted)) { // ours finished without installing it
                modelWait = false;
                try { failTranslation(OpenRules.TRANSLATE_MODEL_MISSING, new JSONObject().put("language", lang).put("voiceLang", voiceLang)
                        .put("missing", new JSONArray(new ArrayList<>(modelQueue))).put("reason", "DOWNLOAD_FAILED")); } catch (JSONException ignored) { }
                drain();
                return;
            }
            if (!host.startModelDownload(lang, ok -> handler.post(modelPoll))) {
                modelWait = false;
                try { failTranslation(OpenRules.TRANSLATE_MODEL_MISSING, new JSONObject().put("language", lang).put("voiceLang", voiceLang)
                        .put("missing", new JSONArray(new ArrayList<>(modelQueue))).put("reason", "NO_SPACE")); } catch (JSONException ignored) { }
                drain();
                return;
            }
            modelStarted = lang;
        }
        progressSampler.sample(gen, tr::downloadProgress, handler::post, p -> {
            if (gen != modelGeneration || !modelWait) return;
            ModelDownloadWatchdog.Decision watchdogDecision = modelWatchdog == null
                    ? ModelDownloadWatchdog.Decision.WAIT
                    : (p.length > 2 && p[2] > 0
                    ? modelWatchdog.observe(p[0], SystemClock.elapsedRealtime())
                    : modelWatchdog.observeUnknown(SystemClock.elapsedRealtime()));
            if (watchdogDecision == ModelDownloadWatchdog.Decision.STALLED
                    || watchdogDecision == ModelDownloadWatchdog.Decision.TELEMETRY_STALLED) {
                modelWait = false;
                modelWatchdog = null;
                modelGeneration++;
                progressSampler.invalidate();
                handler.removeCallbacks(modelPoll);
                String reason = watchdogDecision == ModelDownloadWatchdog.Decision.TELEMETRY_STALLED
                        ? "DOWNLOAD_PROGRESS_UNAVAILABLE" : "DOWNLOAD_STALLED";
                try { failTranslation(OpenRules.TRANSLATE_MODEL_MISSING,
                        new JSONObject().put("language", lang).put("voiceLang", voiceLang)
                                .put("missing", new JSONArray(new ArrayList<>(modelQueue)))
                                .put("reason", reason)); } catch (JSONException ignored) { }
                drain();
                return;
            }
            if (p[0] != lastProgress) {
                lastProgress = p[0];
                try {
                    send(new JSONObject().put("type", "TRANSLATE_MODEL_DOWNLOADING").put("major", 1).put("session", session).put("revision", revision)
                            .put("language", lang).put("missing", new JSONArray(new ArrayList<>(modelQueue))).put("doneBytes", p[0]).put("totalBytes", p[1]));
                } catch (JSONException ignored) { }
            }
        });
        handler.removeCallbacks(modelPoll);
        handler.postDelayed(modelPoll, MODEL_POLL_MS);
    }

    private void addToTimeline(Job job) {
        if (aiMode() && !TextSplitter.speakable(job.clean)) return;
        CueTimeline.AddResult r = timeline.add(job.id, job.text, "", job.start, job.end);
        if (r == CueTimeline.AddResult.INVALID) event("ERROR", job, "MALFORMED");
        else if (r == CueTimeline.AddResult.FULL) event("ERROR", job, "BACKPRESSURE");
        else if (r == CueTimeline.AddResult.ADDED) noteForDetection(job.clean);
    }

    private void reconcileSnapshot(List<Job> incoming) {
        Set<String> visible = new HashSet<>();
        for (Job job : incoming) visible.add(job.id);
        Iterator<Job> it = queue.iterator();
        while (it.hasNext()) {
            Job job = it.next();
            if (SnapshotReconciliation.shouldExpire(job.id, job.timeline, visible)) {
                it.remove();
                forgetTranslation(scheduler, job.id);
                // A visible-snapshot cue that disappeared must not vanish silently, and must not
                // be read after the player has moved to another visible subtitle.
                event("ERROR", job, "EXPIRED");
            }
        }
        it = pausedQueue.iterator();
        while (it.hasNext()) {
            Job job = it.next();
            if (SnapshotReconciliation.shouldExpire(job.id, job.timeline, visible)) {
                it.remove();
                forgetTranslation(scheduler, job.id);
                event("ERROR", job, "EXPIRED");
            }
        }
        // Accepted active speech is deliberately not retired by a visible snapshot change. It
        // completes as one phrase (or is cancelled by PAUSE/SEEK/STOP); activeExpiry only retires
        // a known-end cue that has not started, so an already audible phrase is never cut in half.
    }

    private static Set<String> voiceIds(VoicePackManager.Status pack) {
        Set<String> ids = new HashSet<>();
        if (pack != null && pack.pack != null) for (VoiceCatalog.Voice v : pack.pack.voices) ids.add(v.id);
        return ids;
    }
    private static long strictLong(JSONObject object, String key) throws JSONException {
        Object raw = object.get(key);
        if (!(raw instanceof Integer) && !(raw instanceof Long)) throw new JSONException("integer required");
        return ((Number)raw).longValue();
    }
    private List<Job> parseCues(JSONObject input, String id, long rev, String language) throws JSONException {
        JSONArray cues = input.getJSONArray("cues");
        if (cues.length() > 16) throw new JSONException("cue bounds");
        List<Job> jobs = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < cues.length(); i++) {
            JSONObject cue = cues.getJSONObject(i);
            Job job = new Job(); job.id = cue.getString("id"); job.text = cue.getString("text");
            job.start = strictLong(cue, "startMs"); job.end = strictLong(cue, "endMs");
            String role = cue.getString("role");
            if (!PayloadRules.cue(job.id, job.text, job.start, job.end, role) || !ids.add(job.id)) throw new JSONException("cue invalid");
            job.session = id; job.revision = rev; job.clean = TextCleaner.clean(job.text);
            if (!"annotation".equals(role) && !job.text.trim().isEmpty()) jobs.add(job);
        }
        return jobs;
    }
    private long mediaNow() { return position + (playing ? (long)((SystemClock.elapsedRealtime() - anchor) * speed) : 0); }
    private boolean aiMode() { return OpenRules.MODE_AI.equals(mode) && host.engine() != null; }

    // ------------------------------------------------------------------ timeline + lookahead tick
    private final Runnable tick = this::tick;
    private void scheduleTick() {
        handler.removeCallbacks(tick);
        // A visible snapshot has no timeline/translation callback. Keep the bounded tick alive
        // only while its client-side SYNC_HOLD is outstanding, so completed PCM can release the
        // media clock without polling forever after the hold is acknowledged.
        if (session != null && (!timeline.isEmpty() || translating || syncHoldCueId != null)) {
            handler.postDelayed(tick, TICK_MS);
        }
    }
    private void tick() {
        if (session == null) return;
        expireActive();
        promote();
        if (aiMode() && translating && scheduler.active() && translateFailure == null && !modelWait) {
            long now = mediaNow();
            scheduler.lookahead(timeline.window(now, now + TranslationScheduler.LOOKAHEAD_MS, LOOKAHEAD_BATCH), TextCleaner::clean);
        }
        drain();
        scheduleTick();
    }
    private void armActiveExpiry(Job job) {
        handler.removeCallbacks(activeExpiry);
        if (job == null || job.end < 0) return;
        long remaining = job.end - mediaNow();
        long delay = Math.max(1L, (long) Math.ceil(remaining / Math.max(0.1, speed)));
        handler.postDelayed(activeExpiry, delay);
    }
    private void expireActive() {
        if (active == null || active.end < 0) return;
        long now = mediaNow();
        if (active.end > now) {
            armActiveExpiry(active);
            return;
        }
        if (!shouldExpireActiveSpeech(active.started, active.timeline, active.end, now)) return;
        String id = active.utterance;
        stopEngines();
        terminal(id, "EXPIRED");
    }

    /** A deadline can retire work that has not emitted STARTED, never audio already in progress. */
    static boolean shouldExpireActiveSpeech(boolean started, long endMs, long nowMs) {
        return shouldExpireActiveSpeech(started, false, endMs, nowMs);
    }

    static boolean shouldExpireActiveSpeech(boolean started, boolean timeline, long endMs, long nowMs) {
        return !started && !timeline && endMs >= 0 && endMs <= nowMs;
    }

    /** Queued work has not started; timeline ownership does not extend a known speech deadline. */
    static boolean shouldExpireQueuedSpeech(long endMs, long nowMs) {
        return endMs >= 0 && endMs <= nowMs;
    }

    static boolean shouldRequeueTimelineOnPause(boolean timeline, boolean started) {
        // Timeline entries remain in CueTimeline and restart() makes them eligible in the new epoch.
        // Restoring the same Job here would race promoteLate() and create duplicate speech.
        return false;
    }
    static boolean shouldPromoteTimelineForPreroll(boolean playing, boolean aiReady) {
        return playing || aiReady;
    }
    static boolean shouldNotifyPrerollReady(boolean playing, boolean timeline, boolean prepared) {
        return shouldNotifyPrerollReady(playing, timeline, prepared, true);
    }
    /**
     * Startup may resume only when every cue already admitted into the initial timeline window is
     * synthesized. The inference worker is intentionally single-threaded; releasing on the first
     * prepared cue lets the next cue still be synthesizing while video advances.
     */
    static boolean shouldNotifyPrerollReady(boolean playing, boolean timeline, boolean prepared,
            boolean allWindowPrepared) {
        return !playing && timeline && prepared && allWindowPrepared;
    }
    /** A failed held cue must not leave AniBox waiting for a readiness event forever. */
    static boolean shouldReleasePrerollAfterFailure(boolean heldCue, boolean sameSessionRevision) {
        return heldCue && sameSessionRevision;
    }
    static boolean shouldReleasePrerollAfterEngineFailure(boolean held, boolean alreadyReady) {
        return held && !alreadyReady;
    }
    /** Keep a held cue identity through PAUSE while work still exists for its failure path. */
    static boolean shouldRetainSyncHoldOnPause(boolean heldCue, boolean hasPendingWork) {
        return heldCue && hasPendingWork;
    }
    static boolean shouldFailStalledPreroll(long startedAtMs, long nowMs) {
        return startedAtMs > 0 && nowMs >= startedAtMs + PREROLL_TIMEOUT_MS;
    }
    static boolean shouldExpireUnacknowledgedSyncHold(boolean held, boolean playing,
            long startedAtMs, long nowMs) {
        return held && playing && shouldFailStalledPreroll(startedAtMs, nowMs);
    }
    static String syncHoldIdentityKey(String session, long revision, String cueId) {
        return session + "\u0000" + revision + "\u0000" + cueId;
    }
    static boolean shouldSuppressTimedOutSyncHold(Set<String> timedOutKeys, String session,
            long revision, String cueId) {
        return timedOutKeys != null && session != null && cueId != null
                && timedOutKeys.contains(syncHoldIdentityKey(session, revision, cueId));
    }
    static boolean shouldExpireStalledPrerollWhilePaused(boolean playing, long startedAtMs,
            long nowMs) {
        return !playing && shouldFailStalledPreroll(startedAtMs, nowMs);
    }
    static boolean shouldBlockHeldSyncSubmission(boolean held) {
        return shouldBlockHeldSyncSubmission(held, false);
    }
    static boolean shouldBlockHeldSyncSubmission(boolean held, boolean ready) {
        return held;
    }
    static boolean shouldInvalidatePrerollReady(boolean ready, boolean revisionChanged, boolean play) {
        return ready && revisionChanged && !play;
    }
    static boolean shouldReleaseHeldPrerollWithoutTimeline(boolean held, boolean hasTimelineWork) {
        return held && !hasTimelineWork;
    }
    /** A held visible snapshot may release the media clock only after its first PCM is ready. */
    static boolean shouldReleaseHeldPrerollWithoutTimeline(boolean held, boolean hasTimelineWork,
            boolean heldPrepared) {
        return held && !hasTimelineWork && heldPrepared;
    }
    static boolean shouldReleaseAfterRetainRejected(boolean held, boolean retained) {
        return held && !retained;
    }
    static boolean shouldPreservePreparedPrerollOnPause(boolean ready, boolean activeSpeech) {
        return ready && !activeSpeech;
    }
    /** A SYNC_HOLD acknowledgement pauses media while the pipeline must keep synthesizing ahead. */
    static boolean shouldPreserveSyncHoldPrerollOnPause(boolean held, boolean activeSpeech,
            boolean ready) {
        return held && !activeSpeech && !ready;
    }
    static boolean shouldPreserveSyncHoldPrerollOnPause(boolean held, boolean sameHoldRevision,
            boolean pendingHeldCue, boolean activeSpeech, boolean ready) {
        return held && sameHoldRevision && pendingHeldCue && !activeSpeech && !ready;
    }
    /** Only the bounded inference-ahead window must be ready; the rest remains in the timeline. */
    static boolean startupWindowPrepared(int preparedJobs, int queuedJobs) {
        return preparedJobs >= Math.min(queuedJobs, NarrationPipeline.MAX_AHEAD);
    }

    /** A playing timeline must stop at the cue boundary when its PCM is not ready; never start it late. */
    static boolean shouldRequestSyncHold(boolean playing, boolean timeline, boolean prepared) {
        return playing && timeline && !prepared;
    }

    static boolean shouldRequestSyncHold(boolean playing, boolean timeline, boolean prepared, long remainingMs) {
        return shouldRequestSyncHold(playing, timeline, prepared)
                && remainingMs > 0 && remainingMs <= SYNC_HOLD_GUARD_MS;
    }

    /** Hold a late timeline cue while its subtitle window is still active. */
    static boolean shouldRequestSyncHold(boolean playing, boolean timeline, boolean prepared,
            long remainingMs, long endRemainingMs) {
        return playing && timeline && !prepared && endRemainingMs > 0
                && remainingMs <= SYNC_HOLD_GUARD_MS;
    }

    /** A prepared timeline cue at its boundary still needs a client clock gate around output start. */
    static boolean shouldRequestPreparedSyncHold(boolean playing, boolean timeline, boolean prepared,
            long remainingMs, long endRemainingMs) {
        return playing && timeline && prepared && endRemainingMs > 0 && remainingMs <= 0;
    }

    /** A cold model must hold a near-term timeline cue before model readiness can expire it. */
    static boolean shouldRequestColdStartSyncHold(boolean playing, boolean timeline,
            boolean engineReady, long remainingMs, long endRemainingMs) {
        return playing && timeline && !engineReady && endRemainingMs > 0
                && remainingMs <= HORIZON_MS;
    }

    /** A visible snapshot cue must not begin late while its first PCM is being prepared. */
    static boolean shouldRequestSnapshotSyncHold(boolean playing, boolean timeline, boolean prepared,
            long remainingMs, long endRemainingMs) {
        return playing && !timeline && !prepared && endRemainingMs > 0
                && remainingMs <= SYNC_HOLD_GUARD_MS;
    }

    static long wakeDelayMs(long remainingMs, double speed) {
        if (remainingMs <= 0) return 1;
        double rate = Math.max(0.1, speed);
        long mediaDelay = remainingMs > START_WAKE_GUARD_MS
                ? remainingMs - START_WAKE_GUARD_MS : remainingMs;
        return Math.max(1, (long) (mediaDelay / rate));
    }

    static boolean shouldResetPrerollOnControl(String type) {
        return "PAUSE".equals(type) || "SEEK".equals(type);
    }
    /** Seek and content changes open a new cue epoch; pause retires pending work without replay. */
    static boolean shouldRestartCueEpochOnControl(String type) {
        return "SEEK".equals(type) || "EPISODE_CHANGE".equals(type) || "SOURCE_CHANGE".equals(type);
    }
    static boolean shouldRestartInputEpochForCues(boolean newSession, boolean revisionChanged) {
        return !newSession && revisionChanged;
    }
    /** A speed anchor changes the revision but must not discard cues already admitted to the queue. */
    static boolean shouldRetainPendingOnControl(String type) {
        return "PLAYBACK_SPEED".equals(type);
    }
    /** Remaining bounded admission across active and paused pending work. */
    static int pendingQueueCapacity(int queued, int paused) {
        return pendingQueueCapacity(queued, paused, false);
    }
    /** Reserve one bounded slot for speech that is active but has not become audible yet. */
    static int pendingQueueCapacity(int queued, int paused, boolean activeUnstarted) {
        return Math.max(0, PENDING_LIMIT - Math.max(0, queued) - Math.max(0, paused)
                - (activeUnstarted ? 1 : 0));
    }
    /** A paused cue may be retried only if it never became audible and has not already ended. */
    static boolean shouldRequeueAfterPause(boolean started, long endMs, long positionMs) {
        return !started && (endMs < 0 || endMs > positionMs);
    }
    static boolean shouldRetainHeldCueAfterPause(boolean started, boolean held, long endMs, long positionMs) {
        return !started && (held || shouldRequeueAfterPause(false, endMs, positionMs));
    }
    /** Moves timeline cues entering the speech horizon into the queue, including AI preroll. */
    private void promote() {
        if (timeline.isEmpty() || !shouldPromoteTimelineForPreroll(playing, aiMode() && host.engine().ready())) return;
        List<CueTimeline.Entry> due = new ArrayList<>(), expired = new ArrayList<>();
        int capacity = Math.min(Math.max(0, QUEUE - queue.size()),
                pendingQueueCapacity(queue.size(), pausedQueue.size(), active != null && !active.started));
        long horizon = playing ? CueIntake.HORIZON_MS : CueIntake.PREROLL_HORIZON_MS;
        intake.promoteLate(mediaNow(), horizon, capacity, due, expired);
        for (CueTimeline.Entry e : expired) {
            Job job = fromTimeline(e);
            forgetTranslation(scheduler, job.id);
            event("ERROR", job, "EXPIRED");
            releasePrerollGate(job);
        }
        for (CueTimeline.Entry e : due) {
            Job job = fromTimeline(e);
            job.utterance = "speech-" + (++counter);
            PendingCueOrder.insert(queue, job, candidate -> candidate.start);
        }
    }
    private Job fromTimeline(CueTimeline.Entry e) {
        Job job = new Job(); job.id = e.id; job.text = e.text; job.clean = TextCleaner.clean(e.text);
        job.callbackId = timelineCallbackIds.get(e.id);
        if (job.callbackId == null) job.callbackId = job.id;
        job.start = e.start; job.end = e.end; job.session = session; job.revision = revision; job.timeline = true;
        return job;
    }

    // ------------------------------------------------------------------ "und": language detection
    private void noteForDetection(String clean) {
        if (!detecting || detectRequested || clean == null || clean.isEmpty()) return;
        if (detectText.length() > 0) detectText.append('\n');
        detectText.append(clean, 0, Math.min(clean.length(), 200));
        detectCues++;
        if (detectText.length() >= DETECT_UNITS || detectCues >= DETECT_CUES) startDetection();
        else if (detectCues == 1) handler.postDelayed(detectTimeout, DETECT_WAIT_MS);
    }
    private final Runnable detectTimeout = this::startDetection;
    private void startDetection() {
        handler.removeCallbacks(detectTimeout);
        if (!detecting || detectRequested) return;
        detectRequested = true;
        final long generation = detectGeneration;
        final String sample = detectText.toString();
        detectText.setLength(0);
        host.translation().identify(sample, DETECT_TIMEOUT_MS, (lang, assumed) -> {
            if (generation != detectGeneration || !detecting) return;
            detected(lang, assumed);
        });
    }
    private void detected(String lang, boolean assumed) {
        detecting = false;
        host.translation().closeIdentifier(); // one detection per content: free the language-id model
        JSONObject result = new JSONObject();
        try {
            result.put("type", "LANGUAGE_DETECTED").put("major", 1).put("session", session).put("revision", revision)
                    .put("language", lang).put("assumed", assumed);
            send(result);
        } catch (JSONException ignored) { }
        try {
            if (lang.equals(voiceLang)) { translating = false; scheduler.clear(); }
            else if (!LanguageTags.translatable(lang)) {
                failTranslation(OpenRules.TRANSLATE_UNAVAILABLE, new JSONObject().put("language", lang).put("reason", "UNSUPPORTED_LANGUAGE").put("voiceLang", voiceLang));
            } else {
                JSONObject missing = OpenRules.missing(env(), lang, voiceLang, lang);
                if (missing != null && host.autoDownloadModels() && (host.canAutoDownloadModel() || host.translation().busy())) {
                    scheduler.setSource(lang);
                    List<String> list = new ArrayList<>();
                    for (int i = 0; i < missing.getJSONArray("missing").length(); i++) list.add(missing.getJSONArray("missing").getString(i));
                    waitForModels(list);
                } else if (missing != null) failTranslation(OpenRules.TRANSLATE_MODEL_MISSING, missing);
                else scheduler.setSource(lang);
            }
        } catch (JSONException ignored) { }
        drain();
    }
    private void failTranslation(String code, JSONObject detail) {
        translateFailure = code; translateFailureDetail = detail;
        error(code, null, detail);
    }

    // ------------------------------------------------------------------ speech
    /** Wall-clock window left for a job, or -1 when its end is unknown. */
    private long windowMs(Job job) {
        if (job.end < 0) return -1;
        long from = Math.max(mediaNow(), job.start);
        return Math.max(1, (long) ((job.end - from) / Math.max(0.5, speed)));
    }
    private float aiRate(Job job) {
        if (job.rate > 0) return job.rate;
        job.rate = host.rates().choose(job.spoken.length(), windowMs(job), userRate);
        return job.rate;
    }

    private static final int READY = 0, WAIT = 1, SKIP = 2;
    /**
     * Readies the text a job will speak. AI mode: the cleaned cue, or its translation (requested
     * urgently when missing). Returns READY, WAIT (translation/detection pending), SKIP (nothing
     * speakable), or fails the job with an ERROR event (returned as SKIP with failed[0] set).
     */
    private int prepare(Job job, boolean urgent, String[] failed) {
            // Both engines speak the normalized subtitle text. Raw ASS/SSA/HTML markup is transport
            // input, never user-facing speech; keeping this identical across modes prevents system
            // TTS from reading override tags that AI mode already removes.
            if (!aiMode()) { job.spoken = job.clean; return TextSplitter.speakable(job.spoken) ? READY : SKIP; }
        if (job.spoken != null) return READY;
        if (!translating) { job.spoken = job.clean; return TextSplitter.speakable(job.spoken) ? READY : SKIP; }
        if (translateFailure != null) { failed[0] = translateFailure; return SKIP; }
        if (scheduler.waitingForSource()) return WAIT; // LANGUAGE_DETECTED (or its timeout) drains again
        if (modelWait) return WAIT; // TRANSLATE_MODEL_READY drains again
        String result = scheduler.result(job.id);
        if (result != null) { job.spoken = result; return TextSplitter.speakable(result) ? READY : SKIP; }
        String error = scheduler.error(job.id);
        if (error != null) { failed[0] = error; return SKIP; }
        scheduler.want(job.id, job.clean, job.start, urgent);
        result = scheduler.result(job.id); // a cache hit answers at once
        if (result != null) { job.spoken = result; return TextSplitter.speakable(result) ? READY : SKIP; }
        error = scheduler.error(job.id);
        if (error != null) { failed[0] = error; return SKIP; }
        return WAIT;
    }

    private void drain() {
        if (playing) restorePaused();
        if (!playing && syncHoldStartGate && active == null && startHeldSyncCue()) return;
        // AI preroll is safe while the host is paused: promote a small timeline window and let the
        // pipeline synthesize ahead, so PLAY does not begin with a cold first utterance.
        if (!playing && aiMode() && host.engine().ready()) promote();
        if (session != null && aiMode() && host.engine().state() == AiSpeechEngine.State.FAILED) {
            // No silent fallback to the system voice: every queued AI cue fails visibly.
            String code = packProblem(host.engine().error()) ? OpenRules.VOICE_PACK_MISSING : "PROVIDER_FAILED";
            while (!queue.isEmpty()) {
                Job job = queue.remove();
                forgetTranslation(scheduler, job.id);
                event("ERROR", job, code);
            }
            if (shouldReleasePrerollAfterEngineFailure(syncHoldCueId != null, syncHoldReady)) {
                syncHoldReady = true;
                sendPrerollReady();
            }
            return;
        }
        if (!playing || active != null || session == null) {
            prefetch();
            maybeNotifyPrerollReady();
            return;
        }
        if (aiMode() && host.engine().state() == AiSpeechEngine.State.IDLE) host.engine().load(); // unloaded mid-session: reload
        if (aiMode() && !host.engine().ready() && requestColdStartSyncHold()) return;
        if (aiMode() && !host.engine().ready() && requestColdStartSnapshotSyncHold()) return;
        if (aiMode() && !host.engine().ready()) {
            // Expire what can no longer be spoken while the engine loads; keep the rest bounded.
            Iterator<Job> it = queue.iterator();
            while (it.hasNext()) {
                Job j = it.next();
                if (shouldExpireQueuedSpeech(j.end, mediaNow())
                        && !Objects.equals(syncHoldCueId, j.id)) {
                    it.remove();
                    forgetTranslation(scheduler, j.id);
                    event("ERROR", j, "EXPIRED");
                }
            }
            for (Job j : queue) prepare(j, true, new String[1]); // translations can run meanwhile
            return;
        }
        // Admit the next bounded look-ahead before deciding whether a due timeline cue is ready.
        // If it is not, the client will pause the media clock and the normal preroll gate resumes it.
        prefetch();
        if (shouldExpireUnacknowledgedSyncHold(syncHoldCueId != null, playing,
                syncHoldStartedAt, SystemClock.elapsedRealtime())) {
            rememberTimedOutSyncHold();
            clearSyncHold();
        }
        if (shouldBlockHeldSyncSubmission(syncHoldCueId != null, syncHoldReady)) {
            maybeNotifyPrerollReady();
            if (shouldBlockHeldSyncSubmission(syncHoldCueId != null, syncHoldReady)) return;
        }
        String[] failed = new String[1];
        while (!queue.isEmpty()) {
            Job job = queue.peek();
            if (!session.equals(job.session) || revision != job.revision
                    || shouldExpireQueuedSpeech(job.end, mediaNow())) {
                queue.remove(); forgetTranslation(scheduler, job.id); event("ERROR", job, "EXPIRED"); continue;
            }
            failed[0] = null;
            int state = prepare(job, true, failed);
            if (failed[0] != null) { queue.remove(); forgetTranslation(scheduler, job.id); event("ERROR", job, failed[0]); continue; }
            if (state == SKIP) { queue.remove(); forgetTranslation(scheduler, job.id); continue; }
            String providerFailure = providerFailures.remove(job.utterance);
            if (providerFailure == null && aiMode()) providerFailure = host.engine().failure(job.utterance);
            if (providerFailure != null) {
                queue.remove();
                forgetTranslation(scheduler, job.id);
                event("ERROR", job, sanitizedProviderFailure(providerFailure));
                releasePrerollGate(job);
                continue;
            }
            if (aiMode()) {
                boolean prepared = state != WAIT && host.engine().prepared(job.utterance);
                long now = mediaNow();
                long remaining = job.start - now;
                long endRemaining = job.end < 0 ? Long.MAX_VALUE : job.end - now;
                if (shouldRequestPreparedSyncHold(playing, job.timeline, prepared, remaining, endRemaining)) {
                    syncHoldStartGate = true;
                    if (requestSyncHold(job)) return;
                }
                if (shouldRequestSyncHold(playing, job.timeline, prepared, remaining, endRemaining)) {
                    if (requestSyncHold(job)) return;
                }
                if (shouldRequestSnapshotSyncHold(playing, job.timeline, prepared, remaining, endRemaining)) {
                    if (requestSyncHold(job)) return;
                }
            }
            if (state == WAIT) { prefetch(); return; } // the translation callback drains again
            long remaining = job.start - mediaNow();
            if (remaining > 0) { handler.removeCallbacks(wake); handler.postDelayed(wake, wakeDelayMs(remaining, speed)); prefetch(); return; }
            if (aiMode() && remaining > 0
                    && shouldRequestSyncHold(playing, job.timeline, host.engine().prepared(job.utterance))) {
                if (requestSyncHold(job)) return;
            }
            active = queue.remove();
            trace("speech submit id=" + active.utterance + " timeline=" + active.timeline
                    + " prepared=" + (aiMode() && host.engine().prepared(active.utterance))
                    + " queue=" + queue.size());
            final String watchdogId = active.utterance;
            handler.removeCallbacks(watchdog);
            watchdog = () -> { if (active != null && watchdogId.equals(active.utterance)) { stopEngines(); terminal(watchdogId, "TIMEOUT"); } };
            boolean accepted;
            if (aiMode()) {
                handler.postDelayed(watchdog, aiWatchdogMs(active));
                accepted = host.engine().speak(active.utterance, active.spoken, aiRate(active));
            } else {
                handler.postDelayed(watchdog, SYSTEM_WATCHDOG_MS);
                accepted = engine.speak(active.spoken, active.utterance);
            }
            armActiveExpiry(active);
            if (!accepted) terminal(active.utterance, "PROVIDER_FAILED");
            prefetch();
            return;
        }
        prefetch();
    }

    /**
     * Stop a playing client while the first near-term timeline cue is still live. This is the
     * cold-start path: {@link #promote()} cannot see the cue until the engine is ready, but waiting
     * for readiness while the media clock runs would make the first subtitle expire silently.
     */
    private boolean requestColdStartSyncHold() {
        if (!playing || syncHoldCueId != null || timeline.isEmpty()) return false;
        long now = mediaNow();
        List<CueTimeline.Entry> candidates = timeline.window(now, now + HORIZON_MS, 1);
        if (candidates.isEmpty()) return false;
        CueTimeline.Entry entry = candidates.get(0);
        long endRemaining = entry.end < 0 ? Long.MAX_VALUE : entry.end - now;
        if (!shouldRequestColdStartSyncHold(true, true, false, entry.start - now, endRemaining)) return false;
        return requestSyncHold(fromTimeline(entry));
    }
    /** A visible snapshot cue needs the same cold-start protection as a timeline cue. */
    private boolean requestColdStartSnapshotSyncHold() {
        if (!playing || syncHoldCueId != null || queue.isEmpty()) return false;
        Job job = queue.peek();
        if (job == null || job.timeline) return false;
        long now = mediaNow();
        long endRemaining = job.end < 0 ? Long.MAX_VALUE : job.end - now;
        if (!shouldRequestSnapshotSyncHold(true, false, false, job.start - now, endRemaining)) return false;
        return requestSyncHold(job);
    }

    /** Starts the held, already-prepared cue while the client clock remains stopped at its boundary. */
    private boolean startHeldSyncCue() {
        if (!aiMode() || syncHoldCueId == null || host.engine() == null || !host.engine().ready()) return false;
        Job held = null;
        for (Job job : pendingJobs()) {
            if (Objects.equals(syncHoldCueId, job.id) && Objects.equals(session, job.session)
                    && revision == job.revision) { held = job; break; }
        }
        if (held == null || !host.engine().prepared(held.utterance)) return false;
        queue.remove(held); pausedQueue.remove(held);
        active = held;
        trace("speech submit id=" + active.utterance + " timeline=" + active.timeline
                + " prepared=true queue=" + queue.size());
        final String watchdogId = active.utterance;
        handler.removeCallbacks(watchdog);
        watchdog = () -> { if (active != null && watchdogId.equals(active.utterance)) {
            stopEngines(); terminal(watchdogId, "TIMEOUT");
        } };
        handler.postDelayed(watchdog, aiWatchdogMs(active));
        armActiveExpiry(active);
        if (!host.engine().speak(active.utterance, active.spoken, aiRate(active))) {
            terminal(active.utterance, "PROVIDER_FAILED");
        }
        prefetch();
        return true;
    }
    /** Prepare up to eight upcoming utterances ahead (AI mode only); drop prefetches no longer queued. */
    private void prefetch() {
        if (!aiMode() || !host.engine().ready() || session == null) return;
        Set<String> keep = new HashSet<>();
        int n = 0;
        String[] failed = new String[1];
        long now = SystemClock.elapsedRealtime();
        for (Job job : pendingJobs()) {
            if (n >= NarrationPipeline.MAX_AHEAD) break;
            if (!session.equals(job.session) || revision != job.revision) continue;
            failed[0] = null;
            int state = prepare(job, true, failed);
            if (failed[0] != null) {
                removePending(job);
                event("ERROR", job, failed[0]);
                releasePrerollGate(job);
                continue;
            }
            if (state != READY) {
                Long heldAt = Objects.equals(syncHoldCueId, job.id) ? syncHoldStartedAt : null;
                if (heldAt != null && shouldExpireStalledPrerollWhilePaused(playing, heldAt,
                        SystemClock.elapsedRealtime())) {
                    removePending(job);
                    event("ERROR", job, "TIMEOUT");
                    releasePrerollGate(job);
                }
                continue;
            }
            if (host.engine().prepared(job.utterance)) {
                prefetchStartedAt.remove(job.utterance);
                keep.add(job.utterance); n++;
                continue;
            }
            keep.add(job.utterance); n++;
            if (!prefetchStartedAt.containsKey(job.utterance)) {
                prefetchStartedAt.put(job.utterance, now);
                while (prefetchStartedAt.size() > 64) prefetchStartedAt.remove(prefetchStartedAt.keySet().iterator().next());
            }
            host.engine().prefetch(job.utterance, job.spoken, aiRate(job));
        }
        host.engine().retainOnly(keep);
    }
    /** Timeline work has priority over visible-snapshot work for SYNC_HOLD readiness. */
    private List<Job> pendingJobs() {
        List<Job> jobs = new ArrayList<>(queue.size() + pausedQueue.size());
        jobs.addAll(queue); jobs.addAll(pausedQueue);
        Collections.sort(jobs, (a, b) -> {
            if (a.timeline != b.timeline) return a.timeline ? -1 : 1;
            return Long.compare(a.start, b.start);
        });
        return jobs;
    }
    private boolean requestSyncHold(Job job) {
        if (job == null) return false;
        // A standalone hardsub session owns the wall clock locally. There is no AniBox peer
        // available to acknowledge SYNC_HOLD, so waiting here would permanently suppress speech.
        if (localHardSession != null) return false;
        if (Objects.equals(syncHoldCueId, job.id)
                && Objects.equals(syncHoldSession, job.session) && syncHoldRevision == job.revision) return true;
        if (shouldSuppressTimedOutSyncHold(syncHoldTimeoutKeys, job.session, job.revision, job.id)) return false;
        syncHoldSession = job.session;
        syncHoldRevision = job.revision;
        syncHoldStartedAt = SystemClock.elapsedRealtime();
        syncHoldUtterance = job.utterance;
        syncHoldCueId = job.id;
        trace("sync_hold request cue=" + job.id + " queue=" + queue.size() + " paused=" + pausedQueue.size());
        try {
            send(new JSONObject().put("type", "SYNC_HOLD").put("major", 1)
                    .put("session", job.session).put("revision", job.revision)
                    .put("cueId", job.id).put("reason", "SPEECH_NOT_READY"));
        } catch (JSONException ignored) { }
        return true;
    }
    private void clearSyncHold() {
        syncHoldUtterance = null;
        syncHoldCueId = null;
        syncHoldSession = null;
        syncHoldRevision = 0;
        syncHoldStartedAt = 0;
        syncHoldReady = false;
        syncHoldStartGate = false;
    }
    private void rememberTimedOutSyncHold() {
        if (syncHoldSession == null || syncHoldCueId == null) return;
        syncHoldTimeoutKeys.add(syncHoldIdentityKey(syncHoldSession, syncHoldRevision, syncHoldCueId));
        while (syncHoldTimeoutKeys.size() > SYNC_HOLD_TIMEOUT_LIMIT) {
            syncHoldTimeoutKeys.remove(syncHoldTimeoutKeys.iterator().next());
        }
    }
    private void clearTimedOutSyncHolds() {
        syncHoldTimeoutKeys.clear();
    }
    private void maybeNotifyPrerollReady() {
        boolean held = syncHoldCueId != null;
        if (syncHoldReady || syncHoldStartGate || (prerollReadySent && !held) || (!held && playing) || session == null || !aiMode()
                || !host.engine().ready()) return;
        List<Job> timelineWindow = new ArrayList<>();
        for (Job job : pendingJobs()) {
            if (!job.timeline) continue;
            timelineWindow.add(job);
            if (timelineWindow.size() >= NarrationPipeline.MAX_AHEAD) break;
        }
        if (timelineWindow.isEmpty()) {
            if (shouldReleaseHeldPrerollWithoutTimeline(held, false, heldSnapshotPrepared())) {
                sendPrerollReady();
            }
            return;
        }
        for (Job job : timelineWindow) {
            String failure = providerFailures.remove(job.utterance);
            if (failure == null) failure = host.engine().failure(job.utterance);
            if (failure != null) {
                removePending(job);
                event("ERROR", job, failure);
                releasePrerollGate(job);
                return;
            }
            if (!host.engine().prepared(job.utterance)) {
                Long startedAt = prefetchStartedAt.get(job.utterance);
                if (startedAt != null && shouldExpireStalledPrerollWhilePaused(playing, startedAt,
                        SystemClock.elapsedRealtime())) {
                    removePending(job);
                    event("ERROR", job, "TIMEOUT");
                    releasePrerollGate(job);
                    return;
                }
            } else {
                prefetchStartedAt.remove(job.utterance);
            }
        }
        Job first = timelineWindow.get(0);
        int inspectedJobs = 0;
        int preparedJobs = 0;
        for (Job job : timelineWindow) {
            inspectedJobs++;
            if (!host.engine().prepared(job.utterance)) break;
            preparedJobs++;
        }
        boolean allWindowPrepared = startupWindowPrepared(preparedJobs, timelineWindow.size());
        if (!shouldNotifyPrerollReady(held ? false : playing, first.timeline, host.engine().prepared(first.utterance),
                allWindowPrepared)) return;
        trace("preroll window=" + timelineWindow.size() + " prepared=" + preparedJobs);
        sendPrerollReady();
    }
    private boolean heldSnapshotPrepared() {
        if (syncHoldCueId == null || !aiMode() || host.engine() == null) return false;
        for (Job job : pendingJobs()) {
            // PAUSE creates a fresh revision and rebasePending() updates the Job. The admitted
            // cue id remains the stable identity of the client-side hold across that transition.
            if (Objects.equals(syncHoldCueId, job.id)) {
                return host.engine().prepared(job.utterance);
            }
        }
        return false;
    }
    private void releasePrerollGate(Job job) {
        // cueId is the hold identity; utterance is deliberately per-attempt and may change after PAUSE.
        boolean heldCue = job != null && Objects.equals(syncHoldCueId, job.id);
        boolean sameSessionRevision = job != null && Objects.equals(session, job.session)
                && revision == job.revision;
        if (!shouldReleasePrerollAfterFailure(heldCue, sameSessionRevision) || syncHoldReady) return;
        syncHoldReady = true;
        sendPrerollReady();
    }
    private void sendPrerollReady() {
        prerollReadySent = true;
        syncHoldReady = true;
        syncHoldStartGate = false;
        syncHoldSession = session;
        syncHoldRevision = revision;
        trace("preroll_ready cue=" + (syncHoldCueId == null ? "none" : syncHoldCueId));
        try {
            send(new JSONObject().put("type", "PREROLL_READY").put("major", 1)
                    .put("session", session).put("revision", revision));
        } catch (JSONException ignored) { }
    }
    private void removePending(Job target) {
        queue.remove(target); pausedQueue.remove(target);
        if (target != null) {
            forgetTranslation(scheduler, target.id);
            prefetchStartedAt.remove(target.utterance);
        }
    }

    /**
     * Removes a not-yet-audible OCR job when the matching direct cue arrives.
     * An active OCR utterance is deliberately retained and aliased by the
     * caller; replacing audio after it has started would create a duplicate
     * or a clipped line.
     */
    private boolean retirePendingHardsub(String cueId) {
        if (cueId == null) return false;
        for (Iterator<Job> it = queue.iterator(); it.hasNext();) {
            Job job = it.next();
            if (!job.hardsub || !cueId.equals(job.id)) continue;
            boolean held = Objects.equals(syncHoldCueId, job.id);
            it.remove();
            hardSpeechIdentities.remove(job.id);
            forgetTranslation(scheduler, job.id);
            prefetchStartedAt.remove(job.utterance);
            if (held) releasePrerollGate(job);
            return true;
        }
        for (Iterator<Job> it = pausedQueue.iterator(); it.hasNext();) {
            Job job = it.next();
            if (!job.hardsub || !cueId.equals(job.id)) continue;
            boolean held = Objects.equals(syncHoldCueId, job.id);
            it.remove();
            hardSpeechIdentities.remove(job.id);
            forgetTranslation(scheduler, job.id);
            prefetchStartedAt.remove(job.utterance);
            if (held) releasePrerollGate(job);
            return true;
        }
        return false;
    }

    /**
     * Direct text is authoritative even when its language differs from OCR.
     * Retire only queued/paused OCR work; an utterance already audible must be
     * allowed to finish so switching source cannot clip the current line.
     */
    private void retirePendingHardsubJobs() {
        Job held = null;
        for (Iterator<Job> it = queue.iterator(); it.hasNext();) {
            Job job = it.next();
            if (!job.hardsub) continue;
            if (held == null && Objects.equals(syncHoldCueId, job.id)) held = job;
            it.remove();
            hardSpeechIdentities.remove(job.id);
            forgetTranslation(scheduler, job.id);
            prefetchStartedAt.remove(job.utterance);
        }
        for (Iterator<Job> it = pausedQueue.iterator(); it.hasNext();) {
            Job job = it.next();
            if (!job.hardsub) continue;
            if (held == null && Objects.equals(syncHoldCueId, job.id)) held = job;
            it.remove();
            hardSpeechIdentities.remove(job.id);
            forgetTranslation(scheduler, job.id);
            prefetchStartedAt.remove(job.utterance);
        }
        if (held != null) releasePrerollGate(held);
    }

    /** Matches an already-active or recently-finished OCR line by text and visible media window. */
    private String matchingHardSpeechIdentity(Job direct) {
        if (direct == null || direct.clean == null || session == null) return null;
        for (Map.Entry<String, Job> entry : hardSpeechIdentities.entrySet()) {
            Job hard = entry.getValue();
            if (hard == null || !hard.hardsub || !session.equals(hard.session)
                    || revision != hard.revision || !direct.clean.equals(hard.clean)) continue;
            long directEnd = direct.end < 0 ? safeHardEnd(direct.start) : direct.end;
            long hardEnd = hard.end < 0 ? safeHardEnd(hard.start) : hard.end;
            if (direct.start < hardEnd && hard.start < directEnd) return entry.getKey();
        }
        return null;
    }

    private static long safeHardEnd(long start) {
        if (start >= SubtitleInputPipeline.MAX_MEDIA_MS - SubtitleInputPipeline.HARDSUB_WINDOW_MS) {
            return SubtitleInputPipeline.MAX_MEDIA_MS;
        }
        return start + SubtitleInputPipeline.HARDSUB_WINDOW_MS;
    }
    private static void forgetTranslation(TranslationScheduler scheduler, String cueId) {
        if (scheduler != null && cueId != null) scheduler.forget(cueId);
    }
    private long aiWatchdogMs(Job job) {
        double units = job.spoken.length();
        double expectedMs = units / host.rates().unitsPerSecond() * 1000.0;
        return Math.min(AI_WATCHDOG_CAP_MS, (long) (expectedMs * 2 + 15000));
    }
    static String terminalType(boolean started, String failure) {
        return failure == null || started ? "FINISHED" : "ERROR";
    }
    static String terminalReason(boolean started, String failure) {
        if (failure == null) return null;
        return started ? "FAILED" : failure;
    }
    private final Runnable wake = this::drain;
    private Runnable watchdog = () -> { };
    private void terminal(String id, String failure) {
        if (active == null || !id.equals(active.utterance)) return;
        handler.removeCallbacks(watchdog);
        handler.removeCallbacks(activeExpiry);
        Job done = active; active = null;
        event(terminalType(done.started, failure), done, terminalReason(done.started, failure));
        releasePrerollGate(done);
        drain();
    }
    private void failQueued(String engineError) {
        // Session-level notice once; drain() fails the queued cues individually.
        String code = packProblem(engineError) ? OpenRules.VOICE_PACK_MISSING : "PROVIDER_FAILED";
        JSONObject detail = new JSONObject();
        try { if (OpenRules.VOICE_PACK_MISSING.equals(code)) detail.put("voiceLang", voiceLang); } catch (JSONException ignored) { }
        error(code, null, detail);
    }
    private static boolean packProblem(String engineError) {
        return "MODEL_CORRUPT".equals(engineError) || OpenRules.VOICE_PACK_MISSING.equals(engineError);
    }
    private static String sanitizedProviderFailure(String failure) {
        return packProblem(failure) ? OpenRules.VOICE_PACK_MISSING : "PROVIDER_FAILED";
    }

    private void stopEngines() {
        engine.stop();
        if (host.engine() != null) host.engine().stop();
    }
    /** Retire a pause without reopening the timeline epoch or losing work that never became audible. */
    private void pausePending(long pausePosition, boolean clearHold) {
        handler.removeCallbacks(wake); handler.removeCallbacks(watchdog); handler.removeCallbacks(activeExpiry);
        String heldCueId = syncHoldCueId;
        boolean sameHoldRevision = Objects.equals(syncHoldSession, session) && syncHoldRevision == revision;
        boolean hasPendingHeldCue = hasPendingHeldCue();
        boolean hasPendingWork = active != null || !queue.isEmpty() || !pausedQueue.isEmpty();
        if (clearHold && !syncHoldReady && !shouldRetainSyncHoldOnPause(syncHoldCueId != null, hasPendingWork)) {
            syncHoldUtterance = null; syncHoldCueId = null; syncHoldSession = null; syncHoldRevision = 0; syncHoldStartedAt = 0;
        }
        if (active == null && queue.isEmpty()) return;
        if (shouldPreserveSyncHoldPrerollOnPause(syncHoldCueId != null, sameHoldRevision,
                hasPendingHeldCue, active != null, syncHoldReady)) {
            trace("sync_hold pause preserve queue=" + queue.size() + " paused=" + pausedQueue.size());
            while (!queue.isEmpty()) {
                Job job = queue.remove();
                retainAfterPause(job, pausePosition, Objects.equals(job.id, heldCueId));
            }
            return;
        }
        if (shouldPreservePreparedPrerollOnPause(syncHoldReady, active != null)) {
            while (!queue.isEmpty()) {
                Job job = queue.remove();
                retainAfterPause(job, pausePosition, Objects.equals(job.id, heldCueId));
            }
            return;
        }
        Job cancelled = active;
        boolean submitted = cancelled != null;
        active = null;
        boolean providerStarted = stopEnginesAndReportStarted(cancelled);
        if (cancelled != null) {
            if (providerStarted) event("FINISHED", cancelled, "CANCELLED");
            else {
                boolean held = Objects.equals(cancelled.id, heldCueId);
                // A provider may deliver STOP for the old submitted id after PLAY. Never let that
                // callback terminate the restored job; a queued-but-never-submitted cue may keep
                // its id and its prepared PCM.
                if (submitted) cancelled.utterance = "speech-" + (++counter);
                retainAfterPause(cancelled, pausePosition, held);
            }
        }
        while (!queue.isEmpty()) {
            Job job = queue.remove();
            retainAfterPause(job, pausePosition, Objects.equals(job.id, heldCueId));
        }
    }
    private boolean hasPendingHeldCue() {
        if (syncHoldCueId == null) return false;
        for (Job job : queue) if (Objects.equals(syncHoldCueId, job.id)) return true;
        for (Job job : pausedQueue) if (Objects.equals(syncHoldCueId, job.id)) return true;
        return false;
    }
    private boolean stopEnginesAndReportStarted(Job job) {
        if (job == null) { stopEngines(); return false; }
        if (aiMode()) {
            boolean started = host.engine().stopAndReportStarted(job.utterance);
            engine.stop();
            return job.started || started;
        }
        boolean started = engine.stopAndReportStarted(job.utterance);
        if (host.engine() != null) host.engine().stop();
        return job.started || started;
    }
    private void retainAfterPause(Job job, long pausePosition, boolean held) {
        if (job == null) return;
        if (!shouldRetainHeldCueAfterPause(job.started, held, job.end, pausePosition)) {
            forgetTranslation(scheduler, job.id);
            event("ERROR", job, "EXPIRED");
            if (shouldReleaseAfterRetainRejected(held, false)) releasePrerollGate(job);
            return;
        }
        if (pendingQueueCapacity(queue.size(), pausedQueue.size()) <= 0) {
            forgetTranslation(scheduler, job.id);
            event("ERROR", job, "BACKPRESSURE");
            if (shouldReleaseAfterRetainRejected(held, false)) releasePrerollGate(job);
            return;
        }
        pausedQueue.add(job);
    }
    /** Re-admits each retained job once; stale PCM is regenerated after the pipeline generation bump. */
    private void restorePaused() {
        List<Job> jobs = pendingJobs();
        queue.clear(); pausedQueue.clear();
        for (Job job : jobs) {
            job.session = session; job.revision = revision; job.started = false; job.rate = 0;
            if (job.utterance == null) job.utterance = "speech-" + (++counter);
            if (queue.size() < QUEUE) PendingCueOrder.insert(queue, job, candidate -> candidate.start);
            else pausedQueue.add(job);
        }
    }
    private void cancel() {
        handler.removeCallbacks(wake); handler.removeCallbacks(watchdog); handler.removeCallbacks(activeExpiry);
        for (Job job : queue) forgetTranslation(scheduler, job.id);
        for (Job job : pausedQueue) forgetTranslation(scheduler, job.id);
        queue.clear(); pausedQueue.clear();
        prefetchStartedAt.clear();
        clearLastSnapshotIdentity();
        syncHoldUtterance = null;
        syncHoldCueId = null;
        syncHoldSession = null;
        syncHoldRevision = 0;
        syncHoldStartedAt = 0;
        syncHoldReady = false;
        syncHoldStartGate = false;
        clearTimedOutSyncHolds();
        Job cancelled = active; active = null; stopEngines();
        if (cancelled != null && cancelled.started) event("FINISHED", cancelled, "CANCELLED");
    }
    private void endAiSession() {
        if (host.engine() != null) { host.engine().stop(); host.engine().scheduleIdleUnload(); }
        if (host.translation() != null) host.translation().releaseClients();
        host.setSessionActive(false);
        mode = OpenRules.MODE_SYSTEM; voiceLang = LanguageTags.VI;
    }

    private void attachOwner(Messenger candidate) {
        if (ownerPeer != null && ownerPeer.getBinder().equals(candidate.getBinder())) return;
        clearOwnerPeer();
        ownerPeer = candidate;
        peers.attach(ServicePeerRouter.Role.OWNER_UI, candidate);
        final IBinder expectedBinder = candidate.getBinder();
        final long expectedGeneration = ++ownerPeerGeneration;
        ownerDeath = () -> handler.post(() -> {
            if (ownerPeer != null && ownerPeerGeneration == expectedGeneration
                    && ownerPeer.getBinder().equals(expectedBinder)) clearOwnerPeer();
        });
        try {
            candidate.getBinder().linkToDeath(ownerDeath, 0);
        } catch (RemoteException deadPeer) {
            clearOwnerPeer();
        }
    }

    private void clearOwnerPeer() {
        ownerPeerGeneration++;
        if (ownerPeer != null && ownerDeath != null) {
            try { ownerPeer.getBinder().unlinkToDeath(ownerDeath, 0); } catch (RuntimeException ignored) { }
        }
        if (ownerPeer != null) peers.remove(ServicePeerRouter.Role.OWNER_UI, ownerPeer);
        ownerPeer = null; ownerDeath = null; lastCapabilities = null;
    }

    private void clearExternalPeer() {
        peerGeneration++;
        if (peer != null && death != null) {
            try { peer.getBinder().unlinkToDeath(death, 0); } catch (RuntimeException ignored) { }
        }
        if (peer != null) peers.remove(ServicePeerRouter.Role.EXTERNAL, peer);
        peer = null; death = null; lastCapabilities = null;
    }

    private void resetSession() {
        if (engine != null) cancel(); gate.closeCurrent(); session = null; playing = false; syncHoldUtterance = null; syncHoldCueId = null; syncHoldSession = null; syncHoldRevision = 0; syncHoldStartedAt = 0; syncHoldReady = false; syncHoldStartGate = false; clearTimedOutSyncHolds(); prerollReadySent = false; seen.clear();
        openTranslate = false;
        if (scheduler != null) resetContent();
        handler.removeCallbacks(tick);
        if (host != null) endAiSession();
    }

    private void disconnect() {
        clearExternalPeer();
        clearOwnerPeer();
        resetSession();
    }
    private void disconnectExternalPeer() {
        if (session != null) ownerSessionClosed(session, revision);
        clearExternalPeer();
        resetSession();
    }
    private void pushCapabilitiesIfChanged() { if (!peers.eventRecipients().isEmpty()) capabilities(); }
    private void capabilities() {
        try {
            MlKitTranslation tr = host.translation();
            JSONObject result = Capabilities.build(engine != null && engine.ready(), engine == null ? null : engine.state(),
                    host.packStatuses(), tr == null ? Capabilities.TranslateInfo.none("NO_ENGINE") : tr.info(),
                    host.engineState(), host.versionName(), host.versionCode());
            result = Capabilities.withReadingPreferences(result, host.settings());
            result = Capabilities.withVoiceMetadata(result, host.registry(), host.systemVoices().state());
            // Progress ticks alone do not spam the client; state/engine changes always go out.
            String signature = Capabilities.signature(result);
            if (signature.equals(lastCapabilities)) return;
            lastCapabilities = signature;
            trace("capabilities engine=" + (engine != null && engine.ready()) + " peers=" + peers.eventRecipients().size());
            send(result);
        } catch (JSONException ignored) { }
    }
    private void event(String type, Job job, String reason) {
        for (ServicePeerRouter.Recipient<Messenger> recipient : peers.eventRecipients()) {
            try {
                String callbackId = job.callbackId == null ? job.id : job.callbackId;
                trace("speech event=" + type + " cue=" + callbackId + " reason=" + reason);
                String spokenText = recipient.ownerUi && job.spoken != null && !job.spoken.equals(job.clean)
                        ? job.spoken : null;
                sendTo(recipient, ServiceEventPayload.speech(type, job.session, job.revision, callbackId,
                        job.clean, reason, recipient.ownerUi, spokenText));
            } catch (JSONException ignored) { }
        }
    }
    private void error(String code, String cueId) { error(code, cueId, null); }
    private void error(String code, String cueId, JSONObject detail) {
        JSONObject result = new JSONObject();
        try {
            result.put("type", "ERROR").put("major", 1).put("code", code);
            if (session != null) result.put("session", session).put("revision", revision);
            if (cueId != null) result.put("cueId", cueId);
            if (detail != null) for (Iterator<String> k = detail.keys(); k.hasNext(); ) { String key = k.next(); if (!result.has(key)) result.put(key, detail.get(key)); }
            send(result);
        }
        catch (JSONException ignored) { }
    }
    private void send(JSONObject reply) {
        for (ServicePeerRouter.Recipient<Messenger> recipient : peers.eventRecipients()) sendTo(recipient, reply);
    }

    private void ownerSessionClosed(String id, long revision) {
        try {
            JSONObject reply = ServiceEventPayload.close(id, revision);
            for (ServicePeerRouter.Recipient<Messenger> recipient : peers.eventRecipients()) {
                if (recipient.ownerUi) sendTo(recipient, reply);
            }
        } catch (JSONException ignored) { }
    }
    private void sendTo(ServicePeerRouter.Recipient<Messenger> recipient, JSONObject reply) {
        Message message = Message.obtain(null, 1);
        Bundle data = new Bundle(); data.putString("payload", reply.toString()); message.setData(data);
        try {
            recipient.peer.send(message);
        } catch (RemoteException e) {
            if (recipient.ownerUi) clearOwnerPeer(); else disconnectExternalPeer();
        }
    }
}
