# Phase 151 — Prefetch identity revalidation

Date: 2026-12-06

## Scope

`NarrationPipeline.speak()` now revalidates both normalized subtitle segments and
synthesis speed before reusing a prefetched utterance. A same-ID mismatch retires
the bounded prefetch under the pipeline lock; its late inference result is rejected
by the existing generation/object membership guard, and the replacement is
synthesized normally.

No AniBox, protocol, model manifest, catalog, release metadata, or UI files were
changed.

## TDD evidence

1. Added `speakDoesNotReusePrefetchWhenCueTextChanges` and ran the focused suite
   before the implementation with JDK 17 and `D:\Android\Sdk`: **RED**, the new
   test failed because the old prefetch was reused.
2. Implemented identity revalidation in `NarrationPipeline.speak()`.
3. Focused `:app:testDebugUnitTest --tests
   com.anisub.runtime.ai.NarrationPipelineTest`: **GREEN**, `23/23`.
4. Added the speed-mismatch coverage and reran the focused suite: **GREEN**, `23/23`.

## Verification

- `:app:testDebugUnitTest`: **PASS**, `386/386`, `0` failures, `0` errors.
- `:app:lintDebug`: **PASS**.
- Native integrity prerequisites `verifyGpuiNativeLibs` and `verifyNativeLibs`:
  **PASS**.
- `git diff --check`: no new whitespace errors attributable to this phase.
- Generated Android build output was cleaned after verification; no APK was kept.

## Remaining gates

Signed APK installation on a real device, UI screenshot evidence, model/voice
download, acoustic timing measurement, and live signed AniBox narration playback
remain **NOT VERIFIED**. Independent worker review is unavailable in this
environment; root self-review was performed against the task packet.
