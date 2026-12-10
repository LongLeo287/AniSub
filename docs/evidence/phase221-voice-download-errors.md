# Phase 221 evidence — voice download admission errors

Date: 2026-12-10 (Asia/Ho_Chi_Minh)

## Change

Voice-pack download admission now returns a stable error code instead of only
a boolean:

- `RuntimeHost.downloadPackError()` preserves `INCOMPATIBLE` from the manager
  preflight and returns `IN_USE`/`UNSUPPORTED` for host-level rejection;
- the legacy `downloadPack()` boolean API delegates to the detailed method;
- both Settings voice-download paths render the returned code through the
  existing bounded `packError()` mapping.

## TDD and verification

- RED: the new runtime/settings source contracts failed before the detailed
  API and Settings mapping existed; the first full run also exposed two old
  source-contract tests still slicing the compatibility wrapper, which were
  updated to target the canonical admission method.
- GREEN: focused source contracts pass after the implementation.
- Full Android gate:
  - `:app:testDebugUnitTest`: **PASS**, 508 tests, 0 failures/errors, 0
    skipped.
  - `:app:lintDebug`: **PASS**.
  - `git diff --check`: **PASS**.
- Independent reviewer: **PASS**, confirming error preservation, admission
  locking, legacy wrapper behavior and no sensitive data exposure.

## Boundaries

This phase improves model-download diagnostics only. It does not change model
compatibility policy, voice quality, realtime timing, real AniBox playback,
physical-device behavior, or signed-release gates.
