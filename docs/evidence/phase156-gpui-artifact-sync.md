# AniSub Phase 156 — GPUI native source/artifact synchronization

Date: 2026-12-06  
Scope: AniSub only; no AniBox source, protocol, catalog, credentials, or
release metadata was changed.

## Outcome

PASS for the Phase 156 scope. The checked-in GPUI native libraries are now
reproducibly tied to `apps/gpui-android/src/lib.rs` by SHA-256, and Gradle
fails before packaging when the source or any native library diverges from the
manifest.

This phase was necessary because the prior Rust JNI callback fix was present in
source but the default arm native artifacts were older. The first emulator
replay loaded that stale artifact and reproduced the fatal JNI error
`jstring is an invalid local reference: 0x1`. That replay was treated as a
failure, not as release evidence.

## TDD record

1. RED: the new root provenance test failed because
   `gpui-native-artifacts.json` had no `sourceSha256` field.
2. GREEN: added the source digest and Gradle verification, rebuilt all four
   Android ABIs, updated the exact library sizes/digests, and reran the test.

The source digest pinned by the manifest is:

`8e3324c258e6dd0be0c7db729ef0c49d41169c79b7079c209c17a41a0c1b2558`

## Implementation

- `apps/android/app/build.gradle` verifies the GPUI Rust source SHA-256 before
  native packaging and keeps the existing per-library size/SHA-256 checks.
- `apps/android/gpui-native-artifacts.json` records the source digest and the
  rebuilt `arm64-v8a`, `armeabi-v7a`, `x86`, and `x86_64` libraries.
- `tests/integration/gpui-native-provenance.test.mjs` prevents removal of the
  source-to-artifact provenance gate.
- Task packet: [ANISUB-PHASE156-2026-12-06](../tasks/ANISUB-PHASE156-2026-12-06.md).

## Verification

| Gate | Result |
|---|---|
| Root TDD suite | PASS — 40/40 |
| Root `npm run check` | PASS — 15 modules |
| Android JVM tests | PASS — 390/390 across 51 XML suites |
| Android `lintDebug` | PASS |
| GPUI native integrity and debug APK build | PASS |
| Rust UI tests | PASS — 29/29 |
| Rust GPUI Android tests | PASS — 36/36 |
| Rust `cargo fmt --check` | PASS |
| Rust UI/GPUI `cargo clippy` | PASS |
| Emulator GPUI launch | PASS — `NativeActivity` remained resumed for 10 seconds; no JNI fatal, SIGABRT, or process-death marker in the clean replay log |
| UI screenshot self-check | PASS — Settings and GPUI screens captured and visually inspected |

The final emulator APK was built once with `-PemulatorAbi=x86`, installed on
`emulator-5554`, and then removed with the generated build outputs after
evidence capture. Screenshots:

- [GPUI emulator screen](phase156-gpui-emulator.png)
- [Settings screen](phase156-settings-emulator.png)

## Remaining release gates

These are intentionally not marked complete:

- signed release APK installation on a physical target;
- consented real voice/model download and rollback/recovery on the target;
- live AniBox Thuyết minh playback covering pause, seek, speed, reconnect,
  subtitle timing, and provider failure behavior;
- independent worker review of this phase.

Therefore Phase 156 is complete, but AniSub is not yet a verified 100%
production release.
