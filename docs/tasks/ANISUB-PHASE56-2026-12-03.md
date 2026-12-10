# AniSub Phase 56 — report the resolved default AI voice

## Task packet

- **Allowed files:** `AiSpeechEngine.java`, the focused default-pack test, and
  this phase's task/evidence/roadmap documentation.
- **Non-goals:** no protocol field change, no AniBox edit, no model/catalog
  change, no download/release/signing work, and no queue or timing policy
  change.
- **Acceptance:** when an AI OPEN omits `voiceId`, the engine may resolve the
  pack's first/default voice for inference, but `loadedVoiceId()` and the
  diagnostic `voice_ready` event must report that resolved catalog voice ID.
  An explicit voice ID must continue to report itself.
- **Rollback:** revert only the helper, focused test, and Phase 56 docs.

## TDD plan

1. Add a focused test for default and explicit voice resolution and run it RED.
2. Implement the smallest resolution/reporting change.
3. Run the focused test, the full Android unit/lint gate, and `git diff --check`.

## Result

Implemented and verified. The resolved catalog ID is now retained in
`loadedVoiceId()` and used by the `voice_ready` diagnostic. The focused test,
full Android gate, and one post-fix debug x86 sherpa-onnx smoke session passed.
Build outputs were removed after the device check.

See [Phase 56 evidence](../evidence/phase56-default-voice.md).

