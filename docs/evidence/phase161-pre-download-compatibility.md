# Phase 161 evidence — pre-download model compatibility

Date: 2026-12-06  
Scope: AniSub only; no AniBox/protocol changes.

## Problem closed

Before this phase, `VoicePackManager` could download and stage a complete voice
pack before `AiSpeechEngine` or native smoke rejected an Android API, ABI,
provider or provider-API mismatch. That wasted network/storage and could leave
an avoidable failed candidate.

## Implementation

- `VoicePackManager.CompatibilityGate` is evaluated after consent but before
  `busy` admission, network access, stage creation or registry mutation.
- A rejected pack reports `E_INCOMPATIBLE`; an already installed version stays
  `READY` and usable, otherwise the manager stays `ERROR` without a model.
- Runtime exceptions from the gate fail closed.
- `RuntimeHost.packCompatible` uses `ModelCompatibility.selectAbi`,
  `Build.SUPPORTED_ABIS`, the Android API and the pack's provider/provider API.
- Existing post-install smoke and load-time checks remain independent defenses.

## TDD receipt

1. RED: the new public-seam test failed to compile because the compatibility
   constructor did not exist.
2. GREEN: the focused test passed after the minimal gate and composition-root
   wiring were added.

## Verification

- Focused Android JVM test: PASS.
- Full Android JVM: PASS — 53 XML suites, 403 tests, 0 failures/errors.
- `:app:lintDebug`: PASS — 0 lint errors.
- Root `npm test`: PASS — 40/40.
- Root `npm run check`: PASS — 15 modules.
- APK/native build: NOT RUN; this was a Java lifecycle slice and no APK output
  was needed.
- Physical device, signed APK, real model download and live signed AniBox
  narration: NOT VERIFIED.

## Storage hygiene

The Gradle test/lint outputs are temporary verification artifacts and are
removed after this evidence is recorded. No release APK or catalog manifest is
created.
