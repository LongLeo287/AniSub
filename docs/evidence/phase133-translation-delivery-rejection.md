# Phase 133 evidence — translation delivery rejection recovery

Status: COMPLETE

## Change

`TranslationScheduler` now catches `RejectedExecutionException` at the
provider-callback delivery boundary and routes it through the existing bounded
`PROVIDER_FAILED` retry/terminal path. A rejected UI/service delivery executor
therefore cannot leave a translation item in `RUNNING` indefinitely.

## TDD receipt

- RED: `TranslationSchedulerTest.rejectedDeliveryDoesNotLeaveTranslationRunning`
  failed because the delivery rejection escaped the callback.
- GREEN: focused `TranslationSchedulerTest` passed (`28/28`).

## Validation

- Android JVM: `:app:testDebugUnitTest` PASS — `372` tests, `0` failures,
  `0` errors, `51` suites.
- Android lint: `:app:lintDebug` PASS, no reported issues.
- Root runtime tests: `npm test` PASS (`34/34`).
- Root syntax check: `npm run check` PASS (`11` modules).
- `git diff --check` is clean apart from the pre-existing AniSubService
  LF-to-CRLF warning.
- Cleanup: `:app:clean` PASS; `apps/android/app/build`, `ui/target`, and
  `apps/gpui-android/target` are absent.

## Review and release status

No AniBox or protocol file was changed. Independent worker review remains
**NOT VERIFIED** because the worker workspace has exhausted its credit. No
ADB device is connected, so emulator/physical UI and live AniBox narration
remain **NOT VERIFIED**. Signed APK, model/voice download on a real device,
and live signed AniBox playback remain release gates and were not attempted.
