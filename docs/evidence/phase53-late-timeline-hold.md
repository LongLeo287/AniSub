# Phase 53 late timeline hold receipt

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

Finding: the prior `SYNC_HOLD` policy only matched an unprepared timeline cue
before its `startMs`. If the handler/inference path became late while the cue
was still visible, the service could fall through to `speak()` and create a
silent subtitle/audio offset.

TDD evidence:

- RED: `ActiveSpeechDeadlineTest.syncHoldAlsoCoversLateCueWhileItsVisibleWindowIsActive`
  failed to compile before the five-argument policy existed.
- GREEN: the focused deadline test passed after the policy and call-site were
  implemented.

Implementation: the scheduler now computes both start and end remaining media
time. An unprepared timeline cue requests `SYNC_HOLD` when its start has passed
but its end is still ahead; a cue whose end has passed does not keep the hold
alive indefinitely. The existing pre-boundary guard remains unchanged.

Verification:

- Focused `ActiveSpeechDeadlineTest`: PASS.
- Full `:app:testDebugUnitTest`: PASS, 237 tests, 0 failures, 0 errors.
- `:app:lintDebug`: PASS.
- Debug x86 `:app:assembleDebug -PemulatorAbi=x86`: PASS. The API 34 emulator
  booted, but the exact 24-cue AniBox/HLS harness was unavailable without
  modifying AniBox, so no runtime timing result is claimed. APK/build outputs
  and the emulator were removed afterward.
- No AniBox source was changed.

This closes the source-level late-active-window policy gap. It does not by
itself prove physical acoustic timing or a sustained real-player device run;
those remain separate evidence gates.

