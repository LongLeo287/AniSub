# Phase 99 evidence — bounded translation admission

Date: 2026-12-04

## Change

`TranslationScheduler` now performs admission before retaining a new cue. It
evicts the earliest completed cue first, or the farthest pending non-urgent
lookahead cue when necessary. If the bound is full of running/urgent work, the
new cue is not inserted or cached and the listener receives `BACKPRESSURE`.
The `items` map therefore remains bounded by `MAX_ITEMS` even while the single
provider request is stalled.

## TDD

- RED: `urgentAdmissionRejectsOverflowWithoutGrowingTheQueue` accepted
  `MAX_ITEMS + 1` urgent cues with a stalled provider and failed because the
  scheduler grew beyond the declared bound.
- GREEN: the overflow test passed after pre-admission eviction/rejection.
- A full-suite regression exposed that the existing newest-cues test expected
  a completed victim to be evicted at exactly `MAX_ITEMS`; the eviction helper
  was corrected to admit at the boundary without changing the eviction order.

## Validation

- Android JVM: `315/315` passed, `0` failures.
- Android lint: `:app:lintDebug` passed with no issues.
- Root syntax check: `11` modules passed; `npm test`: `34/34` passed.
- `git diff --check`: PASS.
- Independent review: PASS; no actionable P0–P2 findings remain in scope.
- Rust/GPUI source was unchanged; no Rust target was rebuilt in this Java-only
  phase.

No APK/native build or screenshot was required: this phase changes only the
translation scheduler admission policy and tests. Physical TV, signed release,
real-device model download, and real AniBox narration remain **NOT VERIFIED**.
