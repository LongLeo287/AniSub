# AniSub Phase 88 — expire queued timeline cues before speech submission

## Objective

Ensure a known-ended subtitle cue never enters the speech engine after its
`endMs`, including the case where timeline translation or AI synthesis was
still pending while playback crossed the cue boundary.

## Scope / allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/AniSubService.java`
- `apps/android/app/src/test/java/com/anisub/runtime/ActiveSpeechDeadlineTest.java`
- this task packet, its evidence, and the roadmap entry

## Non-goals

- no AniBox source, protocol/schema, player clock, subtitle text or model
  provider change;
- do not cut audio that has already emitted `STARTED`;
- do not change unknown-end behavior (`endMs < 0`);
- no APK/release/catalog/permission changes.

## Design

Add one pure deadline predicate for queued, not-yet-started work. Use it in the
AI-engine-not-ready cleanup and the main queue admission guard for all queued
cues, including `timeline == true`. Keep the existing active-speech policy:
already-started audio is not cut at subtitle end, and timeline state remains
owned by the timeline epoch when paused.

## Acceptance

- RED is recorded before the predicate/integration change;
- a queued timeline cue with known `endMs <= nowMs` is expired before engine
  submission;
- an unknown-end or future-end cue is retained;
- started audio is unaffected;
- full Android unit tests, lint, root checks and `git diff --check` pass;
- generated build directories are removed after validation.

## Rollback

Revert only the Phase 88 service/test/docs hunks. No persisted data or model
format changes are involved.
