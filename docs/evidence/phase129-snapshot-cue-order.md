# Phase 129 snapshot cue order evidence

Date: 2026-12-06 (Asia/Ho_Chi_Minh)

## TDD cycle

- Task packet defined the seam as pending speech admission by media `startMs`.
- RED: `CueQueueOrderingTest` failed to compile because `PendingCueOrder` did
  not exist.
- GREEN: the focused test passed after the minimal helper was added.
- A first lint run caught an API-24-only `ToLongFunction` usage; it was replaced
  with an internal Java-8-compatible functional interface before final replay.

## Change

`PendingCueOrder.insert` now admits pending jobs before the first later
`startMs`, while preserving arrival order for equal timestamps. It is used by
the three pending admission paths in `AniSubService`:

1. non-timeline CUES snapshot admission;
2. timeline promotion into the speech queue;
3. PLAY restoration after pause.

The queue limit, cue identity/epoch rules, deadlines, protocol fields and
AniBox boundary are unchanged.

## Final verification

- Focused `CueQueueOrderingTest`: **PASS**.
- Full Android JVM suite: **367/367**, failures `0`, errors `0`.
- `:app:lintDebug`: **PASS**, `0` errors/warnings.
- Root `npm test`: **34/34**; root `npm run check`: **11 modules**, PASS.
- Rust `ui`: **29 tests**, `cargo fmt --check`, clippy `-D warnings`: PASS.
- Rust `apps/gpui-android`: **34 tests**, format and clippy `-D warnings`: PASS.
- `git diff --check`: PASS; existing LF/CRLF warning only.

## Cleanup and boundaries

- `:app:clean` passed.
- `apps/android/app/build`, `ui/target` and `apps/gpui-android/target` are
  absent after validation.
- No APK was built in this phase; no AniBox source/protocol/release asset was
  changed.
- Signed APK, physical TV and live AniBox narration remain **NOT VERIFIED**.
