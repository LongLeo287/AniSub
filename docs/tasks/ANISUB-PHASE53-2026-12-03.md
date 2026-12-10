# AniSub Phase 53 — hold an unprepared active timeline cue

## Task packet

- **Allowed files:** `AniSubService.java`, `ActiveSpeechDeadlineTest.java`, and
  this phase's task/evidence/roadmap documentation.
- **Non-goals:** no AniBox edits, no protocol-field changes, no model/catalog
  changes, no queue-size change, and no release/signing work. A single debug
  x86 APK may be assembled only for a bounded emulator verification attempt.
- **Acceptance:** an unprepared timeline cue that has passed `startMs` but is
  still before `endMs` must request `SYNC_HOLD` rather than submit late speech;
  a cue whose end has passed must not request that hold. The new test must be
  RED before implementation and GREEN afterward.
- **Rollback:** revert only the new policy overload, its call-site, focused test,
  and phase docs; preserve unrelated dirty worktree changes.

## Rationale

The previous guard only held before `startMs`. A slow or late callback could
therefore fall through to `speak()` after the subtitle start while the cue was
still visible, creating a silent subtitle/audio offset. Holding the playback
clock in that active window preserves a chance to start the voice against the
same visible cue; the existing end-of-window policy remains explicit and
observable.

## Result

Implemented with TDD. The focused deadline test is GREEN; the full Android
unit suite passed 237/237 with zero failures/errors, and `lintDebug` passed.
A debug x86 APK assembled successfully for the attempted emulator check, but
the exact 24-cue AniBox/HLS harness was unavailable in this turn, so no runtime
timing result is claimed. The APK and build outputs were removed; no AniBox
source was changed.

See [Phase 53 evidence](../evidence/phase53-late-timeline-hold.md).

