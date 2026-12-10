# AniSub Phase 76 — disconnect lifecycle reaches the GPUI state boundary

## Scope

- **Owner:** AniSub root integration
- **Allowed files:** `apps/android/app/src/main/java/com/anisub/runtime/AniSubNativeBridge.java`, `apps/android/app/src/test/java/com/anisub/runtime/GpuiOwnerIntegrationTest.java`, `apps/gpui-android/src/lib.rs`, `apps/gpui-android/tests/bridge_state.rs`, this packet, `docs/evidence/phase76-disconnect.md` and `docs/roadmap.md`
- **Non-goals:** no AniBox edits; no Messenger wire/protocol change; no new permission; no playback command dispatch; no UI redesign
- **Seams:** Java owner-bridge disconnect callback → bounded JNI event → Rust `apply_bridge_event` → sessionless Error screen

## Acceptance

1. A Binder/service disconnect emits a local bounded `DISCONNECTED` event instead of an invalid negative-revision playback event.
2. Each service connection gets a fresh reply channel/generation; late replies from the prior binder are dropped before decoding.
3. JNI admits only the explicitly allowed sessionless lifecycle event and normalizes its revision safely.
4. Rust requires a current CAPABILITIES handshake before playback callbacks, retires the current session on disconnect, and exposes `SERVICE_DISCONNECTED` as an Error state.
5. A late STARTED/FINISHED from the disconnected session or an unknown old session cannot reopen or mutate the UI.
6. TDD red is recorded before implementation; Rust/Android focused tests, format/lint and root checks pass afterward.

## Result

- RED: bridge test failed before the constructor existed; follow-up regression tests
  failed before the connection barrier (unknown STARTED and stale capability paths).
- GREEN: Rust bridge 9/9, all GPUI Rust targets 21/21, Android JVM 264/264,
  `lintDebug` PASS, `cargo fmt --check` PASS, clippy `-D warnings` PASS.
- Native x86/API26 library build and x86 debug APK assemble: PASS.
- No Messenger wire or AniBox source changed. No signed-release/physical-TV claim.

## Rollback

Revert only the listed bridge/Rust/test/docs hunks. No protocol or AniBox rollback is involved.
