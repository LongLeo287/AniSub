# AniSub Phase 98 — reject downloads after voice manager shutdown

## Objective

Make `VoicePackManager` terminal after `shutdown()`. A caller must not be able
to accept a new download into a stopped executor, expose `DOWNLOADING`, or
receive an uncaught `RejectedExecutionException`.

## Scope / allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/voice/VoicePackManager.java`
- `apps/android/app/src/test/java/com/anisub/runtime/voice/VoicePackManagerTest.java`
- this task packet, its evidence, and the roadmap entry

## Non-goals

- no AniBox, protocol, model format, UI, catalog, or signing changes;
- no executor replacement or broad download lifecycle refactor;
- no APK/native build: this is a manager lifecycle and unit-test change.

## TDD acceptance

- Add and run a failing regression first: a shutdown manager rejects a download,
  remains non-busy, and does not enter `DOWNLOADING`.
- Implement the smallest terminal-state guard plus rejection recovery for the
  shutdown/download race.
- Run focused and full Android tests, lint, root checks, `git diff --check`,
  and the relevant Rust gates; clean generated build output after validation.
- Obtain an independent review with no actionable P0–P2 finding.

## Rollback

Revert only the Phase 98 manager/test/docs hunks. No persisted data or wire
contract is changed.
