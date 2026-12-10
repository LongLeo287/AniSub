# Phase 103 evidence — retryable OPEN admission

Date: 2026-12-04

## Finding

`AniSubService` previously committed an `OPEN` to `SessionGate` before
`RuntimeHost.beginSession()`. A temporary residency refusal could therefore
consume the session id and close the prior current gate, making a retry fail as
`STALE`.

## TDD

- RED: the new focused tests failed to compile before `preflightOpen()` and
  `commitOpen()` existed.
- GREEN: focused `SessionGateTest` passed `2/2`; the new
  `AniSubServiceSourceTest` admission-order contract passed `1/1`.
- `preflightOpen()` is non-mutating. The service now performs
  preflight → `host.beginSession()` → `commitOpen()`. An impossible commit
  failure releases acquired residency with `host.setSessionActive(false)`.

## Validation

- Android JVM: `:app:testDebugUnitTest` — PASS, `321` tests, `0` failures,
  `0` errors.
- Android lint: `:app:lintDebug` — PASS, `0` issues.
- Root syntax/contract checks: `node scripts/check.mjs` — PASS, `11` modules;
  `node scripts/test.mjs` — PASS, `34/34`.
- `git diff --check` — PASS.
- Independent static review — PASS; no actionable P0–P2 finding.
- No APK/native build was performed; AniBox and protocol files were not
  modified.

## Remaining gates

Physical TV playback, signed AniSub/AniBox pair, and release/signing evidence
remain NOT VERIFIED as recorded in the blueprint.
