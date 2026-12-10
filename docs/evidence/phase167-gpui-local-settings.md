# Phase 167 evidence — bounded GPUI local Settings route

Date: 2026-12-06

## Result

The owner Rust/GPUI surface now exposes exactly one bounded local action,
`OpenSettings`, only for `MODEL_MISSING` and `UPDATE_AVAILABLE`. The action
calls Android `SettingsActivity` through the local JNI bridge. It does not send
a Messenger command, add a protocol field, or bypass AniBox caller trust.

## TDD receipt

- RED: the new UI focus test failed because `UiAction::OpenSettings` did not
  exist.
- GREEN: the focused UI suite passed `5/5` after the public seam was added.
- RED: the renderer activation test failed because
  `is_settings_activation_key` did not exist.
- GREEN: the focused render-plan suite passed `16/16`; TV activation accepts
  only the bounded `enter` key path.

## Verification

- Rust UI: `31/31` tests passed.
- GPUI Android: `37/37` tests passed.
- Rust `cargo fmt --check`: passed.
- Rust `cargo clippy -- -D warnings`: passed for `ui` and `apps/gpui-android`.
- Android JVM task `testDebugUnitTest`: passed (up-to-date task receipt).
- Android `lintDebug`: passed.
- Root Node tests: `40/40` passed.
- Root syntax checks: `15` modules passed.
- Four-ABI native GPUI rebuild and manifest integrity: passed earlier in this
  phase; the checked-in artifact manifest pins the current Rust source hash.
- Android debug APK assembly/install on API-34 x86: passed earlier in this
  phase.
- Visual GPUI screenshot was inspected at
  `docs/evidence/phase167-gpui-model-missing.png`; it shows the bounded
  Vietnamese status and `Mở cài đặt AniSub` action.

## Boundaries still open

The source, unit, lint, packaging and visual gates above pass. A clean
end-to-end DPAD transition from the Settings row into `NativeActivity` was not
reproduced reliably on this emulator session because Android TV focus returned
to another clickable row; it is therefore **NOT VERIFIED**, not claimed as a
runtime PASS. Physical TV, signed release, real release download and live
signed AniBox narration remain **NOT VERIFIED**. No AniBox files were changed.

