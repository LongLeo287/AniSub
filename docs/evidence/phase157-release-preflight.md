# AniSub Phase 157 — Release packaging and signer fail-closed preflight

Date: 2026-12-06  
Scope: AniSub Android release packaging; no AniBox or release publication was
changed.

## Result

The current source produces a valid unsigned ARM release package, while the
release signer/manifest gate correctly refuses it. This is a PASS for
reproducible packaging and a deliberate NOT VERIFIED for release signing.

## Evidence

- `:app:assembleRelease --offline --no-daemon`: PASS.
- Native GPUI and sherpa integrity tasks ran before packaging: PASS.
- R8 shrinking, release resource processing and APK packaging: PASS.
- APK identity from `aapt2`: `com.anisub.runtime`, `versionCode=5`,
  `versionName=0.4.0`, target SDK 34, ARM ABIs `arm64-v8a` and
  `armeabi-v7a`.
- Temporary APK size: 40,018,324 bytes.
- `apksigner verify --verbose --print-certs`: expected FAIL, because the APK
  is unsigned (`Missing META-INF/MANIFEST.MF`).
- `make-release-manifest.mjs`: expected FAIL at the same signer gate; no
  `anisub.json` was produced.
- Workspace inspection found no `keystore.properties`, `.jks`, `.keystore`, or
  `.p12` signing material. No key was generated or copied.

## Gate interpretation

The source is ready for owner signing, but a signed release cannot be claimed
without the owner-provided AniBox release key and the required v1 + v2 signer
verification. This phase does not authorize signing, publication, catalog
changes, or AniBox edits.

The temporary Gradle output and APK were removed after capture. Physical-device
installation, model/voice download, and live signed AniBox narration remain
NOT VERIFIED.
