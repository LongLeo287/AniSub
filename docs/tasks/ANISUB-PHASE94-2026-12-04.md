# AniSub Phase 94 — narration start history is generation-scoped

## Objective

Prevent `NarrationPipeline.started(id)` from reporting a start from an older
session/revision when a cue id is reused after `stop()` or seek.

## Scope / allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/ai/NarrationPipeline.java`
- `apps/android/app/src/test/java/com/anisub/runtime/ai/NarrationPipelineTest.java`
- this task packet, its evidence, and the roadmap entry

## Non-goals

- no AniBox source, protocol/wire, model, provider or UI changes;
- no change to the stop-vs-main-looper guarantee for the current generation;
- no APK/native build unless required by validation;
- no logging of subtitle text or audio data.

## TDD acceptance

- Add a failing regression test first: reuse the same cue id after stop while
  the new synthesis is held, and assert `started(id)` is false before new PCM
  starts.
- Implement the smallest generation-safe history change and run the focused
  narration suite.
- Run the full Android JVM suite, lint, root checks and `git diff --check`.
- Obtain an independent review with no actionable P0–P2 finding.

## Rollback

Revert only the Phase 94 narration source/test/docs hunks. No persisted data or
wire migration is involved.
