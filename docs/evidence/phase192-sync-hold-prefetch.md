# Phase 192 evidence — preserve preroll across SYNC_HOLD pause

Date: 2026-12-10 (Asia/Saigon)

## Finding

The isolated replay exposed a runtime starvation path: an AniBox `PAUSE`
acknowledging `SYNC_HOLD` could call `stopEngines()` while no speech was active,
discarding prefetched PCM. The next `PLAY` then repeatedly requested another
hold and could never reach the cue.

## Change

- Added `shouldPreserveSyncHoldPrerollOnPause(held, active, ready)`.
- A held, non-active, not-yet-ready pause moves bounded queue work to
  `pausedQueue` without stopping the AI pipeline; `PLAY` restores it.
- Ordinary pause, active speech, and already-ready preroll keep their existing
  cancellation/preservation behavior.
- Added bounded debug-only lifecycle traces for cue id, queue state and speech
  lifecycle; no subtitle text, raw audio or capture data is logged.

## Verification

- TDD RED: the new sync-hold preservation test failed to compile before the
  predicate existed.
- TDD GREEN: focused `ActiveSpeechDeadlineTest` passed.
- Full runtime `testDebugUnitTest` + `lintDebug`: **PASS**.
- Contract-client `testDebugUnitTest` + `lintDebug`: **PASS**.
- Fresh-process emulator replay on `emulator-5554`: **PASS** for no-drop
  lifecycle. Trace showed one initial hold with `sync_hold pause preserve`,
  `PREROLL_READY`, then all `speech-1..speech-12` submitted/started/finished;
  the client displayed `c0..c11` STARTED/FINISHED with no `ERROR/EXPIRED`.
- The same replay reported translation-model startup and media deltas from
  +12ms to +502ms; exact A/V timing for translated cues is therefore still
  **NOT VERIFIED**.
- Follow-up strictness now requires the current hold session/revision and a
  pending held cue before preserving preroll; provider failure traces are
  sanitized. The final boundary-timing correction is recorded in [Phase 199
  evidence](phase199-prepared-start-gate.md).

## Boundary

This closes the observed hold starvation/no-drop path on the emulator. It does
not prove acoustic latency, real AniBox provider playback, signed-release
installation, or physical-device behavior. No AniBox source was modified.
