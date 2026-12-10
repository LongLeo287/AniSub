# Phase 169 evidence — GPUI dispatch panic fix

Date: 2026-12-06

## Result

PASS for the scoped GPUI crash fix on the API-34 x86 emulator. The previous
`NativeActivity` abort was reproduced, fixed test-first, rebuilt into all four
ABIs, and replayed on the real debug APK.

## Root cause

`AniSubView::render` called `Window::on_key_event` while constructing the
render tree. `gpui-pre` expects a dispatch node to be active at that point and
reached `DispatchTree::active_node().unwrap()` in `key_dispatch.rs`, causing a
native `SIGABRT` before the GPUI screen could be used.

The fix registers the Settings activation handler on the rendered action
element with GPUI's public `on_key_down` seam. The handler remains bounded to
`MODEL_MISSING`/`UPDATE_AVAILABLE` and still calls only the local Android
`SettingsActivity` route.

## TDD receipt

- RED: `render_plan` focused run — `17` tests, `16` passed, `1` failed. The
  regression test rejected the old `window.on_key_event` registration.
- GREEN: `render_plan` focused run — `17/17` passed.
- The source regression asserts that the global Window handler is absent and
  the rendered element owns `.on_key_down`.

## Runtime receipt

- Rebuilt `libanisub_gpui.so` and `libgpui_mobile.so` for
  `armeabi-v7a`, `arm64-v8a`, `x86`, and `x86_64` at API 26.
- `verifyGpuiNativeLibs`, `verifyNativeLibs`, and `assembleDebug` passed for
  the x86 emulator APK.
- Fresh API-34 x86 emulator install launched
  `com.anisub.runtime/android.app.NativeActivity` and stayed alive.
- The prior `Fatal signal 6`, `key_dispatch.rs` unwrap, and
  `Option::unwrap` signatures were absent after the fix.
- `DPAD_CENTER` (`keyevent 23`) opened the explicit local
  `com.anisub.runtime/.SettingsActivity`.
- `ENTER` (`keyevent 66`) also opened the same Settings activity after a fresh
  GPUI launch.
- Screenshot was captured and visually inspected:
  [phase169-gpui-no-panic.png](phase169-gpui-no-panic.png).

The recurring `GpuiPlatformView` class-not-found warning from the upstream
mobile probe remains non-fatal and did not prevent the NativeActivity from
rendering or handling input.

## Remaining release gates

This phase does not claim a production release. Signed-release installation,
physical Android TV testing, acoustic/thermal/RAM gates, real provider timing,
and live signed AniBox narration remain **NOT VERIFIED**. AniBox was not
modified.
