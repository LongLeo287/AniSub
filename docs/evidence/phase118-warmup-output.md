# Phase 118 evidence — reject invalid native warm-up output

Date: 2026-12-06

## Change

`AiSpeechEngine.load()` now retains the native warm-up PCM result and fails
closed when it is `null` or empty. The engine cannot expose a
`NarrationPipeline` or promote the pack to `READY` until warm-up produced
actual audio.

## Verification

- RED: the new regression failed to compile before the validation seam existed
  (`warmupAccepted(float[])` was missing).
- GREEN focused regression: **1/1 PASS**.
- Full Android JVM suite: **358/358 PASS**, `0` failures, `0` errors, `49`
  XML result files.
- `lintDebug`: **0 issues**.
- Root syntax check: **11 modules PASS**.
- Root protocol/runtime tests: **34/34 PASS**.
- `git diff --check`: **PASS** (existing LF/CRLF normalization warning only).
- Scoped review found no P0/P1 issue; invalid warm-up output is rejected before
  `READY` promotion and the existing load cleanup path releases the candidate.
- No APK/native artifact or release build was produced.

## Remaining gates

Independent worker review remains **NOT VERIFIED** because the worker
workspace has exhausted its credit allocation. Signed APK installation, model
download on a real device, and real AniBox narration playback remain
**NOT VERIFIED**. AniBox was not modified.

## Storage hygiene

Generated Android test/lint output was removed with the phase cleanup; no APK
or native build output is retained.
