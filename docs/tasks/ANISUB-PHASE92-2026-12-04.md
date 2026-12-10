# AniSub Phase 92 — reconcile translation models after process restart

## Objective

Close the Track B1/A2 lifecycle gap where `MlKitTranslation` restores a
persisted model hint from `SharedPreferences`, while `RuntimeHost` does not
reconcile that hint with ML Kit after a process restart. A removed or broken
model could therefore be advertised as ready until the first translation
failed.

## Scope / allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/translate/MlKitTranslation.java`
- `apps/android/app/src/main/java/com/anisub/runtime/RuntimeHost.java`
- focused Android JVM/source tests for the translation lifecycle
- this task packet, its evidence, and the roadmap entry

## Non-goals

- no AniBox source, settings, database or credentials;
- no Messenger/protocol field or capability semantic change;
- no ML Kit provider replacement or online fallback;
- no automatic download: refresh is read-only and consent remains required;
- no APK/native rebuild unless the final scoped validation requires it.

## Design

Persisted model names are only a restart hint. Until an asynchronous ML Kit
`getDownloadedModels` reconciliation succeeds, non-English models are exposed
as `MISSING` (fail closed). A successful refresh replaces the hint with the
provider's installed set; a failed refresh does not promote stale hints. The
composition root starts one refresh after constructing the translator, while
the settings screen may continue to request an explicit refresh.

## TDD acceptance

- Add a failing test/source guard first for fail-closed restart state and root
  refresh ownership.
- Implement the smallest lifecycle change and pass the focused suite.
- Run Android JVM tests, `lintDebug`, root checks and `git diff --check` as
  proportionate gates; report each result separately.
- Keep queues and consent behavior unchanged.

## Rollback

Revert only the Phase 92 translation lifecycle source/test/docs hunks. No data
migration or wire migration is introduced.
