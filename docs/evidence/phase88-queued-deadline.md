# Phase 88 — queued timeline deadline

Date: 2026-12-04

Task packet: [ANISUB-PHASE88-2026-12-04](../tasks/ANISUB-PHASE88-2026-12-04.md)

## Delivered

`AniSubService` now expires any queued, not-yet-started cue with a known
`endMs <= mediaNow()` before speech submission. The same predicate is used
while the AI engine is not ready, so a timeline cue that waited for translation
or synthesis cannot be submitted late after its subtitle window ended.
Unknown-end cues and future-end cues remain eligible. The existing active-speech
policy is unchanged: audio that already emitted `STARTED` is not cut at the
subtitle boundary.

## TDD receipt

- RED: before the helper existed, the scoped focused run failed compilation with
  two `cannot find symbol` errors for the new helper.
- GREEN: the implementer's broader focused group passed `61/61`; the root
  replay of the four directly selected suites passed `60/60`.

## Verification

- `ActiveSpeechDeadlineTest`: `28/28` pass.
- `AniSubServiceSourceTest`: `1/1` pass.
- `CueTimelineTest`: `7/7` pass.
- `TranslationSchedulerTest`: `24/24` pass.
- Independent review: PASS; no reproducible P0/P1/P2 finding. Reviewer replayed
  the focused group as `58/58 PASS`.
- Full Android JVM suite: `292` tests, `0` failures, `0` errors, `0` skips.
- `lintDebug`: `0` issues.
- Root checks: `11 modules`; `scripts/test.mjs` `34/34 PASS`.
- `git diff --check`: PASS.
- Generated `apps/android/app/build` and `apps/android/build` were removed and
  verified absent after validation.

## Boundaries and remaining gates

This is deterministic source-level deadline evidence. It does not prove
physical-TV clock drift, acoustic alignment, thermal/RAM behavior, signed
release installation, or real signed AniBox/AniSub playback. Those gates remain
`NOT VERIFIED`; the Android-TV ML Kit provider/legal gate remains `BLOCKED` as
recorded elsewhere in the roadmap.
