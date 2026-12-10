# ANISUB-PHASE3-2026-12-02

Date: 2026-12-02  
Phase: 3 — subtitle fidelity and timeline correctness

## Objective

Ensure every accepted dialogue cue reaches the same deterministic spoken-text normalization in
system and AI modes, while preserving cue identity, timing bounds, ordering, duplicate prevention
and explicit expiry/backpressure outcomes.

## Allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/AniSubService.java`
- `apps/android/app/src/main/java/com/anisub/runtime/translate/TextCleaner.java`
- `apps/android/app/src/test/java/com/anisub/runtime/translate/LanguageTagsTest.java`
- `apps/android/app/src/test/java/com/anisub/runtime/translate/CueTimelineTest.java`
- `apps/android/app/src/test/java/com/anisub/runtime/CueIntakeTest.java`
- `apps/android/app/src/test/java/com/anisub/runtime/ai/RatePolicyTest.java`
- `docs/android-addon-contract.md`
- `docs/audits/2026-12-02-repository-audit.md`
- `docs/roadmap.md`
- this task packet

## Non-goals

- no AniBox changes;
- no translation-provider or TTS-provider replacement;
- no timing-budget claim without device playback evidence;
- no silent protocol semantic change to cue IDs, revisions, roles or expiry rules;
- no release/signing/publishing.

## Acceptance

- system and AI speech paths use `TextCleaner.clean` output, never raw ASS/HTML markup;
- existing timeline ordering, seek epoch, duplicate, queue-limit and rate-policy tests pass;
- no cue is silently changed, reordered or duplicated by this slice;
- expiry/backpressure/provider failures remain explicit outcomes;
- Node/legacy gates pass and Android Gradle/device status remains honestly recorded.

Observed evidence: direct UTF-8 JUnit subset passed 27 tests; Node 34/34 and legacy 4,296 gates
passed. Full Android Gradle, APK and device playback remain NOT VERIFIED.

## Rollback

Revert only the files listed above to the Phase 2 working tree. Do not alter AniBox or generated
APK/model/native artifacts.
