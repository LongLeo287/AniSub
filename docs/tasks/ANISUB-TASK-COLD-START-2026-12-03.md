# Task packet — cold-start cue deadline

Date: 2026-12-03

## Objective

Reduce the first-cue cold-start offset in the real AniBox/Media3 path. The
current 70-second fixture has complete lifecycle delivery but cue `t1-0` can
start about `+581ms` late while later cues remain near the media boundary.

## Allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/AniSubService.java`
- `apps/android/app/src/main/java/com/anisub/runtime/ai/NarrationPipeline.java`
- `apps/android/app/src/main/java/com/anisub/runtime/ai/AudioTrackSink.java`
- focused Android unit tests under `apps/android/app/src/test/java/com/anisub/runtime/`
- this task packet, the phase evidence, and `docs/roadmap.md`

## Non-goals

- Do not modify AniBox source, player behavior, protocol major/minor, voice
  catalog/model assets, UI, or release metadata.
- Do not hide lateness by widening the acceptance threshold or changing cue
  timestamps.
- Do not leave instrumentation that logs subtitle text, audio, credentials, or
  unbounded data.

## Required workflow

1. Reproduce/isolate the delay from current source and existing evidence.
2. Add a focused regression test first and record a real RED result.
3. Implement the smallest AniSub-only fix.
4. Run focused GREEN, then full unit tests, lint and one debug assembly.
5. Run one real emulator fixture with lifecycle and offset evidence.
6. Remove temporary traces, device fixtures and build directories.

## Acceptance

- The first cue is within the existing ±250 ms strict timing criterion on the
  real AniBox/Media3 fixture, or the remaining provider/audio boundary is
  demonstrated with a concrete, reproducible blocker.
- The 70-second fixture has one accepted STARTED and one FINISHED for every
  cue, with no refused callback, ERROR or EXPIRED event.
- Existing caller trust, session/revision invalidation, queue bounds and
  protocol compatibility tests remain green.

## Rollback

Revert only the implementation/test/doc hunks introduced by this task after
preserving the evidence that explains the decision. Do not use `git reset` or
discard unrelated worktree changes.
