package com.anisub.runtime.translate;

import org.junit.Test;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;
import static org.junit.Assert.*;

/** Lookahead scheduler with a fake asynchronous translator (no ML Kit, no Android). */
public class TranslationSchedulerTest {
    /** Records requests; answers only when the test says so (like ML Kit on its own thread). */
    static final class FakeTranslator implements TranslationScheduler.Translator {
        final List<String> requests = new ArrayList<>();
        final ArrayDeque<Object[]> pending = new ArrayDeque<>();
        int concurrent, maxConcurrent;
        String failWith;
        @Override public void translate(String text, String from, String to, TranslationScheduler.Callback done) {
            requests.add(from + ">" + to + ":" + text);
            concurrent++; maxConcurrent = Math.max(maxConcurrent, concurrent);
            pending.add(new Object[]{text, done});
        }
        /** Completes the oldest request. */
        boolean answer() {
            Object[] p = pending.poll();
            if (p == null) return false;
            concurrent--;
            if (failWith != null) ((TranslationScheduler.Callback) p[1]).done(null, failWith);
            else ((TranslationScheduler.Callback) p[1]).done("VI(" + p[0] + ")", null);
            return true;
        }
        void answerAll() { while (answer()) { } }
    }

    final FakeTranslator fake = new FakeTranslator();
    final List<String> events = new ArrayList<>();
    /** Direct delivery: the test thread plays the service's main looper. */
    final TranslationScheduler s = new TranslationScheduler(fake, Runnable::run, new TranslationScheduler.Listener() {
        public void translated(String cueId) { events.add("ok:" + cueId); }
        public void failed(String cueId, String code) { events.add("fail:" + cueId + ":" + code); }
    });

    static List<CueTimeline.Entry> window(CueTimeline t, long from, long to) { return t.window(from, to, 64); }

    @Test public void urgentFirstThenEarliestStartOneAtATime() {
        s.reset("en", "vi");
        s.want("late", "Later line", 50_000, false);
        s.want("early", "Early line", 10_000, false);
        assertEquals(1, fake.requests.size()); // first registered goes out at once
        s.want("now", "Now line", 3_000, true);
        fake.answer(); // "late" done
        fake.answer(); // next must be the urgent one
        fake.answer();
        assertEquals("en>vi:Later line", fake.requests.get(0));
        assertEquals("en>vi:Now line", fake.requests.get(1));
        assertEquals("en>vi:Early line", fake.requests.get(2));
        assertEquals(1, fake.maxConcurrent);
        assertEquals("VI(Now line)", s.result("now"));
        assertNull(s.error("now"));
    }

    @Test public void lookaheadTranslatesTheNextNinetySecondsBeforeTheirStart() {
        CueTimeline t = new CueTimeline();
        for (int i = 0; i < 100; i++) t.add("c" + i, "Line " + i, "en", 2_000L * i, 2_000L * i + 1500);
        s.reset("en", "vi");
        // At media 0 the window is [0, 90 s]: cues 0..45.
        s.lookahead(window(t, 0, TranslationScheduler.LOOKAHEAD_MS), TextCleaner::clean);
        fake.answerAll();
        for (int i = 0; i <= 45; i++) assertEquals("VI(Line " + i + ")", s.result("c" + i));
        assertNull("beyond the window: not yet", s.result("c46"));
        assertFalse(s.known("c46"));
        // Playback moves on; the window slides and the next cues are ready long before their start.
        s.lookahead(window(t, 30_000, 30_000 + TranslationScheduler.LOOKAHEAD_MS), TextCleaner::clean);
        fake.answerAll();
        for (int i = 46; i <= 60; i++) assertNotNull("c" + i, s.result("c" + i));
        assertEquals(61, fake.requests.size());
    }

    @Test public void sameLineInTheSamePairIsTranslatedOnce() {
        s.reset("en", "vi");
        s.want("a", "Yes.", 1000, false);
        fake.answerAll();
        s.want("b", "Yes.", 5000, false);
        assertEquals("cache hit answers at once", "VI(Yes.)", s.result("b"));
        assertEquals(1, fake.requests.size());
        assertTrue(s.diagnostics().contains("cacheHits=1"));
    }

    @Test public void emptyCueNeedsNoTranslation() {
        s.reset("en", "vi");
        s.want("e", "", 0, true);
        assertEquals("", s.result("e"));
        assertTrue(fake.requests.isEmpty());
    }

