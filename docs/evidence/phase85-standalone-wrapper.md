# Phase 85 evidence — standalone Android Gradle wrapper

Date: 2026-12-03  
Scope: `apps/android` build bootstrap only; no AniSub runtime or AniBox source change.

## TDD/task gate

This phase is build-system maintenance rather than a product behavior change, so no
new runtime test was appropriate. The task packet was written before the wrapper
files were added: [ANISUB-PHASE85-2026-12-03](../tasks/ANISUB-PHASE85-2026-12-03.md).

## Wrapper

AniSub now carries its own standard Gradle wrapper files:

- `apps/android/gradlew`
- `apps/android/gradlew.bat`
- `apps/android/gradle/wrapper/gradle-wrapper.jar`
- `apps/android/gradle/wrapper/gradle-wrapper.properties`

The distribution URL is pinned to Gradle `8.11.1`. From `D:\LongLeo\Ani\AniSub\apps\android`,
`.\gradlew.bat -p . --version` reported Gradle `8.11.1`. The wrapper JAR SHA-256
matches the official Gradle wrapper checksum.

## Controlled validation

The first attempt correctly failed closed because this shell had no Android SDK
location configured. After setting only the task-local `JAVA_HOME`, `ANDROID_HOME`
and `ANDROID_SDK_ROOT` to the existing JDK 21 and SDK, one controlled command was
run:

```powershell
.\gradlew.bat -p . :app:testDebugUnitTest :app:lintDebug :app:assembleDebug `
  -PemulatorAbi=x86 --no-daemon --offline
```

Result: `BUILD SUCCESSFUL in 1m 15s`, 50 Gradle tasks executed.

- Android unit tests: `279` tests, `0` failures, `0` errors, `0` skipped.
- `lintDebug`: PASS.
- `assembleDebug` with `-PemulatorAbi=x86`: PASS.
- Root syntax check: `11 modules`.
- Root Node tests: `34/34` pass.
- `git diff --check`: PASS.

Expected non-failing warnings were limited to packaged native libraries not being
stripped and Java 8 source/target deprecation warnings from the existing toolchain.

## Cleanup and scope

The generated directories `apps/android/app/build` and `apps/android/build` were
removed after validation and verified absent. Gradle caches were not deleted because
they are reusable user/toolchain state rather than phase output. No AniBox file was
edited by this phase; the AniSub checkout now no longer needs to invoke an AniBox
wrapper for its own Android build.

This does not prove a signed release, physical Android TV behavior, or a real signed
AniBox/AniSub playback pair. Those release gates remain NOT VERIFIED.
