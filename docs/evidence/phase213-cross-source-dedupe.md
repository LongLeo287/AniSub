# Phase 213 evidence — softsub/hardsub cross-source dedupe

Date: 2026-12-10 (Asia/Ho_Chi_Minh)

## Change

The common subtitle ingress now keeps one internal identity when OCR hardsub
arrives before an equivalent direct softsub:

- each admitted hardsub dedupe key stores its own `ocr-<position>` identity;
- a matching softsub retains its latest transport ID as `callbackId`, but uses
  the hardsub identity for queue, active and timeline dedupe;
- the guard applies to snapshot and timeline batches, so promotion cannot
  create a second speech job;
- late softsub is suppressed when the old identity is still active/pending even
  if the rolling terminal history has evicted its ID;
- timeline promotion restores the transport callback ID through a bounded
  service-local map; it is cleared with the content timeline;
- map eviction, hardsub blank release and session reset remain bounded and
  remove stale cross-source state.

## TDD and verification

- RED: the initial same-key cross-source test failed because `Outcome` had no
  replacement identity; the A→B→late-softsub-A regression failed with the
  global latest hardsub identity; service guard and timeline callback source
  tests also failed before their corresponding implementation.
- GREEN: focused pipeline/service source tests passed after exact-key mapping,
  live/admitted guard and timeline callback preservation.
- Full Android gate:
  - `:app:testDebugUnitTest`: **PASS**, 493 tests, 0 failures/errors, 0
    skipped.
  - `:app:lintDebug`: **PASS**.
- `git diff --check`: **PASS** (only normal Windows LF/CRLF warnings).
- Independent reviewer: **PASS** after review of exact-key mapping, bounded
  lifecycle, snapshot/timeline dedupe and callback preservation.

## Boundaries

This phase does not claim OCR character accuracy, provider subtitle coverage,
real AniBox source timing, signed-release behavior, physical-device acoustic
timing, or hard-subtitle masking in AniBox's compositor. No APK or model
artifact was built for this phase.
