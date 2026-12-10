# AniSub Phase 58 — cancel native warm-up after load deadline

## Task packet

- **Allowed files:** `AiSpeechEngine.java`, a focused AI engine source test,
  and Phase 58 documentation/roadmap.
- **Non-goals:** no AniBox edit, no protocol change, no subtitle scheduling
  change, no voice catalog/model change, no release signing/publication.
- **Acceptance:** the normal engine load deadline must cooperatively cancel the
  sherpa warm-up; unload must cancel an in-flight load; a late result must not
  become READY or overwrite a newer generation. No unbounded `() -> false`
  warm-up cancellation may remain.
- **Rollback:** revert only the Phase 58 cancellation field/guard, focused
  source test, and documentation. Preserve Phases 52–57.

## TDD plan

1. Add a source-level regression test for the load cancellation wiring and run
   it RED.
2. Implement per-load cancellation, deadline/unload signalling, and the late
   result guard.
3. Run the focused test, full Android unit/lint gates, and remove exact build
   output directories.

## Result

- RED focused source test: failed as expected before the implementation.
- GREEN focused source test: passed.
- Full Android unit suite: `240/240`, zero failures/errors/skips.
- `lintDebug`: BUILD SUCCESSFUL with zero errors and one existing/non-blocking
  warning.
- One debug x86 APK was assembled and installed for the required post-change
  emulator smoke; it loaded VAIS and completed one real utterance. The APK and
  Android build output directories were removed after the run.
