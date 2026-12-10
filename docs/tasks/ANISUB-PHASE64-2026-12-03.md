# AniSub Phase 64 — expire late timeline cues at their subtitle boundary

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

## Task packet

### Problem

The timeline late-promotion path currently retains a cue after its known
`endMs`. That prevents silent loss but can make AniSub speak a subtitle after
the video has already left its window, which is worse for synchronization than
reporting the cue as expired.

### Allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/translate/CueTimeline.java`
- `apps/android/app/src/main/java/com/anisub/runtime/CueIntake.java`
- `apps/android/app/src/test/java/com/anisub/runtime/translate/CueTimelineTest.java`
- `apps/android/app/src/test/java/com/anisub/runtime/CueIntakeTest.java`
- this task packet and the matching `docs/roadmap.md` evidence entry

### Non-goals

- No AniBox edits, protocol fields, model/provider changes or capture work.
- No change to valid in-window timeline promotion, seek epochs, queue bounds or
  unknown-end grace policy unless a focused test requires it.
- No APK/device/signing/release/publication work.

### Test seam

The `CueTimeline.collectLate` / `CueIntake.promoteLate` pure-Java seam proves
that a known-ended cue is reported `EXPIRED` and never returned for speech,
while a late cue whose known end is still in the future remains eligible.

### Acceptance

- A late timeline cue with `endMs <= nowMs` is reported as expired and cannot
  enter the speech queue.
- A late timeline cue with `endMs > nowMs` remains eligible exactly once.
- Unknown-end cues retain the existing bounded grace behavior.
- Existing start-order, seek, duplicate and queue-bound tests remain green.
- Focused tests are RED before the implementation and GREEN after it; root
  tests/typecheck/lint are rerun as applicable.
- No generated build output is retained.

### Rollback

Revert only the Phase 64 timeline/intake/test/roadmap hunks. Preserve all other
dirty worktree changes and earlier phase evidence.

## Evidence

- TDD RED: `CueIntakeTest.fullPromotionRoomStillScansLaterCuesForExpiry`
  failed while the collector stopped at the first live cue with no room.
- TDD GREEN: focused `CueIntakeTest` + `CueTimelineTest` passed after expiry
  scanning was separated from due-queue quota handling.
- Full Android JVM: `246/246` tests, zero failures/errors/skips.
- `lintDebug`: PASS, `No issues found.`
- Root syntax/contract tests: `34/34`.
- `git diff --check`: PASS. Exact generated Gradle build directories were
  removed; no APK was assembled.
- Independent static review: PASS for Phase 64 logic; the review did not run
  tests/builds.
- Physical device, acoustic sync, signed release and AniBox playback remain
  **NOT VERIFIED**.
