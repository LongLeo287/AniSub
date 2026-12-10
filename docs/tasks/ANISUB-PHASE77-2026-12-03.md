# AniSub Phase 77 — testable reply-generation gate

## Scope

- **Owner:** AniSub root integration
- **Allowed files:** `apps/android/app/src/main/java/com/anisub/runtime/ConnectionGeneration.java`, its unit test, `AniSubNativeBridge.java`, `GpuiOwnerIntegrationTest.java`, this packet and `docs/roadmap.md`
- **Non-goals:** no AniBox edits; no Messenger wire change; no permissions; no UI layout change
- **Seam:** pure connection-generation gate used by the owner bridge before callback decoding

## Acceptance

1. A new connection generation invalidates all prior generations.
2. The generation gate is bounded and testable without Android instrumentation.
3. `AniSubNativeBridge` uses the gate for connect, disconnect, unbind and reply admission.
4. TDD red is recorded before implementation; focused/full JVM tests, lint and root checks remain green.

## Rollback

Revert only the listed Java seam, bridge wiring, tests and docs. No protocol or AniBox rollback is involved.

## Result

- RED was observed first: the focused test could not compile while
  `ConnectionGeneration` was absent.
- GREEN passed after implementation: focused generation/owner-bridge tests,
  full Android JVM `266/266`, `lintDebug`, root syntax/contract checks
  `11 modules`, root behavior tests `34/34`, and `git diff --check`.
- Independent review found no P0-P3 issue. The generation gate is source/unit
  tested; actual Binder reconnect timing remains a device-level gate.
- No AniBox, protocol, permission, model, or UI-layout change was made.
- Evidence: [Phase 77 generation evidence](../evidence/phase77-generation.md).
