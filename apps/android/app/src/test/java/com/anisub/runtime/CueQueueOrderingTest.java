package com.anisub.runtime;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Pending speech admission must be ordered by media time, not transport order. */
public class CueQueueOrderingTest {
    private static final class Cue {
        final String id;
        final long startMs;
        Cue(String id, long startMs) { this.id = id; this.startMs = startMs; }
    }

    private static List<String> ids(ArrayDeque<Cue> queue) {
        List<String> out = new ArrayList<>();
        for (Cue cue : queue) out.add(cue.id);
        return out;
    }

    @Test public void insertsByMediaStartAndPreservesEqualStartAdmissionOrder() {
        ArrayDeque<Cue> queue = new ArrayDeque<>();
        PendingCueOrder.Start<Cue> start = cue -> cue.startMs;

        PendingCueOrder.insert(queue, new Cue("late", 3000), start);
        PendingCueOrder.insert(queue, new Cue("same-a", 2000), start);
        PendingCueOrder.insert(queue, new Cue("same-b", 2000), start);
        PendingCueOrder.insert(queue, new Cue("early", 1000), start);

        assertEquals(java.util.Arrays.asList("early", "same-a", "same-b", "late"), ids(queue));
    }
}
