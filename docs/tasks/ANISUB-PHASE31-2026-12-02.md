# AniSub Phase 31 — retain unstarted timeline work across pause

## Scope

Prevent a `PAUSE` command from silently discarding a timeline cue that was
promoted into the speech queue but had not emitted `STARTED`.

## TDD

- RED: `ActiveSpeechDeadlineTest.unstartedTimelineSpeechIsRequeuedAcrossPause`
  failed to compile because the pause-retention policy did not exist.
- GREEN: the policy and service integration now retain timeline jobs that have
  not started, rebind them to the new playback revision, and enqueue them after
  the pause reset. Started speech is not replayed automatically.

## Verification

- Targeted tests passed.
- Full `testDebugUnitTest` and `lintDebug` passed with zero lint errors.
- One controlled debug APK was assembled, installed and exercised on
  `emulator-5554` with a local direct MP4 and 12-cue exact subtitle.
- The run sent `PAUSE` immediately after `anisub_startup_release`, then `PLAY`.
  `t1-0` subsequently received an accepted `STARTED`/`FINISHED` pair, while
  the old callback was refused. This is device evidence that an unstarted
  timeline cue survives pause/resume.
- The run later reached the end of the short fixture and an extra PLAY replayed
  a new playback epoch, so the complete 12/12 no-drop count is not claimed.

## Boundary

This closes the identified queue-loss path for unstarted timeline work at unit,
service-policy and one controlled device transition. It does not yet prove
audio continuity or all-cue no-drop behavior across every pause/buffering path.
