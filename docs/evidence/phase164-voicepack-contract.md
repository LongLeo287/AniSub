# Phase 164 — Emulator voice-pack narration gate

Date: 2026-12-06  
Target: isolated API-34 x86 emulator `emulator-5554` (`AniBox_TV_API34_X86_DEBUG`)  
Scope: DEBUG-only same-signer contract client with the pinned Vietnamese VAIS
voice pack; no AniBox source or release artifact.

## Result

| Gate | Result | Evidence |
|---|---|---|
| Current-head AniSub x86 debug APK | PASS | `assembleDebug -PemulatorAbi=x86 --offline` succeeded; SHA-256 `1EEE48A65FB3C92B920868B57449BAD7BC1BDA8CE623947E99F39906C81C511D` |
| DEBUG contract-client APK | PASS | `assembleDebug --offline` succeeded; SHA-256 `B507116CC670F5260FEEF8D24FD51DCB72AAFCA7393A6F51EEFBCFF2B9343F95` |
| Voice-pack consent/install/integrity | PASS | DEBUG harness installed `vi-vais1000-medium`: `64017617/64017617` bytes, then `VERIFYING`, native smoke `10496` samples at `22050 Hz`, final state `READY` in `13838 ms` |
| Caller trust and transport | PASS | `HELLO`, `OPEN`, `CUES`, `PLAY`, `CLOSE` accepted from UID `10123` (`com.anibox.tv.debug`); packages were `com.anisub.runtime uid:10122` and `com.anibox.tv.debug uid:10123` |
| AI cue terminal completeness | PASS | 4/4 cues produced exactly one `STARTED` and one `FINISHED`; no `ERROR`, duplicate or missing cue was visible |
| Cue-start timing on emulator | PASS (emulator-only) | deltas were `+33 ms`, `+279 ms`, `+20 ms`, `+21 ms`; mean `88 ms`, max `279 ms`, all within the `<=300 ms` emulator evidence budget |
| UI screenshot self-check | PASS | [phase164-contract-client.png](phase164-contract-client.png) visually inspected; it shows all four callback pairs and no raw subtitle payload |
| Production release / physical acoustic gate | NOT VERIFIED | No release signer, physical target, long-session thermal/RAM run or live signed AniBox playback was used |

## Reproduction

```powershell
$env:JAVA_HOME='C:\Program Files\Microsoft\jdk-17.0.20.101-hotspot'
$env:ANDROID_HOME='D:\Android\Sdk'
$env:ANDROID_SDK_ROOT='D:\Android\Sdk'
.\gradlew.bat :app:assembleDebug -PemulatorAbi=x86 --offline --no-daemon
.\gradlew.bat -p contract-client assembleDebug --offline --no-daemon
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb install -r contract-client\app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.anisub.runtime/.DebugHarnessActivity --es cmd install-pack --es lang vi
adb shell am start -n com.anibox.tv.debug/com.anibox.contract.ContractActivity --es from vi --es to vi --ei cues 4
```

Voice-pack installation log:

```text
install-pack vi started=true
pack vi DOWNLOADING .../64017617
pack vi VERIFYING 64017617/64017617
voice_smoke pack=vi-vais1000-medium sid=0 samples=10496 rate=22050
pack vi READY 64017617/64017617
install-pack done in 13838 ms
```

Visible contract-client log:

```text
-> HELLO/OPEN/CUES sent; sessionStart=0
<- STARTED c0 elapsed=8033ms expected=8000ms delta=33ms
<- FINISHED c0 elapsed=8883ms
<- STARTED c1 elapsed=11279ms expected=11000ms delta=279ms
<- FINISHED c1 elapsed=13143ms
<- STARTED c2 elapsed=14020ms expected=14000ms delta=20ms
<- FINISHED c2 elapsed=15626ms
<- STARTED c3 elapsed=17021ms expected=17000ms delta=21ms
<- FINISHED c3 elapsed=18149ms
```

The service log confirmed the authenticated request sequence and the loaded
voice, without logging subtitle text, credentials or model paths:

```text
receive type=HELLO uid=10123
receive type=OPEN uid=10123
receive type=CUES uid=10123
receive type=PLAY uid=10123
voice_ready id=vais1000 language=vi
receive type=CLOSE uid=10123
```

## Cleanup and limits

- The test app data was cleared after capture so the downloaded model is not
  retained on the emulator; checked-in GPUI `jniLibs` are untouched.
- Gradle/Cargo output is cleaned after this packet; this run does not justify a
  physical-device, signed-release, acoustic-quality or long-session claim.
- No AniBox file, protocol field, release metadata, catalog entry or credential
  was changed.
