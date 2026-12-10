# AniSub task — prevent pause replay of retired cues

## Scope

Audit and correct AniSub's control-plane handling when AniBox sends `PAUSE` and
`PLAY` around buffering. The current service resets the cue-intake epoch for
`PAUSE`, although the protocol says `PLAY` resumes from a fresh clock anchor and
must not replay retired segments. This is the AniSub-side fix only; AniBox is
out of scope.

## Allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/AniSubService.java`
- `apps/android/app/src/main/java/com/anisub/runtime/SpeechEngine.java`
- `apps/android/app/src/main/java/com/anisub/runtime/SystemTestSpeechEngine.java`
- `apps/android/app/src/main/java/com/anisub/runtime/ai/AiSpeechEngine.java`
- `apps/android/app/src/main/java/com/anisub/runtime/ai/NarrationPipeline.java`
- `apps/android/app/src/test/java/com/anisub/runtime/ActiveSpeechDeadlineTest.java`
- `docs/tasks/ANISUB-PHASE49-2026-12-03.md`
- `docs/roadmap.md`

## Non-goals

- No AniBox source, APK, settings, player, provider URL, or fixture changes.
- No protocol-field removal or reinterpretation.
- No model, UI, release catalog, signing, or publication changes.
- Do not claim no-drop/duplicate-free playback without a fresh device run.

## Acceptance

1. A RED unit test proves `PAUSE` does not reopen cue eligibility while `SEEK`
   retains replay-from-position semantics.
2. GREEN implementation changes only the AniSub control policy and preserves
   stale-session/revision invalidation.
3. Full JVM tests, lint, type/build checks pass; generated build directories are
   removed after verification.
4. A fresh real AniBox/Media3 HLS run records cue IDs or otherwise sufficient
   lifecycle evidence; any duplicate, drop, buffering transition, or missing
   acoustic/device gate remains explicitly open.

## Rollback

Revert only the scoped AniSub policy/test/docs hunks. Preserve all unrelated
dirty worktree changes and remove only temporary emulator/fixture artifacts.

## Review

The root agent integrates and validates. An independent reviewer must inspect
the RED/GREEN diff and the fresh HLS evidence before this phase is considered
closed.
