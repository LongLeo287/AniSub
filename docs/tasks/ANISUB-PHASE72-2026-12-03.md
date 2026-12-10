# AniSub Phase 72 — Translation scheduler cancellation hygiene

## Task packet

### Scope

Ensure a translation session reset or source rebase cancels timeout callbacks belonging to
obsolete in-flight jobs. Late provider answers remain ignored by the generation/token guards.

### Allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/translate/TranslationScheduler.java`
- `apps/android/app/src/test/java/com/anisub/runtime/translate/TranslationSchedulerTest.java`
- `docs/roadmap.md`

### Non-goals

- No AniBox changes.
- No protocol, payload, model catalog, ML Kit, TTS, GPUI, or UI changes.
- No provider cancellation claim: the provider port remains best-effort; stale answers must still be
  discarded safely.
- No release, signing, catalog, or `anisub.json` changes.

### Acceptance criteria

1. A reset cancels all obsolete scheduler-owned timeout callbacks before dropping items.
2. A source rebase cancels obsolete timeout callbacks and cannot leave the old generation's timer
   active.
3. Existing late-result, timeout, ordering, cache, and bounded-queue tests remain green.
4. TDD evidence records RED before implementation and GREEN after implementation.
5. Rust/UI and Android validation remains separate; no build artifact is retained after validation.

### Rollback

Revert only the Phase 72 diff in the three allowed files. This restores the previous generation
guards but also restores the timeout-callback retention defect.

## TDD evidence

### RED

Focused test `resetAndSourceRebaseCancelObsoleteTimeouts` failed before implementation because
the obsolete timeout remained active after reset. Independent review then identified the
`forget()` orphan case; `forgottenRunningCueStillHasItsTimeoutCancelled` failed before the
in-flight tracking fix. A final stale-generation regression,
`lateCallbackFromOldGenerationCannotDropNewTimerHandle`, also failed before the callback guard
was corrected.

### GREEN

`TranslationScheduler` now tracks the bounded in-flight items independently of `items`, cancels
their scheduler-owned timeout handles on reset/source rebase, and clears tracking on completion.
Callbacks from an obsolete generation or token return without mutating current-generation
tracking. The focused scheduler suite passed `16/16` after the final fix.

## Verification

- Full Android `:app:testDebugUnitTest`: PASS.
- Android `:app:lintDebug`: PASS.
- Independent read-only review: CLEAN after the stale-generation regression fix.
- No AniBox files, protocol fields, model catalog, release metadata or UI files changed.
- Build outputs under `apps/android/app/build` and `apps/android/build` are temporary and must be
  removed after this validation pass.
