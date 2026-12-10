# Phase 212 evidence — bounded hardsub OCR lifecycle

Date: 2026-12-10 (Asia/Ho_Chi_Minh)

## Change

The Android hardsub producer now gives every OCR request a unique coordinator
token and a bounded 3-second deadline:

- a hung OCR request cannot hold the single in-flight slot forever;
- timeout and projection stop invalidate the coordinator before cleanup, so a
  late callback cannot mutate the current `SubtitleInputPipeline` or finish a
  replacement request;
- the producer owns one frame and one `HardSubtitleOcr.Request` crop handle;
  release is idempotent across callback, timeout, synchronous failure and stop;
- `HardSubtitleOcr` returns an idempotent bitmap request handle, so a hung ML
  Kit task's scaled ROI is cancelled/recycled when the producer times out;
- setup exceptions recycle both intermediate ROI bitmaps and the handed-off
  frame.

## TDD and verification

- RED: token/timeout source tests failed before token APIs existed; the stop
  ordering test failed while cleanup preceded coordinator invalidation; the
  crop-handle test failed before `HardSubtitleOcr.Request` existed.
- GREEN: focused coordinator, hardsub source and lifecycle tests passed.
- Full Android gate:
  - `:app:testDebugUnitTest`: **PASS**, 487 tests, 0 failures/errors, 0
    skipped.
  - `:app:lintDebug`: **PASS**.
- Independent reviewer: **PASS**, no concrete race or lifecycle finding after
  the final stop-order and crop-handle fixes.
- `git diff --check`: **PASS** (only normal Windows LF/CRLF warnings).

## Boundaries

This phase does not claim OCR character accuracy, real AniBox source timing,
signed-release behavior, physical-device acoustic timing, or hard-subtitle
masking in AniBox's compositor. No APK or model artifact was built for this
phase.
