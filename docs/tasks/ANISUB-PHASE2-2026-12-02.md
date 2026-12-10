# ANISUB-PHASE2-2026-12-02

Date: 2026-12-02  
Baseline: current Phase 1 working tree; no commit or release  
Phase: 2 — contract and caller-trust hardening

## Objective

Keep the Android Messenger major-1 boundary fail-closed in every build variant. Remove any
service-level debug shortcut that bypasses the same package/signer rule, then preserve the existing
release-gate inventory and record what cannot run without the Android SDK.

## Allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/AniSubService.java`
- `apps/android/app/src/main/java/com/anisub/runtime/CallerPolicy.java`
- `apps/android/app/src/debug/java/com/anisub/runtime/DebugHarnessActivity.java`
- `apps/android/app/src/test/java/com/anisub/runtime/CallerTrustReleaseGateTest.java`
- `apps/android/app/src/test/java/com/anisub/runtime/ContractTest.java`
- `apps/android/contract-client/`
- `docs/audits/2026-12-02-repository-audit.md`
- `docs/file-map.md`
- `docs/roadmap.md`
- this task packet

## Non-goals

- no AniBox source, settings, signer, build or release changes;
- no protocol major/minor change or field reinterpretation;
- no provider/model/translation changes;
- no debug harness production behavior or user flow changes; only route its test session through the
  separate contract client;
- no APK signing, publishing or device acceptance claim.

## Acceptance

- every service message, including debug builds, reaches `CallerPolicy.trusted` before Bundle decode;
- debug package allowance remains limited to `com.anibox.tv.debug` plus same signer and only in debug
  builds; release remains exact `com.anibox.tv`;
- the debug harness launches the separate `contract-client` for Messenger sessions; it does not
  rely on an in-process UID bypass;
- existing caller-trust and contract tests remain present and unchanged in intent;
- Node/legacy gates stay green; Android Gradle gate is run only if SDK is available and otherwise
  records the exact blocker;
- no AniBox path is changed and `git diff --check` passes.

## Rollback

Revert only the files listed above to the Phase 1 working tree. Do not remove generated build
outputs or alter release metadata.

## Verification performed in this environment

- Node syntax/check and 34 Node tests: PASS.
- Legacy Java admission gate: PASS, 4,296 checks.
- Pure `CallerPolicy` release/debug trust smoke: PASS.
- `CallerTrustReleaseGateTest`: PASS, 9/9 direct JUnit tests using cached JUnit 4.13.2.
- Static service ordering check: PASS; trust precedes `message.getData()`.
- Contract-client source scaffold: present; Android APK build/install/interoperability: NOT VERIFIED
  because no Android SDK/device is available.
- Android Gradle/JUnit/lint/device interoperability: NOT VERIFIED because no Android SDK is
  available; the blocker is recorded in the Phase 1 audit.
