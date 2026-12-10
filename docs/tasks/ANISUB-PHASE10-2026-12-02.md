# AniSub Phase 10 — Rust UI runtime event bridge

## Scope

Define the smallest typed boundary between the authenticated Android service
event stream and the Rust/GPUI screen. The Android service remains the source
of truth; the Rust side must only accept bounded, session-scoped events and
must not infer playback timing from UI refreshes.

## Required gates

- Write the event-mapping tests before implementation and record one red run.
- Keep unknown event types, missing cue IDs and oversized text non-fatal.
- Run `cargo fmt --check`, `cargo check`, `cargo test` and
  `cargo clippy --all-targets -- -D warnings` after implementation.
- Rebuild the GPUI debug APK and repeat the API 34 x86 screenshot smoke after
  wiring the event boundary.

## Non-goals

- No AniBox source edits.
- No replacement of `SettingsActivity` until the bridge has a real Binder/JNI
  owner, same-signer evidence and lifecycle tests.
- No UI-driven timing, subtitle synthesis or fallback that can hide a lost cue.

## Acceptance

1. `STARTED`, `FINISHED`, `ERROR` and session-close service events map to the
   bounded Rust state model deterministically.
2. Events from another session/revision cannot mutate the visible cue.
3. Unknown/malformed events are rejected explicitly and are observable in test
   diagnostics without crashing the GPUI host.
4. The bridge remains separate from the subtitle/audio correctness gate; real
   producer timing and dense direct-player evidence remain required.

## Status

## Recorded results — 2026-12-02

- TDD red run: `cargo test --manifest-path ui/Cargo.toml` failed before
  `ServiceEvent` existed with the expected unresolved-import error.
- Implemented a bounded, session/revision-checked `ServiceEvent` mapper in
  `ui/src/lib.rs`. `STARTED` is rejected when the bridge has no local cue text;
  this prevents the Rust screen from inventing or blanking a subtitle.
- Rust gates pass: `cargo fmt --check`, `cargo check`, `cargo test` (7/7) and
  `cargo clippy --all-targets -- -D warnings`.
- Phase status: **BOUNDARY PASS / WIRING OPEN**. The mapper is not yet connected
  to Android Messenger/JNI, so no production UI migration or end-to-end service
  event claim is made.
