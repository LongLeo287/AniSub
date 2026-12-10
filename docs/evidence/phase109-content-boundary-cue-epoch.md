# Phase 109 evidence — content-boundary cue identity reset

Date: 2026-12-04

## Result

PASS. `SEEK`, `EPISODE_CHANGE` and `SOURCE_CHANGE` now open a fresh
`CueIntake` identity epoch. Reused local cue ids from a new episode/source are
eligible again, while `PAUSE` and `PLAYBACK_SPEED` retain their existing
non-replay semantics. Same-revision content controls reset once in their
control branch; revision-changing controls reset once in the revision gate.

## TDD and validation

- Focused RED: `CueIntakeTest` failed 1/8 because content-boundary controls did
  not restart cue identity.
- Focused GREEN: `CueIntakeTest` passed.
- Full Android JVM suite: 328/328 tests PASS, 0 failures, 0 errors.
- `:app:lintDebug`: PASS with no issues.
- Root `node scripts/check.mjs`: PASS, 11 modules.
- Root `node scripts/test.mjs`: PASS, 34/34.
- `git diff --check`: PASS.
- Independent review: PASS, no actionable P0–P2 finding.

No APK/native build was required. Physical TV, signed release and real signed
AniBox/AniSub narration remain NOT VERIFIED.
