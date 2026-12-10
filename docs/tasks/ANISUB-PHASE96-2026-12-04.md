# AniSub Phase 96 — ignore stale cue errors in the UI projection

## Objective

Keep the Rust UI projection on the current narration cue when a same-session
error arrives for an older cue. A stale cue error must not replace the current
`Narrating` state or surface an unrelated error screen.

## Scope / allowed files

- `ui/src/lib.rs`
- `ui/tests/runtime_state.rs`
- this task packet, its evidence, and the roadmap entry

## Non-goals

- no Android/AniBox protocol or service changes;
- no command/focus graph changes;
- no visual layout, typography or native GPUI changes;
- no screenshot/APK/native build unless the implementation changes rendered
  layout (the target change is reducer-only).

## TDD acceptance

- Add a failing Rust regression first: current cue remains `Narrating` when an
  error names a different, older cue in the same session projection.
- Implement the smallest fail-closed reducer guard while preserving global
  errors (`cue_id == None`) and errors for the active cue.
- Run focused and full Rust tests, format/check/clippy as available, root
  checks and `git diff --check`.
- Obtain an independent review with no actionable P0–P2 finding.

## Rollback

Revert only the Phase 96 reducer/test/docs hunks. No persisted data or wire
migration is involved.
