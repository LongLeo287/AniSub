# AniSub Phase 26 — pause/seek playback epochs

## Scope

Ensure a pause or seek creates a new playback epoch for timeline speech. A
cancelled callback from the old revision must not suppress the same subtitle
when it becomes visible again, and it must not poison the new revision before
its `STARTED` event.

## TDD and implementation

- RED: `timelineCueCanReplayAfterPauseRevision` failed before the fix because
  terminal timeline ids survived `AniSubSession.reset()`.
- GREEN: timeline terminal state is now cleared on every reset. Timeline
  callbacks must carry the current revision; stale callbacks from a cancelled
  revision are refused before they can close or resurrect a cue.
- Added coverage for a late terminal callback from an old revision poisoning a
  new timeline epoch.

## Verification

- The RED test failed at `AniSubSessionTest.java:76` before the production
  change.
- `:app:testDebugUnitTest --tests com.anibox.tv.anisub.AniSubSessionTest`
  passed after the fix.
- Full `com.anibox.tv.anisub.*` unit-test package passed.
- `:app:compileDebugJavaWithJavac` and `:app:lintDebug` passed; lint reported
  0 errors.
- A debug APK was assembled and installed for emulator smoke attempts, then
  the original device selection/progress were restored and all build/temp
  artefacts were removed. The media-key pause/resume sequence was not
  deterministic, so pause remains open. A deterministic debug-player `seek`
  run did produce stronger seek evidence: before seek the player was at
  `position=1118`; after `seek 0` it reported `position=0`, the cancellation
  terminal callback was logged as `FINISHED refused`, and `t1-0` then produced
  a new accepted `STARTED/FINISHED` pair. The real seek replay gate is therefore
  **PASS** for this direct fixture.

## Boundary

The AniBox session state machine now has unit-level pause/seek epoch safety and
one real direct-player seek/replay trace. A real pause/resume trace,
provider/HLS behavior, long-video drift, physical/acoustic output, and
signed-release validation remain open.
