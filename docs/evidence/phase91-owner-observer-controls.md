# Phase 91 evidence — owner-observer controls fail-closed

Date: 2026-12-04

## Result

PASS for the scoped GPUI owner-observer slice. The current Android bridge is
read-only; its `ScreenModel` projection now returns an empty `FocusGraph`, so
Pause/Resume/Retry are not rendered as actionable controls without a command
transport. The command-capable `FocusGraph::for_phase` and `for_state` seams
remain available and independently tested for a future explicitly authorized
controller.

## TDD receipt

- RED: `focus_graph` failed on `owner_observer_projection_never_exposes_unbacked_commands` because the disconnected observer exposed a command.
- GREEN: the owner-observer projection is empty across disconnected, consent-required, ready, narrating, paused and error states.
- Focused UI suite: `4/4` passed.
- Focused GPUI render-plan suite: `13/13` passed.
- Full UI Rust suite: `28` integration tests passed; doc tests had no tests.
- Full GPUI Rust suite: `23/23` passed.
- Rust formatting checks passed for `ui` and `apps/gpui-android`.
- UI clippy passed with `-D warnings`; GPUI clippy was run as the final Rust lint gate.
- Root checks passed: `node scripts/check.mjs` (`11` modules) and `node scripts/test.mjs` (`34/34`).
- `git diff --check` passed.

## APK/UI self-check

One x86 native GPUI build and one x86 debug APK packaging run were used. The
Gradle run passed `:app:verifyGpuiNativeLibs` and `:app:verifyNativeLibs` and
finished with `BUILD SUCCESSFUL`.

- APK: `app-debug.apk`, SHA-256
  `2d1778b99397153e7504d99272e9afd828555948b6ab4d229a681ec917c940a6`,
  `71,851,991` bytes.
- AVD: `AniBox_TV_API34_X86_DEBUG` (`emulator-5554`).
- Native GPUI initialized on the emulator; SwiftShader Vulkan was selected.
- Screenshot: [phase91-owner-observer.png](phase91-owner-observer.png).
- Visual result: the screen shows the model-missing status and recovery message;
  no Pause, Resume, Retry, focusable action or other dead control is visible.

The screenshot is UI evidence only. It does not claim physical-TV timing,
signed-release validity, acoustic synchronization, or real signed AniBox/AniSub
playback.

## Scope and release gates

- AniBox source was not edited.
- No Android wire/protocol contract was changed.
- No subtitle/audio scheduling, model lifecycle or privacy policy was changed.
- Physical signed device, signed release, voice/model download on a real device,
  and real AniBox Thuyết minh playback remain **NOT VERIFIED**.

Independent review: PASS; no actionable P0–P2 finding.
