# Phase 135 evidence — AI engine executor retirement

Status: COMPLETE

## Finding and change

`RuntimeHost` can replace the voice/model runtime during a user-initiated
store reset or a catalog application. The old `AiSpeechEngine` previously
used `unloadThen`, which released native state but left its single-thread
loader alive after the replacement engine was created. Repeated replacement
could therefore retain one idle loader per old engine.

`AiSpeechEngine.releaseThen` now marks the instance retired, invalidates and
cancels active work, waits for the ordered native release task, runs the host
continuation, and shuts down that old loader. New loads are rejected after
retirement. Store reset and catalog replacement use this seam before deleting
or replacing the voice store.

## TDD receipt

- RED: the new source contracts failed (`3` failures) because the host still
  used `unloadThen` and no executor-retirement seam existed.
- RED follow-up: the ordering contract failed once because the first
  implementation posted the host continuation before shutting down the old
  loader.
- GREEN: focused `AiSpeechEngineSourceTest` and `RuntimeHostSourceTest` passed
  after shutdown-before-continuation ordering was implemented.

## Validation

- Android JVM: `:app:testDebugUnitTest` PASS — `374` tests, `0` failures,
  `0` errors, `51` suites.
- Android lint: `:app:lintDebug` PASS with no reported issues.
- Root runtime tests: `npm test` PASS (`34/34`).
- Root syntax check: `npm run check` PASS (`11` modules).
- `git diff --check` has only the pre-existing AniSubService LF-to-CRLF
  warning.
- `:app:clean` passed; `apps/android/app/build` is absent. Gradle left only a
  small root diagnostics directory (`apps/android/build`, about `123 KiB`);
  no release APK was assembled.

## Review and release status

No AniBox or protocol file was changed. Independent worker review remains
**NOT VERIFIED** because the worker workspace has exhausted its credit. No ADB
device is connected, so emulator/physical UI and live AniBox narration remain
**NOT VERIFIED**. Signed APK, model/voice download on a real device, and live
signed AniBox playback remain release gates and were not attempted.
