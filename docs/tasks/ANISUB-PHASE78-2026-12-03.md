# AniSub Phase 78 — bounded model-progress sampling

## Scope

- **Owner:** AniSub root integration
- **Allowed files:** `apps/android/app/src/main/java/com/anisub/runtime/ModelProgressGate.java`, its unit test, `AniSubService.java`, `AniSubServiceSourceTest.java`, this packet, `docs/evidence/phase78-progress-gate.md`, and `docs/roadmap.md`
- **Non-goals:** no AniBox edits; no protocol fields; no model catalog/release change; no permissions; no UI layout change
- **Problem:** the service samples model-download progress from a single-thread executor whose default work queue is unbounded. A slow `downloadProgress()` can accumulate periodic samples.

## Acceptance

1. At most one model-progress sample is admitted at a time.
2. A stopped/invalidated model generation rejects late sample completion and does not clear a newer generation's in-flight slot.
3. `AniSubService` uses the gate around `downloadProgress()` and invalidates it when model waiting stops.
4. TDD RED is recorded before implementation; focused/full JVM tests, lint and root checks remain green.
5. No subtitle text, raw model data or credentials are logged.

## Rollback

Revert only the gate, service wiring, tests and evidence listed above. No protocol, AniBox or model-data rollback is involved.

## Result

- RED was observed first: the focused test failed to compile while
  `ModelProgressGate` was absent.
- GREEN passed after implementation: focused tests, full Android JVM `269/269`,
  `lintDebug` with zero issues, root checks (`11` modules and `34/34`), and
  `git diff --check`.
- Independent review found no P0-P2 issue. The pure gate is behavior-tested;
  service `onDestroy`/executor-rejection timing remains NOT VERIFIED because no
  Android instrumentation run was performed.
- No AniBox, protocol, permission, model catalog or UI-layout change was made.
- Evidence: [Phase 78 progress-gate evidence](../evidence/phase78-progress-gate.md).
