package com.anisub.runtime.voice;

import com.anisub.runtime.models.LoadLease;
import com.anisub.runtime.models.ModelStore;
import com.anisub.runtime.models.ModelVersion;
import com.anisub.runtime.models.RemovalResult;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

/**
 * Voice-pack lifecycle: NONE -> DOWNLOADING -> VERIFYING -> READY, or ERROR.
 * One download at a time, explicit consent, per-file SHA-256 verification, atomic install
 * through {@link ModelStore} (which re-verifies), smoke test, then promotion. A failed or
 * cancelled update keeps the previously installed version usable. No URL, path or text is
 * reported to callers; only state, sizes and error codes.
 *
 * Threading: status()/installed() read a cached registry snapshot and never block on the store
 * (whose methods may hash ~64 MB under its lock). Store mutations run on the download worker or
 * the engine loader thread and refresh the snapshot afterwards.
 */
public final class VoicePackManager {
    public enum State { NONE, DOWNLOADING, VERIFYING, READY, ERROR }
    /** Error codes; the UI maps them to Vietnamese text. */
    public static final String E_NO_SPACE = "NO_SPACE", E_NETWORK = "NETWORK", E_CORRUPT = "CORRUPT",
            E_CANCELLED = "CANCELLED", E_INCOMPATIBLE = "INCOMPATIBLE", E_STORAGE = "STORAGE", E_IN_USE = "IN_USE",
            E_SMOKE_TIMEOUT = "SMOKE_TIMEOUT";
    public static final int MAX_ATTEMPTS = 3; // first try + 2 retries per file
    static final long PROGRESS_STEP = 512 << 10;

    public interface Listener { void changed(Status status); }
    public interface Progress { void progress(long bytesOfThisFile); }
    public interface Cancelled { boolean cancelled(); }
    /**
     * Transport for one pinned file: complete {@code url} into {@code target} (a resumable transport
     * may continue an existing partial target). Returns null when the transfer ended, else an error
     * code (E_NETWORK, E_CANCELLED, E_STORAGE, E_NO_SPACE, E_CORRUPT = wrong length). Size and SHA-256
     * are always verified by the manager afterwards. Blocking; worker thread.
     */
    public interface FileFetcher {
        String fetch(String url, File target, long expectedBytes, Progress progress, Cancelled cancelled);
        /** Aborts an in-flight transfer promptly (any thread). */
        void abort();
    }
    /** Optional post-install engine smoke test; returns null on success or an error code. */
    public interface SmokeTest { String run(File packDirectory, VoiceCatalog.Pack pack); }
    /** Runtime admission before any network or staging mutation is allowed. */
    public interface CompatibilityGate { boolean compatible(VoiceCatalog.Pack pack); }

    /** Immutable status snapshot, safe to send to clients. */
    public static final class Status {
        public final State state; public final VoiceCatalog.Pack pack; public final String installedVersion;
        public final long doneBytes, totalBytes; public final String error; public final boolean updateAvailable;
        public Status(State state, VoiceCatalog.Pack pack, String installedVersion, long doneBytes, long totalBytes, String error, boolean updateAvailable) {
            this.state = state; this.pack = pack; this.installedVersion = installedVersion; this.doneBytes = doneBytes;
            this.totalBytes = totalBytes; this.error = error; this.updateAvailable = updateAvailable;
        }
        public boolean ready() { return state == State.READY; }
    }

