# AniSub Phase 87 — bounded translation recovery

## Objective

Reduce avoidable lost narration when the translation provider has a transient
failure or timeout, without introducing an unbounded retry loop or changing the
AniBox wire contract.

## Scope / allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/translate/TranslationScheduler.java`
- `apps/android/app/src/test/java/com/anisub/runtime/translate/TranslationSchedulerTest.java`
- this task packet, its evidence, and the roadmap entry

## Non-goals

- no AniBox source, protocol schema, `anisub.json`, catalog, permission, or
  release changes;
- no ML Kit provider replacement or network-policy change;
- no automatic retry for `TRANSLATE_MODEL_MISSING` or
  `TRANSLATE_UNAVAILABLE`;
- no retry after session/source invalidation, cue removal, or a terminal result.

## Design

Each cue may have at most two provider attempts in the current scheduler
generation. `PROVIDER_FAILED` (including the scheduler timeout) re-queues the
same cue once, while model-missing and unavailable errors remain fail-closed.
The retry is immediate on the scheduler's serialized executor, so it adds no
new timer or queue. Late callbacks from the retired attempt are rejected by the
existing per-attempt token. Only the final failure is emitted to the listener.

## Acceptance

- RED is recorded first with a test that expects one bounded retry;
- transient failure then success produces one provider success and no failure
  event;
- two transient failures produce exactly two attempts and one terminal failure;
- model-missing remains one attempt and fails all pending cues as before;
- stale callbacks, queue bounds and existing translation ordering remain green;
- full Android unit tests, `lintDebug`, root checks and `git diff --check` pass;
- generated build directories are removed after validation.

## Rollback

Revert only the Phase 87 scheduler/test/docs hunks. No data migration or model
format change is involved.
