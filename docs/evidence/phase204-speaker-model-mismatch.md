# Phase 204 — speaker/model mismatch classification

Date: 2026-12-10

## Scope

The local voice catalog selects a numeric speaker ID, while the ONNX model
reports its actual speaker capacity only when sherpa-onnx is loaded. Before this
phase, a `MODEL_SPEAKER_MISMATCH` from `SherpaSynthesizer.setSpeaker` fell
through to generic `PROVIDER_FAILED`. The engine now reports the stable
`MODEL_INCOMPATIBLE` code.

## TDD receipt

- RED: the focused test failed at compilation because
  `AiSpeechEngine.classifyLoadFailure` did not exist.
- GREEN: the classifier test passes for a direct mismatch, a 24-level wrapped
  mismatch, and a cyclic cause chain.

## Verification

Environment: JDK 17, Android SDK `D:\Android\Sdk`.

- `:app:testDebugUnitTest --tests com.anisub.runtime.ai.AiSpeechEngineSourceTest` — PASS.
- `:app:testDebugUnitTest` — PASS, 466 tests, 0 failures/errors.
- `:app:lintDebug` — PASS.
- Independent static review — PASS, no P0/P1/P2 finding.

## Boundaries

This proves error classification and bounded cleanup behavior only. It does not
prove that a particular downloaded model has good Vietnamese pronunciation,
real-time factor, acoustic quality, or correct synchronization with a real
AniBox/provider playback.
