# Phase 142 evidence — AI smoke continuation fallback

Status: COMPLETE

## Finding and change

`AiSpeechEngine.smokeTest()` uses `unloadThen()` to serialize candidate smoke
work after resident release and waits on a bounded latch. If the loader
executor rejected the continuation, `unloadThen()` previously let the
exception escape; the smoke callback never counted down and the caller waited
until the outer smoke timeout.

`unloadThen()` now validates its callback and runs it inline when the loader
rejects. The existing `unload()` release fallback owns resident cleanup, so the
continuation remains bounded and no fallback thread is created.

## TDD receipt

- RED: `AiSpeechEngineSourceTest.unloadThenRunsItsContinuationWhenLoaderRejects`
  failed because `unloadThen()` directly called `loader.execute(after)`.
- GREEN: the focused `AiSpeechEngineSourceTest` passed after the rejection
  fallback was added.

## Validation

- Focused Android JVM: `AiSpeechEngineSourceTest` PASS — `8/8`.
- Full Android JVM: `:app:testDebugUnitTest` PASS — `381` tests, `0` failures,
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
