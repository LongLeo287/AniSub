# Phase 123 evidence — serialize pack download with maintenance

Date: 2026-12-06

## Change

`RuntimeHost.downloadPack()` now checks that `ResidencyGate` is `IDLE` and
executes the admission check plus `VoicePackManager.download(true)` inside the
same `synchronized(residency)` section. A pack download therefore cannot be
admitted while `deletePack()` or another maintenance operation owns the gate.

## Verification

- RED: `packDownloadCannotEnterWhileMaintenanceOwnsResidency` failed before
  the admission gate existed.
- GREEN focused regression: **1/1 PASS**.
- Full Android JVM suite: **363/363 PASS**, `0` failures, `0` errors, `49`
  XML result files.
- `lintDebug`: **0 issues**.
- Root syntax check: **11 modules PASS**.
- Root protocol/runtime tests: **34/34 PASS**.
- `git diff --check`: **PASS** (existing LF/CRLF normalization warning only).
- Scoped review found no P0/P1 issue; the change only serializes pack-download
  admission with the existing residency owner and does not alter consent,
  transport, catalog, protocol, or AniBox behavior.
- No APK/native artifact or release build was produced.

## Remaining gates

Independent worker review remains **NOT VERIFIED** because the worker
workspace has exhausted its credit allocation. Signed APK installation, model
download on a real device, and real AniBox narration playback remain
**NOT VERIFIED**. AniBox was not modified.

## Storage hygiene

Generated Android test/lint output will be removed after this evidence is
recorded; no APK or native build output is retained.
