# AniSub Phase 97 — recover a staged registry after quarantine commit failure

## Objective

Make model quarantine durable across an immediate process restart when the
registry rename fails after the rollback sidecar has been persisted. A corrupt
model must not be resurrected as `lastKnownGood`, and a valid previous model
must remain the recovery candidate.

## Scope / allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/models/ModelStore.java`
- `apps/android/app/src/test/java/com/anisub/runtime/models/ModelStoreTest.java`
- this task packet, its evidence, and the roadmap entry

## Non-goals

- no AniBox, protocol, caller-trust, UI, voice-catalog, or signing changes;
- no model format migration or broad storage refactor;
- no APK/native build: this is a Java persistence and regression-test change.

## TDD acceptance

- Add and run a regression test first; it must fail against the current code
  after a `BEFORE_REGISTRY_RENAME` failure followed by an immediate restart.
- Implement the smallest fail-closed recovery of a valid staged registry
  snapshot, requiring its matching rollback sidecar generation.
- Run focused and full Android tests, lint, root checks, and
  `git diff --check`; clean generated build output after validation.
- Obtain an independent review with no actionable P0–P2 finding.

## Rollback

Revert only the Phase 97 `ModelStore`, test, task/evidence, and roadmap hunks.
No wire or persisted-format migration is introduced.
