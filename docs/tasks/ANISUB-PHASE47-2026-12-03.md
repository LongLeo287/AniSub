# Phase 47 evidence — long AniBox native MP4 session

Date: 2026-12-03

## Scope

The installed AniSub debug APK was exercised through AniBox's real Media3
native player with the HTTPS Archive.org `Elephants Dream` MP4 and the
24-cue SRT fixture at 1, 4, ..., 70 seconds. No AniBox or AniSub production
source was changed in this phase.

## Admission and session

The clean run staged the temporary selection immediately before AniBox opened
the player, then enabled the AniSub chip. The device log recorded:

```text
first_frame episode=0 source=0 kind=mp4 startup_ms=5228
ready episode=0 source=0 kind=mp4
softsub_resolved found=true cues=24
anisub_softsub_resolved found=true cues=24 synced=true
anisub_softsub_open cues=24 synced=true
AniSubService receive type=HELLO
AniSubService receive type=OPEN
AniSubService receive type=CUES  (two initial batches, followed by bounded refills)
AniSubService receive type=PLAY
```

Media3 position samples continued to advance at speed `1.0` through at least
117 seconds. No fatal exception was observed in the run log.

## Cue delivery and timing

The final device log count was:

```text
STARTED        24/24
FINISHED       24/24
ERROR/EXPIRED  0
```

Every observed speech callback was `accepted=true matched=true trusted=true`.
The installed AniBox observer does not print cue IDs in this line; therefore
the 24-cue ordering is established from the resolved 24-cue timeline and the
ordered speech stream, not from an ID-by-ID log assertion. No duplicate or
refused lifecycle event was observed.

Pairing the ordered speech starts with adjacent Media3 position samples gives
an estimated offset of roughly `+20...+30 ms` across the 1–70 second window,
inside the `+/-250 ms` criterion. This is an observed emulator estimate, not
an acoustic measurement.

## Result

**PASS for the long native MP4 AniBox/Media3 no-drop and A/V timing fixture.**

This confirms the current warm-output runtime on a real 70-second subtitle
timeline. It does not close the separate remote-HLS/provider gate, physical
acoustic timing, signed-release interoperability, or publication gate.

## Cleanup

The temporary selection, device subtitle copy, reverse mapping and emulator
were removed/stopped after the run. The installed voice pack was preserved.
