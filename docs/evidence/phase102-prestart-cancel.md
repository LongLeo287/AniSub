# Phase 102 evidence — no orphan terminal on pre-start cancellation

Date: 2026-12-04

## Finding

`AniSubService.cancel()` emitted `FINISHED/CANCELLED` for any active job,
including a job whose provider had not emitted `STARTED`. A seek/revision
change could therefore deliver an unmatched terminal and confuse replay or
cleanup state in the client.

## TDD

- RED: `AniSubServiceSourceTest.cancellationOnlySendsTerminalForStartedSpeech`
  failed before the guard was added.
- GREEN: the focused regression passed after the minimal change.
- The final guard is `cancelled != null && cancelled.started`; normal started
  cancellation remains one `FINISHED/CANCELLED`, while a pre-start job has no
  terminal event and cannot be reached by a later provider callback because
  `active` is cleared first.

## Validation

- Android JVM: `:app:testDebugUnitTest` — PASS, `318` tests, `0` failures,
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
