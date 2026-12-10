# Phase 97 evidence — quarantine recovery after registry commit failure

Date: 2026-12-04

## Change

`ModelStore` now recognizes a newer `registry.tmp` only for a staged snapshot
that records a newly corrupt model and whose rollback sidecar has the exact
same generation. The constructor adopts that pair after a registry rename
failure, preserving the valid previous last-known-good model. If the staged
corruption has no matching sidecar, startup fails closed with
`MODEL_CORRUPT`; it never falls back to the older snapshot that still trusts
the corrupt model. Non-corruption transactions, including an interrupted
install, retain the previous committed-registry behavior.

## TDD

- RED: `failedQuarantineRecoversSafelyAfterImmediateRestart` failed against
  the pre-fix code because restart exposed the old non-corrupt registry state.
- GREEN: the focused recovery test passed after staged snapshot recovery was
  implemented.
- Review follow-up RED: `stagedQuarantineWithoutMatchingRollbackFailsClosedOnRestart`
  failed before the fail-closed guard.
- Final GREEN: both quarantine recovery tests passed.

## Validation

- Android JVM: `311/311` passed, `0` failures.
- Android lint: `:app:lintDebug` passed with no issues.
- Root syntax check: `11` modules passed; `npm test`: `34/34` passed.
- Rust UI: `29` integration tests passed; GPUI Android: `23` tests passed.
- Rust format checks and clippy with `-D warnings` passed for both crates.
- Independent review: PASS after the sidecar-mismatch fix; no actionable
  P0–P2 findings remain in scope.
- `git diff --check`: PASS.

No APK/native build or screenshot was required: this phase changes only model
store persistence and tests, not rendered UI or native payloads. Physical TV,
signed release, real-device model download, and real AniBox narration remain
**NOT VERIFIED**.
