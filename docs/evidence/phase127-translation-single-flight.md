# Phase 127 evidence — single-flight translation model mutation

Date: 2026-12-06

## Change

`MlKitTranslation` now reserves a `deleteInFlight` mutation marker. Downloads
are rejected while deletion is active; deletion is rejected while any download
is active. The marker is cleared on provider completion, provider/runtime
failure and worker submission rejection, so a failed operation cannot wedge
future model management.

## Verification

- RED: `downloadCannotStartWhileDeleteMutationIsInFlight` failed before the
  marker and reverse admission guard existed.
- GREEN focused regression: **1/1 PASS**.
- Full Android JVM suite: **366/366 PASS**, `0` failures, `0` errors, `49`
  XML result files.
- `lintDebug`: **0 issues**.
- Root syntax check: **11 modules PASS**.
- Root protocol/runtime tests: **34/34 PASS**.
- `git diff --check`: **PASS** (existing LF/CRLF normalization warning only).
- Scoped review found no P0/P1 issue; translation model mutations are now
  single-flight without changing provider, consent, language or protocol
  behavior.
- No APK/native artifact or release build was produced.

## Remaining gates

Independent worker review remains **NOT VERIFIED** because the worker
workspace has exhausted its credit allocation. Signed APK installation, model
download on a real device, and real AniBox narration playback remain
**NOT VERIFIED**. AniBox was not modified.

## Storage hygiene

Generated Android test/lint output will be removed after this evidence is
recorded; no APK or native build output is retained.
