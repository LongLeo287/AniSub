package com.anisub.runtime.ai;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Engine-neutral narration pipeline: ONE inference worker, up to {@link #MAX_AHEAD} prepared
 * utterances beyond the active one, and one PCM writer that owns output start/stop.
 *
 * Invariants (all checked under {@code lock}):
 * - stop() bumps the generation and drops every utterance; results finishing later are
 *   discarded and their PCM never reaches play().
 * - play() is only called by the writer while the utterance is still current; a halted
 *   sink is flushed by the writer before any newer utterance starts, so stale buffered
 *   samples are never audible.
 * - Listener callbacks are never invoked for utterances retired by stop(); the host owns
 *   the CANCELLED terminal event for those.
 * No subtitle text is logged. Text only flows to the synthesizer.
 */
public final class NarrationPipeline {
    /** Eight prepared cues match the service queue and absorb inference jitter without unbounded PCM growth. */
    public static final int MAX_AHEAD = 8;
    public static final int MAX_WAVE_SECONDS = 30;
    public static final long MAX_WAVE_BYTES = 8L << 20, MAX_PREPARED_BYTES = 16L << 20;
    public static final int FADE_IN_MS = 80;
    private static final long OUTPUT_PREPARE_TIMEOUT_MS = 2000;

    public interface Cancel { boolean cancelled(); }
    public interface Synthesizer {
        int sampleRate();
        /** Returns mono float PCM; may return early (any length) when cancel reports true. */
        float[] synthesize(String text, float speed, Cancel cancel) throws Exception;
    }
    /** PCM output. write() must be non-blocking. halt() may be called from any thread. */
    public interface PcmSink {
        void open(int sampleRate) throws Exception;
        /** Pause and drop any buffered samples (writer thread only). */
        void reset();
        void play();
        int write(short[] pcm, int offset, int length);
        long playedFrames();
        void halt();
        void release();
    }
    public interface Listener {
        void started(String id);
        void finished(String id);
        void failed(String id, String code);
    }

    private static final class Utterance {
        final String id; final long generation; final float speed;
        final List<String> segments; int nextSegment;
        final LinkedList<short[]> chunks = new LinkedList<>();
        long bytes, totalFrames; boolean active, started, synthesized; String failure;
        Utterance(String id, long generation, List<String> segments, float speed) {
            this.id = id; this.generation = generation; this.segments = segments; this.speed = speed;
        }
    }

    private final Object lock = new Object();
    private final Synthesizer synth;
    private final PcmSink sink;
    private final Listener listener;
    private final RatePolicy rates;
    private final long stallMs;
    private final LinkedList<Utterance> utterances = new LinkedList<>();
    /** Bounded start history closes the stop-vs-main-looper callback race without retaining text. */
    private final LinkedHashSet<String> startedHistory = new LinkedHashSet<>();
    private long generation, preparedBytes;
    private boolean closed, sinkOpen, preparePending;
    /** Writer-owned output state; normal completion leaves the stream armed for the next cue. */
    private boolean outputArmed;
    private final Thread inference, writer;
    // Diagnostic counters only (no content).
    private long synthesizedSegments, discardedResults, failures;
    private double synthSeconds, audioSeconds;

    public NarrationPipeline(Synthesizer synth, PcmSink sink, Listener listener, RatePolicy rates, long stallMs) {
        if (synth == null || sink == null || listener == null || rates == null || stallMs < 100) throw new IllegalArgumentException("pipeline ports");
        this.synth = synth; this.sink = sink; this.listener = listener; this.rates = rates; this.stallMs = stallMs;
        inference = new Thread(this::inferenceLoop, "anisub-inference");
        writer = new Thread(this::writerLoop, "anisub-pcm-writer");
        inference.setDaemon(true); writer.setDaemon(true);
        inference.start(); writer.start();
    }

    /** Ask the PCM writer to open output, with a bounded wait and no playback. */
    public boolean prepareOutput() {
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(OUTPUT_PREPARE_TIMEOUT_MS);
        synchronized (lock) {
            if (closed || sinkOpen) return !closed;
            preparePending = true;
            lock.notifyAll();
            while (!closed && !sinkOpen && preparePending) {
                long remaining = deadline - System.nanoTime();
                if (remaining <= 0) return false;
                try {
                    TimeUnit.NANOSECONDS.timedWait(lock, remaining);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
            return !closed && sinkOpen;
        }
    }

    /** Prepare ahead. Returns false when the look-ahead budget is full or the id is known. */
    public boolean prefetch(String id, String text, float speed) {
        synchronized (lock) {
            if (closed || id == null || id.isEmpty() || text == null || text.isEmpty()
                    || find(id) != null || pendingAhead() >= MAX_AHEAD) return false;
            utterances.add(new Utterance(id, generation, TextSplitter.split(text), speed));
            lock.notifyAll();
            return true;
        }
    }

    /**
     * Make {@code id} the active utterance. Reuses a prefetched result for the same id;
     * other bounded prefetched utterances remain available; the service's retainOnly() owns
     * retirement so a reordered timeline cannot discard valid PCM before its cue is spoken.
     */
    public boolean speak(String id, String text, float speed) {
        synchronized (lock) {
            if (closed || id == null || id.isEmpty() || text == null || text.isEmpty()) return false;
            for (Utterance u : utterances) if (u.active) return false; // host plays one at a time
            List<String> requestedSegments = TextSplitter.split(text);
            Utterance target = find(id);
            if (target != null && (!target.segments.equals(requestedSegments)
                    || Float.compare(target.speed, speed) != 0)) {
                // A cue id is transport identity, not content identity. Retire an in-flight or
                // completed prefetch before accepting replacement work so stale PCM cannot play.
                Iterator<Utterance> it = utterances.iterator();
                while (it.hasNext()) {
                    Utterance candidate = it.next();
                    if (candidate == target) { drop(it, candidate); break; }
                }
                target = null;
            }
            if (target == null) {
                target = new Utterance(id, generation, requestedSegments, speed);
                utterances.addFirst(target);
            }
            target.active = true;
            lock.notifyAll();
            return true;
        }
    }

    /** Retire everything: queued, in-flight and playing. Bounded and non-blocking. */
    public void stop() { stopAndReportStarted(null); }
    /** Retire output under the writer lock and report start state atomically for one id. */
    public boolean stopAndReportStarted(String id) {
        synchronized (lock) {
            boolean started = id != null && started(id);
            if (closed) return started;
            // History belongs to the generation being retired. Capture the requested id above
            // so stop-vs-callback reporting stays atomic, then prevent reuse leaking that state.
            startedHistory.clear();
            generation++;
            Iterator<Utterance> it = utterances.iterator();
            while (it.hasNext()) drop(it, it.next());
            if (sinkOpen) haltOutput();
            lock.notifyAll();
            return started;
        }
    }

    public void release() {
        synchronized (lock) {
            if (!closed) {
                closed = true;
                generation++;
                utterances.clear();
                startedHistory.clear();
                preparedBytes = 0;
                if (sinkOpen) haltOutput();
                lock.notifyAll();
            }
        }
        inference.interrupt(); writer.interrupt();
        try { writer.join(1000); inference.join(1000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    /** Drop prefetched (not active) utterances whose ids the host no longer queues. */
    public void retainOnly(java.util.Set<String> ids) {
        synchronized (lock) {
            Iterator<Utterance> it = utterances.iterator();
            while (it.hasNext()) { Utterance u = it.next(); if (!u.active && !ids.contains(u.id)) drop(it, u); }
            lock.notifyAll();
        }
    }

    public int preparedCount() { synchronized (lock) { return utterances.size(); } }
    /** True only when a non-active prefetched utterance has complete, playable PCM. */
    public boolean prepared(String id) {
        synchronized (lock) {
            Utterance u = find(id);
            return u != null && !u.active && u.synthesized && u.failure == null && !u.chunks.isEmpty();
        }
    }
    /** Provider-side start state, observed under the same lock as stop(). */
    public boolean started(String id) {
        synchronized (lock) {
            Utterance u = find(id);
            return (u != null && u.started) || startedHistory.contains(id);
        }
    }
    /** Failure of a prefetched utterance remains queryable until service-side retirement. */
    public String failure(String id) {
        synchronized (lock) {
            Utterance u = find(id);
            return u == null ? null : u.failure;
        }
    }
    public long preparedBytes() { synchronized (lock) { return preparedBytes; } }
    /** Diagnostics without content: segments, discarded stale results, failures, measured RTF. */
    public String diagnostics() {
        synchronized (lock) {
            double rtf = audioSeconds > 0 ? synthSeconds / audioSeconds : 0;
            return String.format(java.util.Locale.ROOT, "segments=%d discarded=%d failures=%d rtf=%.3f", synthesizedSegments, discardedResults, failures, rtf);
        }
    }
    public double measuredRtf() { synchronized (lock) { return audioSeconds > 0 ? synthSeconds / audioSeconds : 0; } }

    private int pendingAhead() { int n = 0; for (Utterance u : utterances) if (!u.active) n++; return n; }
    private Utterance find(String id) { for (Utterance u : utterances) if (u.id.equals(id)) return u; return null; }
    private void drop(Iterator<Utterance> it, Utterance u) { preparedBytes -= u.bytes; u.chunks.clear(); u.bytes = 0; it.remove(); }
    private boolean current(Utterance u) { return !closed && u.generation == generation && utterances.contains(u); }

    // ---------------------------------------------------------------- inference worker
    private void inferenceLoop() {
        while (true) {
            Utterance u; String segment; int index;
            synchronized (lock) {
                u = null;
                while (!closed && (u = nextToSynthesize()) == null) {
                    try { lock.wait(); } catch (InterruptedException e) { return; }
                }
                if (closed) return;
                index = u.nextSegment;
                segment = u.segments.get(index);
            }
            final Utterance job = u; final long gen = u.generation;
            float[] wave = null; String failure = null; long t0 = System.nanoTime();
            try {
                if (TextSplitter.speakable(segment)) {
                    wave = synth.synthesize(segment, job.speed, () -> { synchronized (lock) { return closed || gen != generation || !utterances.contains(job); } });
                }
            } catch (Throwable t) { failure = "PROVIDER_FAILED"; }
            double elapsed = (System.nanoTime() - t0) / 1e9;
            synchronized (lock) {
                if (!current(job)) { discardedResults++; continue; }
                job.nextSegment = index + 1;
                if (failure == null && wave == null) failure = "PROVIDER_FAILED";
                if (failure == null && wave != null) {
                    failure = validate(wave);
                    if (failure == null && wave.length == 0) failure = "PROVIDER_FAILED";
                }
                if (failure == null && wave != null && wave.length > 0) {
                    short[] pcm = toPcm(wave, index == 0 ? FADE_IN_MS * synth.sampleRate() / 1000 : 0);
                    long bytes = pcm.length * 2L;
                    if (preparedBytes + bytes > MAX_PREPARED_BYTES) failure = "BACKPRESSURE";
                    else {
                        job.chunks.add(pcm); job.bytes += bytes; preparedBytes += bytes; job.totalFrames += pcm.length;
                        synthesizedSegments++; synthSeconds += elapsed;
                        double seconds = pcm.length / (double) synth.sampleRate(); audioSeconds += seconds;
                        rates.observe(segment.length(), seconds, job.speed);
                    }
                }
                if (failure != null) { job.failure = failure; failures++; }
                if (job.nextSegment >= job.segments.size() || failure != null) job.synthesized = true;
                lock.notifyAll();
            }
        }
    }

    private Utterance nextToSynthesize() {
        for (Utterance u : utterances) if (u.active && !u.synthesized) return u;
        for (Utterance u : utterances) if (!u.synthesized) return u;
        return null;
    }

    private String validate(float[] wave) {
        int rate = synth.sampleRate();
        if (rate < 8000 || rate > 48000) return "PROVIDER_FAILED";
        if (wave.length > (long) rate * MAX_WAVE_SECONDS || wave.length * 4L > MAX_WAVE_BYTES) return "BACKPRESSURE";
        for (float f : wave) if (Float.isNaN(f) || Float.isInfinite(f)) return "PROVIDER_FAILED";
        return null;
    }

    static short[] toPcm(float[] wave, int fadeFrames) {
        short[] out = new short[wave.length];
        for (int i = 0; i < wave.length; i++) {
            float v = wave[i];
            if (i < fadeFrames) v *= i / (float) fadeFrames;
            int s = Math.round(v * 32767f);
            out[i] = (short) Math.max(-32768, Math.min(32767, s));
        }
        return out;
    }

    // ---------------------------------------------------------------- PCM writer
    private void writerLoop() {
        try {
            while (true) {
                Utterance u;
                synchronized (lock) {
                    while (!closed && !preparePending && activeReady() == null) lock.wait();
                    if (closed) return;
                    u = preparePending ? null : activeReady();
                }
                if (u != null) {
                    play(u);
                } else {
                    try {
                        openSink();
                    } catch (Throwable ignored) {
                        // openSink wakes prepareOutput with a failed result.
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            // A late native open must finish before the writer releases the sink.
            sink.release();
        }
    }

    /** Writer only. Open outside the pipeline lock so stop and release can retire work. */
    private void openSink() throws Exception {
        synchronized (lock) {
            if (closed || sinkOpen) return;
        }
        boolean opened = false;
        try {
            sink.open(synth.sampleRate());
            opened = true;
        } finally {
            synchronized (lock) {
                sinkOpen = opened;
                preparePending = false;
                lock.notifyAll();
            }
        }
    }

    /** The active utterance; the writer owns its stall watchdog even before the first PCM. */
    private Utterance activeReady() {
        for (Utterance u : utterances) if (u.active) return u;
        return null;
    }

    private void play(Utterance u) {
        long written = 0, lastProgress = System.currentTimeMillis();
        boolean playing = false;
        try {
            openSink();
            synchronized (lock) {
                if (!current(u)) return;
            }
            if (!outputArmed) sink.reset(); // stale PCM was flushed by haltOutput()
            // Some devices do not reset the head position on flush: measure relative to here.
            final long base = sink.playedFrames();
            while (true) {
                short[] chunk; boolean done; String failure;
                synchronized (lock) {
                    if (!current(u)) { haltOutput(); return; }
                    chunk = u.chunks.peekFirst(); done = u.synthesized && u.chunks.isEmpty(); failure = u.failure;
                    if (chunk == null && failure != null) { finish(u, failure); return; }
                    if (chunk == null && !done) {
                        if (System.currentTimeMillis() - lastProgress > stallMs) { failures++; finish(u, "TIMEOUT"); return; }
                        try { lock.wait(20); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return; }
                        continue;
                    }
                }
                if (done) break;
                int offset = 0;
                if (!playing) {
                    // Arm the platform output before the first non-blocking write. Some Android
                    // AudioTrack implementations otherwise add startup latency per utterance;
                    // STARTED is still emitted only after write() accepts actual PCM below.
                    synchronized (lock) {
                        if (!current(u)) { haltOutput(); return; }
                    }
                    sink.play();
                    synchronized (lock) {
                        if (!current(u)) { haltOutput(); return; }
                        outputArmed = true;
                        playing = true;
                    }
                }
                while (offset < chunk.length) {
                    int n;
                    synchronized (lock) {
                        if (!current(u)) { haltOutput(); return; }
                        // PcmSink.write() is non-blocking by contract. Keep the
                        // current-generation check and the write in one
                        // critical section so stop() cannot retire u after the
                        // check but before stale PCM enters the sink.
                        n = sink.write(chunk, offset, Math.min(chunk.length - offset, 2048));
                        if (n < 0) { haltOutput(); failures++; finish(u, "PROVIDER_FAILED"); return; }
                        if (n > 0) { offset += n; written += n; lastProgress = System.currentTimeMillis(); }
                        // Under the lock so STARTED can never follow a stop() that retired u.
                        if (!u.started && written > 0) {
                            u.started = true; startedHistory.add(u.id);
                            while (startedHistory.size() > 512) startedHistory.remove(startedHistory.iterator().next());
                            listener.started(u.id);
                            if (!current(u)) { haltOutput(); return; }
                        }
                    }
                    if (n == 0) {
                        if (System.currentTimeMillis() - lastProgress > stallMs) { synchronized (lock) { if (current(u)) { haltOutput(); failures++; finish(u, "TIMEOUT"); } } return; }
                        Thread.sleep(10);
                    }
                }
                synchronized (lock) {
                    if (!current(u)) { haltOutput(); return; }
                    u.chunks.removeFirst(); u.bytes -= chunk.length * 2L; preparedBytes -= chunk.length * 2L;
                }
            }
            // Drain: wait for the device to report every written frame played (bounded).
            long deadline = System.currentTimeMillis() + written * 1000L / Math.max(1, synth.sampleRate()) + 1500;
            long lastPlayed = -1;
            boolean drained = written == 0;
            while (true) {
                synchronized (lock) { if (!current(u)) { haltOutput(); return; } }
                long played = sink.playedFrames() - base;
                if (played >= written) { drained = true; break; }
                if (System.currentTimeMillis() > deadline) break;
                if (played != lastPlayed) { lastPlayed = played; lastProgress = System.currentTimeMillis(); }
                else if (System.currentTimeMillis() - lastProgress > stallMs) break;
                Thread.sleep(15);
            }
            synchronized (lock) {
                if (!current(u)) { haltOutput(); return; }
                if (!drained) { haltOutput(); failures++; finish(u, "TIMEOUT"); return; }
                finish(u, written > 0 ? null : (u.failure != null ? u.failure : "PROVIDER_FAILED"));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Throwable t) {
            synchronized (lock) { if (current(u)) { haltOutput(); failures++; finish(u, "PROVIDER_FAILED"); } }
        }
    }

    /** Called by writer/control paths; a halt also invalidates the normal-finish armed state. */
    private void haltOutput() {
        sink.halt();
        outputArmed = false;
    }

    /** Called under lock: retire u and notify outside-visible terminal state exactly once. */
    private void finish(Utterance u, String failure) {
        Iterator<Utterance> it = utterances.iterator();
        while (it.hasNext()) if (it.next() == u) { drop(it, u); break; }
        final String id = u.id;
        lock.notifyAll();
        // Listener is invoked while holding lock only to keep ordering with stop(); host listeners
        // must only post to their own thread (never call back into the pipeline synchronously).
        if (failure == null) listener.finished(id); else listener.failed(id, failure);
    }

    /** Snapshot for tests: ids currently held. */
    List<String> ids() { synchronized (lock) { List<String> out = new ArrayList<>(); for (Utterance u : utterances) out.add(u.id); return out; } }
}
