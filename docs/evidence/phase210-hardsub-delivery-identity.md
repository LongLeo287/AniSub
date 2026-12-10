# Phase 210 — hardsub delivery identity evidence

Date: 2026-12-10

## Change

- Every hardsub `onCue` handler post carries the originating
  `MediaProjectionSubtitleProducer` instance.
- `acceptHardSubtitle` rejects a queued outcome when that producer is no
  longer the active `hardCapture`, so stop/replacement cannot narrate an old
  result.
- Projection-stop cleanup invalidates only the matching producer instance.
- A failed start stops the foreground notification only when the failed
  producer is still current; a replacement producer keeps its notification.

## TDD receipt

- RED: source regression failed before delivery was bound to capture identity.
- RED: source regression failed while failed-start foreground cleanup was
  unconditional.
- GREEN focused run: `HardSubtitleCaptureSourceTest` — PASS.

## Verification

- Full `:app:testDebugUnitTest` — PASS, 477 tests, 0 failures/errors, 0
  skipped.
- `:app:lintDebug` — PASS.
- Independent reviewer — PASS after checking stop, replacement, handler-post,
  and failed-start notification races.

## Boundaries

This proves local Android capture-delivery identity, not OCR accuracy, real
AniBox provider timing, acoustic quality, physical-device behavior, or signed
release behavior. No APK or model artifact was created by this phase.
