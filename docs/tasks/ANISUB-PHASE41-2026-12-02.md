# AniSub Phase 41 — user pause/resume fixture

Date: 2026-12-02

## Scope

Exercise a real user media-key pause and resume after narration has already
started, separate from the runtime's automatic `SYNC_HOLD` pauses.

## Device evidence

On `emulator-5554`, using the exact 12-cue fixture and default VAIS voice:

1. `t1-1` finished at media position `5214ms`.
2. User `MEDIA_PAUSE` produced `PAUSE` at the AniSub service at approximately
   `5746ms`; the player remained paused for about three seconds.
3. User `MEDIA_PLAY` resumed the same session around `5769ms`.
4. `t1-2` then produced one accepted `STARTED` at `7046ms` and one accepted
   `FINISHED`; no old callback replayed.
5. The remainder of the fixture completed normally.

```text
STARTED       12/12
FINISHED      12/12
refused       0
ERROR/EXPIRED 0
```

The run also contained automatic `SYNC_HOLD` pauses for later unprepared
cues. Those are distinguishable by the preceding `anisub_sync_hold` log; the
pause at `5746ms` had no such event and is the user pause/resume evidence.

## Boundary

This closes the real pause/resume fixture gate without claiming long-video,
target-hardware, acoustic-quality or signed-release completion. Seek replay
has separate direct-fixture evidence in Phase 26 and still needs to be
rechecked against the current strict-sync build if release promotion requires
one combined report.

No source code changed in this phase; no new build was required. Temporary
device files, preference overrides and generated build directories were
removed after the run.
