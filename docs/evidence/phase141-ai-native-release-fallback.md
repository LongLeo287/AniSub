# Phase 141 evidence — AI native release fallback

Status: COMPLETE

## Finding and change

`AiSpeechEngine.unload()` detached the resident pipeline, synthesizer and
lease before submitting their release task to the loader executor. If that
executor was already closed, `RejectedExecutionException` escaped and the
detached native resources/lease had no cleanup path.

The release operation is now captured as one bounded `releaseResources` task.
The pipeline is stopped first; normal operation submits that task to the
loader, while executor rejection runs the same task inline. This preserves
native and lease cleanup without creating a fallback thread or changing model
selection.

## TDD receipt

- RED: `AiSpeechEngineSourceTest.unloadPreservesResidentReleaseWhenLoaderRejects`
  failed because `unload()` submitted the lambda without a rejection fallback.
- GREEN: the focused `AiSpeechEngineSourceTest` passed after the cleanup task
  was made reusable for the inline fallback.

## Validation

- Focused Android JVM: `AiSpeechEngineSourceTest` PASS — `7/7`.
- Full Android JVM: `:app:testDebugUnitTest` PASS — `380` tests, `0` failures,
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
