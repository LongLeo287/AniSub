# AniSub Phase 36 — complete-window preroll gate

## Scope

Prevent playback from being released while the next cue in the initial
timeline window is still synthesizing. The AI pipeline has one inference
worker, so waiting only for the first prepared cue can make the second cue
late even when the first cue is ready.

## TDD evidence

- RED: `ActiveSpeechDeadlineTest.prerollReadyRequiresPausedTimelineAndPreparedAudio`
  was changed to require the new `allWindowPrepared` condition. It failed to
  compile because `AniSubService` exposed only the three-argument policy.
- GREEN: `AniSubService.shouldNotifyPrerollReady` now requires every cue
  already promoted into the startup window to have playable PCM before it
  sends `PREROLL_READY`. The service keeps the old three-argument helper for
  existing callers/tests, with the compatibility form meaning “no additional
  window check”.

## Verification

- AniSub full `:app:testDebugUnitTest` — PASS.
- AniSub `:app:lintDebug` — PASS.
- AniBox targeted AniSub tests (`Media3CueSourceTest`,
  `AniSubStartupPolicyTest`, `AniSubPlayerAddonTest`) — PASS.
- AniBox `:app:lintDebug` — PASS.
- Emulator `emulator-5554`, 12-cue synthetic timeline through the separate
  contract client: `12/12 STARTED`, `12/12 FINISHED`, no reported errors;
  STARTED deltas were 29–56 ms against the scheduled media clock.

## Boundary

This phase proves the startup/preroll scheduling policy and Messenger runtime
behavior. It does **not** close the strict acceptance gate yet: the exact HLS
fixture must be rerun with the new APK to prove subtitle-to-picture timing,
pause/seek behavior, long-video drift, physical audio, and release packaging.

## Cleanup

The temporary VIVOS candidate, contract-client APK, Gradle build directories,
and device debug staging must be removed after this phase's verification.
