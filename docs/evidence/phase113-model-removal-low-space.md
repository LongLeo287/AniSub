# Phase 113 evidence — low-space model removal

Date: 2026-12-06

## Scope

`ModelStore` now treats explicit removal as a bounded storage-reclamation
transaction. It keeps the normal `FREE_RESERVE` requirement for download and
install admission, but permits removal when the registry/rollback metadata peak
fits the quota and available space. Metadata is committed before payload
deletion; exact-owned deletion residue remains explicitly reclaimable.

The transaction lane also reconciles a newer staged quarantine before any
later operation can reuse `registry.tmp`. Matching rollback metadata is
required, promotion failures remain fail-closed, and the staged bytes are not
truncated. Regression coverage includes restart and same-instance retry paths.

## Verification

- Focused `ModelStoreTest`: **29/29 PASS**.
- Full Android JVM suite: **352/352 PASS**, `0` failures, `0` errors, `49`
  XML result files.
- `lintDebug`: **0 issues**.
- Root syntax check: **11 modules PASS**.
- Root protocol/runtime tests: **34/34 PASS**.
- `git diff --check`: **PASS** (only existing LF/CRLF normalization warnings).
- No APK, native artifact, or release build was produced.

## Review status

The root audit covered quota/reserve separation, exact peak accounting,
ownership and lease checks, metadata-before-payload ordering, orphan recovery,
and staged-quarantine recovery. The requested independent reviewer could not
run because the worker workspace exhausted its credit allocation; therefore
independent review is **NOT VERIFIED**, not claimed as PASS.

## Release/runtime gates

Signed APK installation, model/voice download on a real device, and real
AniBox narration playback remain **NOT VERIFIED**. AniBox was not modified.

