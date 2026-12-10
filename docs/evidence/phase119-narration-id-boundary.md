# Phase 119 evidence — reject null or empty narration IDs

Date: 2026-12-06

## Change

`NarrationPipeline.speak()` and `prefetch()` now reject `null` and empty
utterance IDs before storing them. Valid IDs continue through the same worker,
PCM and terminal-callback path.

## Verification

- RED: the new regression failed before the guard because invalid IDs were
  admitted (`NarrationPipelineTest.java:271`).
- GREEN focused regression: **1/1 PASS**.
- Full `NarrationPipelineTest`: **20/20 PASS**.
- Full Android JVM suite: **359/359 PASS**, `0` failures, `0` errors, `49`
  XML result files.
- `lintDebug`: **0 issues**.
- Root syntax check: **11 modules PASS**.
- Root protocol/runtime tests: **34/34 PASS**.
- `git diff --check`: **PASS** (existing LF/CRLF normalization warning only).
- Scoped review found no P0/P1 issue; invalid IDs cannot enter the worker or
  terminal lifecycle, and valid admission is unchanged.
- No APK/native artifact or release build was produced.

## Remaining gates

Independent worker review remains **NOT VERIFIED** because the worker
workspace has exhausted its credit allocation. Signed APK installation, model
download on a real device, and real AniBox narration playback remain
**NOT VERIFIED**. AniBox was not modified.

## Storage hygiene

Generated Android test/lint output was removed after verification; no APK or
native build output is retained.
