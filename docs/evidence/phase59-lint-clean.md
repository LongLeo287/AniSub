# Phase 59 manifest lint-clean evidence

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

## Finding and fix

`lintDebug` reported one `RedundantLabel` warning because the GPUI
`android.app.NativeActivity` repeated the application label `AniSub`. The
activity now inherits the same application label; no visible label or activity
identity changed.

## TDD and gates

- Task packet written before the focused test:
  `docs/tasks/ANISUB-PHASE59-2026-12-03.md`.
- RED: `ManifestLintSourceTest` failed while the redundant attribute was
  present.
- GREEN: focused manifest test passed.
- Full Android unit suite: `241` tests, `0` failures, `0` errors, `0` skipped.
- `lintDebug`: BUILD SUCCESSFUL with `0` errors and `0` warnings.
- No APK was rebuilt; no UI layout or GPUI source changed.

## Boundary

No AniBox source, protocol, subtitle scheduling, model/catalog, signing, or
release asset changed. Physical acoustic/P650, signed-device,
compatibility-matrix, and publication gates remain **OPEN**.
