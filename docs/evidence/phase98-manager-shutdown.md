# Phase 98 evidence — voice manager shutdown lifecycle

Date: 2026-12-04

## Change

`VoicePackManager` now has a terminal `closed` state. Downloads requested after
shutdown are rejected before entering `DOWNLOADING`; a concurrent executor
rejection restores `NONE` when shutdown won the race instead of resurrecting
`READY`. Worker cleanup sets a closed manager to `NONE`, late progress/terminal
notifications are suppressed while holding the lifecycle lock, and repeated
shutdown returns without invoking the fetcher abort path again.

## TDD

- RED: `shutdownRejectsNewDownloadWithoutEnteringBusyState` reproduced the
  uncaught `RejectedExecutionException` after shutdown.
- GREEN: the guard and rejection recovery passed the focused test.
- Review follow-up RED: `shutdownSuppressesLateWorkerNotifications` failed
  because a stopped worker published after shutdown.
- Follow-up RED: `shutdownDuringSubmissionDoesNotRestoreReadyState` failed
  because rejection recovery restored `READY` after shutdown won the race.
- Final GREEN: all three shutdown regressions passed.

## Validation

- Android JVM: `314/314` passed, `0` failures.
- Android lint: `:app:lintDebug` passed with no issues.
- Root syntax check: `11` modules passed; `npm test`: `34/34` passed.
- `git diff --check`: PASS.
- Independent review: PASS after both lifecycle follow-ups; no actionable
  P0–P2 findings remain in scope.
- Rust/GPUI source was unchanged from the Phase 97 validated revision; no new
  Rust target was generated for this Java-only phase.

No APK/native build or screenshot was required: this phase changes only voice
manager lifecycle and tests, not rendered UI or native payloads. Physical TV,
signed release, real-device model download, and real AniBox narration remain
**NOT VERIFIED**.
