# Phase 96 evidence — stale cue errors cannot replace current narration

Date: 2026-12-04  
Scope: Rust UI reducer only; no Android/AniBox/protocol changes.

## Finding and change

`RuntimeState::apply(UiEvent::Error)` previously moved the screen to `Error`
even when a cue-scoped error named an older cue while another cue was actively
narrating. The reducer now ignores that stale event. Global errors without a
cue ID and errors for the active cue retain their existing behavior.

## TDD receipt

- RED: focused `runtime_state` regression failed with `left: Error`,
  `right: Narrating` before the reducer guard.
- GREEN: full `runtime_state` integration test passed `15/15`.
- Independent review: PASS; no actionable P0–P3 findings. Reviewer confirmed
  global and active-cue errors remain visible and no visual/protocol code was
  changed.

## Validation

- UI Rust integration tests: `29` passed.
- GPUI Rust workspace tests: `23` passed.
- `cargo fmt --check`: passed for UI and GPUI workspaces.
- UI `cargo clippy --workspace --all-targets -- -D warnings`: passed.
- Root syntax check: `11` modules, no `reference/` or engine files included.
- Root contract tests: `34/34` passed.
- `git diff --check`: passed.

This was a reducer-only change: no visual layout or native payload changed, so
no APK/native build or screenshot was required. Signed release, physical-TV
timing and real signed AniBox/AniSub narration remain **NOT VERIFIED**.
