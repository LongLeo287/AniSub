# AniSub Phase 154 evidence — candidate acquisition during smoke

Date: 2026-12-06. Scope: AniSub voice-pack lifecycle and native smoke seam;
AniBox source and the wire contract were not changed.

## Finding

The update worker installs a candidate before the native smoke callback returns.
The old normal `acquire()` path resolved the catalog version directly, so a
concurrent engine load could pin the unverified candidate. The native smoke
callback itself also used that same ambiguous path.

## TDD receipt

- RED: `normalAcquireRejectsCandidateWhileSmokeRuns` failed before the fix;
  while the smoke callback was blocked after install, ordinary `acquire()`
  successfully obtained the candidate.
- GREEN: the focused regression passed after the fix.
- The full `VoicePackManagerTest` class passed `28/28`.

## Implementation

- `installed()` returns the persisted last-known-good version while a pack
  update is busy, never the in-flight catalog candidate.
- Normal `acquire()` fails closed with `VOICE_PACK_BUSY` during that window.
- `acquireForSmoke(directory)` pins only the exact registered directory handed
  to the smoke callback; `AiSpeechEngine` now uses this seam.
- Superseded-version cleanup receives the promoted candidate explicitly, so the
  busy-state projection cannot prevent cleanup after a successful update.

## Verification

- Android JVM: `51` suites, `389/389` tests, `0` failures, `0` errors.
- Android `lintDebug`: PASS.
- Root `npm test`: `39/39` PASS.
- Root `npm run check`: `14` modules PASS.
- No APK was assembled. Generated Android output is cleaned after this receipt.
- Physical device, signed release, real model download, provider timing and
  live signed AniBox narration remain **NOT VERIFIED**.

Independent worker review is **NOT VERIFIED** in this environment; the source
and test diff was self-reviewed against the task packet.
