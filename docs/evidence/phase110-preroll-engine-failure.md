# Phase 110 evidence — release preroll on terminal engine failure

Date: 2026-12-04

## Scope

This slice closes a realtime liveness gap in `AniSubService`: when the AI
speech engine was already terminally `FAILED`, the playback/active-speech
guard could return before draining queued cues. A held preroll client could
therefore remain held indefinitely.

The service now handles terminal engine failure before that early return,
emits sanitized errors for queued cues, and releases only the current
`syncHoldReady` gate. The old `prerollReadySent` flag is deliberately not used
for this decision, so a prior preroll cannot suppress a new content hold.
There is no system-TTS fallback and no protocol/AniBox change.

## TDD

- RED: the focused regression first failed to compile because the new pure
  release predicate did not exist.
- GREEN: the focused suite passed after the smallest service change.
- RED: a source regression then failed because the terminal-failure branch was
  below the playback early return.
- GREEN: the branch was moved before the guard and the focused suite passed.
- RED: a second source regression failed when the release decision referenced
  stale `prerollReadySent` state.
- GREEN: the decision now uses only the current hold identity and
  `syncHoldReady`; the focused `ActiveSpeechDeadlineTest` passed `31/31`.

## Verification

- Android JVM tests: `331/331` passed, `0` failures, `0` errors.
- `lintDebug`: passed with `0` issues.
- Root syntax/contract checks: `11` modules passed.
- Root tests: `34/34` passed.
- `git diff --check`: passed.
- Independent review: PASS; no actionable P0–P2 finding remained.
- Generated Android app build output was removed with `:app:clean` after the
  receipt was captured.

## Release boundary

No APK/native build was needed for this service-only slice. Physical Android
TV, signed APK, model download on a real device, and live AniBox narration
remain **NOT VERIFIED** and are still mandatory before any release. No AniBox
files were changed.
