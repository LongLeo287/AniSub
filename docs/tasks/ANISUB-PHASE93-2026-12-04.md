# AniSub Phase 93 — timeline window bounds fail closed

## Objective

Close a Track A1 boundary defect in `CueTimeline.window`: callers requesting
zero/negative capacity must receive no cues, and an invalid reversed media
range must not be widened into a non-empty window. This protects bounded
lookahead/admission code from accidentally promoting a subtitle when there is
no room.

## Scope / allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/translate/CueTimeline.java`
- `apps/android/app/src/test/java/com/anisub/runtime/translate/CueTimelineTest.java`
- this task packet, its evidence, and the roadmap entry

## Non-goals

- no AniBox source or protocol/wire change;
- no change to cue identity, expiry, speech scheduling or translation policy;
- no build/APK/native artifact unless required by validation;
- no change to the existing positive-capacity window behavior.

## TDD acceptance

- Add failing tests first for zero/negative capacity and reversed range.
- Implement the smallest fail-closed guard, then run the focused timeline suite.
- Run the full Android JVM suite, lint, root checks and `git diff --check`.
- Obtain an independent review with no actionable P0–P2 finding.

## Rollback

Revert only the Phase 93 timeline source/test/docs hunks. No persisted data or
wire migration is involved.
