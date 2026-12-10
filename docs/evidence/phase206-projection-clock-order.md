# Phase 206 — projection clock order evidence

Date: 2026-12-10

## Change

- `ProjectionCaptureClock` now stores the last accepted media position and
  returns `STALE` for a backward callback within the same session/generation.
  A stale callback does not update either the media high-water mark or the
  elapsed-time cadence anchor.
- `SessionGate` now rejects same-revision playback discontinuities
  (`PAUSE`, `SEEK`, `STOP`, speed, episode, and source changes). A valid
  revision advance causes `AniSubService` to reset the input pipeline and the
  MediaProjection producer to create a fresh capture clock, so a legitimate
  backward seek can be captured normally.

## TDD receipt

- RED: `ProjectionCaptureConfigTest.frameClockRejectsBackwardMediaPositionWithoutPoisoningClock`
  failed before the clock change.
- RED: `SessionGateTest.seekMustAdvanceRevisionBeforeCaptureCanMoveBackward`
  failed before the revision gate change.
- GREEN focused run:
  `:app:testDebugUnitTest --tests com.anisub.runtime.SessionGateTest
  --tests com.anisub.runtime.input.ProjectionCaptureConfigTest` — PASS.

## Verification

- Full `:app:testDebugUnitTest` — PASS, 468 tests, 0 failures/errors, 0
  skipped.
- `:app:lintDebug` — PASS.
- Independent reviewer — PASS after confirming the revision gate closes the
  backward-seek deadlock and preserves same-revision `PLAY`, `CUES`, and
  `CLOSE` admission.

## Boundaries

This is a deterministic ordering/lifecycle gate. It does not prove OCR text
accuracy, ML Kit recognition quality, real AniBox provider timing, acoustic
quality, physical-device behavior, or signed-release behavior. No emulator,
model pack, or APK artifact was created by this phase.
