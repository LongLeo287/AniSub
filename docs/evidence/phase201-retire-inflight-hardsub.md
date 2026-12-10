# Phase 201 evidence — retire in-flight hardsub callbacks

Date: 2026-12-10 (Asia/Ho_Chi_Minh)

## Scope

The MediaProjection OCR callback now passes through an atomic coordinator gate
before delivery. A stopped capture cannot deliver an in-flight cue; accepted
listener callbacks run outside the coordinator monitor so a synchronous stop
cannot deadlock shutdown; the captured bitmap is recycled in `finally` even if
the listener throws.

## TDD and review receipt

- RED: focused coordinator tests failed to compile before
  `finishOcrAndAccept()` existed.
- GREEN: focused coordinator tests passed after the gate was implemented.
- Independent review first found a monitor lock inversion and missing cleanup;
  both were fixed, then the reviewer confirmed P1/P2 resolved.
- Full Android JVM tests: PASS.
- `:app:lintDebug`: PASS.
- No AniBox source, wire contract, subtitle text, or capture pixels were
  changed or logged.

## Remaining boundary

This closes the hardsub capture lifecycle race. It does not claim OCR character
accuracy or real-provider acoustic timing.

