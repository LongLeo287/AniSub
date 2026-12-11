# Phase 226 evidence — production hardsub narration

## Result

PASS for the emulator-only production path tested on 2026-12-11.

AniSub was installed from the debug APK built with `-PemulatorAbi=x86` on
`emulator-5554` (`AniBox_TV_API34_X86_DEBUG`, API 34, 1920x1080 landscape).
The APK contained `lib/x86` native libraries and the test was run inside the
real AniBox player (`com.anibox.tv:id/player_view` and
`com.anibox.tv:id/exo_subtitles`), not a synthetic OCR fixture.

## Observed chain

The video frame contained burned-in Vietnamese text. The clean logcat showed:

1. `hardsub ocr latin status=ok`
2. `hardsub outcome=ACCEPT`
3. `hardsub late admission`
4. `hardsub accepted`
5. `speech submit id=speech-1`
6. `speech started id=speech-1`
7. `speech finished id=speech-1`

After the final timeout-cancellation guard was built into the x86 APK, a fresh
run on the same real player also reached `speech submit id=speech-7`,
`speech started id=speech-7`, and `speech finished id=speech-7`.

The hardsub screenshot is retained as the local test artifact
`apps/android/build/phase226-x86-hardsub-final-evidence.png`; it shows the real AniBox player
with a burned-in Vietnamese line. OCR and service logs expose only bounded
status/character counts, never subtitle text.

## Source and test gates

- New standalone hardsub session is bounded and is superseded by a real AniBox
  `OPEN` session.
- Standalone local hardsub does not wait for an unavailable AniBox `SYNC_HOLD`
  acknowledgement.
- Late local OCR admission rebases an accepted cue to the current local clock
  instead of dropping it solely because ML Kit was cold-starting.
- Full Android JVM tests: 521 passed, 0 failures, 0 skipped.
- `lintDebug`: passed.
- Independent read-only review: no remaining P0/P1 findings; `git diff --check`
  clean.

## Not verified by this phase

- Physical-device acoustic latency and speaker output.
- Every provider/source and every language/script on real content.
- Signed release APK and physical release gate.
- Exact human-perceived subtitle-to-speech timing across all scenes.
