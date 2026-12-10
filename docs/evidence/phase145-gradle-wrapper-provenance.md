# Phase 145 — Gradle wrapper provenance

Date: 2026-12-06  
Scope: build-tool integrity only; no product source or APK output

## TDD evidence

- RED: `node --test tests/integration/build-provenance.test.mjs` failed the
  distribution pin assertion because `distributionSha256Sum` was absent; the
  checked-in wrapper JAR assertion already passed.
- GREEN: after adding the official Gradle 8.11.1 binary hash, the focused test
  passed `2/2`.

## Verification

- `npm test`: `36/36` passed (the two new provenance tests are included).
- `npm run check`: `12` modules checked.
- `apps/android/gradlew.bat --offline --version`: Gradle `8.11.1`, JDK 17.
- Wrapper JAR SHA-256 matches the published checksum.
- The binary distribution URL is pinned with
  `distributionSha256Sum=f397b287023acdba1e9f6fc5ea72d22dd63669d59ed4a289a29b1a76eee151c6`.

The expected checksums come from Gradle's official [release checksum
reference](https://gradle.org/release-checksums/). No dependency version,
AniBox file, protocol field, catalog asset, signing configuration or APK was
changed.
