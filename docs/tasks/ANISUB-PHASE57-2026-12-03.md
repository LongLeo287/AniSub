# AniSub Phase 57 — bound voice-pack smoke validation

## Task packet

- **Allowed files:** `AiSpeechEngine.java`, `VoicePackManager.java`,
  `ModelStore.java`, focused voice/model tests, and Phase 57 documentation.
- **Non-goals:** no AniBox edit, no protocol change, no subtitle scheduling
  change, no catalog/URL/token change, no release signing or publication.
- **Acceptance:** native voice-pack smoke validation must have a finite wait;
  cancellation must be cooperative; if the smoke task outlives the wait, its
  model version must be quarantined as corrupt rather than deleted while a
  native lease may still reference its files. A normal smoke failure may keep
  the existing remove-on-failure behavior.
- **Rollback:** revert only the Phase 57 timeout/quarantine code, focused test,
  and documentation. Preserve Phases 52–56.

## TDD plan

1. Add a voice-pack manager test proving a smoke timeout quarantines the
   installed version instead of deleting it; run it RED.
2. Implement bounded smoke cancellation and model quarantine.
3. Run the focused test, full Android unit/lint gates, and clean build output.

## Result

- RED focused compile gate: failed as expected (`E_SMOKE_TIMEOUT` was absent).
- GREEN focused test: passed.
- Full Android unit suite: `239/239`, zero failures/errors/skips.
- `lintDebug`: passed with zero errors and one pre-existing/non-blocking
  `RedundantLabel` warning.
- No APK was rebuilt; no build output was retained for this source-only phase.

