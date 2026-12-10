# AniSub Phase 34 — isolate the sustained realtime bottleneck

## Scope

Measure the installed Phase 32 APK with the debug harness, without rebuilding
or changing the device fixture. The goal is to separate scheduler/transport
latency from native voice synthesis throughput.

## Measurement

- Device: `emulator-5554`, existing AniSub debug APK, Vietnamese voice pack.
- Model load: `6623ms` from `LOADING` to `READY`.
- Warm single-cue harness run: `STARTED` at `6892ms` including load, then
  `FINISHED` after `1665ms` of audio playback.
- Reported pipeline diagnostics: `segments=1 discarded=0 failures=0 rtf=1.694`.
- No Gradle build was run and no build directory was created.

## Diagnosis

The sustained bottleneck is native TTS throughput on this emulator, not HLS
subtitle resolution or the AniBox lifecycle. `RTF=1.694` is slower than the
project's proposed realtime gate of `0.7`; a bounded look-ahead can hide the
first few cues but cannot prevent lateness from accumulating over a long
timeline. This explains the Phase 33 result where all 12 cues were delivered
but `t1-9` started 246ms after its subtitle window ended.

The emulator is not evidence for FPT P650 hardware performance. It is,
however, sufficient to reject a claim that the current APK is realtime-ready
on this test profile.

## Decision

Do not increase queue size, silently delay video, or silently change the user's
voice rate as a workaround. The next implementation slice must benchmark a
candidate voice/engine configuration on the target hardware profile, with
TDD coverage for an explicit timing-degraded decision. Only a measured engine
that meets the sustained RTF/deadline budget should be promoted to the default.

## Cleanup

The debug harness was force-stopped. Phase 33's HLS server, fixture, reverse
port, device overrides and backups were already removed and verified absent.
