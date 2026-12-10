package com.anisub.runtime.input;

import org.junit.Test;

import static org.junit.Assert.*;

public class ProjectionCaptureCoordinatorTest {
    @Test public void onlyOneOcrFrameMayBeInFlight() {
        ProjectionCaptureCoordinator coordinator = new ProjectionCaptureCoordinator();
        assertTrue(coordinator.tryBeginOcr());
        assertFalse(coordinator.tryBeginOcr());
        coordinator.finishOcr();
        assertTrue(coordinator.tryBeginOcr());
    }

    @Test public void stopRetiresFramesAndClearsInFlightState() {
        ProjectionCaptureCoordinator coordinator = new ProjectionCaptureCoordinator();
        assertTrue(coordinator.tryBeginOcr());
        coordinator.stop();
        assertFalse(coordinator.tryBeginOcr());
        coordinator.start();
        assertTrue(coordinator.tryBeginOcr());
    }

    @Test public void stoppedCaptureCannotDeliverAnInFlightCue() {
        ProjectionCaptureCoordinator coordinator = new ProjectionCaptureCoordinator();
        assertTrue(coordinator.tryBeginOcr());
        coordinator.stop();

        assertFalse(coordinator.finishOcrAndAccept());
    }

    @Test public void activeCaptureDeliversAnInFlightCueExactlyOnce() {
        ProjectionCaptureCoordinator coordinator = new ProjectionCaptureCoordinator();
        assertTrue(coordinator.tryBeginOcr());

        assertTrue(coordinator.finishOcrAndAccept());
        assertFalse(coordinator.finishOcrAndAccept());
        assertTrue(coordinator.tryBeginOcr());
    }

    @Test public void stoppedCaptureDoesNotRunAdmissionAction() {
        ProjectionCaptureCoordinator coordinator = new ProjectionCaptureCoordinator();
        assertTrue(coordinator.tryBeginOcr());
        coordinator.stop();
        final boolean[] called = {false};

        assertNull(coordinator.finishOcrAndAccept(() -> {
            called[0] = true;
            return Boolean.TRUE;
        }));
        assertFalse(called[0]);
    }

    @Test public void staleRequestTokenCannotFinishAReplacementRequest() {
        ProjectionCaptureCoordinator coordinator = new ProjectionCaptureCoordinator();
        long oldToken = coordinator.beginOcr();
        assertTrue(oldToken > 0L);
        assertTrue(coordinator.finishOcr(oldToken));
        long currentToken = coordinator.beginOcr();
        assertTrue(currentToken > oldToken);
        assertFalse(coordinator.finishOcr(oldToken));
        assertTrue(coordinator.finishOcr(currentToken));
    }
}
