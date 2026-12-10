# AniSub Phase 9 — GPUI Android host feasibility spike

## Scope

Prove a minimal Rust/GPUI Android host can render a bounded AniSub runtime
projection on the isolated Android TV emulator, without replacing the existing
AniSub service or changing AniBox. The spike uses the reviewed `gpui-mobile`
platform layer pinned to commit `5f6afdb570ac2d14f239c8b1e81e483392e9afdd`.

## Required gates

- Add the Rust/Android host test before implementation and run it red once.
- Build the Rust target with `cargo check`/`cargo test`/`cargo clippy` on host;
  build the Android arm64 target with the NDK toolchain.
- Assemble and install a debug APK on an isolated Android target. An arm64
  emulator is not runnable on this x86_64 workstation, so the runtime gate uses
  an isolated API 34 x86 TV AVD; arm64 remains a build-only gate here.
- Capture and inspect a screenshot of the rendered GPUI screen.
- Keep the existing Android service/contract Gradle gates green.

## Allowed files

- `ui/` GPUI host and Rust tests.
- `apps/gpui-android/` only if the host is proven feasible.
- `docs/tasks/ANISUB-PHASE9-2026-12-02.md`
- `docs/roadmap.md`

## Non-goals

- No AniBox source edits.
- No migration of `SettingsActivity` in this spike.
- No replacing the production APK or publishing/signing artifacts.
- No unpinned third-party source or credentials.

## Prerequisites to verify

- Android NDK installed and discoverable by Gradle/cargo-ndk.
- Rust target `aarch64-linux-android` installed.
- `cargo-ndk` available.
- An arm64 emulator/device distinct from the user's existing `emulator-5554`.

## Acceptance

1. A minimal GPUI host renders the AniSub title, runtime status and bounded
   active cue projection from `anisub-ui-core`.
2. The screen remains responsive after open/cue/error/close transitions.
3. Screenshot evidence is stored under `docs/evidence/` with device identity,
   APK hash and timestamp.
4. If prerequisites cannot be installed or the host cannot build, record the
   exact blocker and do not claim GPUI Android completion.

## Recorded results — 2026-12-02

- TDD red run: before `graphics_probe_summary` was implemented,
  `cargo test --manifest-path apps/gpui-android/Cargo.toml` failed with the
  expected unresolved-import error. The helper test then passed.
- Rust host gates passed after implementation: `cargo fmt --check`,
  `cargo check`, `cargo test` (1/1 host probe test), and
  `cargo clippy --all-targets -- -D warnings`. The shared `ui/` crate remains
  green at 5/5 tests with its own fmt/check/test/clippy gates.
- Android arm64 and x86/x86_64 NDK builds plus Gradle debug assembly passed.
  The arm64 emulator gate is blocked by the host: QEMU reports that arm64 is
  unsupported on this x86_64 machine. The original API 30 x86 AVD also cannot
  render GPUI because its EGL surface has no ES 3 support and `vkjson` reports
  no physical Vulkan device.
- Runtime gate passed on isolated `sdk_google_atv_x86` API 34 / Android 14,
  x86 AVD `anisub-gpui-tv-api34` at `emulator-5556`: the Rust entrypoint
  reported two adapters (Vulkan + GL), GPUI selected the NVIDIA Vulkan adapter,
  opened a 1920×1080 window, set `NATIVE_INITIALIZED=true`, and stayed active
  across heartbeat iterations.
- Screenshot self-check passed after visual inspection:
  [phase9-gpui-host.png](../evidence/phase9-gpui-host.png). APK SHA-256:
  `7C7E032ECE8FF78A3FF47E4D54D73DFA206ABF1AD5335D2FEF09AB1DF08C3D1F`.
  Screenshot SHA-256:
  `DA64F8A7D0B1F817F7716A591C030027E6017EBEA01DFD2C760EB846DB5D5E23`.
- Phase status: **SPIKE PASS / PRODUCT UI OPEN**. This proves the GPUI Rust
  host path can render the bounded screen; it does not yet replace
  `SettingsActivity`, wire AniBox playback, or prove subtitle/audio timeline
  correctness. The debug APK is also too large for a release candidate because
  it currently packages multiple debug native ABIs.

## Rollback

Remove only Phase 9 files and any locally installed build toolchain. Do not
touch existing AniSub service sources, AniBox, or the user's emulator.