    @Test public void resetDiscardsLateResultsOfTheOldSession() {
        s.reset("en", "vi");
        s.want("x", "Old line", 0, true);
        s.reset("en", "vi"); // new session
        fake.answer(); // the old result arrives late
        assertNull(s.result("x"));
        assertFalse(s.known("x"));
        assertEquals(0, s.running());
        s.want("y", "New line", 0, true);
        assertEquals(2, fake.requests.size());
    }

    @Test public void retiredProviderAttemptsStayBoundedAcrossGenerationResets() {
        s.reset("en", "vi");
        s.want("c0", "Old line 0", 0, true);
        for (int i = 1; i <= TranslationScheduler.MAX_RETIRED_REQUESTS + 1; i++) {
            s.reset("en", "vi");
            s.want("c" + i, "Old line " + i, i, true);
        }
        assertEquals("stale provider calls must have an explicit bound",
                TranslationScheduler.MAX_RETIRED_REQUESTS, fake.requests.size());
        assertEquals(TranslationScheduler.E_BACKPRESSURE, s.error("c" + (TranslationScheduler.MAX_RETIRED_REQUESTS + 1)));
        assertEquals("no more than the retired-attempt cap may remain in flight",
                TranslationScheduler.MAX_RETIRED_REQUESTS, fake.maxConcurrent);
    }

    @Test public void sourceRebaseToTargetCannotReuseOldTranslation() {
        s.reset("en", "vi");
        s.want("same", "Hello", 0, true);
        fake.answer();
        assertEquals("VI(Hello)", s.result("same"));

        // A corrected detector result says the subtitle is already Vietnamese.
        // The previous en -> vi result must not survive that source epoch.
        s.setSource("vi");

        assertFalse(s.active());
        assertNull("old translation must be invalidated", s.result("same"));
        assertNull(s.error("same"));
        assertEquals("the cue remains bounded and addressable", 1, s.size());
    }

    @Test public void sourceRebaseKeepsEmptyCueImmediatelyComplete() {
        s.reset("en", "vi");
        s.want("empty", "", 0, true);

        s.setSource("vi");

        assertEquals("", s.result("empty"));
        assertNull(s.error("empty"));
        assertTrue(fake.requests.isEmpty());
    }

    @Test public void modelMissingFailsEveryPendingCueAtOnce() {
        s.reset("ja", "vi");
        for (int i = 0; i < 5; i++) s.want("c" + i, "line " + i, i * 1000, false);
        fake.failWith = TranslationScheduler.E_MODEL_MISSING;
        fake.answer();
        for (int i = 0; i < 5; i++) assertEquals(TranslationScheduler.E_MODEL_MISSING, s.error("c" + i));
        assertEquals("no retry storm", 1, fake.requests.size());
        assertEquals(TranslationScheduler.E_MODEL_MISSING, s.fatalError());
        s.want("later", "x", 9000, true);
        assertEquals(TranslationScheduler.E_MODEL_MISSING, s.error("later"));
    }

    @Test public void transientFailureRetriesOnceAndCanRecover() {
        s.reset("en", "vi");
        s.want("a", "A", 0, false); s.want("b", "B", 1, false);
        fake.failWith = TranslationScheduler.E_FAILED; fake.answer();
        assertEquals("retry starts without publishing a terminal failure", 2, fake.requests.size());
        assertTrue(events.isEmpty());
        fake.failWith = null; fake.answerAll();
        assertEquals("VI(A)", s.result("a"));
        assertNull(s.error("a"));
        assertEquals("VI(B)", s.result("b"));
        assertEquals(java.util.Arrays.asList("ok:a", "ok:b"), events);
        assertEquals(3, fake.requests.size());
        assertNull(s.fatalError());
    }

    @Test public void undeterminedSourceWaitsForDetection() {
        s.reset(LanguageTags.UND, "vi");
        assertTrue(s.waitingForSource());
        assertFalse(s.active());
        s.want("a", "Hello there", 0, true);
        assertTrue("nothing is translated before the language is known", fake.requests.isEmpty());
        s.setSource("en");
        assertTrue(s.active());
        assertEquals("en>vi:Hello there", fake.requests.get(0));
    }

    @Test public void twoTransientFailuresAreTerminalAndWantDoesNotRetryAgain() {
        s.reset("en", "vi");
        s.want("a", "A", 0, true);
        fake.failWith = TranslationScheduler.E_FAILED;
        fake.answerAll();
        s.want("a", "A", 0, true);
        assertEquals(2, fake.requests.size());
        assertEquals(TranslationScheduler.E_FAILED, s.error("a"));
        assertEquals(java.util.Arrays.asList("fail:a:" + TranslationScheduler.E_FAILED), events);
        assertEquals(0, s.running());
        assertEquals(0, s.pending());
    }

