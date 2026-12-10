# Phase 54 HLS runtime evidence

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

## Environment

- AniSub debug APK, current worktree revision.
- AniBox debug x86 APK rebuilt once from the current AniBox checkout solely to
  exercise the existing debug player harness; no AniBox source was changed.
- Android API 34 x86 emulator `AniBox_TV_API34_X86_DEBUG`, serial
  `emulator-5554`.
- Public Unified Streaming HLS sample through Media3.
- Exact imported SRT fixture: 24 cues at 1, 4, 7, ..., 70 seconds, each with a
  one-second visible interval.

## Ordered runtime receipt

The session was paused, the AniSub subtitle session was closed and reopened,
the player was seeked to 0, AniSub was enabled while paused, and Play was
pressed once. The log showed:

- `softsub_resolved ... cues=24`
- `anisub_softsub_resolved ... cues=24 synced=true`
- `voice_ready id=vais1000 language=vi`
- `anisub_softsub_open ... cues=24 timeline=true synced=true`
- Media3 `debug_cues` at the expected cue boundaries.

The speech event audit was:

| Metric | Observed |
|---|---:|
| Cues in fixture | 24 |
| `STARTED` events | 24 |
| `FINISHED` events | 24 |
| Unique cue IDs | 24 |
| Duplicate cue IDs | 0 |
| Runtime error/refused/backpressure/expired events | 0 |
| Start offset range | +5…+32 ms |

Every cue ID from `t1-0` through `t1-23` appeared exactly once in both the
start and finish streams. No cue was dropped, repeated, or started after the
visible window in this run.

## UI and cleanup

A paused player screenshot was captured and visually inspected to verify the
subtitle controls and AniSub chip state. No UI source was changed. After the
run, both apps were stopped, AniBox's original selected fixture was restored,
the local HTTP server was stopped, and the exact temporary screenshots,
fixture, and four build directories were removed. Remaining build/temp target
count: `0`.

## Boundary

**PASS:** debug Media3 HLS subtitle resolution, no-drop/no-duplicate cue
lifecycle, and emulator timing fixture on the tested revisions.

**NOT VERIFIED:** physical acoustic output and latency, real signed APK on a
physical device, AniBox release compatibility matrix, forced-update safety,
and publication. These are release gates, not replaced by this emulator run.

