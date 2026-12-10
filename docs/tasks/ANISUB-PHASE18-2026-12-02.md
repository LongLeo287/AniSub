# AniSub Phase 18 — visible-snapshot reconciliation

## Problem found

The service treated a non-empty plain `CUES` message as additive. When the
player changed the visible subtitle from cue A to cue B, a queued snapshot cue
A could remain admitted and be narrated after it was no longer on screen.
That violated the ordering/synchronization contract even though the old
empty-snapshot path emitted `EXPIRED`. Already accepted active speech remains
complete-line work by contract and is controlled by PAUSE/SEEK/STOP or a known
cue-end deadline.

## TDD evidence

1. Added `SnapshotReconciliationTest` first.
2. Ran the targeted test before implementation: compilation failed because the
   production policy did not exist.
3. Added `SnapshotReconciliation` and connected it to `AniSubService`.
4. The targeted test passed.

## Implementation

- Every plain `CUES` message now forms the current visible cue-id set.
- Pending non-timeline jobs absent from that set are removed and emit one
  `ERROR/EXPIRED` event.
- Accepted active speech is not retired by a snapshot change; it completes as
  one phrase or is cancelled by the normal PAUSE/SEEK/STOP controls. Explicit
  known cue ends remain enforced by the existing expiry watchdog.
- `timeline:true` batches remain independent future work and are not retired by
  visible-snapshot reconciliation.

## Verification

The complete Android JVM suite passed after the change:

```text
204 tests, 0 failures, 0 errors, 0 skipped
lintDebug: BUILD SUCCESSFUL
```

All generated Android build/cache directories were removed immediately after
verification. No APK was retained. AniBox source was not modified and a new
device/AniBox playback run has not yet been promoted; the existing integration
gate remains open until that runtime evidence exists.

## Runtime regression smoke

One x86 debug APK was built, installed over the existing emulator installation,
and then removed with its build output. The installed voice-pack data was
preserved. The DEBUG harness reported:

```text
voice pack READY: vi-vais1000-medium (64017617 bytes)
engine READY lang=vi
speak vi STARTED
speak vi FINISHED; segments=1 discarded=0 failures=0
```

This confirms the phase's native speech path loads the pinned engine and
produces Vietnamese audio. The smoke preceded the final contract correction
that preserves already accepted active speech, so it is not a final service
snapshot-reconciliation runtime proof and is not an AniBox subtitle-selection
or A/V-sync result.

After the active-speech contract correction, one final x86 debug APK was
assembled and installed over the emulator so the device now matches the final
source. Its local SHA-256 was
`85b7d2510012f121b734bcc4311cf4ac7b82b428d3f5af12075f8bf2b0000f58`;
the generated output was removed immediately after installation. No redundant
second speech benchmark was run.

## Status

Service-side stale-snapshot handling is implemented and unit-verified. Dense
cue capacity, actual AniBox playback, physical audio, and signed-release gates
remain open.
