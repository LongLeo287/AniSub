# Phase 92 evidence — translation model restart reconciliation

Date: 2026-12-04

## Result

PASS for the scoped Track B1/A2 lifecycle slice. `RuntimeHost` now starts a
read-only ML Kit inventory refresh after constructing `MlKitTranslation`.
Persisted model names are retained only as display hints; non-English models
remain `MISSING` until ML Kit confirms the installed inventory.

The refresh callback is guarded by both a refresh generation and a model
mutation generation. A callback from an older refresh, or a snapshot started
before a download/delete mutation, cannot replace the newer verified inventory
or persist stale state. Download and delete start/completion transitions retire
older reconciliation tokens. A delete requested while the same language is
downloading is rejected rather than racing the provider.

## TDD receipt

- Initial RED from the implementer: `3` focused source tests with `2` failures
  before the restart reconciliation implementation.
- Second RED: the two behavioral gate tests failed to compile because the
  reconciliation gate did not yet exist.
- GREEN: focused restart suite passed `5/5`.
- Full Android JVM suite passed `304/304`, with `0` failures and `0` errors.
- `lintDebug` passed with `0` reported issues.
- Root checks passed: `node scripts/check.mjs` (`11` modules) and
  `node scripts/test.mjs` (`34/34`).
- `git diff --check` passed.

## Review and boundaries

- Independent first review found one P2 stale-callback race.
- The race was fixed with the two-generation reconciliation gate.
- Independent re-review: PASS; no actionable P0–P3 finding.
- AniBox source, settings, database, tokens and credentials were not touched.
- Messenger major/minor and CAPABILITIES field semantics were not changed.
- Refresh is read-only; model download still requires the existing explicit
  consent/opt-in path.
- No APK/native build was needed because this phase changes Java lifecycle
  state only; no UI or native payload changed.

## Remaining gates

The evidence does not claim ML Kit provider behavior on a physical TV, signed
release validity, real signed AniBox/AniSub playback, translation quality or
target-device latency. Those remain **NOT VERIFIED**.
