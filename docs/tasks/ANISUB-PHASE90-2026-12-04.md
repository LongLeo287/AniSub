# AniSub Phase 90 — explicit GPUI model-missing state

## Objective

Close the GPUI C1 state-model gap where an absent default AI voice pack can be
projected as generic `CONNECTING` or `READY`. The owner UI must expose a bounded
model-missing state without exposing raw capability JSON or changing AniBox's
major-1 contract.

## Scope / allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/NativeServiceEventDecoder.java`
- `apps/android/app/src/test/java/com/anisub/runtime/NativeServiceEventDecoderTest.java`
- `apps/android/gpui-native-artifacts.json` (updated only to receipt the rebuilt
  x86 GPUI payload required for the UI smoke)
- `ui/src/lib.rs`
- `ui/tests/runtime_state.rs`
- `ui/tests/screen_model.rs`
- `ui/tests/focus_graph.rs`
- `apps/gpui-android/src/lib.rs`
- `apps/gpui-android/tests/render_plan.rs`
- this task packet, its evidence, and the roadmap entry

## Non-goals

- no AniBox source, protocol schema, external event shape, settings download
  command or caller trust change;
- no automatic download and no silent fallback from missing AI voice to system
  TTS;
- no OCR/ASR/capture or hard-subtitle masking;
- no release/signing/catalog change.

## Design

The owner-only Java decoder projects a missing legacy `voicePack` state to the
bounded code `MODEL_MISSING`; raw capability content never crosses JNI. Rust
adds `UiPhase::ModelMissing`, clears stale cue/progress data on entry, and
renders a concise Vietnamese explanation. The state has no command action until
the owner UI has a real consent/download command path, so the focus graph stays
fail-closed rather than showing a dead button.

The live Android capability shape also emits `voicePack.state=ERROR` when the
private store has no status object while its canonical `voices.vi.state` is
`MISSING`. A follow-up RED test covered that shape; the decoder now accepts only
that bounded `voices.vi` missing signal, preserving generic errors as errors.

## Acceptance

- RED is recorded before the new decoder/state/render seams exist;
- missing voice pack maps to `MODEL_MISSING`, while error/downloading/ready
  precedence remains unchanged;
- Rust state and render plan expose bounded model-missing copy and no stale cue;
- D-pad focus graph has no misleading action for the read-only model-missing
  state;
- Java tests, Rust tests/fmt/clippy, Android lint/full tests and root checks
  pass;
- because visible GPUI copy changes, build the UI APK once and capture/inspect
  one emulator screenshot; remove generated build directories afterward.

## Rollback

Revert only the Phase 90 decoder/UI/test/docs hunks. No persisted data or wire
migration is involved.
