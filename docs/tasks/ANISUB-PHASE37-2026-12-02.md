# AniSub Phase 37 — Media3 presentation timestamp preservation

## Scope

Preserve the Media3 `CueGroup.presentationTimeUs` timestamp when AniBox
forwards a rendered text cue to AniSub. The previous adapter used the callback
observation position as `startMs`, which could move a delayed subtitle forward
and hide the amount of timing error.

## TDD evidence

- RED: `AniSubPlayerAddonTest.cueStartUsesMediaPresentationTimeInsteadOfCallbackPosition`
  expected a cue observed at 1500ms with a 1000ms presentation timestamp to
  retain `startMs=1000`; it failed with `startMs=1500`.
- GREEN: `AniSubPlayerAddon.cueStartPositionMs` now uses a positive Media3
  presentation timestamp and falls back to the callback position for the
  legacy/custom zero sentinel.
- Regression caught: using zero as a real timestamp broke the existing
  repeated-dialogue test because the test cue producer uses zero as its
  “timestamp unavailable” value. The implementation was corrected before the
  final checks.

## Verification

- AniBox AniSub test package: 31 test classes, 0 failures, 0 errors.
- AniBox `:app:lintDebug`: PASS after the Media3 `UnstableApi` opt-in.
- AniSub `:app:testDebugUnitTest :app:lintDebug`: PASS.
- AniBox debug APK assembled and installed on `emulator-5554`.
- Device log confirmed the exact SRT track was selected and Media3 emitted a
  one-cue snapshot around the first subtitle timestamp.

## Boundary

The strict HLS gate remains **OPEN**. The device rerun did not establish a
valid AniSub Messenger session: after `voice_ready`, no `OPEN`, `CUES`,
`STARTED`, or `FINISHED` lifecycle was observed. This run is INCONCLUSIVE,
not a subtitle-sync PASS. The next task is to isolate the startup/binding
handshake on the same installed APK before judging the HLS timing result.

## Cleanup

Temporary device fixture files, app launch state, and all Gradle `build`
directories must be removed after this phase. The catalog descriptor for the
optional voice remains intentional metadata.
