# Phase 89 — GPUI native integrity gate

Date: 2026-12-04

Task packet: [ANISUB-PHASE89-2026-12-04](../tasks/ANISUB-PHASE89-2026-12-04.md)

## Delivered

The Android owner APK now has a checked-in
`apps/android/gpui-native-artifacts.json` manifest with size and SHA-256 for
both `libanisub_gpui.so` and `libgpui_mobile.so` across `arm64-v8a`,
`armeabi-v7a`, `x86` and `x86_64`. Gradle's `verifyGpuiNativeLibs` validates the
required libraries for the selected `packagedAbis` and is wired into `preBuild`
alongside the existing sherpa JNI gate. Missing, size-mismatched or digest-
mismatched GPUI binaries fail closed; there is no download or binary rewrite.

## TDD receipt

- RED: the focused source gate ran before implementation with `4` tests and
  `3` failures because the manifest, verification task and `preBuild` wiring did
  not exist.
- GREEN: `GpuiNativeIntegritySourceTest` passed `4/4` after implementation.

## Verification

- Root focused Gradle run executed `verifyGpuiNativeLibs` before `preBuild` and
  passed `4/4` focused tests.
- Full Android JVM suite: `296` tests, `0` failures, `0` errors, `0` skips.
- `lintDebug`: `0` issues.
- Independent review: PASS; no reproducible P0/P1/P2 finding.
- Root checks: `11 modules`; `scripts/test.mjs` `34/34 PASS`.
- `git diff --check`: PASS.
- No native binaries were modified and no APK was assembled in this phase.
- Generated `apps/android/app/build` and `apps/android/build` were removed and
  verified absent after validation.

## Boundaries and remaining gates

This closes native artifact integrity, not release signing. The APK remains
unsigned without owner-provided keystore configuration; real signed install,
physical-TV GPUI/accessibility, acoustic timing and signed AniBox/AniSub
playback remain `NOT VERIFIED`.
