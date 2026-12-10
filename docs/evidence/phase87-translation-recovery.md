# Phase 87 — bounded translation recovery

Date: 2026-12-04

Task packet: [ANISUB-PHASE87-2026-12-04](../tasks/ANISUB-PHASE87-2026-12-04.md)

## Delivered

`TranslationScheduler` now gives each cue at most two provider attempts in the
same scheduler generation. A transient `PROVIDER_FAILED` result or scheduler
timeout re-queues the cue once. `TRANSLATE_MODEL_MISSING` and
`TRANSLATE_UNAVAILABLE` remain fail-closed and are never retried. The existing
generation/token guards reject callbacks from the retired attempt, and only the
final failure reaches the listener. No protocol, AniBox, model catalog or APK
release asset changed.

## TDD receipt

- RED: the scoped implementer reported one focused test failure before the
  retry implementation was added.
- GREEN: the focused translation scheduler suite passed `24/24` on the root
  checkout.
- The raw pre-fix Gradle console was not retained as a repository artifact;
  this evidence records the implementer's receipt without fabricating an error
  excerpt.

## Verification

- `TranslationSchedulerTest`: `24` tests, `0` failures, `0` errors, `0` skips.
- Independent review: PASS; no reproducible P0/P1/P2 finding. Reviewer also
  replayed the scheduler/timeline/language group as `36/36 PASS`.
- Full Android JVM suite: `289` tests, `0` failures, `0` errors, `0` skips.
- `lintDebug`: `0` issues.
- Root checks: `11 modules`; `scripts/test.mjs` `34/34 PASS`.
- `git diff --check`: PASS.
- Generated `apps/android/app/build` and `apps/android/build` were removed and
  verified absent after validation.

## Boundaries and remaining gates

The retry is bounded but provider work is not cancellable by this interface;
an attempt that timed out can still finish later, and its callback is discarded.
This phase therefore does not claim a physical-TV latency or thermal result.
Signed release installation, real signed AniBox/AniSub playback, physical TV
acoustic timing, and ML Kit Android-TV provider/legal approval remain
`NOT VERIFIED` or `BLOCKED` as recorded in the roadmap.
