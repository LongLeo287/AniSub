# Phase 218 evidence — cross-bucket softsub/hardsub identity

Date: 2026-12-10 (Asia/Ho_Chi_Minh)

## Change

Direct softsub is now able to replace a live OCR cue when both represent the
same visible subtitle but their timestamps fall into adjacent 500 ms buckets:

- the pipeline retains bounded OCR identity metadata (session, generation,
  normalized case-insensitive text, timestamp and internal cue ID);
- replacement requires the same session/generation/text and an overlap between
  the softsub interval and the bounded hardsub visibility interval;
- replacement removes the old hardsub identity before admitting the direct cue,
  so service-level `replacedCueId` remapping cannot queue two speech jobs;
- metadata is removed with the existing bounded dedupe state on eviction,
  confirmed blank release, identity replacement and reset.

## TDD and verification

- RED: the OCR-first cross-bucket regression failed before interval matching;
  the case-insensitive cross-bucket regression also failed before normalized
  labels were added.
- GREEN: both regressions pass, including `HELLO` OCR versus `hello` softsub;
  the existing same-bucket, blank/high-water, stale, session and generation
  tests remain green.
- Full Android gate:
  - `:app:testDebugUnitTest`: **PASS**, 502 tests, 0 failures/errors, 0
    skipped.
  - `:app:lintDebug`: **PASS**.
  - `git diff --check`: **PASS**.
- Independent reviewer: **PASS**, no remaining P1/P2 findings after checking
  exact identity isolation, interval overlap and bounded cleanup.

## Boundaries

This phase closes a source-level duplicate-admission race. It does not claim
OCR character accuracy, provider subtitle discovery, real AniBox playback
timing, physical-device acoustics, or signed-release behavior.
