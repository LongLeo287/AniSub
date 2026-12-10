# Phase 94 evidence — generation-scoped narration start history

Date: 2026-12-04  
Scope: `NarrationPipeline` start-state observation; AniBox untouched.

## Finding and change

`startedHistory` previously retained only cue IDs. After a stop/seek, reusing
the same cue ID could therefore make `started(id)` report audio from the prior
generation before the new generation emitted PCM. `stopAndReportStarted` now
captures the requested current-generation state under the pipeline lock, clears
retired-generation history, and then advances the generation. The existing
stop-vs-main-looper atomic observation is preserved.

## TDD receipt

- RED: the new reuse regression ran with `17 tests completed, 1 failed` at the
  old implementation.
- GREEN: focused `NarrationPipelineTest` completed with `BUILD SUCCESSFUL`.
- Independent review: PASS; no actionable P0–P3 findings. The reviewer
  explicitly checked reused IDs, stop callback atomicity and sink release.

## Validation

- Android JVM: `307` tests, `0` failures, `0` errors.
- `lintDebug`: `0` issues.
- Root syntax check: `11` modules, no `reference/` or engine files included.
- Root contract tests: `34/34` passed.
- `git diff --check`: passed.

No APK or native build was required because the phase changes Java narration
lifecycle only. No UI changed, so no screenshot gate was needed. Signed
release, physical-TV timing and real signed AniBox/AniSub narration remain
**NOT VERIFIED**.
