# Phase 165 — Emulator translation-to-narration gate

Date: 2026-12-06  
Target: isolated API-34 x86 emulator `emulator-5554` (`AniBox_TV_API34_X86_DEBUG`)  
Scope: DEBUG-only same-signer contract client, English synthetic cues,
Vietnamese ML Kit translation and Vietnamese VAIS narration.

## Result

| Gate | Result | Evidence |
|---|---|---|
| Current-head AniSub/client build and install | PASS | x86 DEBUG APKs built offline and installed; same hashes as Phase 164 (`1EEE48A6…C511D`, `B507116C…3F95`) |
| Consented ML Kit model | PASS | `mlkit-download vi ok=true in 74875 ms`; model state reported `vi=ready`, `en=ready` |
| Translation provider smoke | PASS | 24/24 synthetic `en>vi` translations returned `ok`; cold `158 ms`, warm mean `132 ms`, warm max `200 ms` |
| AI contract callbacks | PASS | 4/4 English-input cues produced exactly one `STARTED` and one `FINISHED`; no `TRANSLATE_MODEL_MISSING`, `ERROR`, duplicate or missing cue |
| Cue-start timing on emulator | PASS (emulator-only) | deltas were `+79 ms`, `+330 ms`, `+321 ms`, `+73 ms`; mean `201 ms`, max `330 ms`; all cues started within their 2.5 s cue windows |
| UI screenshot self-check | PASS | [phase165-contract-client.png](phase165-contract-client.png) visually inspected; all callback pairs are visible and no raw subtitle text is exposed |
| Translation quality / production gate | NOT VERIFIED | The fixture proves provider success and routing, not human translation quality, physical-TV latency, signed release or live signed AniBox playback |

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
adb shell am start -n com.anisub.runtime/.DebugHarnessActivity --es cmd mlkit-download --es lang vi
adb shell am start -n com.anibox.tv.debug/com.anibox.contract.ContractActivity --es from en --es to vi --ei cues 4
adb shell am start -n com.anisub.runtime/.DebugHarnessActivity --es cmd translate --es from en --es to vi
```

Model receipt:

```text
mlkit-download vi started=true available=true reason=null
mlkit-download vi ok=true in 74875 ms; error=null models={vi=ready, en=ready, ...}
```

Provider receipt (raw translated text is intentionally not logged):

```text
translate summary: first(cold)=158 ms, warm mean=132 ms, warm max=200 ms, n=24
```

Visible contract-client receipt:

```text
-> HELLO/OPEN/CUES sent; sessionStart=0
<- STARTED c0 elapsed=8079ms expected=8000ms delta=79ms
<- FINISHED c0 elapsed=8811ms
<- STARTED c1 elapsed=11330ms expected=11000ms delta=330ms
<- FINISHED c1 elapsed=13327ms
<- STARTED c2 elapsed=14321ms expected=14000ms delta=321ms
<- FINISHED c2 elapsed=16365ms
<- STARTED c3 elapsed=17073ms expected=17000ms delta=73ms
<- FINISHED c3 elapsed=18842ms
```

## Cleanup and limits

- Test app data was cleared after capture so the voice and translation models
  are not retained on the emulator; checked-in GPUI `jniLibs` are untouched.
- Gradle/Cargo output is cleaned after this packet. No AniBox file, protocol
  field, release metadata, catalog entry or credential was changed.
