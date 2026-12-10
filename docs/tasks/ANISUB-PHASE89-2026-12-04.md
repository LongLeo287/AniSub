# AniSub Phase 89 — GPUI native integrity gate

## Objective

Make the Android packaging path fail closed when a GPUI native library is
missing, size-mismatched or changed from the reviewed build artifact.

## Scope / allowed files

- `apps/android/gpui-native-artifacts.json`
- `apps/android/app/build.gradle`
- `apps/android/app/src/test/java/com/anisub/runtime/GpuiNativeIntegritySourceTest.java`
- this task packet, its evidence, and the roadmap entry

## Non-goals

- do not rebuild or replace `.so` binaries;
- do not change Rust/GPUI source, AniBox, protocol, permissions, versioning,
  release manifest or signing configuration;
- do not claim that a hash manifest makes an unsigned APK a release;
- do not make an absent native payload silently optional for a packaged APK.

## Design

Add a checked-in manifest containing the reviewed size and SHA-256 for each
required `libanisub_gpui.so` and `libgpui_mobile.so` per packaged ABI. A
Gradle `verifyGpuiNativeLibs` task validates only the ABIs selected by the
existing `packagedAbis` rule, and `preBuild` depends on it alongside the
existing sherpa integrity gate. The task remains deterministic and does not
download or write binaries.

## Acceptance

- RED is recorded before the manifest/task/source gate exists;
- missing, wrong-size and wrong-digest GPUI inputs fail closed;
- ARM release ABIs and the explicit emulator ABI are covered;
- source tests verify the task is wired before `preBuild` and does not weaken
  AniBox trust or release signing rules;
- Android JVM tests, lint, root checks and `git diff --check` pass;
- no APK build is required for this metadata/build-logic slice; no generated
  build directory is retained.

## Rollback

Revert only the Phase 89 manifest, Gradle gate, focused test and docs. No
runtime data migration is involved.
