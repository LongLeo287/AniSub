# AniSub Phase 83 — model state after process restart

Date: 2026-12-03

## Result

PASS for the emulator restart gate without rebuilding or reinstalling. The
existing API34 x86 TV AVD retained the consented Vietnamese voice pack across a
cold `com.anisub.runtime` process stop/start, and a subsequent separate-UID
`en → vi` contract cue completed without a download command.

## Evidence

- Existing installed packages were reused:
  `com.anisub.runtime` and the separate `com.anibox.tv.debug` contract client.
- After `am force-stop com.anisub.runtime` and a fresh Settings launch, the
  Settings accessibility dump reported:
  `Sẵn sàng · VAIS-1000 (Piper, tiếng Việt) · phiên bản 1` and
  `Gói giọng đã được kiểm tra toàn vẹn.`
- The contract client was started with `from=en`, `to=vi`, `cues=1` after a
  clean logcat boundary. Its [contract dump](phase83-contract.xml) recorded:
  one `STARTED c0 elapsed=8022ms expected=8000ms delta=22ms` and one
  `FINISHED c0 elapsed=8934ms`.
- The restarted service received `HELLO`, `OPEN`, `CUES` and `PLAY` from the
  separate UID and reported `voice_ready id=vais1000 language=vi`.
- After the clean logcat boundary there was no `install-pack` or
  `mlkit-download` command marker. The successful `en → vi` lifecycle therefore
  demonstrates that the previously consented assets were reused rather than
  silently downloaded during restart.

## Boundaries

- This proves persistence and reload on the API34 x86 emulator only. It does
  not prove physical-TV RAM/thermal behavior, acoustic timing, signed release,
  or a released AniBox/AniSub pair.
- No source, protocol, AniBox installation, model catalog or release asset was
  changed. No Gradle build was run in Phase83.
- The emulator was stopped after capture; the contract XML is retained as the
  bounded receipt and temporary status dumps were removed.
