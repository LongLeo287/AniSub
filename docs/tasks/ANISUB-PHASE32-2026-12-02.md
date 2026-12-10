# AniSub Phase 32 — HLS preroll handshake and bounded device gate

## Scope

Make automatic exact-subtitle playback wait for the first timeline cue's
prepared PCM, rather than resuming merely because the AI engine reports
`READY`. Preserve the session guard so a stale preroll event cannot resume a
new playback session.

## TDD and implementation

- RED: `ActiveSpeechDeadlineTest` failed because
  `AniSubService.shouldNotifyPrerollReady(...)` did not exist.
- RED: `AniSubStartupPolicyTest` failed because
  `AniSubStartupPolicy.canReleasePreroll(...)` did not exist.
- GREEN: both focused test classes passed after implementation.
- `NarrationPipeline.prepared(id)` now reports only a non-active utterance with
  complete, non-failed PCM; `AiSpeechEngine` exposes that state.
- AniSub promotes timeline cues while paused, prefetches the first cue and
  emits `PREROLL_READY` only after playable PCM exists.
- AniBox defers the exact AI timeline startup hold and accepts that event only
  for the current session. Text-track/non-softsub paths still release normally.

## Verification

- AniSub: full `testDebugUnitTest`, `lintDebug`, and `assembleDebug` passed.
- AniBox: focused startup-policy test passed. A full unit-test invocation was
  attempted but the emulator/Gradle test JVM exhausted memory in unrelated
  catalog/UI tests (`OutOfMemoryError`); it is not counted as a pass. Separate
  Java compilation, `lintDebug`, and `assembleDebug` passed.
- Correct HLS fixture run: AniBox resolved the exact stream subtitle
  (`cues=12`, `timeline=true`, `synced=true`), and no `EXPIRED`/per-cue `ERROR`
  was observed before media ended. The first accepted speech started at
  position `1190ms` for a cue starting at `1000ms`.
- The dense fixture still overruns the single-speaker queue: accepted complete
  terminal pairs covered `t1-0` through `t1-5`; `t1-6` started but its terminal
  was refused after playback stopped at `20000ms`, and later cues were not
  spoken. This is **not** a no-drop PASS. The fixture's 700ms cue spacing is
  shorter than the measured roughly 1.4s narration time per cue, so the
  remaining throughput/overflow gate stays open.
- The device log does not currently label `PREROLL_READY`; the release timing
  is therefore not claimed as a separately observed protocol event. Add a
  diagnostic marker in a later phase if that event needs direct log evidence.

## Cleanup

Restored AniBox's original `selected.json` and progress XML, removed the HLS
fixture, stopped the local HTTP server, removed `adb reverse tcp:8765`, and
removed all AniSub/AniBox `build` directories created for this phase.

## Boundary

HLS parsing and exact subtitle identity are working on the emulator. The
remaining blocker is not subtitle transport: it is a realistic throughput and
end-of-playback policy that must guarantee every admissible cue without
mis-timing or silently dropping backlog. Pause/seek, long-video drift,
physical audio, and signed-release gates remain open.
