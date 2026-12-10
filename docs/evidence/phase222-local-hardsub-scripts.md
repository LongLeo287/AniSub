# Phase 222 evidence — local hardsub script coverage

Date: 2026-12-10 (Asia/Ho_Chi_Minh)

## Change

The Android hardsub adapter now uses bundled ML Kit Text Recognition v2
recognizers for four script families in the same bounded ROI request:

- Latin
- Chinese
- Japanese
- Korean

The existing consent, MediaProjection ROI, one-request-in-flight, timeout,
session/revision admission and bitmap cleanup paths were not changed. The
recognizer set is local/bundled; no OCR network fallback or raw-text logging was
introduced.

## TDD and verification

- RED: `HardSubtitleLanguageSourceTest` failed before the implementation because
  the Japanese/Korean dependencies and recognizers were absent (2 failures).
- GREEN: the focused source-contract test passed after adding both dependencies,
  recognizer construction, joint request admission and close lifecycle.
- Full Android gate:
  - `:app:testDebugUnitTest`: **PASS**, 510 tests, 0 failures/errors, 0 skipped.
  - `:app:lintDebug`: **PASS**.
  - `git diff --check`: **PASS**.
- Independent reviewer: **PASS after evidence-link correction**; no P1/P2
  implementation findings.

## Boundaries

This closes script coverage in the Android OCR adapter, not visual OCR accuracy.
Accuracy on varied burned-in anime frames, actual AniBox source/provider lookup,
real softsub/hardsub playback timing, physical-device latency/RAM/thermal
behavior, voice quality/regional voice coverage, TVB-era voice licensing, and
signed release gates remain **NOT VERIFIED**.

The bundled dependency/API choice follows Google's ML Kit Text Recognition v2
Android guidance, which lists bundled Japanese and Korean artifacts alongside
Latin and Chinese: <https://developers.google.com/ml-kit/vision/text-recognition/v2/android>.
