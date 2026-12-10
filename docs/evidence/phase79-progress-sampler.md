# AniSub Phase 79 — progress-sampler lifecycle evidence

Date: 2026-12-03

## Scope

The Phase 78 gate is now wrapped by `ModelProgressSampler`, a pure Java seam
that models the worker/read/dispatcher lifecycle used by `AniSubService`.
Provider exceptions, worker rejection, dispatcher rejection (`Handler.post()`
returning `false`), and stale generations release only their matching token.
The sampler admits one read at a time and does not retain subtitle text, raw
model data, credentials, or paths in diagnostics.

No AniBox source, protocol field, model catalog, permission, or UI layout
changed.

## TDD and review

- RED: focused compilation failed before `ModelProgressSampler` existed because
  the test could not resolve its `Worker` and `Dispatcher` types.
- GREEN: focused sampler/source tests passed after implementation.
- Independent re-review after the dispatcher-boolean fix: CLEAN, no P0–P3.

## Verification

- Focused sampler/source tests: PASS.
- Full Android `testDebugUnitTest`: PASS, 273 tests, 0 failures, 0 errors.
- Android `lintDebug`: PASS, 0 issues.
- Root `node scripts/check.mjs`: PASS, 11 modules.
- Root `node scripts/test.mjs`: PASS, 34/34.
- `git diff --check`: PASS.
- Android instrumentation/physical-device lifecycle timing: NOT VERIFIED.
