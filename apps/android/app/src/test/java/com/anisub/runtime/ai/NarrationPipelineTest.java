package com.anisub.runtime.ai;

import org.junit.After;
import org.junit.Test;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;

/** Cancel / obsolete-PCM guards, look-ahead bounds, splitting and failure paths. */
public class NarrationPipelineTest {
    static final int RATE = 16000;

    /** Synthesizer whose calls can be blocked; records concurrency and cancel observations. */
    static final class FakeSynth implements NarrationPipeline.Synthesizer {
        final List<String> texts = Collections.synchronizedList(new ArrayList<>());
        final List<Float> speeds = Collections.synchronizedList(new ArrayList<>());
        final AtomicInteger inFlight = new AtomicInteger(), maxInFlight = new AtomicInteger();
        volatile CountDownLatch gate; volatile CountDownLatch entered = new CountDownLatch(1);
        volatile boolean sawCancel; volatile float[] override; volatile boolean hang;
        volatile boolean returnNull;
        public int sampleRate() { return RATE; }
        public float[] synthesize(String text, float speed, NarrationPipeline.Cancel cancel) throws Exception {
            int n = inFlight.incrementAndGet(); maxInFlight.accumulateAndGet(n, Math::max);
            try {
                texts.add(text); speeds.add(speed); entered.countDown();
                CountDownLatch g = gate; if (g != null) g.await(5, TimeUnit.SECONDS);
                if (hang) Thread.sleep(60_000);
                if (cancel.cancelled()) sawCancel = true;
                if (returnNull) return null;
                if (override != null) return override;
                float[] pcm = new float[RATE / 10]; Arrays.fill(pcm, 0.25f); return pcm; // 100 ms per segment
            } finally { inFlight.decrementAndGet(); }
        }
    }

    /** Instant sink: written frames are immediately "played". Records play/write per reset epoch. */
    static final class FakeSink implements NarrationPipeline.PcmSink {
        final List<String> log = Collections.synchronizedList(new ArrayList<>());
        final List<Short> firstSamples = Collections.synchronizedList(new ArrayList<>());
        volatile long written; volatile boolean full, failOpen; volatile int halts;
        public void open(int sampleRate) { if (failOpen) throw new IllegalStateException("open"); log.add("open:" + sampleRate); }
        public void reset() { written = 0; log.add("reset"); }
        public void play() { log.add("play"); }
        public int write(short[] pcm, int offset, int length) {
            if (full) return 0;
            if (written == 0) firstSamples.add(pcm[offset]);
            written += length; log.add("write:" + length); return length;
        }
        public long playedFrames() { return written; }
        public void halt() { halts++; log.add("halt"); }
        public void release() { log.add("release"); }
        long writes() { synchronized (log) { return log.stream().filter(s -> s.startsWith("write")).count(); } }
        boolean played() { synchronized (log) { return log.contains("play"); } }
    }

    static final class StalledDrainSink implements NarrationPipeline.PcmSink {
        volatile long written;
        public void open(int sampleRate) { }
        public void reset() { written = 0; }
        public void play() { }
        public int write(short[] pcm, int offset, int length) { written += length; return length; }
        public long playedFrames() { return 0; }
        public void halt() { }
        public void release() { }
    }