    @Test public void unavailableFailsPendingWithoutRetry() {
        s.reset("en", "vi");
        s.want("a", "A", 0, true);
        s.want("b", "B", 1, false);
        fake.failWith = TranslationScheduler.E_UNAVAILABLE;
        fake.answerAll();
        assertEquals(1, fake.requests.size());
        assertEquals(TranslationScheduler.E_UNAVAILABLE, s.error("a"));
        assertEquals(TranslationScheduler.E_UNAVAILABLE, s.error("b"));
        assertEquals(2, events.size());
    }

    @Test public void retiredAttemptCannotCompleteOrCancelRetry() {
        FakeDelay delay = new FakeDelay();
        TranslationScheduler t = timedScheduler(delay);
        t.reset("en", "vi");
        t.want("a", "A", 0, true);
        TranslationScheduler.Callback old = (TranslationScheduler.Callback) fake.pending.peek()[1];
        fake.failWith = TranslationScheduler.E_FAILED;
        fake.answer();
        old.done("obsolete", null);
        old.done(null, TranslationScheduler.E_UNAVAILABLE);
        assertEquals(1, t.running());
        assertEquals(1, delay.active());
        assertNull(t.result("a"));
        assertNull(t.fatalError());
        assertTrue(events.isEmpty());
        fake.failWith = null;
        fake.answer();
        old.done(null, TranslationScheduler.E_FAILED);
        assertEquals("VI(A)", t.result("a"));
        assertEquals(java.util.Arrays.asList("ok:a"), events);
        assertEquals(0, delay.active());
        assertEquals(0, t.running());
    }

    @Test public void sourceRebaseRestoresRetryBudgetButRejectsOldAttempt() {
        s.reset("en", "vi");
        s.want("a", "A", 0, true);
        fake.failWith = TranslationScheduler.E_FAILED;
        fake.answer();
        s.setSource("fr");
        fake.answer(); // old generation retry must not start another attempt
        assertEquals(3, fake.requests.size());
        fake.answer(); // first failure in the new generation
        assertEquals(4, fake.requests.size());
        fake.failWith = null;
        fake.answerAll();
        assertEquals("VI(A)", s.result("a"));
        assertEquals(java.util.Arrays.asList("ok:a"), events);
    }

    @Test public void forgettingRetryRejectsDuplicateCallbacksAndDoesNotRestartIt() {
        s.reset("en", "vi");
        s.want("a", "A", 0, true);
        fake.failWith = TranslationScheduler.E_FAILED;
        fake.answer();
        TranslationScheduler.Callback retry = (TranslationScheduler.Callback) fake.pending.peek()[1];
        s.forget("a");
        fake.answer();
        retry.done(null, TranslationScheduler.E_FAILED);
        assertEquals(2, fake.requests.size());
        assertEquals(0, s.running());
        assertFalse(s.known("a"));
        assertTrue(events.isEmpty());
    }

    @Test public void forgettingRetiredCueLetsTheNextCueProceedAfterLateFailure() {
        s.reset("en", "vi");
        s.want("expired", "Expired line", 0, false);
        s.want("live", "Live line", 1, false);
        assertEquals(1, fake.requests.size());

        s.forget("expired");
        fake.failWith = TranslationScheduler.E_FAILED;
        fake.answer();

        assertEquals("the retired cue must not consume a retry", 2, fake.requests.size());
        assertEquals("en>vi:Live line", fake.requests.get(1));
        assertFalse(s.known("expired"));
        assertEquals(1, s.running());
    }

    @Test public void clearingRetryCancelsTimerAndRejectsLateFailure() {
        FakeDelay delay = new FakeDelay();
        TranslationScheduler t = timedScheduler(delay);
        t.reset("en", "vi");
        t.want("a", "A", 0, true);
        fake.failWith = TranslationScheduler.E_FAILED;
        fake.answer();
        t.clear();
        fake.answerAll();
        delay.advance(TranslationScheduler.TIMEOUT_MS * 2);
        assertEquals(2, fake.requests.size());
        assertEquals(0, t.running());
        assertEquals(0, delay.active());
        assertTrue(events.isEmpty());
    }

    @Test public void sameLanguageIsNotActive() {
        s.reset("vi", "vi");
        assertFalse(s.active());
        s.want("a", "Xin chào", 0, true);
        assertTrue(fake.requests.isEmpty());
    }

