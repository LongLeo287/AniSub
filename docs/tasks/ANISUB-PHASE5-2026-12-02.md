# AniSub Phase 5 — Android build and native integrity

Date: 2026-12-02  
Scope: restore a local Android toolchain, verify the pinned sherpa-onnx payload, build the
runtime and the isolated contract client, and record device-evidence limits.

## Completed

- Installed a local Android SDK under `D:/LongLeo/AndroidSdk` using the official command-line
  tools archive. `platforms;android-36`, Build Tools `35.0.0` and platform-tools are present.
- Ran `apps/android/tools/fetch-native.ps1`. The sherpa-onnx `1.13.8` archive and every declared
  native library passed the repository's pinned size/SHA-256 checks and were installed into the
  Git-ignored `apps/android/native/jniLibs` directory.
- Fixed the Windows JVM test-path failure in `ModelStore`: the JDK exposed the temp root through
  an 8.3 path, so an otherwise safe root was rejected by an absolute-vs-canonical spelling check.
  The store now canonicalizes only the parent alias, rejects a redirected root (including a
  junction when NIO real-path inspection is available), and keeps child containment/model
  redirected-path checks enforced. `RuntimeHost` rejects a redirected `files/voices` root too.
- Bound Binder death callbacks to the registered peer binder and generation, so a delayed death
  callback from an old client cannot disconnect a newer HELLO session.
- Removed an unreachable `RemoteException` arm from the service's JSON parsing catch so Android
  Java compilation succeeds.

## Verification

| Check | Result |
|---|---|
| `gradle -p apps/android testDebugUnitTest --no-daemon` | **PASS — 182 tests** |
| `gradle :app:assembleDebug --no-daemon` | **PASS — arm64-v8a + armeabi-v7a** |
| `gradle :app:assembleDebug -PemulatorAbi=x86 --no-daemon` | **PASS — emulator-only x86 variant** |
| `gradle -p apps/android/contract-client :app:assembleDebug --no-daemon` | **PASS — test-only client** |
| `gradle :app:lintDebug --no-daemon` | **PASS — 0 issues after warning cleanup** |
| `gradle :app:assembleRelease --no-daemon` | **PASS — unsigned release artifact** |
| APK badging/native inspection | **PASS — expected package and native ABI set** |
| APK native payload inventory | **PASS — sherpa JNI plus ML Kit/ONNX dependencies; voice packs remain runtime-managed** |
| emulator/device interoperability | **NOT VERIFIED** |

The contract client is packaged separately as `com.anibox.tv.debug`; it is not a release artifact
and must use the same signer as AniBox in a real integration run.

## Remaining gates

- No usable isolated AVD or online device was available. `adb devices` showed only an existing
  `emulator-5554` in `offline` state; it was not touched. The current SDK installation has no
  emulator binary or configured AVD.
- The Android-TV ML Kit Translation provider/legal decision remains **BLOCKED** for production;
  build success does not resolve that policy gate.
- Release signing and real AniBox interoperability still require an explicit signed-release/device
  pass. The local lint and unsigned release build gates are now complete.

