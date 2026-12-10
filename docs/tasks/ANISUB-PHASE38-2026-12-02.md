# AniSub Phase 38 — bounded startup window and handshake proof

## Scope

Fix the complete-window preroll gate so it waits for the four-cue inference
window supported by `NarrationPipeline`, rather than waiting forever for every
cue already promoted into the eight-slot service queue.

## TDD evidence

- RED: `ActiveSpeechDeadlineTest.prerollWindowDoesNotWaitForCuesOutsideThePreparedAheadLimit`
  failed to compile because `AniSubService.startupWindowPrepared` did not exist.
- GREEN: `startupWindowPrepared` and the preroll loop now inspect only the
  bounded `NarrationPipeline.MAX_AHEAD` startup window. The test and the full
  AniSub unit test task pass.

## Verification

- AniSub `:app:testDebugUnitTest :app:lintDebug :app:assembleDebug`: PASS.
- AniBox targeted AniSub tests/lint from Phase 37 remain PASS; no AniBox
  production code changed in this phase.
- Device `emulator-5554` with the exact selected Vietnamese SRT and HLS source:
  `debug_text_track selected=true`, `cues=12`, `timeline=true`, `synced=true`.
- Messenger evidence: trusted binding, `CAPABILITIES` accepted, `OPEN` received,
  `CUES` received, `PREROLL_READY`, then automatic startup release.
- Realistic 12-cue fixture: `12/12 STARTED`, `12/12 FINISHED`, no observed
  accepted `ERROR` or `EXPIRED`, no duplicate lifecycle in the captured run.
- Dense 700ms stress fixture also completed all 12 terminal pairs after the
  gate fix, but starts after cue windows once the VAIS engine falls behind.

## Boundary

The no-silent-drop/lifecycle gate is evidenced on this emulator fixture. The
strict synchronization gate remains **OPEN**: the realistic run still showed
late starts up to roughly 3.2 seconds on the emulator, and the dense fixture is
not a realtime pass. Target-device RTF, adaptive timing policy, pause/seek,
long-video drift, physical audio, and signed-release verification remain.

## Cleanup

The temporary device fixture, selected launch state, and Gradle build
directories must be removed after this phase. The realistic SRT in
`docs/evidence` is intentional test evidence.
