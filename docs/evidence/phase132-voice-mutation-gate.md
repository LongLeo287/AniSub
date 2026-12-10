# Phase 132 evidence — voice deletion/download mutation gate

Status: COMPLETE

## Change

`VoicePackManager` now reserves `deleteInFlight` under the manager lock before
reading deletion targets. `download()` rejects while that reservation exists;
the deletion reservation is released in `finally` on success, lease rejection,
storage failure, or runtime failure.

## TDD receipt

- RED: `VoicePackManagerTest.downloadIsRejectedWhileDeleteOwnsTheMutationWindow`
  blocked payload deletion through injected `FileOps`, then observed that the
  old implementation admitted a concurrent download.
- GREEN: the focused `VoicePackManagerTest` suite passed (`25/25`).

## Validation

- Android JVM: `:app:testDebugUnitTest` PASS — `371` tests, `0` failures,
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
