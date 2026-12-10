# Phase 51 GPUI owner bridge lifecycle receipt

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

Finding: `android_main` started `AniSubNativeBridge` but did not release it when
the GPUI application loop returned. The stale binding could retain the owner
observer across a NativeActivity recreation.

TDD evidence:

- RED: `GpuiOwnerIntegrationTest.gpuiHostStopsOwnerBridgeWhenNativeLoopReturns`
  failed because `stop_native_bridge()` was absent.
- GREEN: the focused Android unit-test task passed 5/5 after the fix.

Implementation: `android_main` now calls `stop_native_bridge()` immediately
after `Application::run()` returns. The helper invokes the Java bridge's
idempotent `AniSubNativeBridge.stop()` through the existing JNI lookup path.

Post-fix checks:

- GPUI `cargo fmt --check`: PASS.
- GPUI locked tests: PASS (1 crate test plus 2 bridge integration tests).
- GPUI `cargo clippy --locked --tests -- -D warnings`: PASS.
- `cargo check --target x86_64-linux-android --locked`: PASS. The existing
  Android JNI entrypoint warnings are unchanged and are not errors.
- Android focused `GpuiOwnerIntegrationTest`: PASS (5/5).
- No AniBox source was changed; no APK build was performed for this fix.

This closes the owner-bridge lifecycle defect at source/test level. It does not
close physical acoustic timing, signed-release, production interoperability, or
publication gates.

