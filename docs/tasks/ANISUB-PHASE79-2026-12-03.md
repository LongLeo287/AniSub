# AniSub Phase 79 — testable progress-sampler lifecycle

## Scope

- **Owner:** AniSub root integration
- **Allowed files:** `apps/android/app/src/main/java/com/anisub/runtime/ModelProgressSampler.java`, its unit test, `AniSubService.java`, `AniSubServiceSourceTest.java`, this packet, `docs/evidence/phase79-progress-sampler.md`, and `docs/roadmap.md`
- **Non-goals:** no AniBox edits; no protocol fields; no model catalog/release change; no permissions; no UI layout change
- **Reason:** Phase 78 bounded admission at the gate, but service lifecycle behavior was source-contract-only. This phase gives the worker/read/post seam behavioral coverage without Android instrumentation.

## Acceptance

1. The sampler admits one read at a time and releases admission only on the matching posted completion.
2. Provider exceptions and worker rejection release the current token without logging payloads.
3. Invalidated generations drop late completion and cannot clear a newer generation's slot.
4. `AniSubService` uses the sampler for `downloadProgress()` and invalidates it when model waiting stops.
5. TDD RED is recorded before implementation; focused/full JVM tests, lint and root checks remain green.

## Rollback

Revert only the sampler, service wiring, tests and evidence listed above. No protocol, AniBox or model-data rollback is involved.

## Result

- RED was observed first: focused compilation failed while the sampler seam was
  absent.
- GREEN passed after implementation and the dispatcher-failure fix: focused
  tests, full Android JVM `273/273`, `lintDebug` with zero issues, root checks
  (`11` modules and `34/34`), and `git diff --check`.
- Independent re-review after the fix was CLEAN with no P0-P3 finding.
- No AniBox, protocol, permission, model catalog or UI-layout change was made.
- Physical/device instrumentation remains NOT VERIFIED.
- Evidence: [Phase 79 progress-sampler evidence](../evidence/phase79-progress-sampler.md).
