# ANISUB-PHASE4-2026-12-02

Date: 2026-12-02  
Phase: 4 — speech engine and completion-ledger validation

## Objective

Validate the engine-neutral narration pipeline before device work: obsolete PCM must never play,
stop/seek must retire work, terminal callbacks must be bounded, PCM must be finite/clipped, text
splitting must be lossless, and rate adaptation must stay within declared limits.

## Allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/ai/`
- `apps/android/app/src/test/java/com/anisub/runtime/ai/`
- `docs/audits/2026-12-02-repository-audit.md`
- `docs/roadmap.md`
- this task packet

## Non-goals

- no native library or model download;
- no claim of sherpa/Piper quality, realtime factor or P650 compatibility without device evidence;
- no AniBox or transport changes;
- no release/signing/publishing.

## Acceptance

- pure AI JVM tests pass with explicit UTF-8 compilation;
- cancellation, stale generation, bounded lookahead, invalid PCM, timeout, segmentation and rate
  policy are covered;
- native/device/audio-track behavior remains marked NOT VERIFIED until Android SDK and isolated
  emulator/device are available.

## Rollback

This phase is validation-only unless a scoped defect is found. Revert only any listed AI source/test
change to the Phase 3 working tree; preserve generated test output as disposable build output.

Observed evidence: direct UTF-8 JUnit AI subset passed 24 tests; the Phase 3 subtitle/timeline
subset passed 27 tests; Node 34/34 and legacy 4,296 gates passed. Full Android Gradle, APK and
device playback remain NOT VERIFIED.
