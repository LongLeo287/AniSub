# Phase 150 evidence — translation download generation gate

Date: 2026-12-06

## Scope

ML Kit translation downloads now retain the mutation token created at
admission. Completion uses an atomic `acceptAndMutate` gate before touching
local `downloaded`, `lastDownloadError`, persistence or the caller's result.
An obsolete callback only clears its own bounded in-flight marker and reports
failure; it cannot promote stale provider state over a newer refresh/mutation.

No AniBox, protocol, catalog, version, signing, model data, UI or subtitle
policy file was changed.

## TDD receipt

- RED: the new `TranslationRestartSourceTest` failed `1/11`; the download
  callback had no token capture or generation acceptance check.
- GREEN: the focused `TranslationRestartSourceTest` passed `11/11` after the
  callback gate was added.

## Verification

- Focused Gradle test:
  `:app:testDebugUnitTest --tests com.anisub.runtime.translate.TranslationRestartSourceTest`
  — PASS, `11/11`.
- Full Android JVM suite plus lint:
  `:app:testDebugUnitTest :app:lintDebug --offline` — PASS, `384/384` JVM
  tests across `51` suites, zero failures/errors; lint passed.
- Native integrity gates remained part of `preBuild` and passed during the
  full run.

No APK was assembled. Generated Android output was cleaned after verification.

## Open gates

Signed APK installation, physical Android TV screenshots, target-device model
download, translation provider quality/latency, acoustic timing and live
signed AniBox narration remain **NOT VERIFIED**.
