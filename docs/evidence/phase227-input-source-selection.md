# Phase 227 evidence — softsub-first selection and OCR fallback

## Implemented

- Added a per-session `SubtitleSourcePolicy`.
- Before an accepted direct text cue, consented OCR remains the fallback.
- An empty `CUES` snapshot does not claim that a text track is absent or
  present; this preserves the provider-resolution race boundary.
- After an accepted direct cue, later OCR for the same session/revision is not
  admitted. Direct text therefore remains authoritative.
- If OCR admitted a matching line but it is still queued, a later direct cue
  retires that queued OCR job and is queued under its own transport identity.
  If OCR is already active, the direct cue aliases the live identity to avoid
  double narration.
- Late OCR uses one bounded freshness rule for both standalone and AniBox
  sessions; it is rebased to the current media position only inside the
  existing 3-second grace window.

## Test-first evidence

- RED: `SubtitleSourcePolicyTest` initially failed to compile because the
  policy seam did not exist.
- GREEN: the policy and source regression tests pass after implementation.
- Full Android JVM tests: **530 passed, 0 failures, 0 skipped**.
- `lintDebug`: **PASS**.
- `git diff --check`: **PASS**.

## AniBox integration evidence

- AVD: `AniBox_TV_API34_X86_DEBUG`, API 34, x86, 1920x1080, rotation 0.
- One final debug APK was built with `-PemulatorAbi=x86` and installed on the
  emulator; the APK contains the required `lib/x86` native libraries.
- The installed AniSub settings surface rendered in landscape and reported
  the verified local VAIS-1000 Vietnamese voice pack.
- AniBox was opened first and its real `com.anibox.tv/.player.PlayerActivity`
  was kept playing at landscape 1920x1080; the media session reported
  `PLAYING`.
- AniSub was then activated as the companion process. Android MediaProjection
  consent was granted through the system dialog, and AniSub stayed as a
  foreground `START_HARDSUB_CAPTURE` service while AniBox remained the visible
  player.
- The live chain produced `hardsub outcome=ACCEPT`, `hardsub accepted`,
  `speech submit`, `speech started`, and `speech finished`. Repeated OCR frames
  were observed as `DUPLICATE`, not narrated again. Android AudioFlinger showed
  an AniSub track at 22050 Hz and the process had an active audio track.
- This is a PASS for the production hardsub/OCR-to-voice path on the emulator.
  A provider-fed softsub `OPEN`/cue session was not present in this AniBox
  playback, so softsub-vs-OCR runtime handoff remains **NOT VERIFIED** here.

## Boundaries

Softsub has provider timecodes. Hardsub has no original timecode; its timing
is inferred from the MediaProjection frame clock and OCR completion. Therefore
this phase prevents stale/duplicate handoff and bounds late admission, but does
not claim mathematical lip-sync, human-listened acoustic quality, or perfect
OCR recognition for every provider, font, language, or scene. The emulator
evidence proves that audio was generated and submitted to AudioFlinger, not
that every spoken syllable was independently judged by a human listener.
