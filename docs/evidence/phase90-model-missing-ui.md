# AniSub Phase 90 — model-missing GPUI state

Date: 2026-12-04 (Asia/Ho_Chi_Minh)

## Change

The owner-only Android decoder now projects the bounded `MODEL_MISSING` code
from either the legacy Vietnamese `voicePack.state=MISSING` or the live
capability shape `voices.vi.state=MISSING` when the legacy store status is
`ERROR`. Generic errors, downloading and ready states retain their precedence.
Rust/GPUI adds `UiPhase::ModelMissing`, clears stale cue/download/consent data,
and renders Vietnamese copy without exposing raw capability JSON. The phase has
no misleading D-pad action because download consent is not yet a GPUI command.
AniBox source and the major-1 wire contract were not changed.

## TDD and review

- Initial RED: Java/Rust/GPUI tests failed before the new state/variant existed.
- GREEN: worker focused suites passed Java `11/11`, Rust UI `27/27`, and GPUI
  host `23/23`.
- Integration RED: a real emulator with an empty AniSub store remained generic
  `CONNECTING`; the new regression test for `voicePack=ERROR + voices.vi=MISSING`
  failed (`12` tests, `1` failure).
- Integration GREEN: focused `NativeServiceEventDecoderTest` passed; final full
  Android JVM suite passed `299` tests with `0` failures, `0` errors and `0`
  skipped.
- Rust `fmt` and both `clippy --all-targets -- -D warnings`: PASS.
- `lintDebug`: PASS, `0` issues.
- Root `node scripts/check.mjs`: PASS, `11` modules.
- Root `node scripts/test.mjs`: PASS, `34/34`.
- `git diff --check`: PASS.
- Independent static review: PASS, no actionable P0–P2 finding.

## UI self-check

One x86/API26 native GPUI release build was produced with `cargo ndk`, and one
incremental x86 debug APK was packaged with the final Java fix. The GPUI
NativeActivity was opened from AniSub Settings on the `AniBox_TV_API34_X86_DEBUG`
AVD after clearing only the task-owned emulator app data. The screenshot was
visually inspected:

![Phase 90 model-missing state](phase90-model-missing.png)

It shows `Chưa có gói giọng AI` and `Mở cài đặt AniSub để xác nhận tải gói
giọng AI`, with no subtitle cue or action button. `dumpsys` confirmed the
resumed `android.app.NativeActivity`; logcat confirmed `android_main entered`,
two graphics adapters and a selected SwiftShader adapter.

APK SHA-256: `86b6a0e18b579f3612e12b17e0b92c255f9f0f19b44ae687b057e5f0022b10e1`.

## Remaining gates

Physical TV, signed release installation, model download on a real signed APK,
and real signed AniBox/AniSub narration playback remain **NOT VERIFIED**. OCR,
ASR capture and hard-subtitle masking remain outside AniSub's authorized
boundary.
