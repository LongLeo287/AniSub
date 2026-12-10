# AniSub Phase 82 — live bilingual owner UI

Date: 2026-12-03

## Result

PASS for the debug emulator gate. The existing AniSub debug APK rendered a
live owner-only GPUI cue with both bounded lines while the separate contract
client completed the same cue lifecycle.

The visual self-check is [phase82-live-bilingual-ui.png](phase82-live-bilingual-ui.png).
It shows `Đang đọc`, the original line `Where are you going?`, the Vietnamese
spoken line `Bạn đi đâu thế`, and the existing `Tạm dừng` action.

## Evidence

- Device: `emulator-5554`, API 34, x86 Android TV AVD.
- AniSub package: `com.anisub.runtime`, existing debug APK, installed once for
  this gate.
- Contract package: `com.anibox.tv.debug`, separate debug-only same-signer
  client, separate UID `10123`.
- Owner GPUI was opened through AniSub Settings; direct shell launch of the
  non-exported NativeActivity was not used as a product path.
- The external client dump recorded:
  `HELLO/OPEN/CUES sent`, one `STARTED c0 elapsed=8008ms expected=8000ms
  delta=8ms`, one `FINISHED c0 elapsed=8797ms`, and a terminal capabilities
  update.
- The service log recorded the external `HELLO`, `OPEN`, `CUES`, and `PLAY`
  lifecycle from the separate UID, plus the real `en → vi` translation result.
- The Vietnamese VAIS voice pack and ML Kit `vi` translation model were
  obtained through the repository's explicit debug harness consent path. This
  is test-device preparation only; it does not claim silent production
  downloads or release-catalog changes.

## Boundaries

- This is emulator-only evidence. It does not prove physical Android TV
  rendering, speaker acoustics, or end-to-end video-clock synchronization.
- It does not prove a signed release, a real released AniBox/AniSub pair, or
  publication/release-gate completion.
- No AniBox source, APK, settings, protocol contract, or credentials were
  changed.
- Phase82 changed no product source, so no TDD RED/GREEN cycle was applicable;
  the gate exercised already-tested Phase80 owner projection and Phase81
  translation correctness.
- The emulator logs still contain a non-fatal GPUI probe warning for the
  optional `dev.gpui.mobile.GpuiPlatformView` class; the native GPUI surface
  initialized and rendered the captured frame successfully.

## Cleanup

The emulator was stopped after capture. Exact temporary Gradle output
directories were removed and checked absent; the retained artifacts are this
Markdown receipt and the single self-check screenshot.
