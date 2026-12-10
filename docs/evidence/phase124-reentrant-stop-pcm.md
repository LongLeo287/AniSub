# Phase 124 evidence — stop re-entry must halt PCM immediately

Date: 2026-12-06

## Change

`NarrationPipeline` now rechecks the active utterance generation immediately
after `listener.started()` returns. If the callback re-enters `stop()` (as a
pause, seek, or session replacement may do), the writer halts and exits before
writing another chunk from the retired PCM buffer.

## Verification

- RED: `stopFromStartedCallbackCannotWriteAnotherPcmChunk` failed before the
  guard because a re-entrant stop still allowed a second `sink.write()`.
- GREEN focused regression: **1/1 PASS**.
- Full Android JVM suite: **364/364 PASS**, `0` failures, `0` errors, `49`
  XML result files.
- `lintDebug`: **0 issues**.
- Root syntax check: **11 modules PASS**.
- Root protocol/runtime tests: **34/34 PASS**.
- `git diff --check`: **PASS** (existing LF/CRLF normalization warning only).
- Scoped review found no P0/P1 issue; the guard only retires obsolete PCM
  after a re-entrant callback and preserves normal start/finish ordering.
- No APK/native artifact or release build was produced.

## Remaining gates

Independent worker review remains **NOT VERIFIED** because the worker
workspace has exhausted its credit allocation. Signed APK installation, model
download on a real device, and real AniBox narration playback remain
**NOT VERIFIED**. AniBox was not modified.

## Storage hygiene

Generated Android test/lint output will be removed after this evidence is
recorded; no APK or native build output is retained.
