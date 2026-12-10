# AniSub Phase 44 — early wake guard for cold-start timing

Date: 2026-12-02

## Scope

Reduce handler scheduling jitter at a subtitle boundary without starting
speech early. The scheduler now wakes up to 250 ms before the media deadline,
rechecks the media clock, and only calls `speak()` when the cue is due.

## TDD evidence

- RED: `ActiveSpeechDeadlineTest.wakeupUsesAnEarlyGuardButNeverSchedulesNegativeDelay`
  failed before implementation because `AniSubService.wakeDelayMs(...)` did not
  exist.
- GREEN: the helper test passed after adding the bounded early-wake calculation
  and wiring it into `drain()`.

## Verification

AniSub full verification passed once after the change:

```text
:app:testDebugUnitTest
:app:lintDebug
:app:assembleDebug
BUILD SUCCESSFUL
```

The separate same-signer `contract-client` debug APK was built only for the
device check below, then removed with its build directory.

## Emulator evidence

On `emulator-5554`, a 12-cue Vietnamese AI timeline session completed through
the Messenger contract:

```text
STARTED  12/12
FINISHED 12/12
refused/errors 0
```

Observed start deltas were `+150ms` to `+190ms`; the cold first cue was
`+190ms`. This is within the current ±250 ms fixture criterion. This run is a
contract/runtime timing check, not a physical-TV acoustic measurement.

An extended 24-cue contract session was then run for approximately 78 seconds
using the same installed runtime. It produced `24/24 STARTED`, `24/24 FINISHED`
and zero errors/replays; all start deltas were `+47…+70ms`. This confirms the
early-wake guard remains stable over a longer service session.

## Cleanup

The temporary contract-client package, UI dump, reverse mappings and all
AniSub/contract-client/AniBox build directories created for this phase were
removed. No product UI code changed, so no screenshot was required.

## Remaining gates

Physical target hardware, acoustic end-to-end timing, signed release
installation and publication remain open. The Phase 42 AniBox/Media3
70-second no-drop fixture remains the authoritative integration gate; this
phase adds a long Messenger/runtime check after the scheduler change but does
not replace a full AniBox/Media3 rerun.
