# AniSub Phase 68 — enforce model compatibility before native load

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

## Task packet

### Goal

Apply the Phase 67 compatibility decision at the AI voice loading seam. A
verified lease may be acquired for integrity checking, but an incompatible
manifest must be rejected before `EspeakData` or `SherpaSynthesizer` receives
the model directory. ABI selection must account for Android's ordered list of
supported ABIs, including an explicit portable-model declaration.

### Allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/models/ModelCompatibility.java`
- `apps/android/app/src/main/java/com/anisub/runtime/ai/AiSpeechEngine.java`
- `apps/android/app/src/test/java/com/anisub/runtime/models/ModelCompatibilityTest.java`
- `apps/android/app/src/test/java/com/anisub/runtime/ai/AiSpeechEngineSourceTest.java`
- this task packet and matching roadmap/evidence

### Non-goals

- No model catalog/bytes, JNI/native implementation, protocol, AniBox, release
  metadata or automatic downgrade changes.
- No claim that a physical device or native smoke test has passed.
- No UI/GPUI changes.

### Acceptance

- TDD RED is recorded before implementation.
- Runtime selection chooses a supported ABI deterministically and fails closed
  when no ABI matches.
- `AiSpeechEngine` checks manifest compatibility after lease verification but
  before `EspeakData.prepare` and `SherpaSynthesizer` construction.
- Incompatible models are mapped to the existing bounded
  `MODEL_INCOMPATIBLE` load failure and the lease is released through the
  existing cleanup path.
- Android JVM tests, lint and root syntax/contract tests pass.

### Rollback

Revert only the Phase 68 compatibility wiring, tests, packet and roadmap/evidence
hunks. Preserve the Phase 67 pure gate and all prior runtime/model work.

## Evidence

- TDD RED: the ABI-selection tests first failed because `selectAbi` did not
  exist. After wiring, the new source guard was intentionally run against the
  existing catch mapping and failed because `MODEL_INCOMPATIBLE` was being
  collapsed into `PROVIDER_FAILED`.
- TDD GREEN: targeted compatibility/engine tests passed after adding ordered
  ABI selection, the pre-native gate and exact error-code mapping. The final
  full `:app:testDebugUnitTest` run reported 251 tests, zero failures and zero
  errors.
- `:app:lintDebug` passed with zero reported issues.
- Independent source review: PASS with no P0-P3 findings. The reviewer
  confirmed the gate precedes `EspeakData.prepare` and `SherpaSynthesizer`, ABI
  fallback is deterministic, and incompatible leases go through the existing
  release cleanup path.
- The phase changes only the AniSub model/engine seam. No model bytes,
  catalog, JNI/native implementation, protocol, AniBox, UI, device, signed APK,
  acoustic or publication gate is claimed.
- Gradle validation output is temporary and is removed from the exact Android
  build directories after evidence capture.
