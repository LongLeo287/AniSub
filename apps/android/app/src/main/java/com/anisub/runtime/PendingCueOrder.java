package com.anisub.runtime;

import java.util.ArrayDeque;

/** Stable media-time admission for the bounded pending speech queue. */
final class PendingCueOrder {
    private PendingCueOrder() { }

    interface Start<T> { long get(T item); }

    /** Inserts {@code item} before the first later cue; equal starts keep arrival order. */
    static <T> void insert(ArrayDeque<T> queue, T item, Start<? super T> start) {
        if (queue == null || item == null || start == null) throw new IllegalArgumentException("queue item start");
        long itemStart = start.get(item);
        T last = queue.peekLast();
        if (last == null || start.get(last) <= itemStart) {
            queue.addLast(item);
            return;
        }
        ArrayDeque<T> ordered = new ArrayDeque<>(queue.size() + 1);
        boolean inserted = false;
        for (T existing : queue) {
            if (!inserted && start.get(existing) > itemStart) {
                ordered.addLast(item);
                inserted = true;
            }
            ordered.addLast(existing);
        }
        if (!inserted) ordered.addLast(item);
        queue.clear();
        queue.addAll(ordered);
    }
}
