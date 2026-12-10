# Phase 175 — Voice output on API 34 emulator

## Scope

Fix the API 34 short-utterance startup failure without weakening the PCM drain
gate. AniBox was not modified and no physical device was used.

## TDD evidence

- RED: `AudioTrackSinkSourceTest` failed before implementation because
  `AudioTrackSink` had no API 31+ start-threshold configuration.
- GREEN: the focused source test passed after the implementation.
- Independent review rejected using `AudioTimestamp` as an unverified drain
  shortcut; the review identified the platform start-threshold starvation and
  the swallowed `play()` exception as the narrower fix.

## Implementation

- API 31+ calls `setStartThresholdInFrames(1)` before publishing the track.
- `AudioTrack.play()` exceptions now propagate to `NarrationPipeline`, which
  reports a provider failure instead of emitting a false `STARTED`.
- The existing `playedFrames >= written` drain condition remains unchanged.

## Verification

- Focused JVM tests: PASS (`AudioTrackSinkSourceTest`, `NarrationPipelineTest`,
  `AiSpeechEngineSourceTest`).
- Full Android JVM suite after the related cleanup phase: PASS, `412/412`,
  failures `0`, errors `0`.
- `lintDebug`: PASS, empty `lint-results-debug.xml` issues list.
- x86 debug APK: PASS, assembled with `-PemulatorAbi=x86`.
- AVD `AniBox_TV_API34_X86_DEBUG`, serial `emulator-5554`: PASS for the voice
  fixture; short and long utterances both reached `STARTED -> FINISHED` with
  `failures=0`.

## Boundary

This proves the isolated VAIS voice path on the emulator. It does not prove
acoustic output, signed release behavior, or cue timing against an AniBox video
with a resolved soft subtitle track.

