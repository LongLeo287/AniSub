# Phase 131 evidence — translation admission rejection recovery

Status: COMPLETE

## Change

`MlKitTranslation.download()` now treats `ExecutorService.execute()` rejection
as a failed admission. It clears the reserved `downloading` state, records the
existing sanitized `FAILED` error, notifies the state listener, posts
`Done(false)`, and returns `false`. The normal ML Kit callback path is
unchanged.

## TDD receipt

- RED: `TranslationRestartSourceTest.rejectedDownloadAdmissionMustReleaseTheReservedState`
  failed before the implementation because no catch surrounded
  `work.execute(...)`.
- GREEN: focused `TranslationRestartSourceTest` passed (`10/10`).

## Validation

- Android JVM: `:app:testDebugUnitTest` PASS on JDK 17.
- Android lint: `:app:lintDebug` PASS, no reported issues.
- Root runtime tests: `npm test` PASS (`34/34`).
- Root syntax check: `npm run check` PASS (`11` modules).
- `git diff --check` PASS; only the pre-existing AniSubService line-ending
  warning was reported.
- Cleanup: `:app:clean` PASS; `apps/android/app/build`, `ui/target`, and
  `apps/gpui-android/target` are absent.

## Review and release status

No AniBox or protocol file was changed. Independent worker review remains
**NOT VERIFIED** because the worker workspace has exhausted its credit. No
ADB device is connected, so emulator/physical UI and live AniBox narration
remain **NOT VERIFIED**. Signed APK, model/voice download on a real device,
and live signed AniBox playback remain release gates and were not attempted.
