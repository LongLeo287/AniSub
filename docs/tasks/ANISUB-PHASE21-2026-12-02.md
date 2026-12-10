# AniSub Phase 21 — preserve the rendered subtitle timeline

## Scope

Close the producer-side gap identified by the dense-cue audit. When
`PlayerActivity` is rendering a downloaded or manually imported sidecar, the
AniSub resolver must receive that same file and parse its real cue intervals.
It must not fall back to Media3 visible snapshots merely because the selection
is runtime-only for an unverified source.

## TDD and implementation

- RED: `SoftsubSourcesTest.currentSessionSubtitleIsAnExactStreamCandidate`
  failed to compile because `SoftsubReader.Request` had no runtime selection
  port.
- GREEN: `SoftsubReader.Request` now accepts an optional current
  `SubtitleLibrary.Selection`. `PlayerActivity` passes it only when the file is
  currently rendered and subtitle/text tracks are not disabled.
- `SoftsubSources.stream()` exposes that selection as a highest-priority
  `Origin.STREAM` candidate. The existing `SubtitleReader` and
  `SoftsubCues` parser therefore produce the actual `startMs/endMs` timeline;
  the existing exact-stream `SoftsubReader` path handles it without audio
  alignment guessing.
- A lifecycle RED test then reproduced a second defect: after an earlier
  empty search reached `Phase.NONE`, changing only the runtime manual file on
  the same source was treated as the same request and never restarted exact
  search. `Request.selectedSubtitleKey()` is now part of request identity, so
  a new rendered path/offset resets the reader while an unchanged file still
  reuses its result.
- If the selection is absent, disabled, unreadable, or parsing fails, the
  existing resolver/fallback behavior remains in force. No subtitle is sent to
  the runtime merely because it was selected in a stale request.

## Verification

- TDD RED observed: the new candidate test failed at Java compilation because
  the seven-argument request constructor did not exist.
- TDD RED observed: `aRuntimeSubtitleChangeRestartsSearchOnTheSameSource`
  failed with `Phase.NONE` before the request identity fix; GREEN passed after
  `selectedSubtitleKey()` was added.
- Targeted GREEN: `SoftsubSourcesTest` passed, including the runtime selection
  candidate assertion.
- Regression tests passed: `SoftsubReaderPolicyTest`, `SoftsubSourcesTest`,
  `AniSubPlayerAddonTest`, and `PlayerSubtitleTypedPersistenceTest`.
- `:app:lintDebug` passed.
- Device exact-file gate passed on `emulator-5554` (x86 API 34) with a
  runtime-only manual SRT and a local MP4 served through adb reverse. Logs
  showed `softsub_resolved ... cues=10`, `anisub_softsub_open ... timeline=true
  synced=true`, all real cue intervals (`2500-3800` through `16000-17300`), and
  `STARTED`/`FINISHED` for every cue ID `t1-0` through `t1-9`. The earlier
  five-cue fallback and instrumentation JUnit `VerifyError` remain non-PASS
  attempts and are not used as acceptance evidence.

## Next device gate

Rerun the dense fixture and count every cue ID's terminal event, then exercise
HLS/provider, long-video drift, pause/seek, physical/audio, and signed-release
gates. Overall acceptance remains **OPEN** until those remaining gates pass.
