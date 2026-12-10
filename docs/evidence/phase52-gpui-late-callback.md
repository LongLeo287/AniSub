# Phase 52 GPUI late-callback receipt

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

Finding: a Messenger reply or `ServiceConnection` callback queued before
NativeActivity teardown could arrive after the bridge instance was replaced.
The callback could then forward stale session data to the Rust queue.

TDD evidence:

- RED: `GpuiOwnerIntegrationTest.ownerBridgeRejectsCallbacksFromInactiveInstances`
  failed before the guard existed.
- GREEN: the focused owner integration test passed 6/6 after the fix.

Implementation: `AniSubNativeBridge` now checks that the instance is still the
static active owner in connection callbacks and reply handling. JNI emission
and outbound Messenger sends are serialized with the same lock and re-check
the active instance, so `stop()` cannot be followed by a stale native event.

Verification:

- Focused `GpuiOwnerIntegrationTest`: PASS, 6/6.
- Full `:app:testDebugUnitTest`: PASS, 236 tests, 0 failures, 0 errors.
- `:app:lintDebug`: PASS.
- No AniBox source was changed.
- No APK was assembled; generated Gradle output is removed after this receipt.

This closes the late-callback source/test gate. Physical acoustic timing,
signed-release interoperability, production device acceptance, and publication
remain open.

