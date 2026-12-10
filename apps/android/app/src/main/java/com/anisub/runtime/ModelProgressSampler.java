package com.anisub.runtime;

/**
 * Testable worker/read/post lifecycle for bounded model-progress sampling.
 *
 * <p>The completion is admitted on the dispatcher thread, so invalidation that
 * happens before delivery cannot be bypassed by a provider worker finishing
 * early. Provider failures and worker/dispatcher rejection release only their
 * matching token and never retain payloads.</p>
 */
public final class ModelProgressSampler {
    public interface Worker { void execute(Runnable task); }
    /** Returns false when the target looper is already shutting down. */
    public interface Dispatcher { boolean post(Runnable task); }
    public interface Reader { long[] read(); }
    public interface Consumer { void accept(long[] progress); }

    private final ModelProgressGate gate = new ModelProgressGate();
    private final Worker worker;

    public ModelProgressSampler(Worker worker) {
        if (worker == null) throw new IllegalArgumentException("worker");
        this.worker = worker;
    }

    /** Returns false when a sample is already pending or worker admission fails. */
    public boolean sample(long generation, Reader reader, Dispatcher dispatcher, Consumer consumer) {
        if (reader == null || dispatcher == null || consumer == null) throw new IllegalArgumentException("ports");
        final long token = gate.tryStart(generation);
        if (token == 0) return false;
        try {
            worker.execute(() -> {
                final long[] progress;
                try { progress = reader.read(); }
                catch (RuntimeException ignored) { postRelease(generation, token, dispatcher); return; }
                try {
                    if (!dispatcher.post(() -> {
                        if (!gate.finish(generation, token) || progress == null || progress.length < 2) return;
                        consumer.accept(progress);
                    })) gate.finish(generation, token);
                } catch (RuntimeException ignored) { gate.finish(generation, token); }
            });
            return true;
        } catch (RuntimeException ignored) {
            gate.finish(generation, token);
            return false;
        }
    }

    public void invalidate() { gate.invalidate(); }

    private void postRelease(long generation, long token, Dispatcher dispatcher) {
        try { if (!dispatcher.post(() -> gate.finish(generation, token))) gate.finish(generation, token); }
        catch (RuntimeException ignored) { gate.finish(generation, token); }
    }
}
