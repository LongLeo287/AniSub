# Phase 128 release packaging evidence

Date: 2026-12-06 (Asia/Ho_Chi_Minh)

## Controlled build

- Command: `apps/android/gradlew.bat :app:assembleRelease --no-daemon --offline --console=plain`
- Result: **PASS**; one run, `47 actionable tasks`, `BUILD SUCCESSFUL`.
- APK inspected: `app-release-unsigned.apk`.
- Size: `40,002,256` bytes.
- SHA-256: `4695b7ddb55267f02fc7cf9299e41a906e573cecea268e432a67dd0471f0d4f5`.
- Package metadata: `com.anisub.runtime`, versionName `0.4.0`, versionCode `5`, minSdk `23`, targetSdk `34`.

## APK contents

- Release ABIs: `arm64-v8a`, `armeabi-v7a`.
- Both ABIs contain `libanisub_gpui.so` and `libgpui_mobile.so`.
- `com.anisub.runtime.DebugHarnessActivity` is absent from the release APK.
- `aapt2 dump badging` exited `0`.

## Signing gate

- `apksigner verify --verbose` returned exit `1` with `DOES NOT VERIFY` /
  `Missing META-INF/MANIFEST.MF`.
- This is the expected result for the unsigned preflight artifact.
- No signing key was generated or copied; this is **NOT VERIFIED**, not a release
  PASS.

## Cleanup

- `:app:clean --no-daemon --offline` passed.
- `apps/android/app/build` is absent after cleanup.
- Disk free on `D:` remained `125.49 GB` at the final check.

## Remaining release gates

Owner-provided AniBox signing, installation on a real device, voice/model
download and real AniBox narration playback remain **NOT VERIFIED**. This phase
does not claim physical audio synchronization or publication readiness.
