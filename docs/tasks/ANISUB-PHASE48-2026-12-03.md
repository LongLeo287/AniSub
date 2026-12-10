# Phase 48 evidence — public HLS admission and lifecycle

Date: 2026-12-03

## Scope

The installed AniSub debug APK was exercised through AniBox's real Media3
native player with the public Unified Streaming `Tears of Steel` HLS URL and
the existing 24-cue local SRT fixture. No AniBox or AniSub production source
was changed.

## Provider and subtitle admission

The host returned HTTP 200 for the public HLS manifest. On the API 34 TV
emulator, the correctly staged selection produced:

```text
first_frame episode=0 source=0 kind=hls startup_ms=2808
ready episode=0 source=0 kind=hls
softsub_resolved found=true cues=24
anisub_softsub_resolved found=true cues=24 synced=true
anisub_softsub_open cues=24 synced=true
AniSubService receive type=HELLO / OPEN / CUES
voice_ready id=vais1000 language=vi
```

This closes HLS first-frame and exact-subtitle admission for this public
provider sample.

## Lifecycle result

The fixture contains exactly 24 cue blocks. The bounded playback log recorded:

```text
STARTED        25
FINISHED       25
ERROR/EXPIRED  0
```

All observed callbacks were accepted, matched and trusted. However, the
installed AniBox observer does not print cue IDs, so the extra lifecycle pair
cannot be attributed to a specific cue. The log also shows several
PAUSE/PLAY transitions and a short BUFFERING interval after the single
intentional PLAY command. Therefore this is not evidence of a clean one-pair
per-cue HLS run and cannot be marked no-duplicate/no-drop PASS.

## Result

**PASS:** public HLS first-frame, Media3 readiness and exact 24-cue subtitle
resolution.

**FAIL/OPEN:** HLS long-run lifecycle correctness. The 25-for-24 event count
requires a follow-up fix or an ID-bearing diagnostic before claiming that HLS
never repeats or skips a cue.

Physical acoustic timing, signed-release interoperability and publication also
remain open.

## Cleanup

The temporary selection, subtitle copy, reverse mapping and emulator were
removed/stopped after the run. The installed voice pack was preserved.