    /** Blocks output arming so stop can win between the writer's checks and its first write. */
    static final class StopDuringArmSink implements NarrationPipeline.PcmSink {
        final CountDownLatch playEntered = new CountDownLatch(1);
        final CountDownLatch allowPlay = new CountDownLatch(1);
        volatile boolean halted;
        volatile int writes;
        public void open(int sampleRate) { }
        public void reset() { }
        public void play() {
            playEntered.countDown();
            try { allowPlay.await(5, TimeUnit.SECONDS); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
        public int write(short[] pcm, int offset, int length) {
            writes++;
            return length;
        }
        public long playedFrames() { return writes == 0 ? 0 : RATE / 10; }
        public void halt() { halted = true; }
        public void release() { allowPlay.countDown(); }
    }

    static final class Events implements NarrationPipeline.Listener {
        final BlockingQueue<String> q = new LinkedBlockingQueue<>();
        public void started(String id) { q.add("started:" + id); }
        public void finished(String id) { q.add("finished:" + id); }
        public void failed(String id, String code) { q.add("failed:" + id + ":" + code); }
        String next() throws InterruptedException { String s = q.poll(5, TimeUnit.SECONDS); assertNotNull("event expected", s); return s; }
        void none(long ms) throws InterruptedException { assertNull(q.poll(ms, TimeUnit.MILLISECONDS)); }
    }

    FakeSynth synth = new FakeSynth(); FakeSink sink = new FakeSink(); Events events = new Events();
    NarrationPipeline p;
    NarrationPipeline pipeline(long stallMs) { p = new NarrationPipeline(synth, sink, events, new RatePolicy(), stallMs); return p; }
    @After public void close() { if (p != null) p.release(); }

    @Test public void speakPlaysThenFinishesWithFadeIn() throws Exception {
        pipeline(2000);
        assertTrue(p.speak("a", "Xin chào.", 1f));
        assertEquals("started:a", events.next());
        assertEquals("finished:a", events.next());
        assertTrue(sink.played());
        assertEquals("fade-in starts from silence", 0, (short) sink.firstSamples.get(0));
        assertEquals(0, p.preparedCount()); assertEquals(0, p.preparedBytes());
    }

    @Test public void armsOutputBeforeFirstPcmWrite() throws Exception {
        pipeline(2000);
        assertTrue(p.speak("order", "Thứ tự output.", 1f));
        assertEquals("started:order", events.next());
        assertEquals("finished:order", events.next());
        int play = sink.log.indexOf("play");
        int write = -1;
        for (int i = 0; i < sink.log.size(); i++) {
            if (sink.log.get(i).startsWith("write")) { write = i; break; }
        }
        assertTrue("output must be armed before PCM is written", play >= 0 && write > play);
    }

    @Test public void normalCompletionKeepsOutputArmedUntilStop() throws Exception {
        pipeline(2000);
        assertTrue(p.speak("first", "Câu đầu.", 1f));
        assertEquals("started:first", events.next());
        assertEquals("finished:first", events.next());
        int haltsAfterFirst = sink.halts;
        assertTrue(p.speak("second", "Câu sau.", 1f));
        assertEquals("started:second", events.next());
        assertEquals("finished:second", events.next());
        assertEquals("normal completion must not restart output", haltsAfterFirst, sink.halts);
        p.stop();
        assertTrue("stop must halt the armed output", sink.halts > haltsAfterFirst);
    }

    @Test public void startedStateRemainsObservableAfterTerminalCallbackIsQueued() throws Exception {
        pipeline(2000);
        assertTrue(p.speak("race", "Câu kiểm tra.", 1f));
        assertEquals("started:race", events.next());
        assertTrue("provider start must survive a main-looper callback race", p.started("race"));
        assertEquals("finished:race", events.next());
        assertTrue("a completed utterance was audible before cancellation", p.started("race"));
        assertFalse(p.started("missing"));
    }

    @Test public void stopReportsProviderStartStateUnderTheSameControlOperation() throws Exception {
        pipeline(2000);
        assertTrue(p.speak("stop-race", "Dừng đúng lúc.", 1f));
        assertEquals("started:stop-race", events.next());
        assertTrue(p.stopAndReportStarted("stop-race"));
    }

    @Test public void startedHistoryDoesNotLeakWhenCueIdIsReusedAfterStop() throws Exception {
        pipeline(2000);
        assertTrue(p.speak("reuse", "Epoch cũ.", 1f));
        assertEquals("started:reuse", events.next());
        assertEquals("finished:reuse", events.next());
        p.stop();

        synth.entered = new CountDownLatch(1);
        synth.gate = new CountDownLatch(1);
        assertTrue(p.speak("reuse", "Epoch mới.", 1f));
        assertTrue("new synthesis must be observable before release", synth.entered.await(5, TimeUnit.SECONDS));
        assertFalse("a previous generation's start must not leak into a reused cue id", p.started("reuse"));

        p.stop();
        synth.gate.countDown();
        events.none(300);
    }

    @Test public void obsoletePcmNeverPlaysAfterStop() throws Exception {
        pipeline(2000);
        synth.gate = new CountDownLatch(1);
        p.speak("a", "Câu cũ sẽ bị hủy.", 1f);
        assertTrue(synth.entered.await(5, TimeUnit.SECONDS));
        p.stop();                 // seek/pause/episode change while native inference is running
        synth.gate.countDown();   // native call returns late with now-obsolete PCM
        events.none(400);
        assertEquals("no PCM from the retired utterance", 0, sink.writes());
        assertFalse(sink.played());
        assertTrue("cooperative cancel visible to the provider", synth.sawCancel);
        assertTrue(p.diagnostics().contains("discarded=1"));
        // A new utterance after the stop plays normally.
        synth.gate = null;
        p.speak("b", "Câu mới.", 1f);
        assertEquals("started:b", events.next());
        assertEquals("finished:b", events.next());
    }

    @Test public void stopDuringPlaybackHaltsWithoutTerminalEvent() throws Exception {
        pipeline(5000);
        sink.full = true; // device buffer full: writer keeps polling
        synth.override = new float[RATE]; // 1 s
        p.speak("a", "Một câu dài.", 1f);
        Thread.sleep(200);
        p.stop();
        events.none(300);
        assertTrue(sink.halts >= 1);
        assertEquals(0, p.preparedCount());
    }

    @Test public void stopBetweenOutputArmAndWriteCannotEmitStalePcm() throws Exception {
        StopDuringArmSink gated = new StopDuringArmSink();
        p = new NarrationPipeline(synth, gated, events, new RatePolicy(), 2000);
        assertTrue(p.speak("arm-race", "Dừng trước PCM.", 1f));
        assertTrue("writer must reach the output arm", gated.playEntered.await(5, TimeUnit.SECONDS));

        p.stop();
        gated.allowPlay.countDown();
        events.none(400);
        assertEquals("retired cue must not write after stop", 0, gated.writes);
    }

    @Test public void stopFromStartedCallbackCannotWriteAnotherPcmChunk() throws Exception {
        CountDownLatch callback = new CountDownLatch(1);
        NarrationPipeline.Listener reentrant = new NarrationPipeline.Listener() {
            public void started(String id) { p.stop(); callback.countDown(); }
            public void finished(String id) { }
            public void failed(String id, String code) { }
        };
        p = new NarrationPipeline(synth, sink, reentrant, new RatePolicy(), 2000);
        synth.override = new float[RATE]; // forces several sink.write calls
        assertTrue(p.speak("reentrant-stop", "Dừng ngay.", 1f));
        assertTrue("started callback must be delivered", callback.await(5, TimeUnit.SECONDS));
        Thread.sleep(100);
        assertEquals("retired utterance must not write a stale second chunk", 1, sink.writes());
        assertTrue("stop must halt the sink", sink.halts > 0);
    }

    @Test public void lookAheadIsBoundedAndSpeakKeepsReorderedPrefetches() throws Exception {
        pipeline(2000);
        synth.gate = new CountDownLatch(1);
        assertTrue(p.prefetch("a", "Một.", 1f));
        assertTrue(p.prefetch("b", "Hai.", 1f));
        assertTrue("third look-ahead accepted", p.prefetch("c", "Ba.", 1f));
        assertTrue("fourth look-ahead accepted", p.prefetch("d", "Bốn.", 1f));
        assertTrue("fifth look-ahead accepted", p.prefetch("e", "Năm.", 1f));
        assertTrue("sixth look-ahead accepted", p.prefetch("f", "Sáu.", 1f));
        assertTrue("seventh look-ahead accepted", p.prefetch("g", "Bảy.", 1f));
        assertTrue("eighth look-ahead accepted", p.prefetch("h", "Tám.", 1f));
        assertFalse("ninth look-ahead rejected", p.prefetch("i", "Chín.", 1f));
        assertFalse("duplicate id rejected", p.prefetch("a", "Một.", 1f));
        assertEquals(Arrays.asList("a", "b", "c", "d", "e", "f", "g", "h"), p.ids());
        assertTrue(p.speak("b", "Hai.", 1f)); // host moved past a, but a remains bounded until retainOnly
        assertEquals(Arrays.asList("a", "b", "c", "d", "e", "f", "g", "h"), p.ids());
        synth.gate.countDown();
        assertEquals("started:b", events.next());
        assertEquals("finished:b", events.next());
        assertEquals("one inference worker", 1, synth.maxInFlight.get());
    }

    @Test public void speakDoesNotReusePrefetchWhenCueTextChanges() throws Exception {
        pipeline(2000);
        synth.gate = new CountDownLatch(1);
        assertTrue(p.prefetch("same-id", "Nội dung cũ.", 1f));
        assertTrue("prefetch must reach the synthesizer before replacement", synth.entered.await(5, TimeUnit.SECONDS));

        assertTrue("same cue id with new text must be accepted as a new synthesis request",
                p.speak("same-id", "Nội dung mới.", 1f));
        synth.gate.countDown();
        assertEquals("started:same-id", events.next());
        assertEquals("finished:same-id", events.next());
        assertTrue("new text must be synthesized instead of reusing stale PCM",
                synth.texts.contains("Nội dung mới."));
        assertTrue("the retired prefetch result must be discarded",
                p.diagnostics().contains("discarded=1"));
    }

    @Test public void speakDoesNotReusePrefetchWhenSpeedChanges() throws Exception {
        pipeline(2000);
        synth.gate = new CountDownLatch(1);
        assertTrue(p.prefetch("same-speed", "Cùng nội dung.", 1f));
        assertTrue(synth.entered.await(5, TimeUnit.SECONDS));

        assertTrue(p.speak("same-speed", "Cùng nội dung.", 1.25f));
        synth.gate.countDown();
        assertEquals("started:same-speed", events.next());
        assertEquals("finished:same-speed", events.next());
        assertTrue("new speed must be passed to synthesis instead of reusing stale PCM",
                synth.speeds.contains(1.25f));
    }

    @Test public void retainOnlyDropsPrefetchesNoLongerQueued() {
        pipeline(2000);
        synth.gate = new CountDownLatch(1);
        p.prefetch("a", "Một.", 1f); p.prefetch("b", "Hai.", 1f);
        p.retainOnly(new HashSet<>(Collections.singletonList("b")));
        assertEquals(Collections.singletonList("b"), p.ids());
        synth.gate.countDown();
    }

    @Test public void longCueIsSynthesizedInOrderedSegments() throws Exception {
        pipeline(2000);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 12; i++) b.append("Đây là câu số ").append(i).append(" của một lời thoại rất dài. ");
        String text = b.toString();
        p.speak("long", text, 1f);
        assertEquals("started:long", events.next());
        assertEquals("finished:long", events.next());
        StringBuilder joined = new StringBuilder(); for (String t : synth.texts) joined.append(t);
        assertEquals(text, joined.toString());
        assertTrue(synth.texts.size() > 1);
    }

