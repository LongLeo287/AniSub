# Phase 186 — Snapshot callback identity evidence

Date: 2026-12-08

## Scope

This phase fixes a real integration race in the debug AniBox `2.9.6.3` path:
the player can emit the same visible snapshot again with a new transport cue ID
after `PREROLL_READY`. AniSub keeps the original internal identity for bounded
deduplication, but replies using the newest admitted transport ID.

AniBox source was inspected read-only; no AniBox file was changed.

## TDD

- RED: `snapshotAliasKeepsInternalDedupeButRepliesWithLatestTransportId` failed
  before the callback identity implementation.
- RED: `rememberedAliasRebindsPendingJobAfterPlayClearsHold` failed before the
  retained-job lookup was added.
- GREEN: focused `SnapshotSyncHoldTest` passed after both implementations.

## Verification

- Android JVM: `:app:testDebugUnitTest` — PASS.
- Android lint: `:app:lintDebug` — PASS.
- Emulator APK: `:app:assembleDebug -PemulatorAbi=x86` — PASS.
- Install: debug APK installed successfully on `emulator-5554`.
- Device: `AniBox_TV_API34_X86_DEBUG`, API 34 x86, 1920x1080, landscape
  (`user_rotation=0`); no physical device used.
- Runtime: Vietnamese VAIS voice reported `READY`; AniSub capabilities reported
  AI ready and protocol minor 2.

## Final replay

Using the redacted five-cue direct SRT fixture, the warmed emulator replay
produced five bounded cycles of:

`SYNC_HOLD → PREROLL_READY → snapshot_alias → STARTED → FINISHED`

All five `STARTED` and all five `FINISHED` callbacks were accepted by AniBox;
there were no `STARTED refused`, `FINISHED refused`, `ERROR`, `EXPIRED`, or
`TIMEOUT` events in the final replay. Observed accepted start deltas were
approximately `92/58/235/7/28 ms` for the five visible cues. The final visual
check showed AniBox in landscape with the AniSub chip green and playback
controls rendered.

Visual check: `C:\Users\R9000P 2021.LONGLEO\AppData\Local\Temp\anisub-final-landscape.png`.

## Remaining release gates

This is emulator/debug evidence only. Signed production APK installation,
physical-TV acoustic/thermal/RAM validation, and external provider auto-source
resolution remain **NOT VERIFIED** and are not claimed complete here.
