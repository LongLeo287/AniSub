# Phase 137 evidence — translation control-lane closure

Status: COMPLETE

## Finding and change

The scheduler marked a cue `RUNNING` before scheduling its timeout. If the
timeout lane rejected work, the exception escaped `want()` and left the cue
active without a provider request. Separately, delivery rejection called the
normal `complete()` path from the provider callback thread; a provider failure
could therefore re-enter `pump()` and retry translation on the wrong thread.

The scheduler now treats a rejected delivery or timeout control lane as a
terminal closed-lane condition. It retires the current token, marks bounded
pending items `PROVIDER_FAILED`, prevents further admission until `reset()`,
and does not invoke the listener through the unavailable lane. Late provider
callbacks remain discard-only. Normal translation retry behavior is unchanged
while the control lanes are healthy.

## TDD receipt

- RED: `rejectedDeliveryDoesNotLeaveTranslationRunning` failed because the
  existing path retried the provider; the new timeout-lane regression escaped
  with `RejectedExecutionException` before implementation.
- GREEN: focused `TranslationSchedulerTest` passed after the terminal closed
  lane path was added.

## Validation

- Focused Android JVM: `TranslationSchedulerTest` PASS — `29/29`.
- Full Android JVM: `:app:testDebugUnitTest` PASS — `376` tests, `0` failures,
  `0` errors, `51` suites.
- Android lint: `:app:lintDebug` PASS with no reported issues.
- Root runtime tests: `npm test` PASS (`34/34`).
- Root syntax check: `npm run check` PASS (`11` modules).
- `git diff --check` has only the pre-existing AniSubService LF-to-CRLF
  warning.
- No APK was assembled; generated outputs are cleaned after this validation.

## Review and release status

No AniBox or protocol file was changed. Independent worker review remains
**NOT VERIFIED** because the worker workspace has exhausted its credit. No ADB
device is connected, so emulator/physical UI and live AniBox narration remain
**NOT VERIFIED**. Signed APK, model/voice download on a real device, and live
signed AniBox playback remain release gates and were not attempted.
