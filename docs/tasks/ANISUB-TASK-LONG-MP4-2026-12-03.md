# Task packet — long native MP4 AniBox fixture

Date: 2026-12-03

## Objective

Run the existing installed AniSub APK through AniBox/Media3 for the 24-cue
1–70 second fixture using the verified HTTPS Archive.org MP4. Confirm long
session delivery and timing after the Phase 45 output warm-up.

## Scope

Temporary device selection/SRT copies and one evidence document only. No
AniBox source, AniSub production source, protocol, model, settings or release
metadata changes.

## Acceptance

- Media3 reaches first frame and remains PLAYING through the fixture window.
- AniBox resolves 24 soft-sub cues and records one accepted STARTED/FINISHED
  pair for each, with no accepted ERROR/EXPIRED or duplicate event.
- Ordered Media3 samples support a timing estimate against the 1–70 second
  cue boundaries.

## Rollback and cleanup

Remove only temporary device files, selection fixture, emulator and screenshots
created by this run. Keep the voice pack and prior evidence.
