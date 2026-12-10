# Phase 143 evidence — AI retirement continuation fallback

Status: COMPLETE

## Finding and change

`AiSpeechEngine.releaseThen()` queued the host replacement continuation on the
loader executor without handling rejection. A closed executor could therefore
leave `RuntimeHost` waiting forever in `storeResetting` or `catalogApplying`.

Retirement now packages executor shutdown and the host continuation as one
bounded `retire` task. Normal operation still runs it after the ordered native
release task; if submission is rejected, the same task runs inline and shuts
down the old executor idempotently before invoking the host callback.

## TDD receipt

- RED: `AiSpeechEngineSourceTest.releaseThenPreservesHostContinuationWhenLoaderRejects`
  failed because `releaseThen()` directly submitted its final lambda.
- GREEN: the focused `AiSpeechEngineSourceTest` passed after the rejection
  fallback was added.

## Validation

- Focused Android JVM: `AiSpeechEngineSourceTest` PASS — `9/9`.
- Full Android JVM: `:app:testDebugUnitTest` PASS — `382` tests, `0` failures,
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
