# Phase 205 — Cake voice emulator smoke

Date: 2026-12-10

## Environment

- AVD: `AniBox_TV_API34_X86_DEBUG`
- Serial: `emulator-5554`
- API: 34 / Android 14 / x86
- Physical device: not used

## Receipt

- `:app:assembleDebug` — PASS.
- APK installed with `--reinstall` — PASS.
- Settings accessibility tree listed exactly the approved Cake entries:
  `Ngọc Lan (Cake sid0) · Nữ · Bắc` and
  `Quang Huy (Cake sid2) · Nam · Bắc`; no sid1/sid3/sid4 entry was present.
- Explicit download confirmation accepted; the Cake pack completed integrity
  verification and became installed.
- Native smoke log:

  - `voice_smoke pack=vi-cake-piper-pgl-v4 sid=0 samples=17920 rate=22050`
  - `voice_smoke pack=vi-cake-piper-pgl-v4 sid=2 samples=16896 rate=22050`

- Preview selection logs:

  - `voice_ready id=cake-ngoc-lan language=vi`
  - `voice_ready id=cake-quang-huy language=vi`

- Orca emulator helper was killed after the run; no emulator was left running
  by this phase.

## Boundaries

This is real emulator download/load/PCM/selection evidence. It does not prove
human-perceived voice quality, Vietnamese pronunciation accuracy, thermal/RAM
behavior on P650, subtitle-to-video timing, AniBox provider interoperability,
physical-device audio, or signed-release behavior.
