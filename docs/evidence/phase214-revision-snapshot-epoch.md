# Phase 214 evidence — revision-changing snapshot epoch

Date: 2026-12-10 (Asia/Ho_Chi_Minh)

## Change

When a full `CUES` snapshot changes revision inside the same session, AniSub
now starts a fresh input epoch before admitting the snapshot:

- active and queued speech from the previous revision is cancelled/retired;
- old timeline entries and aliased timeline callback identities are cleared;
- `CueIntake` and `SubtitleInputPipeline` no longer deduplicate new-revision
  cue IDs against the previous input epoch;
- translation scheduler work is reset/cleared, and language-detection text,
  generation and timeout state are reset;
- the new snapshot can reuse a cue ID with different text without replaying the
  previous revision's text;
- same-revision snapshots and PAUSE/PLAY retention keep their prior behavior.

## TDD and verification

- RED: the new revision-epoch unit test failed to compile before the seam and
  the source-order test failed before the CUES branch called it.
- GREEN: focused epoch and service-source tests passed.
- Full Android gate:
  - `:app:testDebugUnitTest`: **PASS**, 495 tests, 0 failures/errors, 0
    skipped.
  - `:app:lintDebug`: **PASS**.
- `git diff --check`: **PASS** (only normal Windows LF/CRLF warnings).
- Independent reviewer: **PASS**, no P1/P2 findings after checking queue,
  timeline, translation, detection and stale callback invalidation.

## Boundaries

This phase does not claim real AniBox provider timing, OCR character accuracy,
signed-release behavior, physical-device acoustic timing, or hard-subtitle
masking in AniBox's compositor. No APK or model artifact was built for this
phase.
