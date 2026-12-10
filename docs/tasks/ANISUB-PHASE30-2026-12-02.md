# AniSub Phase 30 — direct playback regression

## Scope

Separate the Phase 29 late-cue scheduler policy from HLS transport and verify
the same 12-cue fixture over a local direct MP4 source.

## Result

- AniBox resolved the exact subtitle stream: `cues=12`, `timeline=true`,
  `synced=true`.
- The player paused at position `55ms` while the voice engine loaded, then
  AniSub released playback after `voice_ready`.
- The first cue was retained instead of dropped. It later produced a real
  `STARTED` at position `6226ms` and a matching `FINISHED` at `6991ms`.
- The run paused again at `7264ms`; the next cancellation terminal callback
  was correctly refused because that cue had not been admitted as started.

This is useful evidence for late-cue retention and terminal admission, but it
is not a no-drop PASS: the run did not resume and observe all twelve cues.

## Cleanup

The original device selection/progress files were restored. The temporary
fixture, build directories, server and `adb reverse` mapping were removed.

## Boundary

Direct transport is not the blocker in this run. Pause/resume replay remains
OPEN and must prove that current-epoch timeline cues survive a pause, replay in
order after resume, and do not produce duplicate accepted terminals.
