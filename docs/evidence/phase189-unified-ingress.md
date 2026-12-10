# Phase 189 evidence — unified softsub/hardsub ingress

Date: 2026-12-10

## Implemented

- `AniSubService` now owns one bounded `SubtitleInputPipeline` for both direct
  `CUES` softsub and the consented MediaProjection hardsub producer.
- Direct cues pass through `softSub()` before narration admission; normalization
  and generation checks are therefore shared with OCR.
- Dedupe is shared across origins. A recent direct softsub line suppresses the
  same OCR line even when timestamps cross the 500 ms bucket boundary.
- Starting capture no longer resets a live session's softsub dedupe state.
- The existing `endMs=-1` softsub sentinel remains accepted and is not treated
  as an expired bounded cue.
- No AniBox file was edited. No subtitle text, OCR frame or credential is logged
  or persisted.

## TDD evidence

- RED: the cross-origin same-line test failed at the 500 ms bucket boundary.
- GREEN: the shared recent-softsub guard now rejects that OCR duplicate.
- RED: the service source seam did not contain one shared pipeline for direct
  and OCR input.
- GREEN: direct `CUES` and `MediaProjectionSubtitleProducer` use the same
  `inputPipeline`, reset only at session/revision transitions.
- Reviewer found the capture-start reset risk and the boundary-bucket risk;
  both were fixed and covered by regression tests.

## Verification

- `:app:testDebugUnitTest`: PASS, 443 tests, 0 failures, 0 skipped.
- `:app:lintDebug`: PASS.
- `:app:assembleDebug -PemulatorAbi=x86`: PASS.
- Final debug APK install on `emulator-5554`: PASS.
- Debug OCR fixture on API-34 x86 AVD: `accepted=true confidence=0.821875`;
  recognized text remained out of logs.
- UI was not changed in this phase, so no new screenshot gate was required.

## Remaining gates

| Gate | Status |
|---|---|
| Softsub admission/normalization/dedupe | PASS at source/JVM level |
| Hardsub consented capture/OCR seam | PASS on prior API-34 startup and final OCR fixture |
| Real AniBox softsub delivery | NOT VERIFIED in this run |
| Real burned-in AniBox video OCR | NOT VERIFIED; the available AniBox source did not play |
| Exact subtitle/video/audio timing and no-drop playback | NOT VERIFIED |
| Signed release and physical device | NOT VERIFIED |

This phase closes the source-side two-input ingress gap. It does not claim
AniSub is 100% release-complete until a playable AniBox emulator fixture proves
softsub/hardsub selection, Vietnamese voice callbacks, exact timing and no-drop
behavior together.
