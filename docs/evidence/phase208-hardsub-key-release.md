# Phase 208 — hardsub key release evidence

Date: 2026-12-10

## Change

- After two distinct newer blank OCR frames, the pipeline releases the old
  hardsub-owned duplicate key, allowing a repeated line to be accepted again
  even inside the previous 500 ms bucket.
- The key is removed only when its stored origin is `HARDSUB`; a softsub-owned
  key is preserved and continues to suppress OCR for the authoritative direct
  subtitle.
- `lastHardObservedAt` tracks the high-water mark of both recognized and blank
  OCR observations. An older callback that completes after the blank reset is
  still `STALE`, even when its text differs from the old line.

## TDD receipt

- RED: same-bucket repeated-line test failed before key release; the old key
  returned `DUPLICATE`.
- GREEN focused run:
  `:app:testDebugUnitTest --tests com.anisub.runtime.input.SubtitleInputPipelineTest`
  — PASS.
- Regression tests cover same-bucket re-admission, softsub key preservation,
  and stale different-text callback rejection after blank reset.

## Verification

- Full `:app:testDebugUnitTest` — PASS, 472 tests, 0 failures/errors, 0
  skipped.
- `:app:lintDebug` — PASS.
- Independent reviewer — PASS after checking key origin, high-water ordering,
  generation reset, and synchronized state transitions.

## Boundaries

This is an input ordering/deduplication gate. It does not prove OCR accuracy,
blank-frame classification, real AniBox timing, acoustic quality,
physical-device behavior, or signed-release behavior. No APK or model artifact
was created by this phase.
