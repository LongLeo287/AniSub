# AniSub Phase 22 — do not expire started speech at cue end

## Finding

The corrected dense-fixture run on `emulator-5554` (x86 API 34) exposed a
runtime deadline defect. The 12-cue timeline was parsed with real intervals;
`t1-1` through `t1-11` emitted `STARTED` and `FINISHED`, but the service first
sent `ERROR ... EXPIRED` when each started utterance crossed its subtitle
`endMs`. `t1-0` expired before it could start because playback/subtitle import
was already beyond its 1.0–1.7 second slot. This is recorded as a real dense
gate failure, not a PASS.

## TDD and implementation

- RED: `ActiveSpeechDeadlineTest` was added first and failed to compile because
  `AniSubService.shouldExpireActiveSpeech(...)` did not exist.
- GREEN: `AniSubService` now expires only known-end active work that has not
  emitted `STARTED`. Once speech has started, the audio engine owns completion;
  its terminal callback emits clean `FINISHED` even if playback has passed the
  visual cue end. Seek/session cancellation still stops it through the existing
  generation/session path.

## Verification

- `ActiveSpeechDeadlineTest`: 3/3 passed.
- Related runtime tests: `NarrationPipelineTest` 10/10, `RatePolicyTest` 4/4,
  `CueIntakeTest` 5/5, `CueTimelineTest` 6/6; total 28/28 passed.
- `:app:compileDebugJavaWithJavac` completed as part of the test and lint graph.
- `:app:lintDebug` completed with 0 errors and one existing
  `RedundantLabel` warning in `AndroidManifest.xml`.
- `:app:assembleDebug` completed and the rebuilt runtime APK installed on
  `emulator-5554`. A post-fix direct rerun was not promoted to PASS: one attempt
  hit a host AniBox force-stop race, and the settled retry confirmed the sidecar
  existed but `SoftsubResolver` returned `found=false`; no
  `anisub_softsub_open/cue` or post-fix speech lifecycle was produced. No
  post-fix device speech claim is made.

## Next gate

Repeat the dense fixture after stabilizing the AniBox debug-player harness or
using a preloaded subtitle before playback. Acceptance requires all 12 IDs to
have `STARTED` and clean `FINISHED`, with no `ERROR/EXPIRED`; then verify
startup/preroll, pause/seek, HLS/provider, long-video drift, physical audio,
and signed release.

Overall acceptance remains **OPEN**.
