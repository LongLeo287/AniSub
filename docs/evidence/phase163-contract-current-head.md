# Phase 163 — Current-head contract revalidation

Date: 2026-12-06  
Target: isolated API-34 x86 emulator `emulator-5554` (`AniBox_TV_API34_X86_DEBUG`)  
Scope: DEBUG-only same-signer Messenger contract path; no AniBox source or release artifact.

## Result

| Gate | Result | Evidence |
|---|---|---|
| Current-head AniSub x86 debug APK | PASS | `assembleDebug -PemulatorAbi=x86` succeeded in 35 s; SHA-256 `1EEE48A65FB3C92B920868B57449BAD7BC1BDA8CE623947E99F39906C81C511D` |
| DEBUG contract-client APK | PASS | `assembleDebug` succeeded in 15 s; SHA-256 `B507116CC670F5260FEEF8D24FD51DCB72AAFCA7393A6F51EEFBCFF2B9343F95` |
| Install and caller trust crossing | PASS | Both packages installed; service log received `HELLO`, `OPEN`, `CUES`, `PLAY`, `CLOSE` from UID `10123` (`com.anibox.tv.debug`) |
| Bounded service lifecycle | PASS/PARTIAL | Client received `CAPABILITIES` and fail-closed `VOICE_PACK_MISSING`; later obsolete requests received `STALE`. No narration `STARTED/FINISHED` receipt was possible without an installed voice pack. |
| 4-cue narration timing | NOT VERIFIED | Clean emulator had no VAIS voice pack; this run intentionally did not download a model or synthesize audio. |
| UI screenshot self-check | PASS | [phase163-contract-client.png](phase163-contract-client.png) visually inspected; it shows the bounded callback log and no raw subtitle payload. |

## Reproduction

```powershell
$env:JAVA_HOME='C:\Program Files\Microsoft\jdk-17.0.20.101-hotspot'
$env:ANDROID_HOME='D:\Android\Sdk'
$env:ANDROID_SDK_ROOT='D:\Android\Sdk'
.\gradlew.bat :app:assembleDebug -PemulatorAbi=x86 --no-daemon
.\gradlew.bat -p contract-client assembleDebug --no-daemon
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb install -r contract-client\app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.anibox.tv.debug/com.anibox.contract.ContractActivity --es from vi --es to vi --ei cues 4
```

The visible client log was:

```text
-> HELLO/OPEN/CUES sent; sessionStart=0
<- CAPABILITIES
<- ERROR VOICE_PACK_MISSING
<- ERROR STALE
<- CAPABILITIES
<- ERROR STALE
<- CAPABILITIES
<- ERROR STALE
```

The service log confirmed the request sequence without logging subtitle text,
audio capture, credentials or model contents:

```text
receive type=HELLO uid=10123
capabilities engine=false peers=1
receive type=OPEN uid=10123
receive type=CUES uid=10123
capabilities engine=false peers=1
receive type=PLAY uid=10123
capabilities engine=false peers=1
receive type=CLOSE uid=10123
```

The UID/package pair was observed as:

```text
package:com.anisub.runtime uid:10122
package:com.anibox.tv.debug uid:10123
```

`VOICE_PACK_MISSING` is the expected fail-closed result for a clean runtime
without a voice pack. `STALE` confirms obsolete work is rejected instead of
producing late narration. Repeated `CAPABILITIES` are service state
notifications, not proof of a successful narration playback.

## Cleanup and limitations

- Gradle outputs were cleaned after evidence capture; the remaining
  `apps/android/build` directory has zero files. Native GPUI `jniLibs`
  artifacts are preserved.
- This is debug IPC evidence only. It does not verify a signed release APK,
  physical Android TV hardware, model/voice download, acoustic timing, or live
  signed AniBox playback.
- No AniBox file, protocol field, release metadata, model asset or credential
  was changed.
