# AniSub Phase 55 — pause/resume and explicit seek replay

## Task packet

- **Allowed files:** this phase task/evidence/roadmap documentation only.
  Existing AniSub pause/seek policy implementation is exercised as-is.
- **Non-goals:** no AniBox source or settings edit, no AniSub source change,
  no APK rebuild, no protocol/model/catalog change, no physical P650 test.
- **Acceptance:** a normal `PAUSE → PLAY` must not replay a retired cue; an
  explicit `SEEK` must create a new playback position and replay the cue at the
  requested position once; no runtime error or duplicate lifecycle pair may
  appear in the bounded window.
- **Rollback:** remove only this phase's documentation and preserve all source,
  test, and prior evidence changes.

## Result

The existing installed debug APK was exercised through AniBox Media3 HLS using
the restored 24-cue fixture. No build was performed in this phase.

- A normal pause/resume boundary produced `PAUSE` then `PLAY`; the next cues
  continued in order (`t1-17` through `t1-22`) and no retired cue was replayed.
- An explicit paused seek to `10000ms` produced `SEEK`; after resuming,
  `t1-3`, `t1-4`, and `t1-5` replayed once from the new position, as required
  by seek semantics.
- The bounded lifecycle log contained no filtered `ERROR`, `EXPIRED`,
  `BACKPRESSURE`, or refused-callback event.
- Cue starts remained close to their boundaries in the observed segment:
  `t1-17` `+16ms`, `t1-18` `+20ms`, `t1-19` `+1ms`, `t1-20` `+18ms`,
  `t1-21` `+26ms`, and `t1-22` `+18ms`.

This closes the emulator pause/resume and explicit-seek lifecycle fixture for
the tested debug revisions. It does not establish physical acoustic latency,
signed-release compatibility, or publication readiness.

