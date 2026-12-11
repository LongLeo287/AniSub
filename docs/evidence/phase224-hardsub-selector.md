# Phase 224 evidence — script-compatible hardsub OCR selection

Date: 2026-12-11 (Asia/Ho_Chi_Minh)

## Change

The local four-recognizer ensemble no longer accepts a result merely because it
contains a script or is longer. Each candidate must contain evidence compatible
with its own recognizer (Latin, Chinese Han, Japanese Kana/Han, or Korean
Hangul); only then are script evidence, confidence and bounded length used for
selection, in that order. The OCR request, ROI, timeout, consent and lifecycle
were unchanged.

## Verification

- RED: `HardSubtitleSelectorSourceTest` failed before the expected-script policy.
- GREEN: focused selector test passed after the policy was implemented.
- Full Android gate:
  - `:app:testDebugUnitTest`: **PASS**, 512 tests, 0 failures/errors, 0 skipped.
  - `:app:lintDebug`: **PASS**.
  - `git diff --check`: **PASS**.
- Emulator AVD: `AniBox_TV_API34_X86_DEBUG`, debug APK installed successfully.
- Fixed Chinese hardsub fixture: **PASS** — `accepted=true`,
  `normalizedMatch=true`, confidence `0.825`, selected source `chinese`,
  recognized length `5` including punctuation. `verbatimMatch` is reported
  separately and is not generalized from this fixture. No subtitle text was
  logged.

## Boundary

This proves the fixed local Chinese fixture and the selector regression, not
universal OCR accuracy across varied fonts, outlines, backgrounds, Japanese/
Korean/Latin real videos, or real AniBox playback timing. Those remain separate
quality gates.
