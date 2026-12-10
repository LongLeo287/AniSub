# AniSub Phase 81 — translation source rebase invalidates stale results

## Task packet

### Scope

Make `TranslationScheduler.setSource()` invalidate every cue result from the
previous source language before the new source is used. This protects the
runtime when language detection is corrected or re-run and the detected source
becomes the target voice language.

### Allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/translate/TranslationScheduler.java`
- `apps/android/app/src/test/java/com/anisub/runtime/translate/TranslationSchedulerTest.java`
- this task packet
- `docs/evidence/phase81-translation-source-rebase.md`
- `docs/roadmap.md`

### Non-goals

- No AniBox edits or protocol changes.
- No translation provider, model download, UI, permission or release changes.
- No logging of subtitle text or provider payloads.

### Acceptance

1. A regression test fails before the implementation when a completed result
   is followed by a source change to the target language.
2. Source rebase clears old completed, pending and failed results, preserves
   bounded item ownership, and leaves empty cues immediately complete.
3. Existing cancellation, timeout, cache and stale-generation tests remain
   green.
4. Full Android unit tests, lint and repository checks pass; generated build
   directories are removed after validation.

### Rollback

Revert only the scheduler/test and Phase81 documentation hunks. Preserve all
earlier runtime, bridge, model and UI work.

## TDD record

RED: the focused regression failed before implementation because the old
translated result remained visible after `setSource("vi")`.

GREEN: `setSource()` now resets every item and restores empty cues to an
immediate `DONE` result. The focused scheduler suite and the final full Android
suite passed. Independent review was CLEAN after the explicit empty-cue test
was added.

Final evidence is in
[`docs/evidence/phase81-translation-source-rebase.md`](../evidence/phase81-translation-source-rebase.md).
