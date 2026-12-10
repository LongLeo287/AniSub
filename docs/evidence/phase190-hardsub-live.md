# Phase 190 evidence — hardsub MediaProjection live fixture

Date: 2026-12-10 (Asia/Saigon)

## Scope

This phase adds only a debug fixture and bounded OCR diagnostics. AniBox source
and APK were not modified.

## Implemented

- Debug-only `screen-fixture` renders a large Chinese burned-in subtitle in the
  lower screen region and logs only `screen-fixture rendered`.
- OCR diagnostics log only bounded state/signal markers; no recognized text,
  pixel values, or payload is logged.
- OCR upscales only the bounded ROI to a maximum 1600x640 and marks the bitmap
  opaque before ML Kit recognition.
- A common softsub/hardsub ingress remains bounded and generation/session-gated.

## Verification

- TDD RED: source test failed before the debug fixture, OCR marker, and ROI
  preprocessing were implemented.
- Focused `HardSubtitleCaptureSourceTest`: PASS after implementation.
- Debug APK build/install on `emulator-5554`: PASS.
- MediaProjection consent and virtual display: PASS; Android reports the
  `AniSub hardsub OCR` virtual display at 960x540.
- ML Kit pipeline receives live frames: PASS; log reports OCR processing via
  VisionKit.
- Live hardsub admission: **PASS** on `emulator-5554` after the debug fixture
  was made frame-active. The first static frame correctly showed
  `frame signal=1` / `roi signal=0`; subsequent video-like frames showed
  `frame signal=1` / `roi signal=1`, `hardsub ocr accepted`, and
  `AniSubService: hardsub accepted`. This proves the consented capture → ROI →
  ML Kit → shared ingress path on the emulator.
- The isolated contract client also displayed `STARTED/FINISHED` lifecycles in
  the same session. Its synthetic clock still showed multi-second deltas, so
  exact video A/V timing is **NOT VERIFIED** by this fixture.

## Consequence

Softsub live contract remains PASS from the same emulator session. Hardsub
capture admission is now PASS on the emulator; exact subtitle/video/voice
timing, real AniBox provider playback, signed APK, and physical-device gates
remain **NOT VERIFIED**. No release or AniBox source modification is made from
this phase.
