# Phase 112 evidence — GPUI revision and connection-generation bridge

Date: 2026-12-05

## Scope

This phase hardens the owner-only Rust/GPUI observer bridge. It accepts forward
subtitle revisions in one playback session while rejecting stale callbacks,
and carries the existing Java `ConnectionGeneration` through the private JNI
boundary so callbacks from an older bridge connection cannot reopen a session.
No AniBox source, Messenger wire field, protocol major/minor or provider was
changed.

## Implementation evidence

- Same-session forward `STARTED` and matching forward `FINISHED` are validated
  before revision state advances; older revisions remain rejected.
- Forward `FINISHED` and cue-scoped `ERROR` for a different active cue are
  rejected before mutation, so an old cue cannot become stranded by a newer
  event that the UI runtime would ignore.
- A newly accepted session retires the previous session before committing the
  replacement. Retired-session history is bounded and fails closed when full.
- Java `ConnectionGeneration` is passed through `AniSubNativeBridge` into the
  private JNI `BridgeEvent`. Rust rejects zero/older generations and Java
  exhaustion never wraps back to `1`.
- The process-local Rust event queue is cleared at native bridge start and stop;
  queue-overflow disconnect events retain the generation that overflowed.
- Handshake, `CLOSE`, `DISCONNECTED`, retired-session, bounded queue and
  owner-observer guards remain intact. Generation is internal metadata only.

## TDD and verification

Focused RED/GREEN regressions covered forward revision, mismatched terminal and
error events, session replacement, full retired history, old-generation replay,
generation mismatch, queue-generation retention and the activity queue-clear
barrier. The final focused bridge state suite passed `18/18`; queue tests passed
`2/2`.

Final receipts:

- Rust GPUI all-target tests: `34 passed, 0 failed`.
- Rust format check: PASS.
- Rust clippy with `-D warnings`: PASS.
- Android focused source/lifecycle tests: `16 passed` across
  `ConnectionGenerationTest` and `GpuiOwnerIntegrationTest`.
- Full Android JVM suite: `345 tests`, `0 failures`, `0 errors`.
- `lintDebug`: `0` issues.
- Root syntax check: `11 modules`.
- Root tests: `34/34` passed.
- `git diff --check`: PASS.
- Independent review: PASS, no actionable P0–P2 findings.

The Android verification used JDK 17 and the configured Android SDK. No APK or
native artifact was built. Rust test targets and Android app outputs must be
cleaned after this receipt.

## Open release gates

Physical Android TV validation, signed APK installation, model/voice download
on a real device, and live signed AniBox/AniSub narration remain **NOT
VERIFIED**. This evidence does not authorize a release, catalog change, forced
update or AniBox modification.
