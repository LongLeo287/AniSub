# AniSub Phase 78 — bounded model-progress sampling evidence

Date: 2026-12-03

## Scope

`AniSubService` now admits at most one asynchronous `downloadProgress()` read
per model-generation. A slow provider read therefore cannot accumulate periodic
samples in the single-thread executor queue. `stopModelWait()` invalidates the
gate before a new generation starts, and a late completion cannot clear the
new generation's active slot.

This is an AniSub-local lifecycle change. No AniBox source, protocol field,
model catalog, permission, credential, subtitle logging, or UI layout changed.

## TDD evidence

- RED: focused compilation failed first because `ModelProgressGate` was absent
  (`cannot find symbol`, four errors).
- GREEN: `ModelProgressGateTest` and `AniSubServiceSourceTest` passed after the
  gate and service wiring were implemented.

## Verification

- Focused gate/source tests: PASS.
- Full Android `testDebugUnitTest`: PASS, 269 tests, 0 failures, 0 errors.
- Android `lintDebug`: PASS, 0 issues.
- Root `node scripts/check.mjs`: PASS, 11 modules.
- Root `node scripts/test.mjs`: PASS, 34/34.
- `git diff --check`: PASS.
- Build-artifact cleanup after evidence capture: PASS; the exact temporary
  `apps/android/app/build` and `apps/android/build` directories were removed.
  No release APK is retained.

## Review boundary

The pure gate has behavioral coverage for single admission, invalidation,
late completion, and protection of a newer generation. The service wiring is
covered by a source contract test, not Android instrumentation; direct
`onDestroy`/executor-rejection and provider-thread timing remain NOT VERIFIED.
This limitation is explicit and does not constitute a physical-device or
release claim.
