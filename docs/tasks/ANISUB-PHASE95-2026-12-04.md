# AniSub Phase 95 — retire translation work when speech admission ends

## Objective

When `AniSubService` removes a queued cue because its speech deadline or
provider admission ended, retire the matching translation-scheduler item. A
late provider callback must not retry, publish, or leave cache state for a cue
that cannot be spoken anymore.

## Scope / allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/AniSubService.java`
- `apps/android/app/src/test/java/com/anisub/runtime/translate/TranslationSchedulerTest.java`
- `apps/android/app/src/test/java/com/anisub/runtime/AniSubServiceSourceTest.java`
- this task packet, its evidence, and the roadmap entry

## Non-goals

- no AniBox source or protocol/wire change;
- no new translator cancellation API and no increase to `MAX_IN_FLIGHT`;
- pause-retained jobs must keep their translation work and remain restorable;
- no change to timeline identity or speech deadline semantics;
- no APK/native build unless required by validation.

## TDD acceptance

- Add a failing source contract first for the service-to-scheduler retirement
  call, plus a scheduler regression documenting late-failure handling after
  `forget`.
- Implement the smallest helper/wiring for every terminal queue-removal path,
  while leaving pause retention untouched.
- Run focused translation/service tests, then full Android JVM, lint, root
  checks and `git diff --check`.
- Obtain independent review with no actionable P0–P2 finding.

## Rollback

Revert only Phase 95 source/test/docs hunks. No persisted data or wire
migration is involved.
