# Phase 172 evidence — environment-backed release signing

Date: 2026-12-06

## Result

PASS for the scoped build-system seam. AniSub can now consume owner-provided
release signing values from environment variables without storing credentials
in the repository. Existing ignored `keystore.properties` remains the fallback
only when no signing environment variable is present.

## TDD and review

- RED: the new `releaseSigningSupportsOwnerEnvironmentWithoutEmbeddingSecrets`
  test failed before the Gradle implementation.
- GREEN: focused `GpuiNativeIntegritySourceTest` passed after implementation.
- Independent review found and blocked a real mixed-source issue: partial ENV
  values could have been combined with `keystore.properties`. The implementation
  was corrected so any present ENV requires all four values; fallback is now
  whole-source, never per-field. A second review caught the empty-ENV edge case;
  raw presence is now tracked before trimming, and the reviewer approved the
  final slice.

## Verification

- Partial environment (`ANISUB_RELEASE_STORE_FILE` only) failed Gradle
  evaluation with the non-secret message `Incomplete AniSub release signing
  environment`.
- An explicitly empty signing ENV also failed closed with the same non-secret
  message instead of falling back to a property-file signer.
- A temporary, locally generated test keystore configured through all four ENV
  values produced a release APK; `apksigner` verified one signer with v1 and v2
  both `true`. The test keystore and APK were deleted immediately afterward.
- Full Android JVM suite passed `409/409`, failures `0`, errors `0`, skipped `0`
  across `53` suites.
- `lintDebug` passed.
- Native integrity gates ran during Gradle test/build tasks.
- `git diff --check` passed; no secret, keystore, APK or release manifest was
  added to the repository.

This does not claim that the temporary signer is a production signer. The
production release gate still requires the owner's real AniBox-compatible
certificate and target-device installation/playback evidence. AniBox was not
modified.
