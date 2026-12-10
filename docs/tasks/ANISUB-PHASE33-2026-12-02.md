# AniSub Phase 33 — realistic HLS no-drop runtime gate

## Scope

Run the already-built Phase 32 APKs against an HLS fixture with realistic
subtitle spacing, without rebuilding or leaving build artifacts on `D:`.
The fixture contains 12 exact Vietnamese cues at 3-second intervals, each with
a 1.5-second subtitle window, over a 40-second HLS VOD.

## Device evidence

- AniBox resolved the exact stream subtitle: `cues=12`, `timeline=true`,
  `synced=true`, `source=fixture-hls`.
- Accepted speech lifecycle: `12/12 STARTED`, `12/12 FINISHED`.
- Accepted `ERROR`/`EXPIRED` events: `0`.
- Per-cue lifecycle remained ordered. The first cue started at `1218ms` for a
  `1000ms` cue start; the last cue finished at `36825ms`.
- The run used the existing APKs from Phase 32. No Gradle build was executed
  in this phase.

## Interpretation

The runtime can carry all 12 cues through the realistic HLS fixture without
dropping a cue or emitting an accepted terminal error. This is a **no-drop
fixture PASS** only.

The strict subtitle-deadline gate remains **OPEN**. The single-speaker
pipeline accumulates lateness: `t1-9` started at `29746ms` although its cue
ended at `29500ms` (246ms late), while `t1-10` started only 15ms before its
cue end. Therefore the result does not prove “đúng tốc độ, không lệch sub” for
longer or denser real content. The system must surface degraded timing or use
an explicitly designed scheduling/voice policy; it must not silently change
video timing or user voice rate.

## Cleanup

Stopped the local fixture server, restored the device's original selection and
progress files, removed the temporary HLS directory, removed `adb reverse
tcp:8765`, stopped both apps, and verified that no Phase 33 build directories
or device backup files remained.

## Remaining gates

Strict deadline/no-drift under sustained narration, dense-content policy,
pause/seek replay, long-video drift, physical audio, and signed-release
verification remain open. The previous dense 700ms fixture remains an overload
diagnostic and is not a valid no-drop acceptance fixture.
