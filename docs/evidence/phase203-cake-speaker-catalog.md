# Phase 203 — Cake speaker catalog gate

Date: 2026-12-10

## Scope

This phase verifies the safe speaker boundary for the existing Cake Piper
candidate. The upstream model card lists five speaker IDs, but the repository's
approved/provenance records admit only `sid0` Ngọc Lan (female, north) and
`sid2` Quang Huy (male, north). The other three IDs remain excluded because
their source-speaker identity, rights, and consent are not established.

## TDD receipt

- RED: the temporary focused contract requiring all five model-card speakers
  failed against the current two-speaker catalog (`VoiceCatalogCandidateTest`,
  one assertion failure).
- GREEN: the retained regression test now asserts exactly the two approved
  speakers and explicitly asserts that `cake-minh-anh`, `cake-thu-ha`, and
  `cake-yen-nhi` are absent.

## Verification

Environment: JDK 17, Android SDK `D:\Android\Sdk`.

- `:app:testDebugUnitTest --tests com.anisub.runtime.voice.VoiceCatalogCandidateTest` — PASS.
- `:app:testDebugUnitTest` — PASS, 465 tests.
- `:app:lintDebug` — PASS.
- Independent review — REQUEST CHANGES was resolved by reverting the
  unapproved speaker expansion and keeping the catalog byte-for-byte unchanged;
  no P0/P1/P2 finding remains in the retained diff.

## Boundaries

This is catalog/runtime selection evidence only. It does not prove acoustic
quality, naturalness, TVB-style acting, automatic character assignment, real
AniBox provider synchronization, or physical-device latency.
