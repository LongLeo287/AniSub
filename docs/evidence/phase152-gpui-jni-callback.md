# Phase 152 — GPUI JNI callback safety evidence

Date: 2026-12-06

## Finding

The x86 Android emulator reproduced a real crash in the owner-only GPUI
surface. After Settings launched `android.app.NativeActivity`, WGPU opened the
window and the owner Messenger bridge delivered `CAPABILITIES`; the process
then aborted with an invalid local JNI reference (`0x1`) in
`GetStringUTFChars`.

## TDD loop

- RED: `:app:testDebugUnitTest --tests com.anisub.runtime.GpuiOwnerIntegrationTest`
  failed `1/14` at the new callback string-conversion assertion.
- GREEN: the same focused suite passed `23/23` after the fix.
- Fix: callback string parameters are typed as `jni::sys::jstring` and are
  converted with `JString::from_raw(...).mutf8_chars(env)` on the callback's
  bounded JNI environment. The GPUI singleton formatter is not used for these
  call-frame references.

## Runtime replay

Validation used the existing `AniBox_TV_API34_X86_DEBUG` AVD only; no P650 or
physical device was used.

1. Build the single debug x86 APK after rebuilding the changed GPUI native
   library with the API-26 NDK linker.
2. Install it on `emulator-5554`.
3. Open Settings and activate `Mở giao diện GPUI` through the owner UI route.
4. Confirm `android_main entered`, WGPU `window opened`, and
   `NATIVE_INITIALIZED = true`.
5. Confirm the top resumed activity remained `android.app.NativeActivity` and
   the process remained alive after 10 seconds.

No `JNI DETECTED ERROR`, `Fatal signal`, `SIGABRT` or process-death line was
present in the replay log. The visual result was inspected at
[phase152-gpui-emulator.png](phase152-gpui-emulator.png).

The x86 native integrity entry was changed only in the local validation copy
while packaging the rebuilt library, then the original binary and
`gpui-native-artifacts.json` entry were restored. No release/catalog artifact
was changed.

## Verification

- Rust `cargo fmt -- --check`: PASS.
- Rust cross-target release build for `i686-linux-android`: PASS.
- Rust `cargo clippy --target i686-linux-android --release --lib`: PASS
  (exit 0; existing unsafe-code warnings remain visible).
- Android JVM: `387/387` tests, `51` suites, zero failures/errors: PASS.
- Android `lintDebug`: PASS.
- Root `npm test`: `39/39`: PASS.
- Root `npm run check`: `14` modules: PASS.
- Physical device: NOT VERIFIED.
- Real signed APK/signature gate: NOT VERIFIED.
- Voice/model download: NOT VERIFIED.
- Live signed AniBox narration playback and provider quality/latency: NOT
  VERIFIED.

Generated Gradle output, the temporary Rust target and the emulator APK are
cleaned after this evidence is recorded.
