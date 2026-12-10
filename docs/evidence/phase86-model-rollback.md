# Phase 86 evidence — persisted model rollback candidate

Date: 2026-12-04  
Scope: Android model/voice lifecycle only; no AniBox, protocol, catalog, asset or
release metadata change.

## TDD receipt

Task packet: [ANISUB-PHASE86-2026-12-04](../tasks/ANISUB-PHASE86-2026-12-04.md).

The first focused run was intentionally RED. The new public-seam test failed to
compile because `ModelRegistry.rollbackCandidate(String)` did not exist yet:
`2 errors`, `:app:compileDebugUnitTestJavaWithJavac FAILED`.

The implementation then added one rollback identity per model id, persisted in
generation-matched `rollback.0` / `rollback.1` sidecars. The legacy `registry.*`
record format was kept unchanged; old snapshots without sidecars remain valid.
Promotion rotates the previous known-good identity into the sidecar. Corruption or
removal promotes it back, and a failed quarantine write can be retried after the
in-memory state is already `CORRUPT`.

## Verification

- `ModelStoreTest`: `20/20`, zero failures/errors/skips.
- `VoicePackManagerTest`: `20/20`, zero failures/errors/skips.
- Full Android JVM suite: `283/283`, zero failures/errors/skips.
- `lintDebug`: PASS, `0` issues.
- Root syntax: PASS, `11 modules`.
- Root Node tests: `34/34` pass.
- `git diff --check`: PASS.
- Independent reviewer: PASS; no actionable findings after the sidecar, retry and
  cleanup-lock fixes.

The focused tests cover promotion, restart persistence, process-local `READY`
reset, current-version corruption, current-version removal, failed quarantine
retry, update cleanup and retention of one rollback candidate. Cleanup takes the
shared `ModelStore` monitor while refreshing the registry pointers, so a concurrent
quarantine cannot remove a newly promoted candidate from the stale snapshot.

## Storage/build boundary

The rollback history is bounded to one candidate per model id. Sidecar bytes are
included in storage admission and use the same checksum/alternating-generation
pattern as the registry. No APK was assembled and no UI screenshot was required;
this phase has no visual change. Generated `apps/android/app/build` and
`apps/android/build` directories were removed after validation and verified absent.

Signed release, physical TV, acoustic timing and real signed AniBox/AniSub playback
remain NOT VERIFIED.
