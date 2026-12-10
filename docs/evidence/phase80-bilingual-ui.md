# AniSub Phase 80 — owner-UI bilingual cue projection

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

## Scope

This packet adds an owner-only projection of the normalized subtitle line and
the translated spoken line. AniBox and the external major-1 payload remain
unchanged. The Android bridge, Rust state boundary and GPUI renderer keep the
existing session, revision, generation and bounded-text guards.

## TDD

- RED: the focused Java tests initially failed to compile because the decoder
  had no `spokenText` field and the payload serializer had no owner-only
  overload.
- RED: the Rust bilingual projection test initially failed to compile because
  `ServiceEvent::new` had no spoken-text constructor seam.
- GREEN: the owner-only serializer/decoder, service wiring, Rust projection and
  GPUI render seam were implemented; the focused tests passed.

## Verification

- Focused Android payload/decoder tests: PASS.
- Full Android `:app:testDebugUnitTest`: PASS, `277` tests, `0` failures,
  `0` errors.
- Android `:app:lintDebug`: PASS, `No issues found`.
- Rust UI crate: PASS, `3 + 12 + 5 + 4 = 24` integration tests.
- GPUI Android crate: PASS, `1 + 9 + 12 = 22` tests including the new
  bilingual render projection.
- `cargo fmt --manifest-path ui/Cargo.toml -- --check`: PASS.
- `cargo fmt --manifest-path apps/gpui-android/Cargo.toml -- --check`: PASS.
- `cargo clippy --manifest-path ui/Cargo.toml --all-targets -- -D warnings`:
  PASS.
- `cargo clippy --manifest-path apps/gpui-android/Cargo.toml --all-targets
  -- -D warnings`: PASS.
- `node scripts/check.mjs`: PASS, 11 modules.
- `node scripts/test.mjs`: PASS, 34/34.
- `git diff --check`: PASS.
- Native GPUI x86/API26 release build with `cargo ndk`: PASS; Android x86
  debug packaging with `:app:assembleDebug -PemulatorAbi=x86`: PASS.

## UI self-check

The single bounded x86 debug APK was installed on the existing
`AniBox_TV_API34_X86_DEBUG` emulator and the GPUI `NativeActivity` was opened
through AniSub Settings. The inspected screenshot is
[`phase80-bilingual-ui.png`](phase80-bilingual-ui.png). It shows the title,
readable connection status, AniBox waiting message and the owner bridge footer;
the activity stayed alive and logcat showed `android_main entered` and a
graphics adapter. The emulator had no AniBox playback session, so this image
does not claim live bilingual cue rendering. Live bilingual playback remains a
separate integration gate.

## Review and remaining gates

- Independent read-only review: **CLEAN**, no P0–P3 findings.
- External event shape: owner-only `spokenText` is emitted only when the
  recipient is the authenticated owner UI; external AniBox/client recipients
  never receive that field.
- Malformed, empty and oversized optional spoken text fails closed at the
  strict decoder; raw subtitle text and credentials are not logged.
- Physical TV, real signed AniSub/AniBox pair, live bilingual playback,
  acoustic synchronization, signed release and publication remain **NOT
  VERIFIED**.
- OCR/ASR capture and hard-subtitle masking remain outside AniSub's authorized
  boundary.
