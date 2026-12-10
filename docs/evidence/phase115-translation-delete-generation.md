# Phase 115 evidence — generation-safe translation-model deletion

Date: 2026-12-06

## Change

ML Kit model deletion now captures a mutation token and revalidates it under
`stateLock` immediately before deleting local leftovers and retiring
`downloaded/modelHints`. A newer model mutation invalidates the old callback;
the stale callback reports failure without touching the newer model's local
files or verified state.

## Verification

- RED: `deleteCallbackMustRevalidateGenerationBeforeLocalCleanup` failed before
  the token guard existed.
- GREEN focused source/regression suite: **7/7 PASS**.
- Full Android JVM suite: **355/355 PASS**, `0` failures, `0` errors, `49`
  XML result files.
- `lintDebug`: **0 issues**.
- Root syntax check: **11 modules PASS**.
- Root protocol/runtime tests: **34/34 PASS**.
- `git diff --check`: **PASS** (existing LF/CRLF normalization warning only).
- Scoped review found no P0/P1 issue; the token check is serialized with model
  mutation and successful non-racing deletion remains unchanged.
- No APK/native artifact or release build was produced.

## Remaining gates

Independent worker review remains **NOT VERIFIED** because the worker workspace
has exhausted its credit allocation. Signed APK installation, model download on
a real device, and real AniBox narration playback remain **NOT VERIFIED**.
AniBox was not modified.

