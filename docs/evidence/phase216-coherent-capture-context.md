# Phase 216 evidence — coherent hardsub capture context

Date: 2026-12-10 (Asia/Ho_Chi_Minh)

## Change

The hardsub projection path now uses one immutable service-published context:

- `AniSubService` publishes session, revision, position, monotonic anchor,
  speed and playing state through a `volatile` `FrameContext`;
- `MediaProjectionSubtitleProducer` reads that snapshot and derives each
  frame's media position from elapsed monotonic time, so uninterrupted playback
  does not freeze OCR at the last Binder message's timestamp;
- the projection thread no longer calls `SubtitleInputPipeline.reset()`;
  service-side revision/session transitions remain the sole reset owner;
- stale callbacks continue to fail the current generation/capture/session
  admission gates, while start publishes context before capture begins.

## TDD and verification

- RED: source guards failed before immutable context ownership existed; the
  context advancement test failed to compile before anchor/speed support.
- GREEN: focused source and context advancement tests passed after the fix.
- Full Android gate:
  - `:app:testDebugUnitTest`: **PASS**, 499 tests, 0 failures/errors, 0
    skipped.
  - `:app:lintDebug`: **PASS**.
- `git diff --check`: **PASS** (only normal Windows LF/CRLF warnings).
- Independent reviewer: **PASS**, no P1/P2 findings after checking context
  coherence, continuous playback advancement, reset ownership and stale
  callback rejection.

## Boundaries

This phase does not claim OCR character accuracy, real AniBox provider timing,
signed-release behavior, physical-device acoustic timing, or hard-subtitle
masking in AniBox's compositor. No APK or model artifact was built for this
phase.