    private final ModelStore store;
    private final VoiceCatalog catalog;
    private final String packId;
    private final FileFetcher fetcher;
    private final SmokeTest smoke;
    private final Listener listener;
    private final CompatibilityGate compatibilityGate;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "anisub-voice-download"); t.setDaemon(true); return t; });
    private final Object lock = new Object();
    private volatile List<ModelVersion> snapshot = Collections.emptyList();
    private State state = State.NONE;
    private long done, total, lastPublished;
    private String error;
    private volatile boolean cancelRequested, keepPreviousUntilRestart;
    private volatile boolean busy;
    private boolean deleteInFlight, closed;

    /** Manager of the catalog's default (Vietnamese, minor 1) pack. */
    public VoicePackManager(ModelStore store, VoiceCatalog catalog, HttpSource http, SmokeTest smoke, Listener listener) {
        this(store, catalog, catalog == null || catalog.defaultPack() == null ? null : catalog.defaultPack().id, http, smoke, listener);
    }

    /** Pack manager over a direct HTTP source (JVM tests; resumable). */
    public VoicePackManager(ModelStore store, VoiceCatalog catalog, String packId, HttpSource http, SmokeTest smoke, Listener listener) {
        this(store, catalog, packId, http == null ? null : new HttpFetcher(http), smoke, listener);
    }

    /** Manager of one catalog pack ({@code packId}); several managers may share one store. */
    public VoicePackManager(ModelStore store, VoiceCatalog catalog, String packId, FileFetcher fetcher, SmokeTest smoke, Listener listener) {
        this(store, catalog, packId, fetcher, smoke, listener, null);
    }

    /** Manager with a fail-closed runtime gate evaluated before a user-authorized download. */
    public VoicePackManager(ModelStore store, VoiceCatalog catalog, String packId, FileFetcher fetcher,
                            SmokeTest smoke, Listener listener, CompatibilityGate compatibilityGate) {
        if (store == null || catalog == null || fetcher == null || listener == null) throw new IllegalArgumentException("ports");
        this.store = store; this.catalog = catalog; this.fetcher = fetcher; this.smoke = smoke; this.listener = listener;
        this.compatibilityGate = compatibilityGate;
        this.packId = packId;
        refresh();
        saveInstalledDescriptor();
        cleanupSuperseded();
        synchronized (lock) {
            state = installed() != null ? State.READY : corruptVersions().isEmpty() ? State.NONE : State.ERROR;
            if (state == State.ERROR) error = E_CORRUPT;
        }
    }

    public VoiceCatalog catalog() { return catalog; }
    /** The catalog pack this manager installs (null when the catalog lacks it). */
    public VoiceCatalog.Pack pack() { return packId == null ? null : catalog.find(packId); }
    /** Never use newer catalog metadata to load the still-installed predecessor model. */
    public VoiceCatalog.Pack installedPack() {
        ModelVersion v=installed();VoiceCatalog.Pack p=pack();
        if(v==null)return null;
        if(p!=null&&p.version.equals(v.manifest().version))return p;
        try { return new VoiceCatalog.Pack(new org.json.JSONObject(CatalogRepository.read(descriptorFile(v.manifest().version)))); }
        catch(Exception ignored){return null;}
    }
    private File descriptorFile(String version){return new File(new File(store.rootDirectory(),"descriptors"),packId+"-"+version+".json");}
    private void saveInstalledDescriptor(){VoiceCatalog.Pack p=pack();ModelVersion v=installed();if(p!=null&&v!=null&&p.version.equals(v.manifest().version))try{saveDescriptor(p);}catch(IOException ignored){}}
    private void saveDescriptor(VoiceCatalog.Pack p)throws IOException{
        File target=descriptorFile(p.version);if(target.isFile())return;
        File dir=target.getParentFile();if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("descriptor storage");
        File stage=new File(dir,target.getName()+".tmp");try(FileOutputStream out=new FileOutputStream(stage)){out.write(p.descriptorJson.getBytes(java.nio.charset.StandardCharsets.UTF_8));out.getFD().sync();}
        if(!stage.renameTo(target)){stage.delete();throw new IOException("descriptor replace");}
    }
    public void markReady(LoadLease lease)throws IOException{store.markReady(lease);refresh();}
    public void release(LoadLease lease){if(lease==null)return;lease.close();try{store.unload(lease.version());}catch(IOException ignored){}refresh();}
    /** True while a download/verification of this pack runs. */
    public boolean busy() { synchronized (lock) { return busy; } }

    /**
     * When the native engine has already used a pack in this process, keep the previous version
     * on disk after an update until the next process start (espeak-ng keeps its first data path).
     */
    public void setKeepPreviousUntilRestart(boolean keep) { keepPreviousUntilRestart = keep; }

    public Status status() {
        synchronized (lock) {
            VoiceCatalog.Pack pack = pack();
            ModelVersion v = installed();
            String installedVersion = v == null ? null : v.manifest().version;
            boolean update = pack != null && installedVersion != null && !installedVersion.equals(pack.version);
            long size = pack == null ? 0 : pack.totalBytes;
            return new Status(state, pack, installedVersion, done, busy ? total : size, error, update);
        }
    }

    /** Installed, registry-verified version of the catalog's default pack id (any version). */
    public ModelVersion installed() {
        VoiceCatalog.Pack pack = pack();
        if (pack == null) return null;
        if (busy) {
            // During an update, the catalog-version candidate is installed before native smoke
            // completes. Normal callers may only continue using the persisted trusted version.
            ModelVersion trusted = store.registry().lastKnownGood(pack.id);
            return trusted != null && trusted.state() != ModelVersion.State.CORRUPT ? trusted : null;
        }
        ModelVersion best = null;
        for (ModelVersion v : snapshot) {
            if (!v.manifest().id.equals(pack.id) || v.state() == ModelVersion.State.CORRUPT) continue;
            if (v.manifest().version.equals(pack.version)) return v;
            best = v;
        }
        return best;
    }

    private List<ModelVersion> corruptVersions() {
        VoiceCatalog.Pack pack = pack();
        List<ModelVersion> out = new ArrayList<>();
        if (pack == null) return out;
        for (ModelVersion v : snapshot) if (v.manifest().id.equals(pack.id) && v.state() == ModelVersion.State.CORRUPT) out.add(v);
        return out;
    }

    private void refresh() { snapshot = store.registry().versions(); }

    /** Remove unused predecessors, but retain the current model and one persisted rollback candidate. */
    private void cleanupSuperseded() {
        cleanupSuperseded(null);
    }

    private void cleanupSuperseded(ModelVersion promoted) {
        // The pointer decision and each removal must share the store monitor. A
        // concurrent quarantine can otherwise promote the rollback candidate
        // after keep was computed but before the stale snapshot is removed.
        synchronized (store) {
            refresh();
            VoiceCatalog.Pack pack = pack();
            ModelVersion current = promoted == null ? installed() : promoted;
            if (pack == null || current == null || !current.manifest().version.equals(pack.version)) return;
            ModelVersion lastGood = store.registry().lastKnownGood(pack.id);
            ModelVersion rollback = store.registry().rollbackCandidate(pack.id);
            // Before promotion, the catalog version is only a candidate: keep the
            // current last-known-good. After promotion, that current version becomes
            // the rollback candidate. Never retain both historical pointers at once.
            ModelVersion keep = lastGood != null && current.identity().equals(lastGood.identity()) ? rollback : lastGood;
            for (ModelVersion v : snapshot) {
                if (v.manifest().id.equals(pack.id) && !v.identity().equals(current.identity())
                        && (keep == null || !v.identity().equals(keep.identity()))) {
                    try { store.remove(v); } catch (IOException ignored) { /* retried next start */ }
                }
            }
            refresh();
        }
    }

    /** Starts the single allowed download. Requires explicit consent; returns false when busy. */
    public boolean download(boolean consent) {
        VoiceCatalog.Pack pack = pack();
        if (!consent || pack == null) return false;
        boolean incompatible = false;
        synchronized (lock) {
            if (busy || deleteInFlight || closed) return false;
            if (compatibilityGate != null) {
                boolean compatible;
                try { compatible = compatibilityGate.compatible(pack); }
                catch (RuntimeException rejected) { compatible = false; }
                if (!compatible) {
                    state = installed() != null ? State.READY : State.ERROR;
                    error = E_INCOMPATIBLE;
                    incompatible = true;
                } else {
                    busy = true; cancelRequested = false; done = 0; lastPublished = 0; total = pack.totalBytes; error = null; state = State.DOWNLOADING;
                }
            } else {
                busy = true; cancelRequested = false; done = 0; lastPublished = 0; total = pack.totalBytes; error = null; state = State.DOWNLOADING;
            }
        }
        if (incompatible) { publish(); return false; }
        publish();
        try {
            worker.execute(() -> run(pack));
            return true;
        } catch (RejectedExecutionException rejected) {
            synchronized (lock) {
                busy = false;
                state = closed ? State.NONE : installed() != null ? State.READY : State.NONE;
                error = null;
            }
            publish();
            return false;
        }
    }

    /** Cancels promptly: also closes the in-flight response so a stalled read cannot delay it. */
    public void cancel() {
        cancelRequested = true;
        fetcher.abort();
    }

    /** Removes the installed (or corrupt) pack unless a speech session holds its lease. Not on the main thread. */
    public String delete() {
        try {
            synchronized (lock) {
                if (busy || deleteInFlight) return E_IN_USE;
                deleteInFlight = true;
            }
            List<ModelVersion> targets = new ArrayList<>();
            for(ModelVersion v:snapshot)if(v.manifest().id.equals(packId))targets.add(v);
            for(ModelVersion v:targets)if(store.leaseCount(v)>0)return E_IN_USE;
            try {
                for (ModelVersion t : targets) {
                    RemovalResult r = store.remove(t);
                    if (r == RemovalResult.MODEL_IN_USE) { refresh(); return E_IN_USE; }
                }
            } catch (IOException e) { refresh(); return E_STORAGE; }
            refresh();
            synchronized (lock) { state = installed() != null ? State.READY : State.NONE; error = null; }
            publish();
            return null;
        } finally {
            synchronized (lock) { deleteInFlight = false; }
        }
    }

    /** Re-verifies every asset digest and pins the pack for native load. Caller closes the lease. Not on the main thread. */
    public LoadLease acquire() throws IOException {
        if (busy) throw new IOException("VOICE_PACK_BUSY");
        ModelVersion v = installed();
        if (v == null) throw new IOException("VOICE_PACK_MISSING");
        try { return store.acquire(v); }
        catch (ModelStore.StoreException e) {
            if ("MODEL_CORRUPT".equals(e.error().name())) {
                refresh();
                synchronized (lock) { state = installed() != null ? State.READY : State.ERROR; error = E_CORRUPT; }
                publish();
            }
            throw e;
        }
    }

    /**
     * Pins only the exact candidate directory currently handed to the native smoke callback.
     * Normal engine callers must use {@link #acquire()}, which is fail-closed while busy.
     */
    public LoadLease acquireForSmoke(File directory) throws IOException {
        if (!busy || directory == null) throw new IOException("VOICE_PACK_SMOKE_NOT_ACTIVE");
        File expected = directory.getCanonicalFile();
        ModelVersion candidate = null;
        for (ModelVersion version : snapshot) {
            if (version.manifest().id.equals(packId)
                    && version.directory().getCanonicalFile().equals(expected)) {
                candidate = version;
                break;
            }
        }
        if (candidate == null) throw new IOException("VOICE_PACK_SMOKE_CANDIDATE_MISSING");
        return store.acquire(candidate);
    }

    public void shutdown() {
        synchronized (lock) {
            if (closed) return;
            closed = true;
        }
        cancel(); worker.shutdownNow();
    }

    // --------------------------------------------------------------------------------------
    private void run(VoiceCatalog.Pack pack) {
        File stage = null;
        ModelVersion candidate = null;
        boolean smokePassed = false;
        String failure = null;
        try {
            long reserve = pack.totalBytes * 2; // staged copy may coexist with the previous version
            if (!store.canReserve(Math.min(reserve, pack.totalBytes + (64L << 20)))) { failure = E_NO_SPACE; return; }
            stage = store.createStage();
            for (VoiceCatalog.PackFile f : pack.files) {
                if (cancelRequested) { failure = E_CANCELLED; return; }
                failure = fetch(stage, f);
                if (failure != null) return;
            }
            synchronized (lock) { state = State.VERIFYING; }
            publish();
            if (cancelRequested) { failure=E_CANCELLED;return; }
            // A version found corrupt earlier stays registered (state CORRUPT); remove it so the
            // fresh download of the same id/version can be installed.
            for (ModelVersion bad : corruptVersions()) {
                try { store.remove(bad); } catch (IOException ignored) { }
            }
            refresh();
            ModelVersion previous = installed();
            ModelVersion version;
            saveDescriptor(pack);
            try { version = store.install(stage, pack.manifest()); stage = null; }
            catch (ModelStore.StoreException e) {
                String code = e.error().name();
                failure = "BACKPRESSURE".equals(code) ? E_NO_SPACE : "MODEL_IN_USE".equals(code) ? E_IN_USE : E_CORRUPT;
                return;
            }
            candidate = version;
            refresh();
            if (cancelRequested) {
                retireCandidate(version);
                failure = E_CANCELLED;
                return;
            }
            if (smoke != null) {
                String smokeError = smoke.run(version.directory(), pack);
                if (smokeError != null) {
                    if (E_SMOKE_TIMEOUT.equals(smokeError)) {
                        // A timed-out native task may still hold the lease. Quarantine the
                        // version instead of racing its native file access with deletion.
                        try { store.markCorrupt(version); } catch (IOException ignored) { }
                    } else {
                        retireCandidate(version);
                    }
                    failure = E_INCOMPATIBLE; return;
                }
            }
            smokePassed = true;
            if (cancelRequested) {
                retireCandidate(version);
                failure = E_CANCELLED;
                return;
            }
            // Native espeak may still own predecessor paths until process restart.
            // Cleanup itself also protects the actual last-known-good model and leases.
            if (!keepPreviousUntilRestart) cleanupSuperseded(version);
        } catch (IOException | RuntimeException e) {
            if (candidate != null && !smokePassed) {
                // A native smoke exception after install must not leave an untested
                // candidate selectable after process restart.
                try { store.markCorrupt(candidate); } catch (IOException ignored) { }
            }
            failure = E_STORAGE;
        } finally {
            if (stage != null) try { store.discardStage(stage); } catch (IOException ignored) { }
            refresh();
            boolean notify;
            synchronized (lock) {
                busy = false;
                notify = !closed;
                if (closed) { state = State.NONE; error = null; }
                else {
                    boolean usable = installed() != null;
                    if (failure == null) { state = State.READY; error = null; }
                    else if (E_CANCELLED.equals(failure)) { state = usable ? State.READY : State.NONE; error = null; }
                    else { state = usable ? State.READY : State.ERROR; error = failure; }
                }
            }
            if (notify) publish();
        }
    }

    /** Never expose an installed candidate after cancellation or an untrusted smoke result. */
    private void retireCandidate(ModelVersion version) {
        try {
            store.remove(version);
        } catch (IOException ignored) {
            // Removal commits metadata before payload deletion, but a quota or I/O fault can
            // happen before that commit. Quarantine in-memory/durably so installed() cannot
            // select an untested candidate after the worker returns.
            try { store.markCorrupt(version); } catch (IOException ignoredAgain) { }
        }
        refresh();
    }

    /** Downloads one file with bounded retries/resume and verifies size + SHA-256 before rename. */
    private String fetch(File stage, VoiceCatalog.PackFile f) throws IOException {
        File target = new File(stage, f.path), part = new File(stage, f.path + ".part");
        File parent = target.getParentFile();
        if (!parent.isDirectory() && !parent.mkdirs()) return E_STORAGE;
        long baseDone; synchronized (lock) { baseDone = done; }
        String last = E_NETWORK;
        for (String url : f.urls) {
            for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
                if (cancelRequested) return E_CANCELLED;
                long have = part.isFile() ? part.length() : 0;
                if (have > f.bytes) { delete(part); have = 0; }
                if (have < f.bytes) {
                    final long base = baseDone;
                    String result = fetcher.fetch(url, part, f.bytes, bytes -> progress(base + bytes), () -> cancelRequested);
                    if (cancelRequested) return E_CANCELLED;
                    if (result != null) {
                        if (E_CANCELLED.equals(result) || E_STORAGE.equals(result)) return result;
                        last = result;
                        if (E_CORRUPT.equals(result)) { delete(part); break; } // this URL serves the wrong file
                        continue; // network: retry, resuming from the partial file
                    }
                }
                // Complete length (possibly already complete before the request): verify, never trust.
                if (part.length() == f.bytes && sha256(part).equals(f.sha256)) {
                    delete(target);
                    if (!part.renameTo(target)) return E_STORAGE;
                    synchronized (lock) { done = baseDone + f.bytes; }
                    return null;
                }
                // Wrong bytes: never resume from a corrupt prefix.
                delete(part); last = E_CORRUPT;
            }
        }
        delete(part);
        return last;
    }

    private void progress(long bytes) {
        boolean notify;
        synchronized (lock) {
            done = bytes;
            notify = bytes - lastPublished >= PROGRESS_STEP || bytes == total;
            if (notify) lastPublished = bytes;
        }
        if (notify) publish();
    }

    private void publish() {
        synchronized (lock) {
            if (!closed) listener.changed(status());
        }
    }

    private static void delete(File f) { if (f.exists() && !f.delete()) f.deleteOnExit(); }

    static String sha256(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            MessageDigest d = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[64 * 1024]; int n;
            while ((n = in.read(buf)) != -1) d.update(buf, 0, n);
            StringBuilder sb = new StringBuilder();
            for (byte b : d.digest()) sb.append(String.format(Locale.ROOT, "%02x", b & 0xff));
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) { throw new IOException("SHA-256"); }
    }

    /** Human-readable size for the consent dialog, e.g. "64,0 MB". */
    public static String formatBytes(long bytes) {
        return String.format(Locale.forLanguageTag("vi-VN"), "%.1f MB", bytes / 1_000_000.0);
    }
}
