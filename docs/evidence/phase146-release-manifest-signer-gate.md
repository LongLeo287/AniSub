# Phase 146 — release manifest signer gate

Date: 2026-12-06  
Scope: release-manifest validation; no signing key or publication

## TDD evidence

- RED: `release-manifest-source.test.mjs` failed because the tool requested
  `--print-certs` without verbose v1/v2 scheme validation.
- GREEN: the focused test passed `1/1` after the guard was added.

## Change

`apps/android/tools/make-release-manifest.mjs` now invokes
`apksigner verify --verbose --print-certs` and requires both:

- `Verified using v1 scheme ...: true`
- `Verified using v2 scheme ...: true`

It still requires exactly one signer and the `com.anisub.runtime` package.

## Verification

- Negative smoke with `native-artifacts.json` as a non-APK exited `1` from
  `apksigner` and did not create `apps/android/anisub.json`.
- `npm test`: `37/37` passed.
- `npm run check`: `13` modules checked.
- No AniBox/protocol/catalog/version/signing/publication change was made.
