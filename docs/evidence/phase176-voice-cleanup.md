# Phase 176 — AudioTrack terminal cleanup

## Scope

Remove the residual AudioFlinger active-track timeout observed after a voice
terminal event. AniBox was not modified and no physical device was used.

## TDD evidence

- RED: `AudioTrackSinkCleanupSourceTest` failed because `reset()` and `halt()`
  used `pause()` rather than stopping the track.
- GREEN: focused cleanup, startup, and narration pipeline tests passed after the
  patch.

## Implementation

- `reset()` uses `stop()` then `flush()`.
- `halt()` uses `stop()`.
- `release()` uses `stop()` then `flush()` before release.
- The drain gate and stalled-sink timeout regression are unchanged.

## Emulator replay

One x86 debug APK was assembled and installed over the existing emulator app
data. After a clean logcat:

- Short `"Xin chao."`: `STARTED`, `FINISHED`, `audio 139 ms`,
  `segments=1 discarded=0 failures=0 rtf=0.439`; no `BUFFER TIMEOUT`.
- Long Vietnamese fixture: `STARTED`, `FINISHED`, `audio 195 ms`,
  `segments=2 discarded=0 failures=0 rtf=0.538`; no `BUFFER TIMEOUT`.

## Boundary

Voice runtime is now PASS for this emulator fixture. This is not a claim of
100% AniSub completion: real AniBox softsub resolution and subtitle-to-video
synchronization remain open gates from Phase 174.

