# Phase 219 evidence — deterministic default voice selection

Date: 2026-12-10 (Asia/Ho_Chi_Minh)

## Change

AI voice selection now has an explicit precedence order:

1. a saved, enabled and installed voice selected by the user;
2. a usable voice in the catalog's stable default pack for the language;
3. another usable voice of the same language as a bounded fallback.

This keeps an unspecified Vietnamese OPEN on VAIS even if a remote catalog
lists Cake first, while an explicit saved Cake voice remains selected. System
voice selection is unchanged.

## TDD and verification

- RED: the reordered-catalog test failed before `VoiceRegistry` used the
  language's preferred pack; catalog order selected Cake.
- GREEN: reordered VAIS preference, explicit Cake preference, and unavailable
  VAIS fallback tests pass.
- Full Android gate:
  - `:app:testDebugUnitTest`: **PASS**, 505 tests, 0 failures/errors, 0
    skipped.
  - `:app:lintDebug`: **PASS**.
  - `git diff --check`: **PASS**.
- Independent reviewer: **PASS**, confirming saved preference precedence,
  stable preferred-pack selection, same-language fallback, and no system voice
  regression.

## Boundaries

This phase verifies deterministic model/voice selection only. It does not
claim pronunciation quality, regional coverage, TVB-era acting, real AniBox
timing, physical-device acoustics, or signed-release behavior.
