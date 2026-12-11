# Phase 223 evidence — hardsub OCR exactness gate

Date: 2026-12-11 (Asia/Ho_Chi_Minh)

## Diagnostic result

The debug-only fixture now reports verbatim and normalized matching against a fixed synthetic Chinese
subtitle without logging or persisting the recognized text. The first emulator
run exposed a real defect:

- capture and ROI signals: **PASS**;
- OCR admission: **PASS**;
- text comparison: **FAIL**, `verbatimMatch=false`, confidence `0.215625`;
- privacy boundary: **PASS** — only bounded state was logged.

The diagnostic showed that a Korean recognizer hallucinated a six-character
result and the old ensemble selector accepted it. This phase therefore did not
claim hardsub text correctness; the defect was carried into Phase 224.

## TDD

- RED: the source test failed before the fixed expected-text comparison existed.
- GREEN: the privacy-safe comparison gate passed after implementation.
- Follow-up: Phase 224 corrected the recognizer-selection policy and reran the
  emulator fixture.

## Boundary

This is a debug synthetic fixture, not a proof of OCR accuracy across arbitrary
anime frames or real AniBox provider playback.
