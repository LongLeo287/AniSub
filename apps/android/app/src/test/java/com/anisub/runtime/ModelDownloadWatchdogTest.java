package com.anisub.runtime;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ModelDownloadWatchdogTest {
    @Test public void firstSampleAndByteProgressKeepDownloadAlive() {
        ModelDownloadWatchdog watchdog = new ModelDownloadWatchdog(1_000L);
        assertEquals(ModelDownloadWatchdog.Decision.PROGRESS, watchdog.observe(0L, 10L));
        assertEquals(ModelDownloadWatchdog.Decision.WAIT, watchdog.observe(0L, 900L));
        assertEquals(ModelDownloadWatchdog.Decision.PROGRESS, watchdog.observe(1L, 901L));
        assertEquals(ModelDownloadWatchdog.Decision.WAIT, watchdog.observe(1L, 1_800L));
    }

    @Test public void stalledDownloadFailsOnlyAfterTheBoundedWindow() {
        ModelDownloadWatchdog watchdog = new ModelDownloadWatchdog(1_000L);
        watchdog.observe(0L, 10L);
        assertEquals(ModelDownloadWatchdog.Decision.WAIT, watchdog.observe(0L, 1_009L));
        assertEquals(ModelDownloadWatchdog.Decision.STALLED, watchdog.observe(0L, 1_010L));
    }

    @Test public void backwardsProviderCounterIsAChangeAndDoesNotFalseFail() {
        ModelDownloadWatchdog watchdog = new ModelDownloadWatchdog(1_000L);
        watchdog.observe(100L, 10L);
        assertEquals(ModelDownloadWatchdog.Decision.PROGRESS, watchdog.observe(0L, 500L));
        assertEquals(ModelDownloadWatchdog.Decision.WAIT, watchdog.observe(0L, 1_499L));
    }

    @Test public void unknownProviderTelemetryDoesNotFailTheDownload() {
        ModelDownloadWatchdog watchdog = new ModelDownloadWatchdog(1_000L);
        watchdog.observe(0L, 10L);
        assertEquals(ModelDownloadWatchdog.Decision.WAIT, watchdog.observeUnknown(2_000L));
        assertEquals(ModelDownloadWatchdog.Decision.WAIT, watchdog.observe(0L, 2_999L));
        assertEquals(ModelDownloadWatchdog.Decision.STALLED, watchdog.observe(0L, 3_000L));
    }

    @Test public void continuouslyUnavailableProviderTelemetryHasItsOwnBoundedFailure() {
        ModelDownloadWatchdog watchdog = new ModelDownloadWatchdog(1_000L);
        assertEquals(ModelDownloadWatchdog.Decision.WAIT, watchdog.observeUnknown(10L));
        assertEquals(ModelDownloadWatchdog.Decision.WAIT, watchdog.observeUnknown(1_009L));
        assertEquals(ModelDownloadWatchdog.Decision.TELEMETRY_STALLED,
                watchdog.observeUnknown(1_010L));
    }
}
