# Phase 61 release preflight evidence

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

## Build and packaging

- `:app:assembleRelease --no-daemon`: BUILD SUCCESSFUL.
- `verifyNativeLibs`: passed for the packaged release ABIs.
- Release APK: `app-release-unsigned.apk`, versionName `0.4.0`, versionCode `5`.
- Packaged native ABI directories: `armeabi-v7a`, `arm64-v8a` only.
- GPUI native library is present in the release APK.
- Debug harness class is absent from the release APK.
- Unsigned APK SHA-256:
  `7D5ADF2FDCF14CFA00667A23E2EBCF0A705C62FEAB02A0102C288AD4CD5EF771`.

## Signing gate

The release preflight is **NOT VERIFIED**, not a release PASS:

- `apps/android/keystore.properties`: absent.
- Local `.jks` count under `apps/android`: `0`.
- `apksigner verify --verbose`: `DOES NOT VERIFY`,
  `ERROR: Missing META-INF/MANIFEST.MF`.

The Gradle configuration intentionally leaves release unsigned when the owner
keystore is absent. No signing key was generated, guessed, or copied, and no
release was installed or published.

## Cleanup and boundary

The exact Android build output directories were removed after inspection. The
signed-device AniBox compatibility and publication gates remain **OPEN** until
the owner supplies/authorizes the release signing configuration and the real
signed APK is installed and exercised.
