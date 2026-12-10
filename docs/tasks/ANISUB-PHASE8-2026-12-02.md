# AniSub Phase 8 — Rust/GPUI UI boundary and TDD gate

## Scope

Introduce a small, pure-Rust UI state boundary that can later be rendered by
GPUI, while preserving the existing Android service and AniBox Binder contract.
This phase does not migrate `SettingsActivity` or change AniBox.

## User-mandated quality gates

- Write the test before the implementation and run the targeted test once in a
  failing state.
- After implementation, run Rust type checking, formatting, linting and tests.
- If a UI surface is rendered or changed, capture it on the target runtime and
  inspect the screenshot before calling the UI work complete.

## Allowed files

- `ui/` Rust source and Cargo manifests created for this phase.
- `docs/tasks/ANISUB-PHASE8-2026-12-02.md`
- `docs/roadmap.md`

## Non-goals

- No edits to AniBox.
- No replacement of Android `SettingsActivity` in this phase.
- No claim that GPUI is already a production Android renderer for AniSub.
- No APK integration until an Android GPUI host, NDK toolchain and arm64
  emulator/device screenshot are available.

## Acceptance

1. The Rust UI model has tests for initial state, bounded cue display and
   terminal/error state transitions.
2. The first targeted test run is recorded as an expected failure before the
   implementation exists.
3. The implemented Rust crate passes `cargo fmt --check`, `cargo check`,
   `cargo test` and `cargo clippy -- -D warnings` where the local toolchain and
   dependency availability permit.
4. The Android Gradle test/lint/build gates remain green.
5. UI screenshot evidence is required for the later GPUI host task; this phase
   has no rendered UI and therefore has no screenshot claim.

## Rollback

Remove only the new `ui/` crate and this phase packet. Existing Android source,
contract fixtures and runtime behavior remain unchanged.

## Open risk

The current host has Rust but no Android NDK or `cargo-ndk`, and no existing
GPUI integration. The next implementation phase must first prove the Android
host path on arm64 before moving product UI code.

## Recorded result (2026-12-02)

- TDD red run: `cargo test --manifest-path ui/Cargo.toml` failed because the
  declared library `ui/src/lib.rs` did not yet exist.
- Green Rust run after implementation: `cargo fmt --check`, `cargo check`,
  `cargo test` (3/3) and `cargo clippy -- -D warnings` all passed.
- Android regression run: `:app:testDebugUnitTest`, `:app:lintDebug` and
  `:app:assembleDebug -PemulatorAbi=x86` passed; `git diff --check` passed.
- Screenshot: not applicable; no UI renderer or Android UI was changed in this
  phase.