    @Test public void invalidPcmFailsVisibly() throws Exception {
        pipeline(2000);
        synth.override = new float[]{0f, Float.NaN};
        p.speak("nan", "Lỗi.", 1f);
        assertEquals("failed:nan:PROVIDER_FAILED", events.next());
        synth.override = new float[RATE * (NarrationPipeline.MAX_WAVE_SECONDS + 1)];
        p.speak("long", "Quá dài.", 1f);
        assertEquals("failed:long:BACKPRESSURE", events.next());
        assertFalse(sink.played());
    }

    @Test public void prefetchedFailureRemainsQueryableWithoutStartingAudio() throws Exception {
        pipeline(2000);
        synth.override = new float[]{0f, Float.NaN};
        assertTrue(p.prefetch("prefetch-fail", "Lỗi chuẩn bị.", 1f));
        long deadline = System.currentTimeMillis() + 5_000;
        while (p.failure("prefetch-fail") == null && System.currentTimeMillis() < deadline) Thread.sleep(20);
        assertEquals("PROVIDER_FAILED", p.failure("prefetch-fail"));
        assertFalse(sink.played());
    }

    @Test public void emptySynthResultBecomesAQueryableProviderFailure() throws Exception {
        pipeline(2000);
        synth.override = new float[0];
        assertTrue(p.prefetch("prefetch-empty", "Không có PCM.", 1f));
        long deadline = System.currentTimeMillis() + 5_000;
        while (p.failure("prefetch-empty") == null && System.currentTimeMillis() < deadline) Thread.sleep(20);
        assertEquals("PROVIDER_FAILED", p.failure("prefetch-empty"));
        assertFalse(sink.played());
    }

