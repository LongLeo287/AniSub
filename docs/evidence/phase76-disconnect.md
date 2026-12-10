# Phase 76 evidence — disconnect lifecycle reaches GPUI

Date: 2026-12-03. Scope is the owner-only AniSub bridge; no AniBox source or
Messenger wire contract was changed.

## Finding and fix

Before this phase, `AniSubNativeBridge` emitted `ERROR` with `revision=-1` on
service disconnect. The owner decoder rejected negative revisions and the Rust
JNI guard dropped the event, leaving the GPUI projection on stale session state.

The bridge now emits a local `DISCONNECTED` event. Each binder connection gets a
new reply `Messenger` and `connectionGeneration`; a reply handler drops messages
from an older generation before decoding. Rust keeps a `connection_live` barrier:
only a current `CAPABILITIES` handshake admits playback callbacks. Disconnect
retires the current session, clears cue state, sets `SERVICE_DISCONNECTED`, and
late/unknown STARTED callbacks cannot reopen the screen.

## TDD and verification

- RED: new bridge test initially failed because `BridgeEvent::disconnected()` did
  not exist; the generation/barrier regression tests then failed against the old
  behavior.
- GREEN: GPUI Rust tests 21/21 total (bridge 9/9, render plan 11/11, unit 1/1).
- Android focused owner-bridge test: 11/11.
- Full Android JVM suite: 264/264, failures 0, errors 0.
- `lintDebug`: PASS.
- `cargo fmt --check`: PASS.
- `cargo clippy --locked --all-targets --tests -- -D warnings`: PASS.
- Native x86/API26 build: PASS; Gradle x86 debug APK assemble: PASS.
- `git diff --check`: PASS.

The existing GPUI screenshot evidence remains valid for visual layout; this phase
changes lifecycle state delivery, not the visual layout. Physical TV, signed APK,
real AniBox playback and acoustic synchronization remain NOT VERIFIED.
