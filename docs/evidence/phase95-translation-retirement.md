# Phase 95 evidence — retire translation work with speech admission

Date: 2026-12-04  
Scope: `AniSubService` queue-retirement wiring; AniBox untouched.

## Finding and change

Queued cues could be removed at a speech deadline or provider/preroll failure
without informing `TranslationScheduler`. A late translation callback could
therefore keep retry state or publish work for a cue that could no longer be
spoken. `AniSubService` now calls a null-safe `forgetTranslation` helper on
terminal removal paths, including expiry, provider failure, skipped/failed
admission, failed preroll, snapshot retirement and full cancellation.

Jobs moved to `pausedQueue` for a possible PLAY restore are deliberately not
forgotten. The implementation does not add provider cancellation or increase
the scheduler's concurrency; a late in-flight callback is retired safely by
the scheduler's existing identity check.

## TDD receipt

- RED: focused source/scheduler suite reported `27 tests completed, 1 failed`
  at the pre-change service source contract.
- GREEN: focused `AniSubServiceSourceTest` + `TranslationSchedulerTest` passed
  with `BUILD SUCCESSFUL`.
- Independent review: PASS; no actionable P0–P3 findings. Pause retention,
  terminal removal, null safety and protocol boundaries were reviewed.

## Validation

- Android JVM: `309` tests, `0` failures, `0` errors.
- `lintDebug`: `0` issues.
- Root syntax check: `11` modules, no `reference/` or engine files included.
- Root contract tests: `34/34` passed.
- `git diff --check`: passed.

No APK or native build was required. No UI changed, so no screenshot gate was
needed. Signed release, physical-TV timing and real signed AniBox/AniSub
narration remain **NOT VERIFIED**.
