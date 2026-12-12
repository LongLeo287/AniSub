# Phase 228 evidence — OCR candidate gate

## Test-first

- RED: `HardSubtitleCandidatePolicyTest` initially failed to compile because
  the policy class did not exist.
- GREEN: focused policy and hardsub source tests passed after implementation.
- Full Android JVM tests: **535 passed, 0 failures, 0 skipped**.
- `lintDebug`: **PASS**.
- `git diff --check`: **PASS**.

## AniBox-first emulator verification

- Emulator: `AniBox_TV_API34_X86_DEBUG`, API 34 x86, 1920x1080 landscape.
- Latest x86 debug APK was installed after the policy change.
- AniBox was opened first and real `PlayerActivity` playback remained
  `PLAYING`; AniSub was only opened to renew the explicit MediaProjection
  consent, then the test returned to AniBox.
- With AniBox hardsub playback visible, the live OCR service produced empty
  results for frames without subtitle signal and did not submit speech for
  those frames. A short recognized subtitle produced `ACCEPT`, `speech submit`,
  `speech started`, and `speech finished`.
- Long scene-text candidates observed in the earlier run (190–390 characters)
  no longer satisfy the candidate shape gate and cannot enter the narration
  queue.

## Boundaries

The gate reduces false positives; it does not prove OCR semantic accuracy for
every font, blur level, placement, or language. Softsub provider handoff,
human acoustic review, signed release, physical device, and universal exact
lip-sync remain **NOT VERIFIED**.
