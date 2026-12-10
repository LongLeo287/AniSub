# AniSub Phase 43 — unsigned release packaging

Date: 2026-12-02

## Verification

The current source passed one release packaging run on the configured Android
toolchain:

```text
:app:lintRelease
:app:assembleRelease
BUILD SUCCESSFUL
```

R8 shrinking completed and the release APK was produced as:

```text
apps/android/app/build/outputs/apk/release/app-release-unsigned.apk
```

The Gradle configuration packages the release ARM ABIs
`armeabi-v7a` and `arm64-v8a`, enables v1/v2 signing when an owner-supplied
keystore is configured, and excludes the debug harness from release sources.

## Boundary

No `keystore.properties` or `.jks` key exists in the workspace. The artifact is
therefore intentionally unsigned; signed APK installation, AniBox same-signer
interoperability and publication remain OPEN and require the owner's release
key/authorization. No key was generated, copied or inspected.

The release build directory was removed immediately after verification.
