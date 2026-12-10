# AniSub Phase 59 — remove redundant NativeActivity label

## Task packet

- **Allowed files:** `AndroidManifest.xml`, one focused manifest source test,
  and Phase 59 documentation/roadmap.
- **Non-goals:** no activity layout, GPUI code, protocol, runtime scheduling,
  model/catalog, AniBox, signing, or release metadata changes.
- **Acceptance:** the GPUI `NativeActivity` inherits the application label
  `AniSub` without a redundant per-activity label; the existing lint warning is
  removed without changing the visible label.
- **Rollback:** revert only the manifest attribute, focused test, and Phase 59
  documentation.

## TDD plan

1. Add a focused manifest source test and run it RED against the redundant
   attribute.
2. Remove only the redundant attribute.
3. Run the focused test and `lintDebug`, then remove exact build output.

## Result

- RED focused test: failed while the redundant label was present.
- GREEN focused test: passed.
- Full Android unit suite: `241/241`, zero failures/errors/skips.
- `lintDebug`: BUILD SUCCESSFUL with zero errors and zero warnings.
- No APK was rebuilt; no UI layout or GPUI source changed.
