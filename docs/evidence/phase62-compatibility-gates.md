# Phase 62 compatibility and contract gate evidence

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

## Android compatibility tests

The current AniSub revision passed the required compatibility suites in one
Gradle test invocation:

- `AniBoxClientCompatibilityTest`
- `CallerTrustReleaseGateTest`
- `ContractTest`
- `ProtocolMinor2Test`
- `AniBoxParserCompatTest`

Receipt: `41` tests, `0` failures, `0` errors; Gradle reported BUILD
SUCCESSFUL. This covers parser/capabilities compatibility and the exact
caller-trust policy in JVM tests, but does not replace a signed APK installed
and exercised with a released AniBox build.

## Root contract tests

- `node scripts/check.mjs`: PASS, 11 modules.
- `node scripts/test.mjs`: PASS, `34/34` tests.

## Boundary and cleanup

The AniBox checkout was read-only for this verification. No protocol or
AniBox source was changed. Exact Android build output directories were removed
after the run. Signed-device installation, physical acoustic output, and
publication remain **NOT VERIFIED**.
