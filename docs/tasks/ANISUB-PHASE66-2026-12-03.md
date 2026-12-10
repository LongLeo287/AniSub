# AniSub Phase 66 — deepen Rust UI state and event seam

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

## Task packet

### Goal

Turn the current placeholder Rust `ScreenModel` into a bounded, testable UI
state projection for Android TV. This phase does not change the GPUI renderer,
Java service, JNI bridge, AniBox or protocol. It makes the state contract deep
enough that the renderer can later be changed without duplicating runtime
logic.

### Allowed files

- `ui/src/lib.rs`
- `ui/tests/runtime_state.rs`
- `ui/tests/screen_model.rs`
- `ui/tests/service_event.rs`
- this task packet and matching roadmap evidence

### Non-goals

- No GPUI layout/rendering changes or screenshot claim in this phase.
- No Android Java/JNI/protocol event additions.
- No model download implementation, capture, AniBox change or release work.

### Public seam

`RuntimeState::apply(UiEvent)` is the state transition seam and
`ScreenModel::from_runtime(&RuntimeState)` is the renderer projection seam.
The implementation must keep stale/current filtering in the bridge and keep
the UI state bounded and free of raw subtitle logs.

### Required states and transitions

- `Disconnected` / closed session;
- `Connecting` without claiming speech readiness;
- `ConsentRequired` for a required user action;
- `Downloading` with bounded progress and model label;
- `Ready` with no active cue;
- `Paused` without clearing session identity;
- `Narrating` with the current bounded cue;
- `Error` with a redacted stable code.

Acceptance cases must cover open/close, connecting-to-ready, download progress
monotonicity and clamping, pause/resume, narrating/finished, error recovery,
stale event rejection and the 500-character visible cue cap.

### Rollback

Revert only the Phase 66 Rust UI/test hunks. Preserve Java runtime, existing
GPUI binary artifacts and earlier evidence.

## Evidence

- TDD RED: the new runtime and projection cases were added before the
  implementation; the late-completion case failed until `CueFinished` was
  restricted to the currently narrating cue.
- TDD GREEN: `cargo test --manifest-path ui/Cargo.toml --locked` passed 18
  integration tests (10 runtime-state, 5 screen-model, 3 service-event), with
  zero failures; `cargo test --manifest-path apps/gpui-android/Cargo.toml
  --locked` passed 3 tests, with zero failures.
- Quality gates: `cargo fmt --check` passed for both Rust crates; clippy with
  `-D warnings` passed for `ui` all targets and `apps/gpui-android` tests.
- Independent source review: PASS. The reviewer verified bounded cue/label/
  event data, overflow-safe progress, stale-revision handling, auxiliary-state
  clearing and the scoped `CueFinished` transition.
- No GPUI renderer/layout was changed in this packet, so no screenshot or
  device-rendering claim is made. Visual GPUI, Android emulator/physical,
  signed APK and release compatibility gates remain NOT VERIFIED.
- Rust target directories were generated only for validation and are removed
  after the gate; no APK/Gradle build directory is retained by this phase.
