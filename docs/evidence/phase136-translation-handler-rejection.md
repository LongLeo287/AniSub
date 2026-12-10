# Phase 136 evidence — translation handler rejection

Status: COMPLETE

## Finding and change

The service supplied `handler::post` as the translation scheduler's delivery
executor. `Handler.post` returns `false` when the main looper is quitting, but
the method reference discarded that result. A provider callback could then
leave the scheduler request in `RUNNING` with no delivery or terminal path.

The service now wraps delivery explicitly and throws
`RejectedExecutionException` when `Handler.post` returns `false`. This enters
the scheduler's existing bounded rejection/failure path without changing the
AniBox wire contract or translation policy.

## TDD receipt

- RED: `AniSubServiceSourceTest.translationDeliveryDoesNotDiscardHandlerPostRejection`
  failed because the boundary used `handler::post`.
- GREEN: the focused source suite passed after the explicit rejection wrapper
  was added.

## Validation

- Android JVM: `:app:testDebugUnitTest` PASS — `375` tests, `0` failures,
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
