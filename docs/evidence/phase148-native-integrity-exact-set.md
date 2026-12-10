# Phase 148 evidence — native integrity exact-set gate

Date: 2026-12-06

## Scope

The Android packaging gates now reject every unmanifested regular file in a
selected ABI directory for both sherpa-onnx and GPUI. The selected ABI
directories are registered as Gradle task inputs, so adding a file cannot be
hidden by a stale `UP-TO-DATE` result. Unselected emulator ABI
directories remain available for `-PemulatorAbi` builds and are not rejected by
a normal release selection. Existing required-file, size, SHA-256 and `preBuild`
checks remain unchanged.

Files changed:

- `apps/android/app/build.gradle`
- `tests/integration/native-integrity-source.test.mjs`
- this task evidence and roadmap entry

No AniBox, protocol, version, catalog, signing configuration, native binary,
subtitle, TTS, or UI file was changed.

## TDD receipt

- RED: the new source test failed `2/2` because `verifyNativeLibs` and
  `verifyGpuiNativeLibs` had no exact-set validation.
- GREEN: the focused source test passed `2/2` after the Gradle gates were
  patched.

## Verification

- `node --test tests/integration/native-integrity-source.test.mjs` — PASS,
  `2/2`.
- `npm test` — PASS, `39/39`.
- `npm run check` — PASS, `14` modules.
- `$env:JAVA_HOME='C:\Program Files\Microsoft\jdk-17.0.20.101-hotspot';
  .\gradlew.bat --offline :app:verifyNativeLibs :app:verifyGpuiNativeLibs` —
  PASS, both native integrity tasks executed.
- `$env:JAVA_HOME='C:\Program Files\Microsoft\jdk-17.0.20.101-hotspot';
  $env:ANDROID_HOME='D:\Android\Sdk'; .\gradlew.bat --offline :app:lintDebug`
  — PASS, Android lint completed with the two integrity gates wired through
  `preBuild`.
- `git diff --check` — no Phase 148 whitespace error; one pre-existing
  AniSubService line-ending warning remains.

The first Gradle attempt used the shell's JDK 11 and failed at AGP startup;
the first lint attempt also lacked an SDK environment. Both were rerun with
the repository's available JDK 17 and `D:\Android\Sdk` and passed.

## Artifact hygiene and open gates

No APK was assembled. `apps/android/app/build` is absent after cleanup. The
Gradle problems report generated during the JDK-11 diagnostic was removed; the
small project Gradle cache is retained for offline reproducibility.

Signed APK installation, physical Android TV screenshots, model/voice download,
acoustic timing, provider behavior, and live signed AniBox narration remain
**NOT VERIFIED**. This phase is packaging-integrity evidence only.