    @Test public void nullSynthResultFailsCueWithoutSkippingLaterSegments() throws Exception {
        pipeline(2000);
        synth.returnNull = true;
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 12; i++) text.append("Đây là segment ").append(i).append(" của lời thoại dài. ");
        assertTrue(p.speak("null-pcm", text.toString(), 1f));
        assertEquals("failed:null-pcm:PROVIDER_FAILED", events.next());
        assertEquals("null PCM must fail at the first segment", 1, synth.texts.size());
        assertFalse("null PCM must never start audio", sink.played());
    }

    @Test public void stuckNativeCallTimesOut() throws Exception {
        pipeline(300);
        synth.hang = true;
        p.speak("stuck", "Treo.", 1f);
        assertEquals("failed:stuck:TIMEOUT", events.next());
    }

    @Test public void stalledDrainDoesNotReportFinishedBeforeAllPcmPlayed() throws Exception {
        StalledDrainSink stalled = new StalledDrainSink();
        p = new NarrationPipeline(synth, stalled, events, new RatePolicy(), 100);
        assertTrue(p.speak("stalled", "Âm thanh chưa phát hết.", 1f));
        assertEquals("started:stalled", events.next());
        assertEquals("failed:stalled:TIMEOUT", events.next());
        events.none(150);
        assertTrue("the sink accepted PCM that was never reported played", stalled.written > 0);
    }

