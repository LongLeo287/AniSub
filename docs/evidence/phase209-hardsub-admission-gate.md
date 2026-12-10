# Phase 209 — hardsub admission lifecycle evidence

Date: 2026-12-10

## Change

- `HardSubtitleOcr` now emits bounded recognition events (`onRecognized` and
  `onEmpty`) and no longer mutates `SubtitleInputPipeline` directly.
- `MediaProjectionSubtitleProducer` performs `hardSub` and `hardSubAbsent`
  through the synchronized coordinator admission gate. A callback arriving
  after capture stop cannot change dedupe state.
- Recognized-path admission is inside the frame recycling `try/finally`; empty,
  rejected, exception, and listener paths all retain frame cleanup.
- The coordinator runs the admission action only while the capture is active
  and an OCR request is in flight, then clears the in-flight flag in `finally`.

## TDD receipt

- RED: stopped-coordinator admission-action test failed to compile before the
  gate API existed.
- RED: source regression failed while recognized admission was before the
  cleanup `try/finally`.
- GREEN focused runs:
  `ProjectionCaptureCoordinatorTest` and `HardSubtitleCaptureSourceTest` —
  PASS.

## Verification

- Full `:app:testDebugUnitTest` — PASS, 475 tests, 0 failures/errors, 0
  skipped.
- `:app:lintDebug` — PASS.
- Independent reviewer — PASS after checking stop gating, frame recycling,
  exception handling, and listener-outside-monitor behavior.

## Boundaries

This proves local callback lifecycle and cleanup behavior, not OCR accuracy,
real AniBox provider timing, acoustic quality, physical-device behavior, or
signed-release behavior. No APK or model artifact was created by this phase.
