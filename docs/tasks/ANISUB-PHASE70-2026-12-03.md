# AniSub Phase 70 — GPUI TV render plan and visual slice

## Scope

Implement the first GPUI Android visual slice from the already-tested Rust UI
state/focus seam. The renderer must expose bounded phase/status/cue/action data,
show the focused action clearly, and keep the bridge as the only runtime input.

## Allowed files

- `apps/gpui-android/src/lib.rs`
- `apps/gpui-android/tests/render_plan.rs`
- `docs/roadmap.md`
- this task packet
- generated validation evidence under `docs/evidence/` only when a real emulator
  screenshot is available

## Non-goals

- no AniBox edits, player binding, protocol changes, or release/catalog changes;
- no model download, OCR/ASR/TTS behavior changes;
- no weakening of NativeActivity export or caller-trust boundaries;
- no claim of device/accessibility readiness without a real screenshot and logs.

## Acceptance

- TDD RED is recorded before the render-plan implementation;
- render planning is pure, bounded, phase-aware, and contains no credentials or
  unbounded subtitle/error data;
- the Android GPUI renderer uses the plan and renders a visible focus affordance;
- Rust format, test and clippy gates pass; root syntax/contract checks pass;
- Gradle/native build and screenshot are reported separately as PASS or NOT
  VERIFIED, with temporary build output removed after validation.

## Rollback

Revert only the Phase 70 render-plan, renderer, test, packet, roadmap and
optional screenshot hunks. Preserve Phase 66–69 state, focus and model gates.

## TDD RED

Recorded twice before implementation:

- `cargo test --manifest-path apps/gpui-android/Cargo.toml --locked --test
  render_plan` failed because `RenderPlan` did not exist;
- the placeholder test then failed because `RenderPlan::cue_label` did not
  exist.

## Evidence

- TDD GREEN: `render_plan` passed 6/6, including bounded title/status/cue,
  readable placeholder, phase-safe action, long-cue ellipsis and a long
  Vietnamese UTF-8 cue without a panic.
- Rust UI passed 20/20; GPUI Android passed 9/9 (1 unit, 2 bridge, 6 render
  plan); `cargo fmt --check` and clippy `-D warnings` passed for both crates.
- Android target check passed for `x86_64-linux-android`. Native release build
  passed once for x86/API26 and copied only the x86 libraries. The deliberate
  x86/API23 attempt was NOT VERIFIED because NDK 27.2 lacks `libnativewindow`
  at that API; no source workaround was added.
- Gradle `assembleDebug -PemulatorAbi=x86`, `testDebugUnitTest` and `lintDebug`
  passed with JDK17. The APK was installed on `AniBox_TV_API34_X86_DEBUG` and
  GPUI was opened through the in-app Settings route, preserving the
  non-exported NativeActivity boundary.
- Visual self-check passed with [GPUI screenshot](../evidence/phase70-gpui-final.png):
  readable subtitle placeholder, visible focus affordance, no clipped action
  card. This is emulator evidence, not physical-TV or acoustic evidence.
- Root `node scripts/check.mjs` passed 11 modules; `node scripts/test.mjs`
  passed 34/34; `git diff --check` passed.
- Independent review initially found static focus, long-cue layout risk,
  pre-copy bounds and a UTF-8 panic. These were fixed with
  `FocusHandle`/`Focusable`, a fixed 180px clipped cue region, focus-aware
  action coloring, a 240-code-point cue projection with Unicode-safe ellipsis,
  and bounded title/status projection. Final re-review is recorded below.
- No AniBox files, protocol files, catalog or release metadata were changed.

## Remaining gates

This phase does not claim action dispatch to the Android service, live AniBox
playback, OCR/ASR/translation/TTS synchronization, physical TV, signed APK,
release compatibility matrix or publication readiness. Those remain open for
the next packets.

## Independent review

Final re-review: PASS for code with no P0-P2 findings. The last P3 finding was
documentation-only (the render-test count) and is fixed here and in the
roadmap; no review-lane code changes were made.

