# Phase 140 evidence — AI loader admission rejection

Status: COMPLETE

## Finding and change

`AiSpeechEngine.load()` admitted `LOADING` under the engine lock and then
called `loader.execute()` after releasing no state. Engine replacement can
race at that boundary: `releaseThen()` may retire the engine and shut down the
executor before the load task is accepted. The rejection previously escaped,
leaving the load state without a terminal transition.

Loader admission is now wrapped in a rejection boundary. A rejected task
signals the per-load cancellation token, retires the generation, clears the
active cancellation reference, removes the deadline callback, and exposes a
sanitized `PROVIDER_FAILED` state. No native work is started by a rejected
admission.

## TDD receipt

- RED: `AiSpeechEngineSourceTest.loaderAdmissionRejectionRetiresLoadingState`
  failed because the first load `loader.execute()` had no rejection recovery.
- GREEN: the focused `AiSpeechEngineSourceTest` passed after the explicit
  executor rejection boundary was added.

## Validation

- Focused Android JVM: `AiSpeechEngineSourceTest` PASS — `6/6`.
- Full Android JVM: `:app:testDebugUnitTest` PASS — `379` tests, `0` failures,
  `0` errors, `51` suites.
- Android lint: `:app:lintDebug` PASS with no reported issues.
- Root runtime tests: `npm test` PASS (`34/34`).
- Root syntax check: `npm run check` PASS (`11` modules).
- `git diff --check` retains only the pre-existing AniSubService LF-to-CRLF
  warning from the already dirty worktree.
- No APK was assembled; `apps/android/app/build` and Rust `target` outputs are
  absent after validation. The Gradle root diagnostic directory
  `apps/android/build` remains approximately 126 KB.

## Review and release status

No AniBox or protocol file was changed. Independent worker review remains
**NOT VERIFIED** because the worker workspace has exhausted its credit. No ADB
device is connected, so emulator/physical UI and live AniBox narration remain
**NOT VERIFIED**. Signed APK, model/voice download on a real device, and live
signed AniBox playback remain release gates and were not attempted.