    @Test public void itemsAndCacheAreBounded() {
        s.reset("en", "vi");
        for (int i = 0; i < TranslationScheduler.MAX_ITEMS + 200; i++) { s.want("c" + i, "Line number " + i, i * 100L, false); fake.answerAll(); }
        assertTrue(s.size() <= TranslationScheduler.MAX_ITEMS);
        assertTrue(s.cacheSize() <= TranslationScheduler.CACHE_ENTRIES);
        // The newest cues are the ones kept.
        assertNotNull(s.result("c" + (TranslationScheduler.MAX_ITEMS + 199)));
        assertFalse(s.known("c0"));
    }

    @Test public void urgentAdmissionRejectsOverflowWithoutGrowingTheQueue() {
        s.reset("en", "vi");
        s.want("running", "Running line", 0, true);
        for (int i = 1; i < TranslationScheduler.MAX_ITEMS; i++)
            s.want("urgent" + i, "Urgent line " + i, i, true);
        assertEquals(TranslationScheduler.MAX_ITEMS, s.size());

        s.want("overflow", "Overflow line", TranslationScheduler.MAX_ITEMS, true);

        assertEquals(TranslationScheduler.MAX_ITEMS, s.size());
        assertFalse(s.known("overflow"));
        assertTrue(events.contains("fail:overflow:BACKPRESSURE"));
        assertEquals("the stalled provider must remain the only in-flight request", 1, fake.requests.size());
    }

    @Test public void forgottenCueResultIsIgnored() {
        s.reset("en", "vi");
        s.want("a", "A", 0, true);
        s.forget("a");
        fake.answer();
        assertFalse(s.known("a"));
        assertEquals(0, s.running());
    }

    @Test public void clearedSchedulerDoesNothing() {
        s.clear();
        s.want("a", "A", 0, true);
        assertTrue(fake.requests.isEmpty());
        assertFalse(s.known("a"));
    }

    /** Fake timer: the test fires due tasks by advancing time. */
    static final class FakeDelay implements TranslationScheduler.Delay {
        final List<long[]> at = new ArrayList<>(); final List<Runnable> tasks = new ArrayList<>(); long now; int cancelled;
        public Runnable schedule(Runnable task, long delayMs) {
            final int i = tasks.size(); tasks.add(task); at.add(new long[]{now + delayMs});
            return () -> { if (tasks.get(i) != null) { tasks.set(i, null); cancelled++; } };
        }
        void advance(long ms) {
            now += ms;
            for (int i = 0; i < tasks.size(); i++) if (tasks.get(i) != null && at.get(i)[0] <= now) { Runnable r = tasks.get(i); tasks.set(i, null); r.run(); }
        }
        int active() {
            int count = 0;
            for (Runnable task : tasks) if (task != null) count++;
            return count;
        }
    }

    private TranslationScheduler timedScheduler(FakeDelay delay) {
        return new TranslationScheduler(fake, Runnable::run, delay, new TranslationScheduler.Listener() {
            public void translated(String cueId) { events.add("ok:" + cueId); }
            public void failed(String cueId, String code) { events.add("fail:" + cueId + ":" + code); }
        });
    }

    @Test public void resetAndSourceRebaseCancelObsoleteTimeouts() {
        FakeDelay delay = new FakeDelay();
        TranslationScheduler t = new TranslationScheduler(fake, Runnable::run, delay, new TranslationScheduler.Listener() {
            public void translated(String cueId) { }
            public void failed(String cueId, String code) { }
        });
        t.reset("en", "vi");
        t.want("old", "Old line", 0, true);
        assertEquals(1, delay.active());
        t.reset("en", "vi");
        assertEquals("reset cancels the old generation timer", 0, delay.active());

        t.reset(LanguageTags.UND, "vi");
        t.want("detected", "Detected line", 0, true);
        t.setSource("en");
        assertEquals(1, delay.active());
        t.setSource("fr");
        assertEquals("source rebase cancels the old timer before starting the new generation", 2, delay.cancelled);
        assertEquals("the new generation may have its own timer", 1, delay.active());
    }

    @Test public void forgottenRunningCueStillHasItsTimeoutCancelled() {
        FakeDelay delay = new FakeDelay();
        TranslationScheduler t = new TranslationScheduler(fake, Runnable::run, delay, new TranslationScheduler.Listener() {
            public void translated(String cueId) { }
            public void failed(String cueId, String code) { }
        });
        t.reset("en", "vi");
        t.want("forgotten", "Forgotten line", 0, true);
        t.forget("forgotten");
        t.reset("en", "vi");
        assertEquals("reset cancels a forgotten running cue timer", 0, delay.active());

        t.reset(LanguageTags.UND, "vi");
        t.want("rebased", "Rebased line", 0, true);
        t.setSource("en");
        t.forget("rebased");
        t.setSource("fr");
        assertEquals("source rebase cancels a forgotten running cue timer", 0, delay.active());
    }

