# Phase 220 evidence — voice model sample-rate compatibility

Date: 2026-12-10 (Asia/Ho_Chi_Minh)

## Change

The verified voice descriptor's `sampleRate` is now enforced at both native
entry points:

- normal engine load passes `pack.sampleRate` into `SherpaSynthesizer`;
- candidate smoke passes the same contract before any voice is promoted READY;
- the adapter compares the native sherpa rate with the expected rate and
  releases the native handle before throwing `MODEL_INCOMPATIBLE`;
- existing constructor callers remain source-compatible, while production
  load/smoke use the checked constructor.

## TDD and verification

- RED: the new source gate failed before load/smoke propagated the catalog
  sample rate.
- GREEN: the gate passes after the expected-rate constructor and both call
  sites were added.
- Full Android gate:
  - `:app:testDebugUnitTest`: **PASS**, 506 tests, 0 failures/errors, 0
    skipped.
  - `:app:lintDebug`: **PASS**.
  - `git diff --check`: **PASS**.
- Independent reviewer: **PASS**, confirming mismatch cleanup, stable error
  classification, no READY promotion, and smoke lease safety.

## Boundaries

This phase verifies model descriptor/runtime compatibility only. It does not
claim pronunciation quality, realtime factor, acoustic quality, real AniBox
timing, physical-device behavior, or signed-release behavior.
