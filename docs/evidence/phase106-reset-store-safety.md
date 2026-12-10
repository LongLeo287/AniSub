# Phase 106 evidence — ordered store reset and admission safety

Date: 2026-12-04

## Result

PASS for the lifecycle slice. `RuntimeHost.resetStore()` now keeps the voice
store intact until `AiSpeechEngine.unloadThen(...)` completes on the engine
loader, rejects duplicate reset requests, reopens the store before notifying
listeners, and serializes reset with session, preview, model, voice-pack,
catalog and cache admissions. A queued catalog callback rechecks the reset
gate under the same host monitor before shutting down managers or reopening the
store.

## TDD and validation

- Initial reset-order regression — RED: `RuntimeHostSourceTest` failed before
  the reset implementation was present.
- Admission-monitor regression — RED, then GREEN: 4/4 focused checks after the
  synchronized admission patch.
- Queued-catalog regression — RED, then GREEN: 5/5 focused checks after the
  callback recheck patch.
- Full Android JVM suite — PASS: 326 tests, 0 failures, 0 errors.
- `:app:lintDebug` — PASS: build successful, no lint issues reported.
- Root `node scripts/check.mjs` — PASS: 11 modules.
- Root `node scripts/test.mjs` — PASS: 34/34.
- `git diff --check` — PASS.
- Independent source review — PASS; no actionable P0–P2 finding remains.

No APK/native build was required for this lifecycle-only change. Physical TV,
signed release, provider/legal approval and real signed AniBox/AniSub narration
remain NOT VERIFIED.
