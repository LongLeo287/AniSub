# Task packet — native MP4 A/V fixture

Date: 2026-12-03

## Objective

Exercise the current installed AniSub APK through the real AniBox/Media3
native player with an HTTPS MP4 source and a 12-cue SRT. This isolates
subtitle-to-media-clock synchronization from the unavailable Mux HLS source.

## Allowed files and state

- temporary `docs/evidence/phase46-player-selection.json`
- existing `docs/evidence/phase38-realistic-fixture.srt`
- Phase 46 evidence and roadmap documentation
- temporary emulator fixture files only

## Non-goals

- no AniBox source, settings, database, tokens or credentials
- no AniSub production source, protocol or release metadata changes
- no claim that MP4 evidence closes the HLS/provider gate

## Acceptance

- AniBox resolves the exact soft subtitle fixture for the selected MP4.
- Every cue in the 12-cue fixture has one accepted STARTED and FINISHED.
- Media3 position and AniBox-observed offsets are recorded without accepted
  ERROR/EXPIRED or duplicate lifecycle events.

## Rollback and cleanup

Remove only the temporary selection/device fixture, reverse mapping and
screenshots. Preserve the installed voice pack and unrelated worktree edits.
