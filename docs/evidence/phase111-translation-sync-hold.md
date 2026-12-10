# Phase 111 evidence — translation sync hold

Date: 2026-12-05

## Scope

This phase fixes the realtime boundary where a timeline cue is still waiting
for translation or speech preparation while playback is already running. The
change is limited to AniSub; AniBox, the wire schema, providers, TTS engines,
APK packaging and native builds were not changed.

## Implementation evidence

- `AniSubService.drain()` evaluates the existing bounded sync-hold predicate
  before returning from the translation `WAIT` path.
- `requestSyncHold()` now reports whether a hold is actually active. Both
  drain call sites return only for an active hold; a same-session/revision/cue
  request suppressed after compatibility timeout continues through normal
  deadline handling, so an unknown-end cue cannot block the queue forever.
- A revisioned `PAUSE` retires pending work once, preserving the current
  revision identity needed by the preroll release path.
- An unacknowledged `SYNC_HOLD` expires only while playback remains running.
  A paused client keeps its hold and uses the existing bounded stalled-preroll
  timeout path.
- Timed-out hold suppression is keyed by session, revision and cue and bounded
  by `CueTimeline.MAX_CUES`; a new cue can request its own hold. `PLAY` while
  already playing does not clear the suppression set or reset a live hold.
- Provider failures discovered after a hold is cleared are retired on the
  normal drain path with sanitized error output and preroll release.

## TDD and verification

- Focused RED: `42 tests completed, 3 failed`, expected before the final
  Follow-up 5 implementation.
- Focused GREEN: `42 tests`, `0 failures`, `0 errors`, `0 skipped`.
- Full Android JVM suite: `342 tests`, `0 failures`, `0 errors`.
- `lintDebug`: `0` issues.
- Root syntax check: `11 modules`.
- Root tests: `34/34` passed.
- `git diff --check`: passed.
- Independent review: PASS, no actionable P0–P2 findings.

The full Android command was:

```text
apps/android/gradlew.bat testDebugUnitTest lintDebug --no-daemon --offline --console=plain
```

Generated `apps/android/app/build`, `ui/target` and `apps/gpui-android/target`
were cleaned after verification with `:app:clean`; no APK/native build was
performed.

## Open release gates

Physical Android TV validation, a real signed APK, model/voice download, and
live signed AniBox/AniSub narration remain **NOT VERIFIED**. This evidence does
not authorize a release, catalog change, forced update or AniBox modification.
