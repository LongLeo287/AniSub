# Phase 101 evidence — exactly one terminal event for started failures

Date: 2026-12-04

## Change

`AniSubService.terminal()` now centralizes terminal event selection. A failure
after `STARTED` emits exactly one `FINISHED` event with reason `FAILED`; a
failure before `STARTED` emits one `ERROR` with its original code. Success
remains `FINISHED` without a reason, and cancellation paths keep their existing
`FINISHED/CANCELLED` behavior. Protocol major/minor and AniBox contracts are
unchanged.

## TDD

- RED: the new terminal-policy test could not compile before the helper policy
  existed, proving the behavior was not represented as a testable contract.
- GREEN: started failure, unstarted failure, and success mappings pass through
  the centralized policy.

## Validation

- Android JVM: `317/317` passed, `0` failures.
- Android lint: `:app:lintDebug` passed with no issues.
- Root syntax check: `11` modules passed; `npm test`: `34/34` passed.
- `git diff --check`: PASS.
- Independent review: PASS; no actionable P0–P2 findings remain in scope.
- Rust/GPUI source was unchanged; no Rust target was rebuilt in this Java-only
  phase.

No APK/native build or screenshot was required: this phase changes terminal
event policy and source tests only. Physical TV, signed release, real-device
model download, and real AniBox narration remain **NOT VERIFIED**.
