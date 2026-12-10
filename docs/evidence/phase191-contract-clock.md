# Phase 191 evidence — contract-client media-clock handshake

Date: 2026-12-10 (Asia/Saigon)

## Finding

The earlier multi-second timing result was a test-client defect: the isolated
client ignored additive `SYNC_HOLD` / `PREROLL_READY` events and compared wall
time with media timestamps. Its fixed wall-clock `CLOSE` timer could also close
while the synthetic media clock was held.

## Change

- The debug-only contract client now keeps a bounded synthetic media clock.
- `SYNC_HOLD` sends `PAUSE` at the current media position.
- `PREROLL_READY` sends `PLAY` from the retained media position.
- `STARTED` reports `mediaDelta`, not wall-clock delay.
- `CLOSE` waits until the synthetic media position reaches the session end.
- Logs contain lifecycle markers and cue ids only; no subtitle text is logged.

## Verification

- TDD RED: `ContractClientSyncSourceTest` failed before hold/resume and
  media-clock close handling existed.
- TDD GREEN: focused source test passed with 3/3 assertions.
- Contract-client debug build: **PASS**.
- Contract-client `lintDebug`: **PASS**.
- Runtime full `testDebugUnitTest` + `lintDebug`: **PASS**; 451 tests in 62
  suites, zero failures/errors.
- Emulator `emulator-5554`, landscape AniBox API 34 AVD: **PASS**.
- Isolated minor-2 session: `SYNC_HOLD -> PREROLL_READY`, all `c0..c11`
  received `STARTED` and `FINISHED`, no `ERROR/EXPIRED`; final measured
  `mediaDelta` range was +28..+96 ms.

## Boundary

This proves the AniSub runtime and its isolated client handshake against a
synthetic media clock. It does not prove acoustic latency, real AniBox provider
playback, signed-release installation, or physical-device behavior. The user
requested emulator-only testing, so the physical-device release gate remains
**NOT VERIFIED**.
