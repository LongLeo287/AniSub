# AniSub Phase 40 — default voice strict-sync fixture

Date: 2026-12-02

## Purpose

Separate the cold-start result of the optional VIVOS benchmark from the
default VAIS runtime path. A temporary debug trace measured the service
timestamps around `PLAY`, `speak()` and `STARTED`; the trace was removed before
the final verification build.

## Evidence

Fixture: `docs/evidence/phase38-realistic-fixture.srt`, 12 exact Vietnamese
timeline cues, 3-second spacing, default installed voice `vais1000`.

```text
STARTED       12/12
FINISHED      12/12
refused       0
ERROR/EXPIRED 0
SYNC_HOLD     5
```

Accepted AniBox `STARTED` positions versus subtitle starts:

```text
t1-0  1154 vs 1000  +154ms
t1-1  4058 vs 4000   +58ms
t1-2  7069 vs 7000   +69ms
t1-3 10019 vs 10000  +19ms
t1-4 13077 vs 13000  +77ms
t1-5 16151 vs 16000 +151ms
t1-6 19029 vs 19000  +29ms
t1-7 21848 vs 22000 -152ms
t1-8 25009 vs 25000   +9ms
t1-9 28080 vs 28000  +80ms
t1-10 31015 vs 31000 +15ms
t1-11 34088 vs 34000 +88ms
```

Maximum absolute observed offset: **154ms**. This closes the strict-sync
fixture gate for the default VAIS voice on `emulator-5554`. The run also
exercised five runtime holds and completed each recovery without replay.

The earlier `+516ms` first-cue result belonged to the optional VIVOS x_low
benchmark voice and is not used to characterize the default voice path.

## Verification and cleanup

After removing the temporary trace, the final AniSub command passed:

```text
:app:testDebugUnitTest
:app:lintDebug
:app:assembleDebug
BUILD SUCCESSFUL
```

The temporary VAIS preference override, subtitle fixture, selection file,
reverse mapping and build directories were removed. No UI code changed, so no
UI screenshot was required.

## Remaining gates

This is not product completion. Pause/resume initiated by the user, seek,
long-video subtitle retention, target hardware and signed/release packaging
still need evidence.
