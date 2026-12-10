# AniSub Phase 155 evidence — translation delete observer recovery

Date: 2026-12-06. Scope: AniSub ML Kit translation model lifecycle only;
AniBox source and the wire contract were not changed.

## Finding

`MlKitTranslation.delete()` released `deleteInFlight` for every terminal
provider result, but called the runtime observer only when the provider delete
succeeded. A failed or stale delete could therefore leave settings and
CAPABILITIES consumers showing an obsolete in-progress state.

## TDD receipt

- RED: `deleteFailureStillNotifiesStateObservers` failed before the fix because
  `changed.run()` was nested under the success-only branch.
- GREEN: the focused `MlKitTranslationDeletionSourceTest` suite passed after
  moving notification outside that branch.

## Implementation

Successful deletion still persists the verified local inventory. Every terminal
delete callback now calls `changed.run()` after the success-only persistence
step, so failure remains failure while observers recover their state.

## Verification

- Android JVM: `51` suites, `390/390` tests, `0` failures, `0` errors.
- Android `lintDebug`: PASS.
- Root `npm test`: `39/39` PASS.
- Root `npm run check`: `14` modules PASS.
- No APK was assembled. Generated Android output is cleaned after this receipt.
- Physical device, signed release, real model download, provider timing and
  live signed AniBox narration remain **NOT VERIFIED**.

Independent worker review is **NOT VERIFIED** in this environment; the source
and test diff was self-reviewed against the task packet.
