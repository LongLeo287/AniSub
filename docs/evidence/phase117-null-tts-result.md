# Phase 117 evidence — reject null TTS PCM without skipping segments

Date: 2026-12-06

## Change

`NarrationPipeline` now classifies a `null` synthesizer result as
`PROVIDER_FAILED` for the current cue immediately after the segment attempt.
The worker therefore does not continue through later segments of a long cue,
does not submit audio to the PCM sink, and reports one deterministic failure.

## Verification

- RED: the new multi-segment regression failed before the fix because a null
  first result advanced to later segments instead of failing the cue.
- GREEN focused regression: **1/1 PASS**.
- Full `NarrationPipelineTest`: **19/19 PASS**.
- Full Android JVM suite: **357/357 PASS**, `0` failures, `0` errors, `49`
  XML result files.
- `lintDebug`: **0 issues**.
- Root syntax check: **11 modules PASS**.
- Root protocol/runtime tests: **34/34 PASS**.
- `git diff --check`: **PASS** (existing LF/CRLF normalization warning only).
- Scoped review found no P0/P1 issue; the null result is now fail-closed and
  later cue segments cannot be silently dropped after that failure.
- No APK/native artifact or release build was produced.

## Remaining gates

Independent worker review remains **NOT VERIFIED** because the worker
workspace has exhausted its credit allocation. Signed APK installation, model
download on a real device, and real AniBox narration playback remain
**NOT VERIFIED**. AniBox was not modified.

## Storage hygiene

The Android `app` build directory was cleaned after verification. No APK or
native build output was retained for this phase.
