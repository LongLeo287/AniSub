# Phase 120 evidence — bound cue media timestamps

Date: 2026-12-06

## Change

`PayloadRules.cue()` now shares `MAX_MEDIA_MS = 10^12` with the session clock.
Known `startMs` and `endMs` values above that bound are rejected; `endMs=-1`
remains the only unknown-end sentinel.

## Verification

- RED: the new bounds regression failed before the cue upper-bound checks
  existed (`ProtocolMinor2Test.java:113`).
- GREEN focused regression: **1/1 PASS**.
- Full `ProtocolMinor2Test`: **7/7 PASS**.
- Full Android JVM suite: **360/360 PASS**, `0` failures, `0` errors, `49`
  XML result files.
- `lintDebug`: **0 issues**.
- Root syntax check: **11 modules PASS**.
- Root protocol/runtime tests: **34/34 PASS**.
- `git diff --check`: **PASS** (existing LF/CRLF normalization warning only).
- Scoped review found no P0/P1 issue; valid wire values remain unchanged while
  extreme timestamps cannot reach timeline ordering or expiry arithmetic.
- No APK/native artifact or release build was produced.

## Remaining gates

Independent worker review remains **NOT VERIFIED** because the worker
workspace has exhausted its credit allocation. Signed APK installation, model
download on a real device, and real AniBox narration playback remain
**NOT VERIFIED**. AniBox was not modified.

## Storage hygiene

Generated Android test/lint output was removed after verification; no APK or
native build output is retained.
