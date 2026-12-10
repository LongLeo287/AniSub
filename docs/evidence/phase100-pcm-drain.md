# Phase 100 evidence — PCM drain completion correctness

Date: 2026-12-04

## Change

`NarrationPipeline` now distinguishes a fully drained sink from a bounded
drain timeout. `finished` is emitted only after
`playedFrames() - base >= written`; if the sink stalls or the deadline expires
while frames remain unplayed, the writer halts the sink and emits `TIMEOUT`.
Generation retirement still halts and suppresses callbacks for obsolete cues.

## TDD

- RED: `stalledDrainDoesNotReportFinishedBeforeAllPcmPlayed` used a sink that
  accepted PCM but never advanced `playedFrames()` and received the old,
  incorrect `finished` event.
- GREEN: the same regression now receives `failed:stalled:TIMEOUT`, with no
  later terminal success notification.

## Validation

- Android JVM: `316/316` passed, `0` failures.
- Android lint: `:app:lintDebug` passed with no issues.
- Root syntax check: `11` modules passed; `npm test`: `34/34` passed.
- `git diff --check`: PASS.
- Independent review: PASS; no actionable P0–P2 findings remain in scope.
- Rust/GPUI source was unchanged; no Rust target was rebuilt in this Java-only
  phase.

No APK/native build or screenshot was required: this phase changes only the
pipeline drain state and tests. Physical TV, signed release, real-device model
download, and real AniBox narration remain **NOT VERIFIED**.
