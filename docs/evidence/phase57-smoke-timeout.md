# Phase 57 bounded voice-pack smoke evidence

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

## Finding and fix

The post-install AI voice smoke path waited on an unbounded
`CountDownLatch.await()`. A native constructor or synthesis call that stopped
responding could therefore leave the voice-download worker waiting forever.
The failure path also deleted the just-installed version, even though the
smoke task could still hold a native lease to its files.

The fix gives smoke validation a finite `SMOKE_TIMEOUT_MS`, propagates a
cooperative cancellation flag to synthesis, and serializes timeout cancellation
with the final `markReady` decision. A timed-out version is persisted as
`CORRUPT` and remains on disk until a later, lease-safe cleanup; an ordinary
smoke failure keeps the existing remove-on-failure behavior.

## TDD and source gates

- Task packet written before the source change:
  `docs/tasks/ANISUB-PHASE57-2026-12-03.md`.
- RED: the focused test failed to compile because `E_SMOKE_TIMEOUT` did not
  exist.
- GREEN: `VoicePackManagerTest.smokeTimeoutQuarantinesPackUntilNativeLeaseIsGone`
  passed.
- Full Android unit suite: `239` tests, `0` failures, `0` errors, `0` skipped.
- `lintDebug`: PASS, `0` errors and one existing/non-blocking
  `RedundantLabel` warning in `AndroidManifest.xml`.
- No APK was rebuilt for this lifecycle-only change.

## Cleanup and boundary

No AniBox source, protocol, subtitle scheduling, catalog, URL, token, signing,
or release asset was changed. The physical acoustic, signed-device,
compatibility-matrix, and publication gates remain **OPEN**.
