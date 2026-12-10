# Task packet — public HLS AniBox fixture

Date: 2026-12-03

## Objective

Exercise the installed AniSub APK through AniBox/Media3 with one public HTTPS
HLS source and the existing local 24-cue soft-sub fixture. This isolates the
HLS/provider admission gate from the previously failing Mux run.

## Allowed scope

- temporary `docs/evidence/phase48-hls-player-selection.json`
- existing `docs/evidence/phase42-long-fixture.srt`
- temporary emulator files and logs
- one Phase 48 evidence document and roadmap entry

## Non-goals

- no AniBox source or settings changes
- no AniSub production source, protocol or release metadata changes
- no provider credentials, tokens or copied catalog data

## Acceptance

- Media3 reaches `first_frame`, `ready` and `PLAYING` for the public HLS URL.
- AniBox resolves the exact 24-cue soft-sub fixture and opens AniSub.
- The bounded run records accepted speech lifecycle events without silently
  claiming a pass when the provider or emulator cannot sustain playback.

## Rollback and cleanup

Delete only the temporary selection/device files, reverse mapping, emulator
and screenshots created for this phase. Preserve the installed voice pack and
prior evidence.
