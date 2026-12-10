# AniSub Phase 86 — persisted model rollback candidate

## Task packet

### Problem

The model store remembers only the currently promoted `lastKnownGood` identity.
After a newer model is promoted, a later integrity/provider failure can quarantine
that model without a persisted pointer to the previous known-good version. The
voice manager therefore cannot prove a restart-safe rollback path.

### Scope

Add one bounded, persisted rollback-candidate identity per model id. The identity
is stored in a generation-matched `rollback.0`/`rollback.1` sidecar so the legacy
`registry.*` payload remains readable by older AniSub code. Promotion
rotates the previous known-good identity into that slot; corruption/removal of the
current known-good promotes the candidate back. The existing `lastKnownGood`
meaning and process-local `READY` residency semantics remain unchanged. Existing
registry snapshots without the optional field remain readable.

### Allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/models/ModelRegistry.java`;
- `apps/android/app/src/main/java/com/anisub/runtime/models/ModelStore.java`;
- `apps/android/app/src/main/java/com/anisub/runtime/voice/VoicePackManager.java`;
- `apps/android/app/src/test/java/com/anisub/runtime/models/ModelStoreTest.java`;
- `apps/android/app/src/test/java/com/anisub/runtime/voice/VoicePackManagerTest.java`;
- this task packet;
- `docs/evidence/phase86-model-rollback.md`;
- `docs/roadmap.md`.

### Non-goals

- No AniBox edits or protocol changes.
- No catalog, voice asset, APK version or release metadata changes.
- No automatic download, silent downgrade, or native-provider fallback.
- No unbounded model history: retain at most one rollback candidate per id.

### Public seam under test

`ModelRegistry.rollbackCandidate(id)` exposes only the bounded identity selected
for a future explicit recovery; `ModelStore.markReady`, `markCorrupt`, `remove`
and a fresh `ModelStore` instance prove promotion, quarantine, recovery and
restart persistence. `VoicePackManager` proves superseded cleanup keeps the
candidate and does not delete it on startup.

### Acceptance

1. A second ready version records the first as the rollback candidate.
2. Corrupting/removing the current known-good version promotes the candidate,
   fail-closed if the candidate is itself corrupt, and persists the result.
3. A fresh store instance reads the candidate and does not restore process-local
   `READY` residency.
4. Voice-pack superseded cleanup retains only the current version plus the one
   rollback candidate; older candidates are removed safely.
5. Tests are written before implementation, show RED, then GREEN; Android JVM
   tests, lint, root checks and `git diff --check` pass. Generated build dirs are
   removed after validation.

### Rollback

Revert only the listed model-store/voice-manager source and tests plus this phase's
evidence/roadmap entry. Existing registry snapshots must remain readable during
rollback; no user model data is deleted by the implementation change itself.
