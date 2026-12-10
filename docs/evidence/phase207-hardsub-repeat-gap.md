# Phase 207 — hardsub repeated-line gap evidence

Date: 2026-12-10

## Change

- Added a bounded `hardSubAbsent(FrameSample)` seam. It only ends the current
  burned-in visible run after two distinct, newer empty OCR frames.
- A recognized text result resets the empty streak; an OCR/provider failure does
  not call the seam and therefore cannot reopen a visible line.
- `lastHardAbsentAt` rejects duplicate or out-of-order empty callbacks, so two
  completions for one frame cannot be mistaken for two blank frames.
- The existing no-timeout behavior remains: a line with no blank evidence stays
  suppressed even after a long wall-clock/media gap.

## TDD receipt

- RED: the new repeated-line test did not compile before `hardSubAbsent` existed.
- GREEN focused run:
  `:app:testDebugUnitTest --tests com.anisub.runtime.input.SubtitleInputPipelineTest
  --tests com.anisub.runtime.HardSubtitleCaptureSourceTest` — PASS.
- Regression tests cover one blank, stale blank, duplicate-position blank,
  out-of-order blank, two distinct blanks, and repeated-line admission.

## Verification

- Full `:app:testDebugUnitTest` — PASS, 470 tests, 0 failures/errors, 0
  skipped.
- `:app:lintDebug` — PASS.
- Independent reviewer — PASS after the duplicate/out-of-order blank fix.

## Boundaries

This proves bounded state transitions, not OCR accuracy or visual blank-frame
classification on a real device. A transient pair of empty recognitions while a
subtitle is still visibly present can still be a provider-quality limitation;
the code intentionally avoids a time-only reset. Real AniBox timing, acoustic
quality, physical-device, provider, and signed-release gates remain NOT
VERIFIED. No APK or model artifact was created by this phase.
