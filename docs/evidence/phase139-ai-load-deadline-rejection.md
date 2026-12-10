# Phase 139 evidence — AI load deadline rejection

Status: COMPLETE

## Finding and change

`AiSpeechEngine.load()` entered `LOADING` and ignored the boolean returned by
`main.postDelayed(timeout, LOAD_DEADLINE_MS)`. If the main looper was already
quitting, the watchdog was never armed and the engine could remain loading
without a deadline while native work continued to be admitted.

The load now checks the post result. On rejection it signals the per-load
cancellation token, retires the generation, transitions to `FAILED` with a
sanitized `PROVIDER_FAILED` code, clears the active cancellation reference,
notifies the existing listener path, and returns before `loader.execute`.
This keeps native preparation out of a control lane that can no longer report
its lifecycle.

## TDD receipt

- RED: `AiSpeechEngineSourceTest.loadDeadlineRejectionRetiresTheLoadBeforeNativeWork`
  failed because the deadline post result was ignored.
- GREEN: the focused `AiSpeechEngineSourceTest` passed after the closed-lane
  guard was added.

## Validation

- Focused Android JVM: `AiSpeechEngineSourceTest` PASS — `5/5`.
- Full Android JVM: `:app:testDebugUnitTest` PASS — `378` tests, `0` failures,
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
