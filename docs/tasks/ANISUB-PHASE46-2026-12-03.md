# Phase 46 evidence — AniBox native MP4 A/V timing

Date: 2026-12-03

## Scope

Run the installed AniSub debug APK through the real AniBox/Media3 native
player using the HTTPS Archive.org `Elephants Dream` MP4 and the existing
12-cue SRT at 1, 4, ..., 34 seconds. No AniBox or AniSub production source
was changed in this phase.

## Media and subtitle admission

Host-side probing reported an MP4 duration of about 653.8 seconds and a valid
range response. On the API 34 TV emulator, Media3 reported:

```text
first_frame episode=0 source=0 kind=mp4 startup_ms=5912
PlaybackState PLAYING position=722...
softsub_resolved found=true cues=12
anisub_softsub_resolved found=true cues=12 synced=true
OPEN
CUES
```

The soft subtitle path was enabled through the AniBox player control, not by
editing AniBox source or binding AniSub directly to the player.

## Lifecycle and timing

The device log recorded 12 ordered speech pairs. Every callback was
`accepted=true matched=true trusted=true`; no accepted `ERROR` or `EXPIRED`
event was observed:

```text
STARTED  12/12
FINISHED 12/12
ERROR/EXPIRED 0
```

The installed AniBox observer did not include cue IDs in the event line, so
the offsets below are calculated by pairing the ordered speech events with
the 12 ordered cue starts and linearly interpolating the adjacent Media3
position samples. This is stronger than a synthetic contract-clock result,
but it remains explicitly an observed-device estimate:

```text
estimated start offsets: about -1 ... +59 ms
strict criterion: +/-250 ms
```

The first cue was issued after a real `PLAY` from approximately 496 ms and
its first `STARTED` arrived 563 ms later, giving an estimated media position
near 1.06 s for the 1.00 s cue. The final cue estimate was about +16 ms at
the 34.00 s cue boundary.

## Result

**PASS for native MP4 AniBox/Media3 subtitle timing and no-drop fixture.**
This closes the current MP4 A/V fixture gate for the warm-output change. It
does not close the separate remote-HLS/provider gate, physical acoustic
measurement, signed-release interoperability or publication gate.

## Cleanup

The selection file, SRT copy and emulator were removed/stopped after the run;
no build directory or media copy was retained.
