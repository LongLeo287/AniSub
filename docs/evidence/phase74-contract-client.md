# Phase 74 evidence — authenticated contract-client smoke

Date: 2026-12-03. Device: isolated `AniBox_TV_API34_X86_DEBUG` emulator, x86,
no audio. The emulator was stopped after capture; temporary Gradle build folders
were removed.

## Build and install

- AniSub debug x86 APK: PASS (`:app:assembleDebug -PemulatorAbi=x86`)
- Separate contract-client debug APK: PASS (`:app:assembleDebug`)
- Install both APKs: PASS
- Client package: `com.anibox.tv.debug`; activity implementation:
  `com.anibox.contract.ContractActivity`
- AniSub log observed a separate caller UID (`uid=10122`) and received HELLO,
  OPEN, CUES, PLAY and CLOSE after the caller-trust gate. The callback sequence
  below proves the active session path; there is no separate CLOSE acknowledgement
  in this contract-client UI. No trust check was bypassed.

## `vi → vi` session

The client sent four bounded timeline cues. The visible client surface recorded:

```text
STARTED c0 elapsed=8077ms expected=8000ms delta=77ms
FINISHED c0 elapsed=8690ms
STARTED c1 elapsed=11060ms expected=11000ms delta=60ms
FINISHED c1 elapsed=12832ms
STARTED c2 elapsed=14051ms expected=14000ms delta=51ms
FINISHED c2 elapsed=15639ms
STARTED c3 elapsed=17059ms expected=17000ms delta=59ms
FINISHED c3 elapsed=18179ms
```

Result: 4/4 cues started once and finished once; no missing or duplicate callback
was visible. This is transport/emulator timing evidence only, not acoustic or
physical-TV quality evidence. Screenshot: [phase74-contract-client.png](phase74-contract-client.png).

## `en → vi` missing-model behavior

On the clean emulator without the consented translation model, the client received
`ERROR TRANSLATE_MODEL_MISSING`; subsequent obsolete work was rejected as `STALE`.
This confirms fail-closed behavior and no silent fallback. It is not a model quality
or download success result.

## Not verified here

Signed release APK, real AniBox release pair, voice/translation download, physical
TV/P650 performance, acoustic synchronization, capture/OCR/ASR, and release/publication
gates remain NOT VERIFIED.
