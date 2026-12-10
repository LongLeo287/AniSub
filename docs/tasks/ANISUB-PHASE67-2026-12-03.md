# AniSub Phase 67 — explicit model compatibility gate

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

## Task packet

### Goal

Make model compatibility a fail-closed, pure Java decision at the model seam.
The catalog and store already persist Android API, ABI, provider and provider
API ranges, but the native loader must not infer compatibility from metadata or
silently attempt an unsupported model.

### Allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/models/ModelCompatibility.java`
- `apps/android/app/src/test/java/com/anisub/runtime/models/ModelCompatibilityTest.java`
- this task packet and matching roadmap/evidence

### Non-goals

- No catalog URL, model bytes, manifest schema, AniBox, protocol, JNI or native
  engine changes.
- No automatic downgrade, publication, APK build or release metadata change.
- No device claim; this packet tests only deterministic compatibility decisions.

### Public seam

`ModelCompatibility.check(ModelManifest, androidApi, abi, providerId,
providerApi)` returns a bounded result with a stable reason. It must never
return compatible for a missing manifest, runtime ABI/provider identity or an
out-of-range value. An empty ABI list means the manifest declares no ABI
restriction; a non-empty list is an allowlist.

### Acceptance

- TDD RED is recorded before implementation.
- Exact Android API range, ABI allowlist, provider identity and provider API
  range are accepted.
- Each mismatch is rejected with a distinct stable reason.
- Missing runtime inputs and null manifest fail closed without throwing.
- Portable manifests with an empty ABI declaration remain compatible when all
  other checks pass.
- Android JVM tests, lint and root syntax/contract tests pass.

### Rollback

Remove only the Phase 67 compatibility class, test, packet and roadmap/evidence
hunks. Preserve the existing model store, catalog, engine and all prior phases.

## Evidence

- TDD RED: the targeted Gradle test first failed at
  `compileDebugUnitTestJavaWithJavac` because `ModelCompatibility` did not yet
  exist. An earlier attempt also exposed the machine's JDK 11 default; the
  gate was rerun with the installed JDK 17 and Android SDK without changing
  repository configuration.
- TDD GREEN: the targeted `ModelCompatibilityTest` passed after implementation;
  the final full `:app:testDebugUnitTest` run reported 249 tests, zero failures
  and zero errors.
- `:app:lintDebug` passed with zero reported issues.
- Independent source review: PASS with no P0-P3 findings. The review checked
  inclusive ranges, both provider API bounds, null/empty inputs, ABI portability
  and the bounded enum-only result.
- The implementation is a pure decision seam; it does not load native code,
  download models, alter catalog/protocol data or edit AniBox. No device,
  signed APK, native smoke, acoustic, rollback-on-hardware or publication gate
  is claimed by this phase.
- Gradle validation generated build output only under the exact Android build
  directories; those directories are removed after evidence capture.
