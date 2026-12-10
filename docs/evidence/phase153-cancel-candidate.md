# AniSub Phase 153 evidence — cancel candidate fail-closed

Date: 2026-12-06. Scope: AniSub voice-pack lifecycle only; AniBox source and
wire contract were not changed.

## Finding

`VoicePackManager.run()` previously ignored an I/O/quota failure while removing
an installed candidate after cancellation (and after a non-timeout smoke
failure). The worker could then calculate `installed()` from the untrusted
candidate and report `READY` even though the candidate had not completed the
native smoke boundary.

## TDD receipt

- RED: `cancelAfterInstallDeleteFailureQuarantinesCandidate` failed before the
  lifecycle helper was added. The injected post-install storage fault left the
  candidate selectable, contradicting the expected `NONE` state.
- GREEN: the focused regression passed after the fix.
- The full `VoicePackManagerTest` class passed `23/23`.

## Implementation

`retireCandidate()` now attempts atomic model removal and, if that transaction
cannot complete, calls `ModelStore.markCorrupt()` before refreshing the cached
registry. Cancellation and non-timeout smoke failure use this common path;
timeout failures remain quarantined because a late native task may still hold a
lease.

## Verification

- Android JVM: `51` suites, `388/388` tests, `0` failures, `0` errors.
- Android `lintDebug`: PASS.
- Root `npm test`: `39/39` PASS.
- Root `npm run check`: `14` modules PASS.
- No APK was assembled. Generated Android output is cleaned after this receipt.
- Physical device, signed release, real model download, provider timing and
  live signed AniBox narration remain **NOT VERIFIED**.

Independent worker review is **NOT VERIFIED** in this environment; the source
and test diff was self-reviewed against the task packet.
