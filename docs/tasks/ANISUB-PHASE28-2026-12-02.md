# AniSub Phase 28 — native HLS integration probe

## Scope

Exercise the current AniBox subtitle-to-AniSub path against a real local HLS
playlist, not only a progressive MP4. The fixture uses the same 12-cue exact
external subtitle stream and a native `.m3u8` source served through the
emulator reverse mapping.

## Result

- AniBox opened the native HLS source and logged
  `anisub_softsub_open source=fixture-hls ... cues=12 minor=2 timeline=true`.
- Media3 reached buffered/playing state with a 20-second HLS item; the player
  progressed through the HLS segments and AniSub emitted accepted speech for
  multiple cues.
- The dense 700 ms cue fixture exposed a real no-drop failure: `t1-2` and
  `t1-6` emitted runtime `EXPIRED` before `STARTED` and were logged by AniBox
  as refused terminal callbacks. This is not a PASS for the requested
  no-missing-subtitle behavior.
- No production code was changed in this phase. The temporary playlist,
  segments, subtitle, device override, server, reverse mapping and build output
  were removed/restored immediately after the run.

## Boundary

Native HLS transport/wiring is **observed working**. HLS dense no-drop and
provider variability remain **OPEN**. The next implementation task is a
test-first scheduling policy for a timeline cue that becomes late while an
earlier utterance is still active, with explicit evidence for the chosen
no-drop versus sync trade-off.
