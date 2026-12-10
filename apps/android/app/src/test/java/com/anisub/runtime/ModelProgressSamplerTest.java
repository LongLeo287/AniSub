package com.anisub.runtime;

import org.junit.Test;
import java.util.ArrayDeque;
import java.util.Queue;
import static org.junit.Assert.*;

/** Behavioral lifecycle tests for asynchronous model-progress sampling. */
public class ModelProgressSamplerTest {
    static final class FakeWorker implements ModelProgressSampler.Worker {
        final Queue<Runnable> tasks = new ArrayDeque<>();
        boolean reject;
        public void execute(Runnable task) {
            if (reject) throw new IllegalStateException("rejected");
            tasks.add(task);
        }
        void runNext() { assertFalse(tasks.isEmpty()); tasks.remove().run(); }
    }

    static final class FakeDispatcher implements ModelProgressSampler.Dispatcher {
        final Queue<Runnable> tasks = new ArrayDeque<>();
        boolean accept = true;
        public boolean post(Runnable task) { if (!accept) return false; tasks.add(task); return true; }
        void runNext() { assertFalse(tasks.isEmpty()); tasks.remove().run(); }
    }

    @Test public void oneReadAtATimeAndCompletionReleasesIt() {
        FakeWorker worker = new FakeWorker(); FakeDispatcher dispatcher = new FakeDispatcher();
        ModelProgressSampler sampler = new ModelProgressSampler(worker);
        int[] delivered = {0};

        assertTrue(sampler.sample(3, () -> new long[]{4, 8}, dispatcher, progress -> delivered[0] = (int) progress[0]));
        assertFalse(sampler.sample(3, () -> new long[]{9, 9}, dispatcher, progress -> delivered[0] = 9));
        worker.runNext();
        assertEquals(0, delivered[0]);
        dispatcher.runNext();
        assertEquals(4, delivered[0]);
        assertTrue(sampler.sample(3, () -> new long[]{7, 8}, dispatcher, progress -> delivered[0] = (int) progress[0]));
    }

    @Test public void providerExceptionAndWorkerRejectionReleaseAdmission() {
        FakeWorker worker = new FakeWorker(); FakeDispatcher dispatcher = new FakeDispatcher();
        ModelProgressSampler sampler = new ModelProgressSampler(worker);

        assertTrue(sampler.sample(1, () -> { throw new IllegalStateException("provider"); }, dispatcher, progress -> fail("no result")));
        worker.runNext(); dispatcher.runNext();
        assertTrue(sampler.sample(1, () -> new long[]{1, 1}, dispatcher, progress -> { }));
        worker.runNext(); dispatcher.runNext();
        worker.reject = true;
        assertFalse(sampler.sample(1, () -> new long[]{2, 2}, dispatcher, progress -> { }));
        worker.reject = false;
        assertTrue(sampler.sample(1, () -> new long[]{3, 3}, dispatcher, progress -> { }));
    }

    @Test public void dispatcherRejectionReleasesAdmission() {
        FakeWorker worker = new FakeWorker(); FakeDispatcher dispatcher = new FakeDispatcher();
        ModelProgressSampler sampler = new ModelProgressSampler(worker);
        dispatcher.accept = false;

        assertTrue(sampler.sample(1, () -> new long[]{1, 1}, dispatcher, progress -> fail("no result")));
        worker.runNext();
        dispatcher.accept = true;
        assertTrue(sampler.sample(1, () -> new long[]{2, 2}, dispatcher, progress -> { }));
    }

    @Test public void invalidationDropsLateCompletionWithoutClearingNewerSlot() {
        FakeWorker worker = new FakeWorker(); FakeDispatcher dispatcher = new FakeDispatcher();
        ModelProgressSampler sampler = new ModelProgressSampler(worker);
        int[] delivered = {0};

        assertTrue(sampler.sample(1, () -> new long[]{1, 1}, dispatcher, progress -> delivered[0]++));
        worker.runNext();
        sampler.invalidate();
        assertTrue(sampler.sample(2, () -> new long[]{2, 2}, dispatcher, progress -> delivered[0] += 10));
        dispatcher.runNext(); // old completion; must be ignored
        assertEquals(0, delivered[0]);
        worker.runNext(); dispatcher.runNext();
        assertEquals(10, delivered[0]);
    }
}
