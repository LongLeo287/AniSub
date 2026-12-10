# Phase 217 evidence — stable legacy Vietnamese voice default

Date: 2026-12-10 (Asia/Ho_Chi_Minh)

## Change

The voice catalog no longer derives the production Vietnamese default from
array order:

- `VoiceCatalog.defaultPack()` resolves the explicit `vi-vais1000-medium`
  identity whenever it is present;
- `VoiceCatalog.forLanguage("vi")` uses the same stable resolution, so a
  remote catalog that lists Cake or another Vietnamese pack first cannot
  silently change the legacy AniBox voice contract;
- isolated synthetic catalogs that contain only a single Vietnamese pack keep
  the historical fallback needed by unit-test and embedding callers;
- existing update admission still requires VAIS and same-version descriptors
  remain immutable.

## TDD and verification

- RED: the new reordered-catalog test failed before the identity-based lookup;
  the old implementation returned the first reordered Vietnamese pack.
- GREEN: the focused reordered-catalog test and the three affected
  `VoicePackManagerTest` cases passed after the compatibility fallback.
- Full Android gate:
  - `:app:testDebugUnitTest`: **PASS**, 500 tests, 0 failures/errors, 0
    skipped.
  - `:app:lintDebug`: **PASS**.
  - `git diff --check`: **PASS**.
- Independent reviewer: **PASS**, confirming stable VAIS resolution, explicit
  Cake selection, update immutability, and no protocol changes.

## Boundaries

This phase verifies catalog identity and selection logic only. It does not
claim Vietnamese pronunciation quality, regional voice coverage, TVB-era voice
style, real AniBox provider timing, physical-device acoustic latency, or a
signed release APK. Those remain separate NOT VERIFIED/release gates.
