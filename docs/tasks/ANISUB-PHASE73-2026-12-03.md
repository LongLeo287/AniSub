# AniSub Phase 73 — GPUI state messages

## Task packet

### Scope

Give the Rust `RenderPlan` an explicit bounded body message for connection,
consent, download, ready/paused, narrating-empty and error states. Keep active
subtitle text separate and never forward raw service payloads into a fallback
message.

### Allowed files

- `apps/gpui-android/src/lib.rs`
- `apps/gpui-android/tests/render_plan.rs`
- `docs/roadmap.md`
- `docs/evidence/phase73-gpui-final.png`

### Non-goals

- No AniBox changes, protocol changes, Android Messenger changes or service commands.
- No model, TTS, translation or subtitle timing changes.
- No raw error text, subtitle content or credentials in logs.
- No release, signing, catalog or `anisub.json` changes.

### Acceptance criteria

1. RenderPlan exposes a bounded message for every non-narrating UI phase.
2. A real active cue remains the body message during narration and stays bounded.
3. Consent labels are bounded and only shown in the consent phase.
4. Existing focus/action safety and placeholder behavior remain green.
5. Rust tests, format and clippy pass; Android UI packaging and one screenshot
   self-check pass, with temporary build directories removed afterwards.

### Rollback

Revert only the Phase 73 changes in the two GPUI source/test files and this
packet/roadmap entry. Phase 70–72 bridge and scheduler behavior remains intact.

## TDD evidence

### RED

The new render tests failed before implementation because `RenderPlan` had no
`body_label()` seam. This covered the missing state-specific message contract,
consent bounds and narration-body precedence.

### GREEN

`RenderPlan` now keeps active cue text separate and projects a bounded,
phase-specific body message for disconnected, connecting, consent, downloading,
ready, paused, narrating-empty and error states. A stale cue is ignored outside
the narrating phase, and blank/whitespace consent labels use a safe fallback.
Consent text is capped at the existing 80-character status limit; the GPUI
renderer uses only this projection. The focused render suite passed `11/11`.

## Verification

- Rust UI suite: PASS `23/23`.
- GPUI Android tests: PASS `18/18` (1 unit, 6 bridge, 11 render-plan).
- `cargo fmt --check` for UI and GPUI: PASS.
- `cargo clippy --locked --all-targets/--tests -- -D warnings`: PASS for both crates.
- Native x86/API26 GPUI build: PASS with `cargo ndk`.
- Android x86 debug packaging: PASS (`:app:assembleDebug -PemulatorAbi=x86`).
- Emulator screenshot self-check: PASS at `docs/evidence/phase73-gpui-final.png`;
  body rendered as `Đang chờ AniBox kết nối…` and remained readable.
- NativeActivity direct shell launch was denied by Android because it is not exported;
  Settings-owned launch succeeded, confirming the intended boundary.
- No AniBox/protocol/service/model/release files changed.
- Physical TV, real AniBox narration, acoustic timing, signed release and compatibility
  publication gates remain NOT VERIFIED.
