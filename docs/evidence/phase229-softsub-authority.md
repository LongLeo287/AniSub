# Phase 229 — softsub authority over stale OCR

Date: 2026-12-12 (Asia/Saigon)

## Change

`SubtitleSourcePolicy.observeAcceptedSoftsub()` now reports the one-shot
`UNKNOWN → SOFTSUB` transition. `AniSubService` uses that transition to retire
queued and paused OCR jobs, including OCR text in another script/language that
cannot be matched by cue text. An active OCR utterance is not clipped. A held
pending OCR cue releases the existing preroll gate once; direct timeline cues
then remain the authoritative source.

## Test-first evidence

- RED: the new policy test failed to compile because the pre-change API returned
  `void` where the test required a transition result.
- GREEN: focused `SubtitleSourcePolicyTest` passed after the API and service
  wiring were implemented.
- Regression guards cover one-shot behavior across a new session and a
  playback revision, plus the service wiring and bounded pending-queue cleanup.

## Validation

- Full `:app:testDebugUnitTest :app:lintDebug --no-daemon`: PASS before the
- Full `:app:testDebugUnitTest :app:lintDebug --no-daemon`: PASS after the
  final regression guards; 537 JVM tests, 0 failures, 0 errors.
- `git diff --check`: PASS.
- `:app:assembleDebug --no-daemon`: PASS; one x86 debug APK was installed on
  `emulator-5554` with `adb install -r`.
- AniBox-first emulator evidence: AniBox `PlayerActivity` stayed foreground
  in landscape; the real transport emitted `HELLO → OPEN → CUES` and the
  AniSub process reached `voice_ready` for local `VAIS-1000`.
- The same run did **not** produce a post-fix `speech started`/`speech
  finished` pair. AniSub sent `SYNC_HOLD`, but the installed AniBox consumer
  produced no matching hold acknowledgement/log and playback continued. This
  is a consumer-binary limitation, not evidence that AniSub may speak late;
  the strict timing gate therefore remains FAIL for this installed pair.
- The final rebuilt APK was installed successfully and AniBox remained in
  `PlayerActivity`, but that reinstall did not establish a new AniSub session;
  a fresh voice run against that exact final APK is therefore NOT VERIFIED.

## Gates still open

Human-heard acoustic quality, physical-device latency, signed release APK, and
an AniBox binary that visibly consumes every `SYNC_HOLD` acknowledgement remain
NOT VERIFIED. The current installed AniBox/AniSub softsub end-to-end speech
check is FAIL because the consumer did not consume `SYNC_HOLD`; no fallback
that would risk drift was enabled.
