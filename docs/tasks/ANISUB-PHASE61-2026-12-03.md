# AniSub Phase 61 — release packaging preflight

## Scope

Run one release packaging preflight to verify R8, native ABI selection, debug
source exclusion, and signing readiness. Do not generate keys, sign, install,
publish, or modify AniBox.

## Result

- Release packaging: PASS.
- Native verification and release ABI inventory: PASS.
- Debug harness exclusion: PASS.
- Signing: NOT VERIFIED because `keystore.properties` and a local `.jks` are
  absent; `apksigner` rejected the unsigned artifact.
- APK/build outputs removed after inspection.

See [Phase 61 evidence](../evidence/phase61-release-preflight.md).
