# Phase 114 evidence — native smoke failure quarantine

Date: 2026-12-06

## Change

After a verified download is installed, the manager now retains the candidate
until smoke succeeds. If the native smoke callback throws before success, the
candidate is marked `CORRUPT` before the worker reports storage failure. A
previous known-good version remains selectable, and a new manager over the
same store cannot select the failed candidate after restart.

The change was developed test-first at the public manager seam:
`download(consent)` → terminal `status()` → registry/restart observation.

## Verification

- RED: `nativeSmokeCrashQuarantinesCandidateAcrossRestart` failed before the
  lifecycle fix because the candidate remained selectable.
- GREEN focused regression: **1/1 PASS**.
- `VoicePackManagerTest`: **24/24 PASS**.
- Full Android JVM suite: **353/353 PASS**, `0` failures, `0` errors, `49`
  XML result files.
- `lintDebug`: **0 issues**.
- Root syntax check: **11 modules PASS**.
- Root protocol/runtime tests: **34/34 PASS**.
- `git diff --check`: **PASS** (existing LF/CRLF normalization warnings only).
- Scoped code review: **no P0/P1 finding**; timeout, explicit incompatible,
  cancellation and post-smoke cleanup paths were checked.
- No APK/native artifact or release build was produced.

## Remaining gates

Independent worker review is not available because the worker workspace has
exhausted its credit allocation. Signed APK installation, model/voice download
on a real device, and real AniBox narration playback remain **NOT VERIFIED**.
AniBox was not modified.

