# Phase 93 evidence — timeline window bounds

Date: 2026-12-04  
Scope: `CueTimeline.window` only; AniBox untouched.

## Change

`CueTimeline.window(fromMs, toMs, max)` now fails closed for `max <= 0` and
for a reversed range (`toMs < fromMs`). Valid positive-capacity windows keep
the existing ordering, running-cue inclusion and result cap. The guard prevents
bounded lookahead/admission callers from promoting a cue when the request has
no capacity or no valid media interval.

## TDD receipt

- RED: after adding the two tests first, the focused suite reported `9 tests
  completed, 1 failed`; `zeroOrNegativeWindowCapacityReturnsNothing` failed at
  the old implementation. The first attempts also exposed missing local
  Java/Android SDK environment variables; rerun used JDK 17 and
  `D:\Android\Sdk`.
- GREEN: focused `CueTimelineTest` passed with `BUILD SUCCESSFUL`.
- Independent review: PASS; no actionable P0–P3 findings.

## Validation

- Android JVM: `306` tests, `0` failures, `0` errors.
- `lintDebug`: `0` `<issue>` elements.
- Root syntax check: `11` modules, no `reference/` or engine files included.
- Root contract tests: `34/34` passed.
- `git diff --check`: passed.

No APK or native build was required. No UI changed, so no screenshot gate was
needed for this phase. Signed release, physical-TV timing and real signed
AniBox/AniSub narration remain **NOT VERIFIED**.
