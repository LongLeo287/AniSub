# AniSub Phase 35 — voice candidate and HLS regression gate

## Scope

Benchmark a smaller Vietnamese Piper/sherpa-onnx voice candidate on the
emulator, then run the same 12-cue, 40-second HLS fixture through AniBox.
This phase also fixes the buffering regression found by that run and widens
the bounded PCM look-ahead from two to four utterances.

## TDD evidence

- `VoiceCatalogCandidateTest` was written first and initially failed because
  `vi-vivos-x-low` was not in the catalog. It passed after the optional,
  non-default catalog entry and integrity metadata were added.
- `Media3CueSourceTest` was written first and failed to compile because the
  buffering guard did not exist. It passed after `Media3CueSource` stopped
  mapping `isPlaying=false` with `playWhenReady=true` and `STATE_BUFFERING` to
  a user PAUSE.
- `NarrationPipelineTest` was changed first to require four prefetches and
  reject the fifth; it failed against the old bound and passed after
  `MAX_AHEAD` became 4.

## Voice candidate

- Pack: `vi-vivos-x-low`, voice `vivos-x-low-0`, speaker 0 only.
- Model: `vi_VN-vivos-x_low.onnx`, 16 kHz, 27,789,545 bytes, SHA-256
  `9344614b4d7462d100cd78ad808172899e22c8d2dd611b5116ead470a2f312ab`.
- Provenance: `csukuangfj/vits-piper-vi_VN-vivos-x_low`, revision
  `9c66502`; the pack remains optional and is not the default Vietnamese voice.
- Device install verified all assets, native smoke output and `READY` status.
- Warm debug-harness measurements: RTF `0.682`–`0.754`; one cold selected-voice
  run measured load `6217ms` and RTF `0.698`. This is materially better than
  the Phase 34 VAIS measurement (`RTF=1.694`), but it is not a quality approval
  and the emulator is not the target P650 hardware.

## Final HLS run after fixes

AniBox resolved the exact external stream subtitle: `cues=12`,
`timeline=true`, `synced=true`, `source=fixture-hls`.

- `12/12 STARTED`
- `12/12 FINISHED`
- `0` accepted `ERROR`/`EXPIRED`
- no duplicate cue lifecycle was observed in the final run
- cue `t1-0` started at `1288ms` for `1000ms`; `t1-1` was the slowest at
  `5808ms` for a `4000–5500ms` window; `t1-2` onward stayed near the expected
  timeline, with `t1-11` starting at `34047ms` for `34000ms`.

The buffering guard removed the earlier replay pattern: before the fix,
Media3 buffering caused old timeline cues to be requeued and read again at
later positions. The final run no longer showed that replay. The realistic
fixture is therefore a **no-drop/lifecycle fixture PASS** for this emulator
run, but the strict deadline/no-drift gate remains **OPEN** because `t1-1`
started 308ms after its cue ended. Physical audio, P650 hardware, pause/seek
replay, long-video drift and signed-release verification remain open.

## Cleanup

The temporary candidate pack was deleted from the emulator after restoring
the original AniSub preferences. The temporary HLS source, `adb reverse`,
device debug staging files and Gradle build directories are removed after
verification.
