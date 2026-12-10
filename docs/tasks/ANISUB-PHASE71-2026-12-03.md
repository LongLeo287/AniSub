# AniSub Phase 71 — capabilities-to-screen state projection

## Scope

Close the current GPUI bridge gap where the owner-only `CAPABILITIES` callback
is decoded but discarded before Rust. Project only a bounded capability state
(`CONNECTING`, `READY`, `DOWNLOADING`, `ERROR`) into the renderer so AniSub can
show runtime readiness before the first speech cue.

## Public seams under test

- `NativeServiceEventDecoder.decode`: capability JSON becomes a stable state
  code without forwarding raw JSON or subtitle/model content;
- `RuntimeState::apply(UiEvent::Capabilities)`: capability state changes the
  screen only while no playback session is open;
- `apply_bridge_event`: a sessionless capability event is accepted, while
  stale/unknown events remain rejected;
- `ScreenModel::focus_graph`: a capability-ready screen without an active
  playback session has no fake pause control.

## Allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/NativeServiceEventDecoder.java`
- `apps/android/app/src/main/java/com/anisub/runtime/ServiceEventPayload.java`
- `apps/android/app/src/main/java/com/anisub/runtime/AniSubService.java`
- `apps/android/app/src/test/java/com/anisub/runtime/NativeServiceEventDecoderTest.java`
- `apps/android/app/src/test/java/com/anisub/runtime/ServiceEventPayloadTest.java`
- `apps/android/app/src/test/java/com/anisub/runtime/GpuiOwnerIntegrationTest.java`
- `ui/src/lib.rs`
- `ui/tests/runtime_state.rs`
- `ui/tests/focus_graph.rs`
- `apps/gpui-android/src/lib.rs`
- `apps/gpui-android/tests/bridge_state.rs`
- `apps/gpui-android/tests/render_plan.rs`
- `docs/roadmap.md`
- this task packet

## Non-goals

- no AniBox edits or AniBox command-peer replacement;
- no owner UI playback-command dispatch: `ServicePeerRouter` intentionally
  keeps the owner observer read-only;
- no protocol-major/minor change, raw capability JSON in JNI, subtitle text in
  logs, model download, OCR/ASR or TTS changes;
- no release/catalog/`anisub.json` edits.

## Acceptance

- TDD RED is recorded before each production seam implementation;
- capability state is bounded, stable and fail-closed;
- a capability update cannot overwrite an active session/cue;
- ready-without-session does not expose a fake Pause action;
- Rust/Android tests, format, clippy, typecheck, lint and root checks pass;
- temporary build directories are removed after validation.

## Recorded results — 2026-12-03

- TDD RED/GREEN: decoder capability fixtures first failed because the state
  projection returned no code; Rust capability tests first failed because the
  event variant was absent; focus-graph tests first failed because the screen
  model had no session boundary; bridge lifecycle tests first failed because
  `BridgeEvent::close` was absent. Each seam was implemented only after its
  failing test was observed. A separate targeted test run also caught and
  corrected a stale renderer fixture that omitted `session_open`.
- Capability projection is now sessionless and bounded: only
  `CONNECTING`, `READY`, `DOWNLOADING` or `ERROR` crosses JNI. Raw capability
  JSON, cue IDs and text do not. `engine-unavailable` fails closed to `ERROR`,
  and non-boolean `tts` cannot claim readiness.
- Owner-only CLOSE lifecycle is explicit. `CLOSE` carries the current session
  and revision to the read-only owner observer, resets the Rust session, and
  never becomes a new command path or an AniBox peer mutation. Newer close
  revisions are accepted, older ones are rejected, Binder death emits the
  same owner-only close, and a bounded four-entry tombstone prevents late
  callbacks from reopening retired sessions. The service invalidates and
  re-broadcasts its capability snapshot after a normal close.
- Final Rust UI suite passed `23/23`; GPUI Android passed `13/13`; both Rust
  clippy gates passed with `-D warnings`; both rustfmt checks passed. Full
  Android `testDebugUnitTest` and `lintDebug` passed. Native x86/API26 release
  build and Gradle x86 debug APK packaging passed.
- Emulator smoke: the x86 debug APK installed and opened
  NativeActivity only through Settings. The GPUI surface rendered and the
  owner capability callback projected to `Đang kết nối` without a fake Pause
  control. Screenshot self-check: `docs/evidence/phase71-gpui-final.png`.
- NOT VERIFIED: x86/API23 native link, physical TV, real AniBox playback with
  a signed release, acoustic subtitle/audio timing, model-download/recovery
  release gate, compatibility matrix and publication. Emulator was stopped
  after capture; generated `ui/target`, `apps/gpui-android/target`,
  `apps/android/app/build` and `apps/android/build` are removed after the
  final validation pass.

## Rollback

Revert only the Phase71 capability decoder, UI projection, bridge tests,
packet and roadmap hunks. Preserve Phase70 visual renderer and Phase66–69
state/model gates.

