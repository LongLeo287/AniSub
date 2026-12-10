package com.anisub.runtime;

import org.junit.Test;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Plain CUES is a visible snapshot; timeline batches must not retire active work. */
public class SnapshotReconciliationTest {
    @Test public void stalePlainSnapshotCueMustExpire() {
        Set<String> visible = new HashSet<>(Collections.singletonList("new"));
        assertTrue(SnapshotReconciliation.shouldExpire("old", false, visible));
        assertFalse(SnapshotReconciliation.shouldExpire("new", false, visible));
    }

    @Test public void timelineWorkIsNotRetiredByVisibleSnapshotReconciliation() {
        Set<String> visible = Collections.emptySet();
        assertFalse(SnapshotReconciliation.shouldExpire("future", true, visible));
    }

}
