# Phase 122 evidence — cancel stale auto-download retry after success

Date: 2026-12-06

## Change

`AutoDownloader.finished(true)` now resets the backoff, clears the pending
retry state, and advances the retry generation. A timer already handed to the
scheduler therefore becomes discard-only when a success callback arrives
before the installed-state callback catches up; it cannot start a duplicate
download.

## Verification

- RED: `successInvalidatesAPendingRetryTimer` failed before the fix because
  success left the pending retry active.
- GREEN focused regression: **1/1 PASS**.
- Full `AutoDownloaderTest`: **7/7 PASS**.
- Full Android JVM suite: **362/362 PASS**, `0` failures, `0` errors, `49`
  XML result files.
- `lintDebug`: **0 issues**.
- Root syntax check: **11 modules PASS**.
- Root protocol/runtime tests: **34/34 PASS**.
- `git diff --check`: **PASS** (existing LF/CRLF normalization warning only).
- Scoped review found no P0/P1 issue; success invalidates only this
  controller's obsolete retry generation and does not change consent,
  backoff, transport, or AniBox behavior.
- No APK/native artifact or release build was produced.

## Remaining gates

Independent worker review remains **NOT VERIFIED** because the worker
workspace has exhausted its credit allocation. Signed APK installation, model
download on a real device, and real AniBox narration playback remain
**NOT VERIFIED**. AniBox was not modified.

## Storage hygiene

Generated Android test/lint output will be removed after this evidence is
recorded; no APK or native build output is retained.
