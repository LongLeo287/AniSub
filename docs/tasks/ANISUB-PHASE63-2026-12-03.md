# AniSub Phase 63 — retain pending timeline cues across speed changes

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

## Task packet

### Problem

`PLAYBACK_SPEED` currently uses the full cancellation path. That clears the
bounded speech queues even though `CueTimeline` keeps the same epoch and marks
the timeline IDs as handled. A client that re-sends the batch cannot restore
those IDs, so cues that were admitted but had not started can be silently lost.

### Allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/AniSubService.java`
- `apps/android/app/src/test/java/com/anisub/runtime/ActiveSpeechDeadlineTest.java`
- `apps/android/app/src/test/java/com/anisub/runtime/PlaybackSpeedSourceTest.java`
- this task packet and the matching `docs/roadmap.md` evidence entry

### Non-goals

- No AniBox source, protocol field, version, model/catalog asset or release
  metadata changes.
- No change to explicit `SEEK` replay semantics, normal `PAUSE` semantics or
  source/episode invalidation.
- No APK build, device run, signing, publication or generated artifact.

### Test seam

The control-policy seam in `AniSubService` will prove that speed changes retain
unstarted bounded work while retiring active output. The timeline/intake seam
will prove that the retained cue remains eligible exactly once; stale terminal
callbacks remain tied to the retired revision.

### Acceptance

- A queued timeline cue survives `PLAYBACK_SPEED`, is rebased to the new
  revision and can start once under the new media rate.
- A revision-changing speed command takes the retention path before the
  generic cancellation branch; same-revision speed anchors use the same path.
- An already-started cue is cancelled/finalized once and is never replayed by
  the speed change.
- A late callback from the old revision cannot finish or replay the retained
  cue.
- Expired pending work is reported as `EXPIRED`; no cue is silently dropped.
- The combined `queue` + `pausedQueue` limit prevents a speed change from
  evicting a timeline cue that was already admitted while paused.
- The focused test is RED before the implementation and GREEN after it.
- Root syntax/contract tests pass; no APK/build output is retained.

### Rollback

Revert only the Phase 63 service/test/roadmap hunks. Preserve all unrelated
dirty worktree changes and all earlier phase evidence.