    @Test public void emptyTextIsRejectedWithoutKillingTheWorker() throws Exception {
        pipeline(2000);
        assertFalse(p.speak("e", "", 1f));
        assertFalse(p.prefetch("e", "", 1f));
        assertTrue(p.speak("ok", "Vẫn chạy.", 1f));
        assertEquals("started:ok", events.next());
        assertEquals("finished:ok", events.next());
    }

    @Test public void nullOrEmptyIdsAreRejectedWithoutPoisoningTheWorker() throws Exception {
        pipeline(2000);
        assertFalse(p.speak(null, "Không có mã.", 1f));
        assertFalse(p.prefetch(null, "Không có mã.", 1f));
        assertFalse(p.speak("", "Mã rỗng.", 1f));
        assertFalse(p.prefetch("", "Mã rỗng.", 1f));
        assertTrue(p.speak("valid-id", "Vẫn đọc được.", 1f));
        assertEquals("started:valid-id", events.next());
        assertEquals("finished:valid-id", events.next());
    }

    @Test public void outputCanBeWarmedBeforeFirstSpeech() throws Exception {
        pipeline(2000);
        assertTrue("output warm-up must open the sink before speak", p.prepareOutput());
        assertEquals("open:16000", sink.log.get(0));
        assertTrue("warm-up is idempotent", p.prepareOutput());
        assertEquals(1, sink.log.stream().filter(s -> s.startsWith("open:")).count());
        assertFalse("warm-up must not start audio", sink.played());
        assertEquals(0, sink.writes());
        assertTrue(p.speak("warm", "Câu đầu.", 1f));
        assertEquals("started:warm", events.next());
        assertEquals("finished:warm", events.next());
    }

    @Test public void outputWarmupFailureIsBoundedAndReleasesTheSink() {
        pipeline(2000);
        sink.failOpen = true;
        assertFalse("failed output open must not publish readiness", p.prepareOutput());
        p.release();
        assertTrue("writer owns final sink release", sink.log.contains("release"));
    }

    @Test public void pcmConversionClipsAndFades() {
        short[] pcm = NarrationPipeline.toPcm(new float[]{2f, -2f, 0.5f, 4f}, 2);
        assertEquals(0, pcm[0]);                // fade-in frame 0 starts from silence
        assertEquals(-32767, pcm[1]);           // half gain: -2 * 0.5 = -1.0 full scale
        assertEquals(16384, pcm[2]);
        assertEquals(32767, pcm[3]);            // clipped
    }
}
