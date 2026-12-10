# AniSub Phase 39 — sync-hold replay and bounded cleanup

Date: 2026-12-02

## Scope

Close the replay found by the first real `SYNC_HOLD` run, then rerun the same
12-cue softsub fixture on the emulator. Keep the strict timing gate separate
from the no-drop lifecycle gate.

## Root cause

When AniBox sent `PAUSE` for runtime backpressure, `AniSubService` restored
unstarted timeline `Job` objects into the service queue. The same `PAUSE` also
called `CueIntake.restart()`, which made the original `CueTimeline.Entry`
eligible for `promoteLate()`. One cue therefore existed both as a restored job
and as a newly promoted timeline job. AniBox rejected the second callback, but
the runtime had already attempted a replay.

## TDD evidence

1. Changed `ActiveSpeechDeadlineTest` first to require that a timeline cue is
   not restored when its timeline epoch is restarted.
2. RED: the new assertion failed against the old
   `shouldRequeueTimelineOnPause(true, false) == true` behavior.
3. GREEN: removed `collectPauseRetry()` / `restorePauseRetry()` for timeline
   jobs and made the pause policy explicit: `CueTimeline` owns replay
   eligibility after `restart()`, so the service queue must not duplicate it.
4. Targeted test passed after the change.

The earlier Phase 39 changes were also retained and verified: `MAX_AHEAD=8`,
`SYNC_HOLD` before an unprepared cue boundary, and `PAUSE/SEEK` reopening the
preroll gate.

## Verification

AniSub full verification passed:

```text
:app:testDebugUnitTest
:app:lintDebug
:app:assembleDebug
BUILD SUCCESSFUL
```

The debug APK was installed on `emulator-5554`. No UI code changed in this
phase, so no UI screenshot was required.

## Emulator fixture result

Fixture: `docs/evidence/phase38-realistic-fixture.srt`, 12 exact Vietnamese
timeline cues, 3-second spacing, VIVOS x_low benchmark voice.

```text
accepted STARTED       12/12
accepted FINISHED      12/12
refused callbacks      0
accepted ERROR/EXPIRED 0
SYNC_HOLD              2
PREROLL_READY          3 (initial + two recovery releases)
```

Observed accepted `STARTED` positions versus cue starts (ms):

```text
t1-0  1516 vs 1000  (+516, cold startup)
t1-1  4179 vs 4000  (+179)
t1-2  7068 vs 7000  (+68)
t1-3 10201 vs 10000 (+201)
t1-4 13137 vs 13000 (+137)
t1-5 16133 vs 16000 (+133)
t1-6 19148 vs 19000 (+148)
t1-7 21965 vs 22000 (-35)
t1-8 24917 vs 25000 (-83)
t1-9 28038 vs 28000 (+38)
t1-10 31084 vs 31000 (+84)
t1-11 34068 vs 34000 (+68)
```

This is a no-drop/no-replay fixture PASS. It is not the final strict-sync
PASS: cold startup was still +516ms, although every post-hold cue in this run
was within ±201ms. Target hardware, longer media, seek, user pause/resume and
signed release gates remain open.

## Storage cleanup

After the run, the temporary VIVOS pack was deleted, the temporary default
voice preference was removed, emulator fixture files were removed, `adb
reverse` mappings were removed, and these generated build directories were
deleted:

```text
apps/android/app/build
apps/android/build
AniBox/app/build
AniBox/build
```
