package com.anisub.runtime;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import com.anisub.runtime.ai.AiSpeechEngine;
import com.anisub.runtime.ai.RatePolicy;
import com.anisub.runtime.ai.SherpaSynthesizer;
import com.anisub.runtime.ai.ResidencyGate;
import com.anisub.runtime.settings.AniSubPrefs;
import com.anisub.runtime.voice.VoiceRegistry;
import com.anisub.runtime.voice.CatalogRepository;
import com.anisub.runtime.models.IntegrityVerifier;
import com.anisub.runtime.models.ModelCompatibility;
import com.anisub.runtime.models.ModelStore;
import com.anisub.runtime.models.StorageBudget;
import com.anisub.runtime.translate.LanguageTags;
import com.anisub.runtime.translate.MlKitTranslation;
import com.anisub.runtime.voice.AutoDownloader;
import com.anisub.runtime.voice.DebugSources;
import com.anisub.runtime.voice.EspeakData;
import com.anisub.runtime.voice.SystemDownloadFetcher;
import com.anisub.runtime.voice.VoiceCatalog;
import com.anisub.runtime.voice.VoicePackManager;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Process-wide composition root shared by the bound service and the settings screen:
 * pinned catalog, private model store, voice-pack manager and the single AI engine.
 */
public final class RuntimeHost {
    public static final String PREFS = "anisub";
    public static final String KEY_RATE = "defaultRate", KEY_VOICE = "voice";
    /** "Tự tải gói dịch khi cần" (default off); "firstRunModel" = a prior vi model download finished. */
    public static final String KEY_AUTO_MODELS = "autoDownloadModels", KEY_FIRST_RUN_MODEL = "firstRunModel";
    /** Free space kept when a translation model is downloaded automatically. */
    public static final long MODEL_SPACE_BYTES = 200L << 20;
    @android.annotation.SuppressLint("StaticFieldLeak") // holds the Application context only
    private static RuntimeHost instance;

    private final Context app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final SharedPreferences prefs;
    private final CopyOnWriteArrayList<Runnable> listeners = new CopyOnWriteArrayList<>();
    /** Stable across resetStore(): the service/UI subscribe here, not to a specific engine instance. */
    private final CopyOnWriteArrayList<AiSpeechEngine.Listener> engineListeners = new CopyOnWriteArrayList<>();
    private volatile VoiceCatalog catalog;
    private final VoiceCatalog bundled;
    private final AniSubPrefs settings;
    private final ResidencyGate residency=new ResidencyGate();
    private final SystemVoices systemVoices;
    private CatalogRepository catalogs;
    private volatile String catalogState="Bản đi kèm ứng dụng";
    private final java.util.concurrent.ExecutorService catalogWorker=java.util.concurrent.Executors.newSingleThreadExecutor();
    private volatile boolean catalogApplying;
    private Runnable previewCancelled;
    /** Voice pack manager per voice language ("vi" first); empty when the store is unusable. */
    private volatile Map<String, VoicePackManager> packs = Collections.emptyMap();
    private VoicePackManager voices;
    private volatile ModelStore modelStore;
    private AiSpeechEngine engine;
    private final MlKitTranslation translation;
    private final RatePolicy rates = new RatePolicy();
    private final String versionName;
    private final long versionCode;
    private volatile boolean sessionActive;
    /** True while a reset waits for the engine loader to release native resources and leases. */
    private volatile boolean storeResetting;
    private AutoDownloader voiceAuto, modelAuto;
    private boolean voiceWasBusy;
    private volatile boolean autoVoiceInFlight;

    public static synchronized RuntimeHost get(Context context) {
        if (instance == null) instance = new RuntimeHost(context.getApplicationContext());
        return instance;
    }

