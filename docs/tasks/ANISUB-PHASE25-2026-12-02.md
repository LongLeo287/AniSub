# AniSub Phase 25 — exactly-once client speech lifecycle

## Scope

Close the AniBox-side lifecycle gap found in Phase 24. A timeline cue must be
accepted at most once for `STARTED` and once for a terminal event, and a
terminal callback received before `STARTED` must not allow a late start.

## TDD and implementation

- RED: added `timelineTerminalBeforeStartIsRejectedAndBlocksLateStart` and
  `timelineTerminalCallbackIsExactlyOnce` to `AniSubSessionTest`; both failed
  before the production change.
- GREEN: `AniSubSession` now tracks terminal timeline cue ids, rejects duplicate
  starts and terminals, and records an invalid terminal-before-start so a later
  `STARTED` cannot narrate the cue. Timeline terminal state is cleared together
  with the timeline on a new subtitle batch.

## Verification

- `:app:testDebugUnitTest --tests com.anibox.tv.anisub.AniSubSessionTest`
  passed: 11/11.
- `:app:testDebugUnitTest --tests 'com.anibox.tv.anisub.*'` passed.
- AniBox `:app:lintDebug` passed with 0 errors.
- A fresh cold emulator run on `emulator-5554` (API 34 x86) used a temporary
  12-cue SRT/MP4 fixture and the exact subtitle stream. The trace recorded
  `anisub_startup_hold`, `voice_ready`, and
  `anisub_startup_release resume=true`.
- Device acceptance evidence: 12/12 accepted `STARTED`, 12/12 accepted
  `FINISHED`, all accepted `STARTED` events preceded their matching terminal
  event, and 0 accepted `ERROR/EXPIRED` events. No accepted duplicate or
  out-of-order terminal event remained.

## Boundary

The strict client lifecycle gate is **PASS** for this cold dense fixture. This
does not yet prove every provider, HLS transport, pause/seek transition,
long-video drift, physical/acoustic output, or signed release behavior. Those
gates remain open before claiming AniSub complete.

The emulator data, HTTP server, `adb reverse` mapping, temporary fixture, and
all generated build directories were restored or removed after verification.
