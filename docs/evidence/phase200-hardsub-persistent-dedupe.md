# Phase 200 evidence — persistent hardsub dedupe

Date: 2026-12-10 (Asia/Ho_Chi_Minh)

## Scope

`SubtitleInputPipeline.hardSub(...)` now keeps one recognized burned-in line
suppressed until a different line or a session/generation reset is observed.
It also rejects an older or equal-media-time OCR callback after a newer line
has been admitted. This prevents long subtitles, paused frames, and out-of-order
ML Kit callbacks from causing repeated or stale narration.

## TDD and review receipt

- RED: the new long-visible-line test failed before implementation because the
  old 1,500 ms window admitted the same line again.
- GREEN: focused `SubtitleInputPipelineTest` passed after the persistent-line
  guard and after correcting the old test expectation that encoded replay after
  1,500 ms.
- Reviewer: independent review found a P2 out-of-order callback gap; a new
  regression test was added and the temporal stale guard was implemented.
- Full Android JVM tests: PASS.
- `:app:lintDebug`: PASS.
- No subtitle text, pixels, credentials, or AniBox source were changed or
  logged.

## Remaining boundary

This slice hardens admission and dedupe. It does not claim OCR character
accuracy or prove end-to-end acoustic timing on a real provider video.

