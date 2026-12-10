# Phase 188 evidence — consented hardsub capture

Date: 2026-12-08

## Implemented

- Direct softsub remains authoritative when AniBox supplies text cues.
- Added local bundled ML Kit Latin + Chinese recognition behind `HardSubtitleOcr`.
- Added explicit Settings consent UX and MediaProjection foreground capture in `AniSubService`.
- Capture mirrors a bounded 960x540 AVD display, crops the lower subtitle ROI,
  drops old frames, samples no faster than 250 ms and allows one OCR request in flight.
- Accepted OCR cues use the current session/revision media clock and enter the existing
  bounded narration queue. No subtitle/frame content is logged or stored.

## TDD and source gates

- RED: new projection tests first failed to compile because the config, clock, coordinator and
  capture seam did not exist.
- GREEN: focused projection/config/coordinator/source tests passed.
- RED regression: API 34 reproduced `IllegalStateException: Must register a callback before
  starting capture`.
- GREEN regression: callback registration now precedes `createVirtualDisplay`; focused source
  test passed.
- `:app:testDebugUnitTest`: PASS.
- `:app:lintDebug`: PASS.
- `:app:assembleDebug -PemulatorAbi=x86`: PASS.
- APK install on `emulator-5554`: PASS.

## Emulator/UI evidence

- Settings and consent screens were screenshot-checked in landscape:
  `apps/android/build/anisub-settings-phase188-ocr4.png` and
  `apps/android/build/anisub-hardsub-consent-explainer.png`.
- After the callback fix, `dumpsys media_projection` reported an active `TYPE_SCREEN_CAPTURE`
  owned by `com.anisub.runtime` and a 960x540 virtual display. No new fatal exception was
  observed in the replay.
- The debug-only AVD OCR fixture rendered a local Chinese line and completed with
  `ocr-fixture accepted=true confidence=0.821875`; the harness deliberately did not log the
  recognized text. This verifies the bundled Latin/Chinese ML Kit adapter, not video timing.
- AniBox was reached, but this replay's source failed with `Chưa phát được tập này`/server
  failure. No playable hard-sub frame, OCR cue, Vietnamese narration callback or exact A/V
  delta was therefore available.

## Gate status

| Gate | Status |
|---|---|
| Softsub input contract | PASS at source/JVM level; live AniBox cue delivery NOT VERIFIED |
| Hardsub consent/capture producer | PASS on API-34 AVD startup/revocation seam |
| Bundled OCR on a local Chinese fixture | PASS on API-34 AVD; text content not logged |
| OCR on a real burned-in video fixture | NOT VERIFIED — no playable fixture in this emulator run |
| Subtitle-to-video timing/no dropped cues | NOT VERIFIED |
| Physical device / signed release | NOT VERIFIED |

This phase does not claim AniSub 100% completion. A playable emulator fixture or reachable
AniBox source is required for the remaining OCR and A/V gates.
