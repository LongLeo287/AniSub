# AniSub Phase 29 — retain late timeline cues

## Scope

Address the concrete HLS dense failure from Phase 28 where a timeline cue was
expired before `STARTED` because an earlier utterance was still active.

## TDD and implementation

- RED: added `CueIntakeTest.lateTimelineCueIsRetainedForNoDropScheduling`; the
  first run failed to compile because `promoteLate` did not exist.
- GREEN: timeline promotion now has an explicit late-retention path. A cue in
  the current playback epoch is retained for speech instead of being silently
  converted to `EXPIRED`; only cues before a seek epoch remain silently skipped.
  A late timeline job is not rejected by the pre-START subtitle deadline.
- The strict snapshot path remains unchanged and still reports missed cues as
  `EXPIRED`.

## Verification

- Targeted `CueIntakeTest`, `CueTimelineTest`, and `ActiveSpeechDeadlineTest`
  passed after the fix.
- Full runtime unit suite, Java compile and `lintDebug` passed.
- The rebuilt runtime APK was installed and the HLS fixture was rerun. The
  HLS source opened and AniBox entered the timeline path, but this attempt hit
  a Media3 buffering/PAUSE transition before a stable speech lifecycle. It is
  therefore not evidence of HLS no-drop success; the earlier Phase 28
  `EXPIRED` observations remain the authoritative failure motivating this
  phase.
- All device overrides, server/reverse mapping, temporary HLS files and build
  directories were restored or removed.

## Boundary

The runtime now has an explicit no-drop admission policy for late current-epoch
timeline cues at unit level. Real HLS dense capacity and the interaction between
HLS buffering, playback pause/resume and speech scheduling remain **OPEN**.