    private RuntimeHost(Context context) {
        app = context;
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        settings=new AniSubPrefs(new AniSubPrefs.Store(){
            public String getString(String key,String def){Object value=prefs.getAll().get(key);return value==null?def:String.valueOf(value);}
            public void putString(String key,String value){prefs.edit().putString(key,value).apply();}
            public void remove(String key){prefs.edit().remove(key).apply();}
        });
        VoiceCatalog parsed;
        try { parsed = VoiceCatalog.parse(asset(context, "voice-catalog.json")); }
        catch (Exception e) { throw new IllegalStateException("bundled voice catalog invalid"); }
        bundled=parsed;catalog=parsed;
        try{catalogs=new CatalogRepository(new File(app.getFilesDir(),"catalog"),bundled);catalog=catalogs.current();}
        catch(IOException ignored){catalogState="Không mở được bộ nhớ catalog; dùng bản đi kèm";}
        systemVoices=new SystemVoices(context,this::changed);
        String name = "?"; long code = 0;
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            name = info.versionName;
            code = Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : versionCodeLegacy(info);
        } catch (PackageManager.NameNotFoundException ignored) { }
        versionName = name; versionCode = code;
        openStore();
        translation = new MlKitTranslation(context, this::changed);
        translation.refresh();
        startAutoDownloads();
    }

    // ---------------------------------------------------------------- consented download helpers
    /**
     * Creates retry controllers for downloads that a user has explicitly started. Construction of the
     * service or opening settings never starts a network transfer. The controllers remain available for
     * an explicit future opt-in, but are not kicked at startup.
     */
    private void startAutoDownloads() {
        voiceAuto = new AutoDownloader(new AutoDownloader.Target() {
            public boolean installed() { return voices != null && voices.installed() != null; }
            public boolean busy() { return anyPackBusy(); }
            public boolean start() {
                synchronized (RuntimeHost.this) {
                    boolean started = !storeResetting && voices != null && voices.download(true);
                    if (started) autoVoiceInFlight = true;
                    return started;
                }
            }
        }, main::postDelayed);
        modelAuto = new AutoDownloader(new AutoDownloader.Target() {
            public boolean installed() { return prefs.getBoolean(KEY_FIRST_RUN_MODEL, false) || translation.modelReady(LanguageTags.VI); }
            public boolean busy() { return translation.busy(); }
            public boolean start() {
                return startModelDownload(LanguageTags.VI, ok -> {
                    if (ok) prefs.edit().putBoolean(KEY_FIRST_RUN_MODEL, true).apply();
                    modelAuto.finished(ok);
                });
            }
        }, main::postDelayed);
        // Manual pack/model operations also report completion through these callbacks. Keep both
        // retry controllers inert until an explicit opt-in path resumes and kicks them; otherwise
        // a failed user-started download could silently become an automatic retry.
        voiceAuto.pause();
        modelAuto.pause();
    }

    /** A pack manager reported a change: detect the end of the default pack's download. */
    private void packChanged() {
        main.post(() -> {
            boolean busy = voices != null && voices.busy();
            if (voiceWasBusy && !busy && voiceAuto != null) voiceAuto.finished(voices.installed() != null);
            if (!busy) autoVoiceInFlight = false;
            voiceWasBusy = busy;
        });
    }

    /** True only while the optional retry controller itself owns a previously consented download. */
    public boolean autoDownloadingDefault() { return autoVoiceInFlight && voices != null && voices.busy() && voices.installed() == null; }
    /** The user cancelled the automatic download: no retries until the next start. */
    public void pauseAutoVoice() { if (voiceAuto != null) voiceAuto.pause(); }
    public void resumeAutoVoice() { if (voiceAuto != null) voiceAuto.resume(); }

    public boolean autoDownloadModels() { return prefs.getBoolean(KEY_AUTO_MODELS, false); }
    public void setAutoDownloadModels(boolean on) { prefs.edit().putBoolean(KEY_AUTO_MODELS, on).apply(); changed(); }

    /** Starts one ML Kit model download when the engine runs, nothing else downloads and space allows. */
    public synchronized boolean startModelDownload(String lang, MlKitTranslation.Done done) {
        return !storeResetting && canAutoDownloadModel() && translation.download(lang, done);
    }
    public boolean canAutoDownloadModel() {
        return !storeResetting && translation.available() && !translation.busy()
                && app.getNoBackupFilesDir().getUsableSpace() >= MODEL_SPACE_BYTES;
    }

    @SuppressWarnings("deprecation")
    private static long versionCodeLegacy(PackageInfo info) { return info.versionCode; }

    private void openStore() {
        try {
            File filesRoot = app.getFilesDir().getCanonicalFile();
            File requested = new File(filesRoot, "voices");
            File root = requested.getCanonicalFile();
            if (!requested.getAbsoluteFile().equals(root)) throw new IOException("redirected voice store");
            ModelStore store = new ModelStore(root, new StorageBudget(StorageBudget.DEFAULT_QUOTA), new IntegrityVerifier(),
                    System::currentTimeMillis, point -> { });
            modelStore = store;
            // Every download goes through the system DownloadManager (which requires the caller to hold INTERNET).
            VoicePackManager.FileFetcher source = DebugSources.wrap(new SystemDownloadFetcher(app, "AniSub/" + versionName), app);
            Map<String, VoicePackManager> byLanguage = new LinkedHashMap<>();
            for (VoiceCatalog.Pack pack : catalog.packs) {
                byLanguage.put(pack.id, new VoicePackManager(store, catalog, pack.id, source, this::smokeTest,
                        s -> { changed(); packChanged(); }, this::packCompatible));
            }
            packs = Collections.unmodifiableMap(byLanguage);
            voices = catalog.defaultPack()==null?null:byLanguage.get(catalog.defaultPack().id);
            int threads = Math.max(1, Math.min(2, Runtime.getRuntime().availableProcessors() / 2));
            final Map<String, VoicePackManager> resolver = packs;
            engine = new AiSpeechEngine(new AiSpeechEngine.PackResolver(){
                public VoicePackManager forLanguage(String lang){VoiceCatalog.Pack p=catalog.forLanguage(lang);return p==null?null:resolver.get(p.id);}
                public VoicePackManager forVoice(String id,String lang){VoiceCatalog.Pack p=id==null?catalog.forLanguage(lang):catalog.forVoice(id);return p==null?null:resolver.get(p.id);}
            }, rates, threads, espeakRoot());
            engine.addListener(new AiSpeechEngine.Listener() {
                public void started(String id) { for (AiSpeechEngine.Listener l : engineListeners) l.started(id); }
                public void finished(String id) { for (AiSpeechEngine.Listener l : engineListeners) l.finished(id); }
                public void failed(String id, String code) { for (AiSpeechEngine.Listener l : engineListeners) l.failed(id, code); }
                public void engineChanged(AiSpeechEngine.State state, String error) {
                    // espeak-ng keeps its first data path per process: after a native load, an
                    // update must not delete the previous pack directory until restart.
                    if (state == AiSpeechEngine.State.READY) for (VoicePackManager m : resolver.values()) m.setKeepPreviousUntilRestart(true);
                    for (AiSpeechEngine.Listener l : engineListeners) l.engineChanged(state, error);
                    changed();
                }
            });
        } catch (IOException | RuntimeException e) {
            voices = null; engine = null; packs = Collections.emptyMap(); // store unusable; settings offers a user-initiated reset
        }
    }

    /** Shared espeak-ng data directory (outside the voice store, kept across store resets). */
    private File espeakRoot() { return new File(app.getFilesDir(), "espeak-ng-data"); }

    /** Native smoke test of a freshly installed pack: load + synthesize one short phrase. */
    private String smokeTest(File dir, VoiceCatalog.Pack pack) {
        try {
            if(!residency.smoke(120_000))return "IN_USE";
            try{return engine==null?"INCOMPATIBLE":engine.smokeTest(dir,pack);}
            finally{residency.end(ResidencyGate.Owner.SMOKE);changed();}
        }catch(InterruptedException e){Thread.currentThread().interrupt();return "CANCELLED";}
    }

    /** Reject an impossible pack before it consumes network, staging space or a registry slot. */
    private boolean packCompatible(VoiceCatalog.Pack pack) {
        if (pack == null) return false;
        String abi = ModelCompatibility.selectAbi(pack.manifest(), Build.SUPPORTED_ABIS);
        return ModelCompatibility.check(pack.manifest(), Build.VERSION.SDK_INT, abi, pack.engine, 1).compatible();
    }

    /** The Vietnamese (minor 1) pack manager, or null when the store is unusable. */
    public VoicePackManager voices() { return voices; }
    /** The pack manager of a voice language, or null. */
    public VoicePackManager voices(String language) { VoiceCatalog.Pack p=catalog.forLanguage(language);return p==null?null:packs.get(p.id); }
    public VoicePackManager pack(String id){return packs.get(id);}
    public AniSubPrefs settings(){return settings;}
    public void notifySettingsChanged(){changed();}
    public SystemVoices systemVoices(){return systemVoices;}
    public VoiceRegistry registry(){return new VoiceRegistry(catalog,new VoiceRegistry.PackStates(){
        public boolean installed(String id){VoicePackManager m=packs.get(id);return m!=null&&m.status().ready()&&m.installedPack()!=null;}
        public boolean voiceInstalled(String id,VoiceCatalog.Voice voice){
            VoicePackManager m=packs.get(id);VoiceCatalog.Pack installed=m==null?null:m.installedPack();
            VoiceCatalog.Voice present=installed==null?null:installed.voice(voice.id);
            return m!=null&&m.status().ready()&&present!=null&&present.speakerId==voice.speakerId;
        }
    },systemVoices.all(),settings);}
    public MlKitTranslation translation() { return translation; }
    public AiSpeechEngine engine() { return engine; }
    public VoiceCatalog catalog() { return catalog; }
    public RatePolicy rates() { return rates; }
    public String versionName() { return versionName; }
    public long versionCode() { return versionCode; }
    public boolean sessionActive() { return sessionActive; }
    public synchronized boolean beginSession(){if(storeResetting||catalogApplying||!residency.session())return false;cancelPreview();sessionActive=true;changed();return true;}
    public void setSessionActive(boolean active) { sessionActive = active; if(!active)residency.end(ResidencyGate.Owner.SESSION); changed(); }
    public synchronized boolean beginPreview(Runnable cancel){if(storeResetting||catalogApplying||anyPackBusy()||!residency.preview())return false;previewCancelled=cancel;changed();return true;}
    public void endPreview(){previewCancelled=null;residency.end(ResidencyGate.Owner.PREVIEW);changed();}
    public boolean previewActive(){return residency.owner()==ResidencyGate.Owner.PREVIEW;}
    public void cancelPreview(){Runnable old=previewCancelled;previewCancelled=null;systemVoices.stop();if(old!=null)old.run();residency.end(ResidencyGate.Owner.PREVIEW);}

    public float defaultRate() {
        return settings.globalRate();
    }
    public void setDefaultRate(float rate) {
        if (RatePolicy.validUserRate(rate)) settings.setGlobalRate(rate);
        changed();
    }

    public String defaultVoice() { return defaultVoice("vi"); }
    public String defaultVoice(String lang){VoiceRegistry.Entry e=registry().defaultVoice(VoiceRegistry.Kind.AI,lang);return e==null?null:e.id;}
    public void setDefaultVoice(String id) { synchronized(residency){VoiceRegistry.Entry e=registry().find(id);if(e!=null&&e.usable())settings.setDefaultVoice(e.kind.name(),e.language,id);changed();} }
    public String setVoiceEnabled(String id,boolean enabled){synchronized(residency){VoiceRegistry r=registry();VoiceRegistry.Entry e=r.find(id);if(e==null)return "UNSUPPORTED";
        if(!enabled&&!r.canDisable(id))return "LAST_DEFAULT_VOICE";settings.setVoiceEnabled(id,enabled);if(!enabled)repairDefault(r,e,null);changed();return null;}}
    private void repairDefault(VoiceRegistry r,VoiceRegistry.Entry e,String removedPack){if(e.id.equals(settings.defaultVoice(e.kind.name(),e.language))){VoiceRegistry.Entry next=r.replacement(e,removedPack);settings.setDefaultVoice(e.kind.name(),e.language,next==null?null:next.id);}}
    /** Checks under the gate, then deletes on the caller's thread holding MAINTENANCE (no session/preview can start); never IO under the monitor. */
    public synchronized String deletePack(String id){
        VoiceRegistry r;VoicePackManager m;
        synchronized(residency){r=registry();if(storeResetting||sessionActive||previewActive()||anyPackBusy()||!r.canDeletePack(id))return "IN_USE";
            m=packs.get(id);if(m==null)return "UNSUPPORTED";if(!residency.maintenance())return "IN_USE";}
        String result;
        try{result=m.delete();}finally{residency.end(ResidencyGate.Owner.MAINTENANCE);}
        synchronized(residency){if(result==null)for(VoiceRegistry.Entry e:r.all())if(id.equals(e.packId))repairDefault(r,e,id);}
        changed();return result;}
    /** Bulk cleanup must not remove any effective language default, even if Settings changed meanwhile. */
    public String deletePackUnlessDefault(String id){
        synchronized(residency){VoiceRegistry r=registry();
            for(VoiceRegistry.Entry entry:r.all())if(id.equals(entry.packId)){
                VoiceRegistry.Entry chosen=r.defaultVoice(entry.kind,entry.language);
                if(chosen!=null&&id.equals(chosen.packId))return "IN_USE";
            }
        }
        return deletePack(id);
    }
    /** Starts a consented voice download and returns a stable admission error, or null on start. */
    public synchronized String downloadPackError(String id){
        synchronized(residency){
            if(residency.owner() != ResidencyGate.Owner.IDLE)return "IN_USE";
            VoicePackManager m=packs.get(id);
            if(storeResetting||catalogApplying||sessionActive||previewActive()||anyPackBusy())return "IN_USE";
            if(m==null)return "UNSUPPORTED";
            if(m.download(true))return null;
            String error=m.status().error;
            return error==null?VoicePackManager.E_IN_USE:error;
        }
    }
    public synchronized boolean downloadPack(String id){ return downloadPackError(id)==null; }

    public static final class StorageSnapshot {
        public final long voiceBytes, cacheBytes, freeBytes, otherPrivateBytes;
        public final Map<String, Long> packBytes;
        StorageSnapshot(long voices, long cache, long free, long other, Map<String, Long> packs) {
            voiceBytes=voices; cacheBytes=cache; freeBytes=free; otherPrivateBytes=other;
            packBytes=Collections.unmodifiableMap(packs);
        }
    }
    /** Call off the UI thread. Counts actual installed/LKG version files, not advertised download size. */
    public StorageSnapshot storageSnapshot() throws IOException {
        Map<String, Long> usage = new LinkedHashMap<>();
        ModelStore store = modelStore;
        if (store != null) for (com.anisub.runtime.models.ModelVersion version : store.registry().versions()) {
            long size = com.anisub.runtime.models.StorageInventory.bytes(version.directory());
            String id = version.manifest().id;
            Long old = usage.get(id); usage.put(id, (old == null ? 0 : old) + size);
        }
        long voiceBytes=com.anisub.runtime.models.StorageInventory.bytes(new File(app.getFilesDir(),"voices"));
        long other=Math.max(0,com.anisub.runtime.models.StorageInventory.bytes(app.getFilesDir())-voiceBytes)
                +com.anisub.runtime.models.StorageInventory.bytes(app.getNoBackupFilesDir());
        return new StorageSnapshot(voiceBytes,
                com.anisub.runtime.models.StorageInventory.bytes(app.getCacheDir()), app.getFilesDir().getUsableSpace(), other, usage);
    }
    /** Call off the UI thread after explicit confirmation. Never enters the model store or persistent catalog. */
    public synchronized String clearSafeCache() {
        synchronized (residency) {
            if (storeResetting || catalogApplying || catalogs!=null&&catalogs.busy() || sessionActive || previewActive() || anyPackBusy()
                    || translation.busy() || engine!=null&&engine.state()!=AiSpeechEngine.State.IDLE || !residency.maintenance()) return "IN_USE";
        }
        try { com.anisub.runtime.models.StorageInventory.clearCache(app.getCacheDir()); return null; }
        catch (IOException failure) { return "STORAGE"; }
        finally { residency.end(ResidencyGate.Owner.MAINTENANCE); }
    }

    public VoicePackManager.Status packStatus() { return voices == null ? null : voices.status(); }
    public VoicePackManager.Status packStatus(String language) { VoicePackManager m = voices(language); return m == null ? null : m.status(); }
    /** Status per voice language (null value: store unusable or no pack for it). */
    public Map<String, VoicePackManager.Status> packStatuses() {
        Map<String, VoicePackManager.Status> out = new LinkedHashMap<>();
        for (String lang : LanguageTags.VOICE) out.put(lang, packStatus(lang));
        return out;
    }
    /** True while any pack downloads or verifies. */
    public boolean anyPackBusy() { for (VoicePackManager m : packs.values()) if (m.busy()) return true; return false; }
    public String engineState() { return engine == null ? "FAILED" : engine.state().name(); }

    /** User-initiated recovery when the private store cannot be opened. Only AniSub's own data. */
    public synchronized boolean resetStore() {
        if (storeResetting || catalogApplying || catalogs != null && catalogs.busy()
                || sessionActive || previewActive() || anyPackBusy()
                || engine != null && engine.state() != AiSpeechEngine.State.IDLE) return false;
        storeResetting = true;
        if (engine != null) {
            // releaseThen orders native release before deleting the voice root and retires the
            // old loader before the replacement runtime is created.
            engine.releaseThen(() -> main.post(this::completeStoreReset));
            return true;
        }
        return completeStoreReset();
    }

    private boolean completeStoreReset() {
        synchronized (this) {
            if (!storeResetting) return false;
            for (VoicePackManager m : packs.values()) m.shutdown();
            File root = new File(app.getFilesDir(), "voices");
            deleteTree(root, 0);
            openStore();
            storeResetting = false;
            changed();
            return voices != null;
        }
    }

    private static void deleteTree(File f, int depth) {
        if (depth > 32) return;
        File[] children = f.isDirectory() ? f.listFiles() : null;
        if (children != null) for (File c : children) deleteTree(c, depth + 1);
        //noinspection ResultOfMethodCallIgnored
        f.delete();
    }

    public void addEngineListener(AiSpeechEngine.Listener l) { engineListeners.addIfAbsent(l); }
    public void removeEngineListener(AiSpeechEngine.Listener l) { engineListeners.remove(l); }
    public void addListener(Runnable r) { listeners.addIfAbsent(r); }
    public void removeListener(Runnable r) { listeners.remove(r); }
    private void changed() { main.post(() -> { for (Runnable r : listeners) r.run(); applyCatalogWhenIdle(); }); }
    public String catalogState(){return catalogState;}
    public synchronized boolean refreshCatalog(){synchronized(residency){
        if(catalogs==null||storeResetting||sessionActive||previewActive()||anyPackBusy())return false;
        final long token=catalogs.begin();if(token<0)return false;catalogState="Đang kiểm tra catalog…";changed();
        catalogWorker.execute(()->{File file=new File(app.getCacheDir(),"catalog-download.json");try{
            String error=new SystemDownloadFetcher(app,"AniSub/"+versionName).fetch(CatalogRepository.URL,file,VoiceCatalog.MAX_BYTES,b->{},()->!catalogs.busy());
            if(error!=null)throw new IOException(error);
            String remote=CatalogRepository.read(file);
            if(!CatalogRepository.trustedRemote(remote))throw new IOException("catalog integrity");
            if(VoiceCatalog.parse(remote).catalogVersion==catalogs.current().catalogVersion){
                catalogs.failed(token);catalogState="Danh mục đã là bản mới nhất";
            }else if(catalogs.accept(token,remote))catalogState="Catalog đã kiểm tra; áp dụng khi rảnh";
        }catch(Exception ignored){catalogs.failed(token);catalogState="Không cập nhật được; giữ catalog đã kiểm tra";}
        finally{file.delete();changed();}});return true;}
    }
    private synchronized void applyCatalogWhenIdle(){
        if(catalogs==null||catalogApplying||storeResetting||catalogs.current()==catalog||sessionActive||previewActive()||anyPackBusy()||residency.owner()!=ResidencyGate.Owner.IDLE)return;
        catalogApplying=true;final VoiceCatalog next=catalogs.current();
        Runnable apply=()->main.post(()->{synchronized (RuntimeHost.this) {
            if(storeResetting||sessionActive||previewActive()||anyPackBusy()){catalogApplying=false;return;}
            for(VoicePackManager m:packs.values())m.shutdown();catalog=next;openStore();catalogApplying=false;catalogState="Catalog phiên bản "+catalog.catalogVersion;changed();
        }});
        if(engine!=null)engine.releaseThen(apply);else apply.run();
    }

    /** True when AniBox is installed and signed with the same certificate as AniSub. */
    public boolean aniBoxCompatible() {
        PackageManager pm = app.getPackageManager();
        for (String pkg : CallerPolicy.clientPackages(BuildConfig.DEBUG)) {
            try {
                pm.getPackageInfo(pkg, 0);
                if (pm.checkSignatures(pkg, app.getPackageName()) == PackageManager.SIGNATURE_MATCH) return true;
            } catch (PackageManager.NameNotFoundException ignored) { }
        }
        return false;
    }
    public boolean aniBoxInstalled() {
        for (String pkg : CallerPolicy.clientPackages(BuildConfig.DEBUG)) {
            try { app.getPackageManager().getPackageInfo(pkg, 0); return true; }
            catch (PackageManager.NameNotFoundException ignored) { }
        }
        return false;
    }

    static String asset(Context context, String name) throws IOException {
        try (InputStream in = context.getAssets().open(name)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192]; int n; long total = 0;
            while ((n = in.read(buf)) != -1) { total += n; if (total > 256 * 1024) throw new IOException("asset too large"); out.write(buf, 0, n); }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
