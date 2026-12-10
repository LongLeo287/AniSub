# Phase 126 evidence — serialize translation model mutations

Date: 2026-12-06

## Change

`MlKitTranslation.delete()` now rejects while any translation model download
is active, not only when the requested language matches the active download.
This serializes the shared reconciliation mutation generation and prevents a
download callback for language A from invalidating a delete callback for
language B.

## Verification

- RED: `deleteSerializesAgainstAnyModelDownload` failed before the guard
  existed because deletion checked only `downloading.contains(lang)`.
- GREEN focused regression: **1/1 PASS**.
- Full Android JVM suite: **365/365 PASS**, `0` failures, `0` errors, `49`
  XML result files.
- `lintDebug`: **0 issues**.
- Root syntax check: **11 modules PASS**.
- Root protocol/runtime tests: **34/34 PASS**.
- `git diff --check`: **PASS** (existing LF/CRLF normalization warning only).
- Scoped review found no P0/P1 issue; the change only serializes model
  mutations and preserves provider, consent, language and protocol behavior.
- No APK/native artifact or release build was produced.

## Remaining gates

Independent worker review remains **NOT VERIFIED** because the worker
workspace has exhausted its credit allocation. Signed APK installation, model
download on a real device, and real AniBox narration playback remain
**NOT VERIFIED**. AniBox was not modified.

## Storage hygiene

Generated Android test/lint output will be removed after this evidence is
recorded; no APK or native build output is retained.
