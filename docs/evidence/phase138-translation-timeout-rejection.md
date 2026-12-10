# Phase 138 evidence — translation timeout-lane rejection

Status: COMPLETE

## Finding and change

Phase 137 made `TranslationScheduler` able to retire a request when its
timeout lane rejects scheduling. The Android service still discarded the
boolean returned by `Handler.postDelayed`, so the production `Delay` port never
entered that rejection path when the main looper was quitting.

The translation-only `Delay` adapter now throws
`RejectedExecutionException("closed timeout lane")` when `postDelayed` returns
`false`. The scheduler can therefore retire the current request and bounded
pending work instead of leaving a cue active without a timeout or provider
result. Unrelated service timers and the AniBox protocol were not changed.

## TDD receipt

- RED: `AniSubServiceSourceTest.translationTimeoutDoesNotDiscardHandlerPostDelayedRejection`
  failed because the adapter only called `handler.postDelayed(task, ms)`.
- GREEN: the focused `AniSubServiceSourceTest` passed after the explicit
  boolean check and rejection were added.

## Validation

- Focused Android JVM: `AniSubServiceSourceTest` PASS — `7/7`.
- Full Android JVM: `:app:testDebugUnitTest` PASS — `377` tests, `0` failures,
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
