# AniSub Phase 24 — cold-start preroll and immediate timeline promotion

## Scope

Prevent cold AI-engine startup from consuming subtitle windows. Playback is held
for an automatic exact subtitle until the runtime reports `aiEngine.state=READY`,
then the runtime is resumed and its timeline is promoted in the same `PLAY`
turn instead of waiting for the 500 ms tick.

## TDD and implementation

- RED: `AniSubStartupPolicyTest` first failed to compile because
  `AniSubStartupPolicy` did not exist.
- GREEN: the startup policy now covers automatic narration, exact subtitle
  presence, engine readiness, failure release, and user pause cancellation.
- AniBox reads the runtime's minor-2 `aiEngine.state`, detects both selected and
  source-declared exact subtitles, pauses/resumes through `Player.pause/play`,
  and re-synchronizes `PLAY` after release.
- Runtime promotes timeline cues immediately on `PLAY`; this avoids losing a
  short first cue while waiting for the periodic tick.

## Verification

- AniBox targeted unit tests passed for `AniSubStartupPolicyTest` and
  `AniSubPlayerAddonTest`.
- AniBox `:app:lintDebug` passed with 0 errors.
- Runtime `CueIntakeTest` and `ProtocolMinor2Test` passed.
- AniBox and runtime debug APKs assembled and installed on `emulator-5554`
  (x86 API 34).
- Cold device run recorded `anisub_startup_hold`, `voice_ready`, and
  `anisub_startup_release resume=true`; all twelve dense cues emitted
  `STARTED`, all twelve emitted at least one `FINISHED`, and no `ERROR/EXPIRED`
  was observed.

## Boundary

The cold no-drop speech path is materially improved and has a real emulator
trace, but the event stream still showed one duplicate/out-of-order `FINISHED`
for `t1-8` (13 FINISHED events for 12 cue ids). Therefore the strict lifecycle
gate is **OPEN**, not complete. The next task is to make speech event delivery
per-cue exactly-once and ordered (`STARTED` before `FINISHED`) before claiming
full acceptance. HLS/provider, pause/seek, long-video drift, physical audio,
and signed-release gates remain open.

All generated builds, the local MP4/SRT fixture, HTTP server, device fixture
overrides, and `adb reverse` mapping were removed after the run.
