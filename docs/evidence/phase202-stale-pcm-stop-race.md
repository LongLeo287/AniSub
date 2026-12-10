# Phase 202 evidence — stale PCM stop race

Date: 2026-12-10 (Asia/Ho_Chi_Minh)

## Scope

The narration writer now rechecks the utterance after `PcmSink.play()` and
serializes the current-generation check with the non-blocking `PcmSink.write()`.
This gives stop/seek a deterministic order against the first PCM write and
prevents a retired cue from re-arming output or emitting a stale chunk.

## TDD and review receipt

- RED: a sink blocked during `play()`, `stop()` retired the cue, and the old
  writer still performed one `write()` after the stop.
- GREEN: `stopBetweenOutputArmAndWriteCannotEmitStalePcm` passed after the
  post-arm check and write serialization were implemented.
- Independent review: no findings; the reviewer confirmed the write lock is
  compatible with the `PcmSink.write()` non-blocking contract.
- Full Android JVM tests: PASS.
- `:app:lintDebug`: PASS.
- No AniBox source, wire contract, subtitle text, or credentials were changed.

## Remaining boundary

This closes a stale-output race in the local narration engine. It does not
claim real-provider acoustic timing or voice identity matching.

