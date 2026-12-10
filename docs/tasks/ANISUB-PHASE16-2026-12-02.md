# AniSub Phase 16 — bounded runtime integration and build-output cleanup

## Scope

Run one controlled x86 AniSub install against AniBox's debug package, using
AniBox's existing subtitle smoke harness where possible. Do not modify AniBox
source. One current-source AniBox debug build was allowed only to remove APK
identity ambiguity; no generated build outputs are retained after the device
check.

## Build and cleanup

- Built exactly one emulator artifact:
  `:app:assembleDebug -PemulatorAbi=x86`.
- Gradle result: `BUILD SUCCESSFUL` (35 actionable tasks).
- Installed `com.anisub.runtime` version `0.4.0`, versionCode `5`, primary ABI
  `x86` on `emulator-5554`.
- Removed the generated `apps/android/app/build` and `apps/android/build`
  directories immediately after installation. No AniSub APK is retained in
  the workspace.
- The checked-in native GPUI libraries under `apps/gpui-android/app/src/main/jniLibs`
  were not removed; they are source packaging inputs, not generated build
  output.

## Runtime observations

The emulator initially contained a debuggable `com.anibox.tv` package,
version `2.9.6.3`, API 34, ABI set `x86,armeabi-v7a,armeabi`. AniBox and
AniSub reported the same installed signer digest (`5988ed7c`), but the
pre-existing installed APK SHA-256 (`ee9983c8…`) did not match the local
AniBox debug APK. To remove that ambiguity, AniBox was built exactly once
from its current source and installed. The post-build installed SHA-256
matched the built APK exactly:
`d5b5ff19a608faca0dffbfc28d41f199908f8eb71838c55c0000a8fea064fdba`.

The AniBox harness was run once before and once after the SHA-matched install.
The post-install run passed APK identity verification but failed the harness
foreground assertion. A direct read-only activity dump afterwards showed
`com.anibox.tv/.player.PlayerActivity` in the foreground, so this assertion is
a harness timing/foreground-detection failure, not a promoted runtime pass.

Manual player control on the pre-existing package did verify that AniBox
accepted the subtitle file when addressed through an app-private `file://`
URI:

- `debug_subtitle_import_ready active=true`
- `debug_subtitle_request_select accepted=true`
- `debug_subtitle_selected offset=0`

After the SHA-matched current-source install, the player reached `ready` and
started the fixture HLS stream, but the subtitle import path remained in a
buffering/player transition. The current run produced no
`debug_subtitle_selected`, `anisub_text_speech`, `STARTED`, or `FINISHED`
event. AniBox's update gate also retained `anisub=FAILED`. This is a runtime
fixture/lifecycle failure, not evidence that AniSub's service path is correct
or incorrect.

### Controlled Binder probe

To separate the AniBox player/fixture problem from the service transport, the
existing test-only `apps/android/contract-client` was built once with JDK 17
and the configured Android SDK, installed, and launched against the same
AniSub APK. The client UI recorded:

- `CAPABILITIES` received from `AniSubService`;
- `ERROR VOICE_PACK_MISSING` for the requested AI mode;
- `STALE` replies for the intentionally bounded synthetic session after the
  initial rejection.

`dumpsys activity services com.anisub.runtime` also showed
`hasBound=true`, a live `BinderProxy`, and the bound client
`com.anibox.tv.debug`. This proves the Messenger/Binder boundary can be
created by a client accepted by the debug runtime. It does not prove speech:
the AI voice pack was not installed, and no `STARTED`/`FINISHED` was expected.
The test client package and its fixture file were removed after the probe.

## Decision

**BOUNDARY NOT PASSED.** No AniSub source change is justified by this run.
The next real integration gate must make the current AniBox player fixture
complete the subtitle import/selection transition, then prove one session
from AniBox `OPEN/CUES` through AniSub terminal speech events. The dense-cue
no-drop requirement remains open until the producer supplies real cue ends or
a timeline batch.

## Verification status

- Prior Phase 15 full Android unit tests and `lintDebug`: PASS; no source was
  changed in this phase, so they were not rerun solely for cleanup.
- Phase 16 emulator integration: NOT PASSED. APK identity was verified after
  the controlled AniBox build, but the player fixture did not complete subtitle
  selection and no AniSub event delivery was observed.
- Controlled Binder probe: transport PASS; speech PASS is not claimed because
  the AI voice pack was missing.
- Generated build outputs: CLEAN.
