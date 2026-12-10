# AniSub Phase 69 — bounded TV focus graph semantics

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

## Task packet

### Goal

Add a renderer-agnostic action and focus graph for the Android TV surface.
Focus must be derived from the current bounded `ScreenModel` phase, expose no
action while the surface is connecting/downloading, and wrap deterministically
for D-pad navigation. This gives the eventual GPUI renderer one stable source
of interaction semantics instead of embedding phase logic in layout code.

### Allowed files

- `ui/src/lib.rs`
- `ui/tests/focus_graph.rs`
- this task packet and matching roadmap/evidence

### Non-goals

- No GPUI layout/rendering change, screenshot, emulator or accessibility claim
  in this packet.
- No Android Java/JNI/protocol/AniBox/model/translation changes.
- No automatic action dispatch; this packet defines the bounded focus model
  only.

### Public seams

- `ScreenModel::focus_graph()` derives visible actions from the current phase.
- `FocusGraph::move_focus(FocusDirection)` performs deterministic D-pad
  navigation and returns the newly focused action.

### Acceptance

- TDD RED is recorded before implementation.
- Disconnected exposes Connect; consent exposes AcceptConsent; ready/narrating
  expose Pause; paused exposes Resume; error exposes Retry.
- Connecting/downloading expose no actionable focus.
- Empty graphs remain safe; non-empty graphs wrap for all D-pad directions.
- The graph is bounded and contains no subtitle text, raw error or credentials.
- Rust format/test/clippy and root syntax/contract tests pass.

### Rollback

Revert only the Phase 69 Rust focus-model/test/packet/roadmap hunks. Preserve
the existing GPUI renderer and prior runtime/model evidence.

## Evidence

- TDD RED: `cargo test --manifest-path ui/Cargo.toml --locked --test
  focus_graph` first failed because `FocusGraph`, `FocusDirection`, `UiAction`
  and `ScreenModel::focus_graph` did not exist.
- TDD GREEN: the final Rust UI suite passed 20 tests (2 focus-graph, 10
  runtime-state, 5 screen-model and 3 service-event) with zero failures. The
  GPUI Android crate passed 3 tests with zero failures.
- `cargo fmt --check` passed for both crates; clippy with `-D warnings` passed
  for `ui` all targets and `apps/gpui-android` tests.
- Independent source review: PASS with no P0-P3 findings after adding coverage
  for all four D-pad directions on empty and single-action graphs.
- No GPUI renderer/layout was changed, so no screenshot, emulator, physical
  device or accessibility-rendering claim is made. This phase only supplies
  the bounded semantics for the next renderer packet.
- Temporary Rust target directories are removed after validation.
