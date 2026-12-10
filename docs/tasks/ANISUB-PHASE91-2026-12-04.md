# AniSub Phase 91 — owner-observer controls fail-closed

## Objective

Close the GPUI dead-control gap: the Rust surface is currently an owner-only,
read-only Messenger observer, but the rendered plan can expose Pause/Resume/
Retry actions. Those controls have no command transport and must not imply that
the UI can drive AniBox playback or alter subtitle timing.

## Scope / allowed files

- `ui/src/lib.rs`
- `ui/tests/focus_graph.rs`
- `apps/gpui-android/src/lib.rs`
- `apps/gpui-android/tests/render_plan.rs`
- this task packet, its evidence, and the roadmap entry

## Non-goals

- no AniBox source or settings;
- no Android Messenger wire/protocol change;
- no owner-ui command path, playback control, or guessed pause/seek behavior;
- no change to subtitle/audio scheduling, model lifecycle or privacy policy.

## Design

Keep `FocusGraph::for_phase` and `FocusGraph::for_state` as command-capable
planning seams for a future authorized controller, but add an explicit empty
owner-observer projection. `ScreenModel::focus_graph()` uses that projection,
so `RenderPlan` never advertises an action for the current read-only bridge.
The visible status and bounded bilingual cue remain unchanged.

## TDD acceptance

- Add a failing test first proving the owner-observer screen has no action in
  disconnected, consent, ready, narrating, paused and error states.
- Make the smallest implementation change, then pass Rust tests, fmt and clippy.
- Keep the existing command-capable `FocusGraph` seam tested independently.
- Run root checks and `git diff --check`.
- Because the rendered control changes, build the UI APK once, capture and
  visually inspect one emulator screenshot, then remove generated build/target
  directories.
- Independent reviewer finds no actionable P0–P2 issue.

## Rollback

Revert only this packet's Rust/UI test/docs hunks. No persisted data or wire
migration is involved.