    @Test public void lateCallbackFromOldGenerationCannotDropNewTimerHandle() {
        FakeDelay delay = new FakeDelay();
        TranslationScheduler t = new TranslationScheduler(fake, Runnable::run, delay, new TranslationScheduler.Listener() {
            public void translated(String cueId) { }
            public void failed(String cueId, String code) { }
        });
        t.reset(LanguageTags.UND, "vi");
        t.want("same", "Same item", 0, true);
        t.setSource("en");
        t.setSource("fr"); // reuses the Item, but starts a new generation and timeout
        assertEquals(2, fake.requests.size());
        fake.answer(); // the first generation's provider callback arrives late
        t.reset("fr", "vi");
        assertEquals("old callback cannot orphan the current timeout", 0, delay.active());
    }

    @Test public void aTranslationThatNeverAnswersTimesOutAndTheNextOneRuns() {
        FakeDelay delay = new FakeDelay();
        TranslationScheduler t = new TranslationScheduler(fake, Runnable::run, delay, new TranslationScheduler.Listener() {
            public void translated(String cueId) { events.add("ok:" + cueId); }
            public void failed(String cueId, String code) { events.add("fail:" + cueId + ":" + code); }
        });
        t.reset("en", "vi");
        t.want("stuck", "Stuck line", 0, true);
        t.want("next", "Next line", 1000, false);
        assertEquals(1, fake.requests.size());
        delay.advance(TranslationScheduler.TIMEOUT_MS - 1);
        assertNull(t.error("stuck"));
        delay.advance(1);
        assertNull("first timeout starts one retry", t.error("stuck"));
        assertTrue(events.isEmpty());
        assertEquals(2, fake.requests.size());
        fake.answer(); // first attempt arrives while its retry is running
        assertNull(t.result("stuck"));
        assertEquals(1, t.running());
        delay.advance(TranslationScheduler.TIMEOUT_MS);
        assertEquals(TranslationScheduler.E_FAILED, t.error("stuck"));
        assertNull("a timeout is not fatal for the pair", t.fatalError());
        assertEquals("the next cue follows the bounded retry", 3, fake.requests.size());
        fake.answer(); // the retry arrives late: ignored
        assertNull(t.result("stuck"));
        assertEquals(TranslationScheduler.E_FAILED, t.error("stuck"));
        fake.answer(); // "next"
        assertEquals("VI(Next line)", t.result("next"));
        delay.advance(TranslationScheduler.TIMEOUT_MS); // its timer was cancelled on success
        assertEquals("VI(Next line)", t.result("next"));
        assertEquals(0, t.running());
    }

    @Test public void rejectedDeliveryDoesNotLeaveTranslationRunning() {
        TranslationScheduler t = new TranslationScheduler(fake, command -> {
            throw new RejectedExecutionException("closed delivery lane");
        }, new TranslationScheduler.Listener() {
            public void translated(String cueId) { events.add("ok:" + cueId); }
            public void failed(String cueId, String code) { events.add("fail:" + cueId + ":" + code); }
        });
        t.reset("en", "vi");
        t.want("rejected", "A line", 0, true);
        fake.answerAll();
        assertEquals("closed delivery is terminal", TranslationScheduler.E_FAILED, t.error("rejected"));
        assertEquals("delivery rejection must not leak an in-flight request", 0, t.running());
        assertEquals("delivery rejection must not retry from a provider callback", 1, fake.requests.size());
        assertTrue("the closed lane cannot safely receive a listener callback", events.isEmpty());
    }

    @Test public void rejectedTimeoutLaneDoesNotEscapeWithRunningRequest() {
        TranslationScheduler t = new TranslationScheduler(fake, Runnable::run, (task, delayMs) -> {
            throw new RejectedExecutionException("closed timeout lane");
        }, new TranslationScheduler.Listener() {
            public void translated(String cueId) { events.add("ok:" + cueId); }
            public void failed(String cueId, String code) { events.add("fail:" + cueId + ":" + code); }
        });
        t.reset("en", "vi");
        t.want("timeout-lane", "A line", 0, true);
        assertEquals("timeout-lane rejection is terminal", TranslationScheduler.E_FAILED, t.error("timeout-lane"));
        assertEquals("timeout-lane rejection must not leak an in-flight request", 0, t.running());
        assertEquals("provider work must not start without a timeout control lane", 0, fake.requests.size());
        assertTrue("the closed lane cannot safely receive a listener callback", events.isEmpty());
    }
}
