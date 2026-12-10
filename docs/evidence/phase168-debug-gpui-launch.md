# Phase 168 evidence — deterministic debug GPUI launch seam

Date: 2026-12-06

## Result

PASS for the scoped debug harness seam. `DebugHarnessActivity` accepts the
`open-gpui` command only from the debug source set and starts the explicit
local `android.app.NativeActivity` component. The production manifest and
caller-trust path were not changed by this seam.

## TDD receipt

- RED: the focused source test failed because the `open-gpui` command was not
  present.
- GREEN: `DebugHarnessPrivacySourceTest` passed `3/3` after implementation.

## Emulator receipt

The API-34 x86 emulator accepted the command and reached the real owner
`NativeActivity`, making the GPUI action loop reproducible. The first launch
then exposed a separate renderer dispatch panic; that failure was preserved as
RED evidence and fixed in [Phase 169]
(phase169-gpui-dispatch-panic.md), rather than hidden in this phase.

## Boundaries

The harness is debug-only and DUMP-protected. It carries no subtitle, capture,
credential, model or protocol payload. AniBox was not edited.
