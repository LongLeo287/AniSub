# AniSub Phase 99 — keep translation scheduler bounded under urgent pressure

## Objective

Preserve `TranslationScheduler.MAX_ITEMS` even when every retained cue is
urgent and an in-flight provider request is stalled. The scheduler must not
retain unbounded subtitle text/work; if no obsolete item can be evicted, the
new cue is rejected with the existing protocol-level `BACKPRESSURE` code.

## Scope / allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/translate/TranslationScheduler.java`
- `apps/android/app/src/test/java/com/anisub/runtime/translate/TranslationSchedulerTest.java`
- this task packet, its evidence, and the roadmap entry

## Non-goals

- no AniBox, wire schema, UI, model, or provider implementation changes;
- no increase to queue limits and no silent dropping of an already admitted
  urgent cue;
- no APK/native build: this is scheduler admission and unit-test work.

## TDD acceptance

- Add and run a failing regression first with a stalled request and
  `MAX_ITEMS + 1` urgent cues; prove the item bound and observable rejection.
- Implement the smallest pre-admission eviction/rejection policy using
  `BACKPRESSURE` without retaining the rejected cue text.
- Run focused/full Android tests, lint, root checks, `git diff --check`, and
  obtain an independent review with no actionable P0–P2 finding.
- Rust/GPUI is not touched; do not rebuild its targets for this Java-only
  phase.

## Rollback

Revert only the Phase 99 scheduler/test/docs hunks. No persisted or wire-format
migration is introduced.
