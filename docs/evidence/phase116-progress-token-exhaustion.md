# Phase 116 evidence — fail-closed progress-token exhaustion

Date: 2026-12-06

## Change

`ModelProgressGate` no longer wraps its asynchronous sample token from
`Long.MAX_VALUE` to `1`. The advance rule returns `0` at exhaustion, so
`tryStart()` refuses admission and cannot reuse a token that a stale provider
completion may still carry.

## Verification

- RED: the boundary test failed to compile before the new token-advance seam
  existed.
- GREEN focused `ModelProgressGateTest`: **3/3 PASS**.
- Full Android JVM suite: **356/356 PASS**, `0` failures, `0` errors, `49`
  XML result files.
- `lintDebug`: **0 issues**.
- Root syntax check: **11 modules PASS**.
- Root protocol/runtime tests: **34/34 PASS**.
- `git diff --check`: **PASS** (existing LF/CRLF normalization warning only).
- Scoped review found no P0/P1 issue; exhaustion is fail-closed and normal
  token admission is unchanged.
- No APK/native artifact or release build was produced.

## Remaining gates

Independent worker review remains **NOT VERIFIED** because the worker workspace
has exhausted its credit allocation. Signed APK installation, model download on
a real device, and real AniBox narration playback remain **NOT VERIFIED**.
AniBox was not modified.

