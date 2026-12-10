# ANISUB-PHASE1-2026-12-02

Date: 2026-12-02  
Baseline: `803aef1` plus the scoped audit slice in `ANISUB-AUDIT-2026-12-02.md`  
Phase: 1 — portability, contract and build evidence

## Objective

Turn the audit correction into an explicit phase gate: user-consented download state must be
testable, and Android build limitations must be recorded from the actual checkout before any
provider or dubbing expansion.

## Allowed files

- `apps/android/app/src/main/java/com/anisub/runtime/RuntimeHost.java`
- `apps/android/app/src/main/java/com/anisub/runtime/voice/AutoDownloader.java`
- `apps/android/app/src/main/java/com/anisub/runtime/settings/AniSubPrefs.java`
- `apps/android/app/src/debug/java/com/anisub/runtime/DebugHarnessActivity.java`
- `apps/android/app/src/test/java/com/anisub/runtime/voice/AutoDownloaderTest.java`
- `README.md`
- `docs/android-addon-contract.md`
- `docs/roadmap.md`
- `docs/audits/2026-12-02-repository-audit.md`
- this task packet

## Non-goals

- no AniBox edits or AniBox build invocation;
- no provider replacement, model catalog mutation or new network source;
- no release/signing/publishing or version bump;
- no physical P650 or listening-quality acceptance claim;
- no automatic voice/model download before explicit user consent;
- no Gradle/toolchain installation as part of this phase.

## Acceptance

- `RuntimeHost` constructs retry controllers in a paused state;
- a failed manual download cannot create a retry until an explicit opt-in resumes the controller;
- the behavior has a JVM unit test and a direct JDK smoke result in this environment;
- Node checks and the legacy 4,296-case gate remain green;
- Android Gradle/unit/lint/build status is recorded as PASS, NOT VERIFIED, or BLOCKED based on
  observed tools and paths, never inferred;
- `git diff --check` is clean and no AniBox files are changed.

## Verification commands

```powershell
node scripts/check.mjs
node scripts/test.mjs
javac -d apps/android/app/build/gate-tests `
  apps/android/app/src/main/java/com/anisub/runtime/SessionGate.java `
  apps/android/app/src/main/java/com/anisub/runtime/PayloadRules.java `
  apps/android/app/src/main/java/com/anisub/runtime/RecentCueIds.java `
  apps/android/tests/SessionGateTest.java
java -cp apps/android/app/build/gate-tests com.anisub.runtime.SessionGateTest
git diff --check
```

Android Gradle checks are only run if a usable wrapper/Gradle executable and Android SDK are
present. In this checkout a cached Gradle 8.13 executable was run with JDK 17; it reached project
configuration and stopped because `ANDROID_HOME`/`local.properties` did not identify an Android
SDK. The phase records NOT VERIFIED with that exact prerequisite, and does not claim a build pass.

## Rollback

Revert only the files listed above to the pre-phase working tree. Do not delete generated build
outputs outside the phase files, and do not modify AniBox or release metadata.
