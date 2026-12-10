# Phase 121 evidence — bound retired translation attempts

Date: 2026-12-06

## Change

`TranslationScheduler` now tracks provider calls retired by `reset()` or
`setSource()`. Stale callbacks remain discard-only, but at most
`MAX_RETIRED_REQUESTS` (`8`) can remain in flight. When the cap is full,
pending current-generation work fails explicitly with `BACKPRESSURE` instead
of starting another provider call.

## Verification

- RED: the new regression failed to compile before the retired-attempt cap
  existed (`MAX_RETIRED_REQUESTS` was missing).
- GREEN focused regression: **1/1 PASS**.
- Full `TranslationSchedulerTest`: **27/27 PASS**.
- Full Android JVM suite: **361/361 PASS**, `0` failures, `0` errors, `49`
  XML result files.
- `lintDebug`: **0 issues**.
- Root syntax check: **11 modules PASS**.
- Root protocol/runtime tests: **34/34 PASS**.
- `git diff --check`: **PASS** (existing LF/CRLF normalization warning only).
- Scoped review found no P0/P1 issue; old-generation callbacks remain
  discard-only and repeated resets cannot create unbounded stale provider work.
- No APK/native artifact or release build was produced.

## Remaining gates

Independent worker review remains **NOT VERIFIED** because the worker
workspace has exhausted its credit allocation. Signed APK installation, model
download on a real device, and real AniBox narration playback remain
**NOT VERIFIED**. AniBox was not modified.

## Storage hygiene

Generated Android test/lint output was removed after verification; no APK or
native build output is retained.
