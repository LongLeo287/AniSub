# ANISUB-AUDIT-2026-12-02

Date: 2026-12-02
Baseline: `803aef1`
Owner: AniSub root task

## Objective

Audit the existing AniSub repository and begin a safe corrective foundation for the Android
companion used by AniBox.

## Allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/RuntimeHost.java`
- `apps/android/app/src/main/java/com/anisub/runtime/SettingsActivity.java`
- `apps/android/app/src/main/java/com/anisub/runtime/AniSubService.java`
- `docs/audits/2026-12-02-repository-audit.md`
- this task packet

## Non-goals

- no AniBox edits;
- no release, signing, publishing or GitHub release changes;
- no physical P650 access;
- no provider replacement in this slice;
- no automatic model/voice download without user action;
- no claim of Android device or listening-quality acceptance.

## Acceptance

- startup no longer kicks voice/model downloads without an explicit user action;
- manual settings download remains available;
- Binder death registration and service teardown are fail-closed and bounded;
- Node and legacy gates pass;
- unavailable Android Gradle checks are reported exactly.

## Rollback

Revert only the files listed above to baseline `803aef1`. No generated APK, model, native library,
signing material or release metadata is part of this packet.
