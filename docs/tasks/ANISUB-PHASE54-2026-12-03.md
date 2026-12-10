# AniSub Phase 54 — real HLS subtitle/audio lifecycle receipt

## Task packet

- **Allowed files:** this task packet, the phase evidence receipt, and the
  roadmap entry. AniBox was used only as a read-only runtime harness.
- **Non-goals:** no AniBox source edit, no AniBox settings/provider/token
  changes, no protocol/model/catalog change, no release or signing work, and
  no physical P650 test.
- **Acceptance:** one clean Media3 HLS session from position 0 must resolve the
  exact 24-cue fixture, start and finish each cue once, produce no duplicate or
  dropped cue, and keep speech starts within ±250 ms of cue `startMs`.
- **Rollback:** remove only this phase's documentation; preserve all existing
  source and test changes.

## Procedure

1. Build one bounded AniBox debug x86 APK from the current checkout for the
   emulator harness. No AniBox source was modified.
2. Install the current AniSub debug APK and the verification-only AniBox APK
   on `AniBox_TV_API34_X86_DEBUG` (`emulator-5554`).
3. Import the exact 24-cue SRT over the local HTTP bridge, attach it as the
   session subtitle, seek to 0 while paused, enable AniSub while paused, then
   press Play once.
4. Collect Media3/AniBox/AniSub logcat events and inspect the UI controls
   screenshot. Stop both apps, restore the original selected fixture, stop the
   HTTP server, and remove generated build/screenshot/temp files.

## Result

The final corrected run passed the runtime acceptance criteria:

- Media3/AniBox resolved the exact imported subtitle with `cues=24`,
  `timeline=true`, and `synced=true`.
- `24/24` cues emitted `STARTED`; `24/24` emitted `FINISHED`.
- Cue IDs were `24` unique values with `0` duplicates.
- Start offsets were `+5…+32 ms` relative to the fixture boundaries, inside
  the ±250 ms criterion.
- The filtered runtime log contained `0` `ERROR`, `EXPIRED`, `BACKPRESSURE`,
  or refused-callback events.
- Voice readiness was observed before Play, and the final run began from
  position 0 after the subtitle session was reopened.

A first attempt before rebuilding the AniBox harness and before ordering the
session from position 0 is explicitly excluded from this receipt; it is not
used as evidence and is not counted as a failure of the corrected run.

## Verification boundary

This is real Media3 HLS/emulator evidence for subtitle selection, cue
delivery, lifecycle completion, and timing on the tested debug revisions. It
is not evidence for physical acoustic latency, a signed release APK, public
publication, or the mandatory real signed-device AniBox release gate. Those
remain **OPEN**.

