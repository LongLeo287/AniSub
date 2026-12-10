# AniSub Phase 23 — retain manual source identity and pass dense warm-runtime gate

## Scope

Close the AniBox lifecycle gap where a runtime-only manual subtitle was cleared
when a catalog reload produced a new `Models.Source` object for the same
logical stream. Then rerun the dense 12-cue fixture through the real AniBox →
AniSub path after the voice engine was warm.

## TDD and implementation

- RED: `SubtitleRuntimeRetentionTest` was added first and failed to compile
  because `SubtitleRuntimeRetention` did not exist.
- GREEN: `SubtitleRuntimeRetention.sameSource()` now compares
  `provider + kind + id` for sources with a stable id, tolerating signed URL
  rotation. Sources without an id require the complete transport identity
  (`provider + kind + server + url`). `PlayerActivity` uses this policy when
  clearing and restoring the current-session manual subtitle.
- The policy is deliberately runtime-only. It does not persist an unverified
  subtitle binding or weaken the typed exact-encode gate for automatic files.

## Verification

- RED was observed at `:app:compileDebugUnitTestJavaWithJavac` with three
  unresolved `SubtitleRuntimeRetention` references.
- GREEN targeted test passed:
  `SubtitleRuntimeRetentionTest` (3/3).
- AniBox regression slice passed:
  `SubtitleRuntimeRetentionTest`, `PlayerSubtitleTypedPersistenceTest`,
  `SoftsubReaderPolicyTest`, `SoftsubSourcesTest`, and
  `AniSubPlayerAddonTest`.
- `:app:lintDebug` passed with 0 errors; the report contains 208 pre-existing
  warnings in the dirty AniBox baseline.
- One AniBox debug APK was assembled and installed on `emulator-5554`
  (x86 API 34). The player was opened through `MainActivity` and its existing
  debug broadcast import path; no direct non-exported activity launch was used
  as evidence.
- The resolver logged the exact runtime stream candidate with `cues=12`, and
  `anisub_softsub_open` reported `timeline=true synced=true`.
- After warming the installed voice engine, the real dense playback run
  recorded exactly one `STARTED` and one `FINISHED` for every cue `t1-0` through
  `t1-11`: 12/12 started, 12/12 finished, 0 `ERROR/EXPIRED`.

## Boundary and next gate

The dense warm-runtime gate is **PASS** for this emulator run. A cold-start
attempt still showed the known voice-engine startup latency: cues that elapsed
before `voice_ready` could not start. Cold preroll/startup behavior therefore
remains an open gate, along with HLS/provider streams, pause/seek, long-video
drift, physical audio, and signed-release verification. Overall acceptance is
still **OPEN**.

All generated build output, the local MP4 fixture, the HTTP server, and
`adb reverse` mapping were removed after verification.
