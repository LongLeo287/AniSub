# Phase 215 evidence — stale softsub after hardsub disappearance

Date: 2026-12-10 (Asia/Ho_Chi_Minh)

## Change

The shared subtitle pipeline now remembers bounded high-water marks for
hardsub text that was released after two newer empty OCR frames:

- a delayed softsub with the same normalized text and `startMs` at or before
  the disappearance high-water is rejected as `STALE`;
- a genuine later occurrence of the same text, starting after that high-water,
  remains admissible;
- multiple released texts are tracked independently by session/generation/text;
- the released map is bounded by `MAX_SEEN` and cleared on reset, alongside
  hardsub identity state.

## TDD and verification

- RED: the regression accepted the delayed softsub after confirmed hardsub
  blank frames.
- GREEN: the stale-softsub and later-occurrence focused tests passed.
- Full Android gate:
  - `:app:testDebugUnitTest`: **PASS**, 496 tests, 0 failures/errors, 0
    skipped.
  - `:app:lintDebug`: **PASS**.
- `git diff --check`: **PASS** (only normal Windows LF/CRLF warnings).
- Independent reviewer: **PASS**, no P1/P2 findings after checking high-water,
  repeated text, bounds and reset semantics.

## Boundaries

This phase does not claim OCR character accuracy, real AniBox provider timing,
signed-release behavior, physical-device acoustic timing, or hard-subtitle
masking in AniBox's compositor. No APK or model artifact was built for this
phase.
