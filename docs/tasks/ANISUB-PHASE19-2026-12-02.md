# AniSub Phase 19 — AniBox runtime boundary audit

## Scope

Run one bounded AniBox integration slice with a direct `PlayerActivity` entry
point and a reachable emulator-local media fixture. The temporary
instrumentation harness and fixture are test-only and were removed after the
run. The production integration fix is intentionally minimal and preserves the
typed exact-encode gate for automatic subtitles.

## TDD and implementation

- RED 1: the first direct harness imported the file but `hasSelection()` stayed
  false. The cause was AniBox subtitle prefetch incrementing
  `subtitleGeneration` and invalidating the manual import callback.
- RED 2: after isolating the fixture with a demo-only movie ID, the callback
  logged `debug_subtitle_selected`, but `reload()` cleared the runtime-only
  manual choice for an unverified source.
- Production fix in AniBox `PlayerActivity`: manual selection uses
  `selectManualForActiveRequest()` for sources without verified encode evidence;
  the selected file is retained only across a reload of the same
  `Models.Source` object and is discarded on source change. No unverified
  selection is persisted and automatic selection still requires the typed
  exact-encode path.
- Harness timing fix: the first cue was moved to 8 seconds and the test now
  waits for `STARTED` instead of accepting an early `EXPIRED` lifecycle.

## Device evidence

Device: `emulator-5554`, x86, API 34.

- `adb reverse tcp:8765 tcp:8765` reached the host fixture with HTTP 200.
- Media3/ExoPlayer reached `first_frame` and `ready`.
- Instrumentation result: `OK (1 test)`, 15.404 seconds.
- Subtitle selection: `debug_subtitle_selected offset=0`.
- AniSub cue: `anisub_text_cue ... shown=8001 len=34`.
- Voice: `voice_ready id=vais1000 language=vi`.
- Speech: `anisub_text_speech STARTED ... pos=8490 shown=8001 lag=489`, then
  `FINISHED ... pos=8959 shown=8001 lag=958`.

This proves one reachable direct-MP4 path with a real subtitle cue and sherpa
speech lifecycle on the emulator. It does not prove every source/provider,
dense multi-cue capacity, long-video drift, signed release behavior, or
physical/acoustic output.

## Verification and build control

- `PlayerSubtitleTypedPersistenceTest`: 16 tests, 0 failures, 0 errors.
- AniBox debug APK and androidTest APK assembled successfully.
- `lintDebug`: PASS.
- A full `testDebugUnitTest` retry was stopped after it created an unbounded
  Robolectric `anibox-cookies` thread population and ended in
  `OutOfMemoryError`; it is not counted as PASS.
- AniSub APK was not rebuilt in this phase.
- AniBox `app/build` and root `build` directories, host MP4/server, reverse
  mapping, temporary harness, and emulator fixture files were removed after
  verification.

## Next bounded gate

Run a multi-cue fixture with a prewarmed voice/model and assert cue ordering,
no duplicate/missing cue IDs, pause/resume and seek behavior. Then test a real
AniBox HLS/provider source when emulator network/DNS is available. Keep each
gate on one controlled APK build and remove output directories immediately
afterward.

## Status

**Direct emulator fixture gate — PASS. Overall AniSub runtime acceptance — OPEN.**
