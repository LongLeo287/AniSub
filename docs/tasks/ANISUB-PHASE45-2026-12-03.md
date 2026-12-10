# Phase 45 evidence — cold output warm-up

Date: 2026-12-03

## Scope

This phase addresses the AniSub-side cold-start cost before the first speech
cue. AniBox source, protocol fields, model assets, UI, release metadata and
AniBox settings were not changed.

## TDD and implementation

- Added `NarrationPipelineTest.outputCanBeWarmedBeforeFirstSpeech` before the
  implementation. The expected RED result was the missing
  `prepareOutput()` method.
- Added the bounded failure test
  `outputWarmupFailureIsBoundedAndReleasesTheSink`.
- The implementation now prepares the output sink during engine load, keeps
  sink ownership on the writer thread, bounds the warm-up wait, and releases
  the sink on failure/close.

## Automated verification

The focused GREEN tests passed, followed by the full AniSub command:

```text
gradlew -p D:\LongLeo\Ani\AniSub\apps\android :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --no-daemon --console=plain
BUILD SUCCESSFUL
```

The debug APK was installed on the API 34 emulator and the existing VAIS
voice pack was present. This is source/test/lint/assemble evidence; it is not
signed-release or physical-device evidence.

## Runtime evidence and boundary

The installed APK was also exercised through the separate same-signer
`contract-client` with a 24-cue timeline. The client UI and a second parsed
UI dump recorded:

```text
STARTED       24/24
FINISHED      24/24
ERROR/EXPIRED 0
SYNC_HOLD     1 (recovered)
start delta   +8 ... +212 ms
```

This is a valid AniSub service/Binder/runtime timing result, including the
new output warm-up path, but it is not picture timing because the client uses
its own synthetic media clock.

The AniBox bridge was manually enabled for the long fixture. The device log
showed `OPEN`, 24-cue soft-sub resolution, `voice_ready`, and accepted
`STARTED`/`FINISHED` callbacks with `matched=true` and `trusted=true` during
the observed partial playback window. A later reset reached `00:00`, sent
`PLAY` and `CUES`, and Media3 reported positions 2502, 5522 and 8553 ms.

That run then returned from `PlayerActivity` to AniBox `MainActivity` before
the 70-second fixture completed. The installed AniBox log did not expose cue
IDs or per-cue start offsets, so this session cannot prove `24/24`, first-cue
`+/-250 ms`, or no-drop across the complete 70-second run.

## Result

**PARTIAL / OPEN.** AniSub automated checks, same-signer 24-cue runtime
delivery and the warm-output implementation are verified. The authoritative
AniBox/Media3 rerun is currently blocked by the emulator failing to play the
remote HLS source; it shows AniBox's retry dialog before the subtitle stage.
One disposable host-local HLS copy through `adb reverse` was also rejected by
AniBox URL sanitization (`http://` became an empty source); the remuxed HLS
attempt that reached Media3 ended with
`ParserException: Loading finished before preparation is complete`. The local
media, server, reverse mapping and device fixture were removed without any
AniBox source change.
The strict picture-synchronized cold first-cue measurement, physical acoustic
timing, signed release interoperability and release gates remain open.

## Cleanup

The temporary emulator fixture, reverse mapping, screenshots and Gradle build
directories were removed after the run. No model or catalog asset was
deleted.
