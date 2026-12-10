# Phase 211 evidence — bounded translation-model wait

Date: 2026-12-10 (Asia/Ho_Chi_Minh)

## Change

`AniSubService` now bounds the translation model wait with a clock-injected
`ModelDownloadWatchdog`:

- an observed DownloadManager row with unchanged bytes fails after the bounded
  ten-minute window as `TRANSLATE_MODEL_MISSING` with
  `reason=DOWNLOAD_STALLED`;
- continuously unavailable provider telemetry has its own bounded failure,
  `reason=DOWNLOAD_PROGRESS_UNAVAILABLE`;
- short telemetry gaps reset the old stall timestamp and cannot cause an
  immediate false timeout when the row returns;
- both failure paths clear `modelWait`, invalidate the generation/progress
  sampler and remove the pending poll, so stale callbacks cannot fail a new
  session;
- `MlKitTranslation.downloadProgress()` reports whether a matching row was
  observed without exposing subtitle text or credentials.

## TDD and verification

- RED: `ModelDownloadWatchdogTest` initially failed to compile before the new
  watchdog existed; the telemetry-bound test then failed before
  `TELEMETRY_STALLED` was implemented.
- GREEN: focused watchdog and service source tests passed.
- Full Android gate:
  - `:app:testDebugUnitTest`: **PASS**, 483 tests, 0 failures/errors, 0
    skipped.
  - `:app:lintDebug`: **PASS**.
- Independent reviewer: **PASS**, no concrete finding after the final
  telemetry/generation correction.
- `git diff --check`: **PASS** (only normal Windows LF/CRLF warnings).

## Boundaries

This phase does not claim a real AniBox provider playback, signed-release APK,
physical-device acoustic timing, or model-download network quality. No APK or
model artifact was built for this phase.
