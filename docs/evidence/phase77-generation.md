# AniSub Phase 77 — reply-generation evidence

Date: 2026-12-03

## Scope

This slice makes the owner bridge's binder-reply generation explicit and
unit-testable. A new connection advances the generation; disconnect and unbind
invalidate the previous generation; replies are admitted only when their
generation is current. This is local lifecycle protection only: no Messenger
wire field, AniBox code, protocol version, permission, or UI layout changed.

## TDD evidence

- RED: the focused Gradle test failed before implementation because
  `ConnectionGeneration` did not exist (`cannot find symbol`, four compile
  errors).
- GREEN: the pure Java generation tests and owner-bridge source contract passed
  after the seam was implemented and wired through connect, disconnect, unbind,
  and reply admission.

## Verification

- Focused generation/owner-bridge JVM tests: PASS.
- Full Android `testDebugUnitTest`: PASS, 266 tests, 0 failures, 0 errors.
- Android `lintDebug`: PASS, clean lint report.
- Root `node scripts/check.mjs`: PASS, 11 modules.
- Root `node scripts/test.mjs`: PASS, 34/34.
- `git diff --check`: PASS.

## Review boundary

The generation gate is bounded to one monotonic `long` and has no unbounded
collection or payload retention. The independent review found no P0–P3 issue.
The test seam proves generation admission without Android instrumentation;
real Binder reconnect timing remains a device-level verification item.

No screenshot was required for this slice because it changes no visual layout;
the existing GPUI visual evidence remains applicable. Signed release, physical
TV, real AniBox playback, acoustic synchronization, and publication gates remain
NOT VERIFIED.
