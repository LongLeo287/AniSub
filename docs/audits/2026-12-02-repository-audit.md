# AniSub repository audit — 2026-12-02

## Scope

Reviewed the `main` checkout at commit `803aef1` after cloning
`https://github.com/LongLeo287/AniSub` into `D:/LongLeo/Ani/AniSub`.

The audit covered the repository rules, canonical system design, protocol, Android runtime,
model/voice management, desktop/Node gates and the current local test commands. AniBox was not
modified.

## Evidence

- `node scripts/check.mjs`: PASS — 11 modules checked.
- `node scripts/test.mjs`: PASS — 34/34 tests.
- Android legacy admission gate: PASS — 4,296 checks.
- `AutoDownloader` consent/retry smoke: PASS — paused controller neither starts nor schedules a
  retry after `finished(false)`; explicit resume starts once.
- `CallerPolicy` release/debug trust smoke: PASS — exact package/signer matrix and shared-UID
  rejection.
- `CallerTrustReleaseGateTest`: PASS — 9/9 direct JUnit tests with cached JUnit 4.13.2.
- Service trust-before-Bundle static check: PASS — no process-UID shortcut remains and trust is
  evaluated before `message.getData()`.
- `contract-client` source/static check: PASS — test-only `com.anibox.tv.debug` client sends
  bounded HELLO/session traffic; separate debug APK build and isolated emulator contract run PASS.
  Production AniBox interoperability remains NOT VERIFIED.
- Android Gradle unit tests: PASS — cached Gradle 8.13 + Microsoft JDK 17, `testDebugUnitTest`,
  182 tests.
- Android debug APK: PASS — `assembleDebug` for `arm64-v8a` + `armeabi-v7a`; emulator-only
  `-PemulatorAbi=x86` also builds.
- Android lint/release build: PASS — `lintDebug` has zero issues and `assembleRelease` produces
  the expected unsigned ARM artifact. Release signing is intentionally not claimed.
- Android native payload: PASS — `tools/fetch-native.ps1` verified the pinned sherpa-onnx 1.13.8
  archive and per-ABI `.so` size/SHA-256 before installation into Git-ignored storage.
- Emulator playback/contract: PASS for the isolated Android TV API 30 x86 AVD after Phase 6;
  8/8, 12/12 and 16/16 accepted cues each produced one STARTED and one FINISHED with no
  ERROR/EXPIRED, and post-fix maximum start deltas were 118/16/104 ms. This is `-no-audio`
  functional evidence only; physical-device acoustic quality and production AniBox interoperability
  remain NOT VERIFIED. See [Phase 6 evidence](../evidence/android-phase6-runtime.md).

## Findings

### P1 — Automatic first-run downloads bypass explicit consent

`RuntimeHost.startAutoDownloads()` kicks the default voice and Vietnamese translation model as
soon as the application/service starts. The implementation comments explicitly say “without a
consent prompt”. This can start network and storage activity merely because AniBox binds to the
service, even before the user chooses narration.

The repository's newer protocol draft says no model automatically loads/downloads because a peer
submitted `OPEN`. The corrective slice disables the startup kick, pauses both retry controllers
until explicit opt-in, and makes translation auto-download default to off. User-confirmed settings
actions remain available. Store reset also no longer resumes a retry controller implicitly.

Status: FIXED in this checkout; AniBox behavior is unchanged and must be rechecked against the
companion UX before release.

### P1 — ML Kit Translation on Android TV is a release gate

The Android APK packages ML Kit Translation and advertises translation on TV. Google's [current
ML Kit Translation usage guidelines](https://developers.google.com/ml-kit/language/translation/translation-terms)
restrict use on embedded devices such as TVs without prior written permission.

This is not silently changed in the corrective slice because replacing the provider changes the
minor-2 capability contract. It remains BLOCKED for production until one of these is selected:

1. obtain and record the required permission;
2. disable ML Kit translation on TV and advertise unavailable; or
3. replace it with a reviewed offline provider that satisfies Android TV, license and resource
   gates.

### P2 — Binder death registration can throw during HELLO

`AniSubService` calls `linkToDeath()` without a local `RemoteException` guard. If the peer dies
between the binder comparison and registration, the service can take the malformed/error path
instead of disconnecting cleanly. The corrective slice treats this as a transport loss and guards
unlink as well.

Status: FIXED in this checkout.

### P1/P2 — Debug service shortcut bypassed caller policy

The service had a debug-only early return that trusted any message whose UID matched AniSub's own
process UID. That bypassed the documented `UID -> exact package -> same signer` rule. The service
now always delegates to `CallerPolicy`; debug builds still allow only `com.anibox.tv.debug` through
the same-signer path. The debug harness's Messenger session now launches the separate test-only
`apps/android/contract-client` package instead of relying on the removed in-process bypass.

Status: FIXED in Phase 2; isolated debug-client instrumentation passed in Phase 6, while
production AniBox interoperability remains NOT VERIFIED.

Phase 3 started with a fidelity review of the playback path. The system-TTS branch was found to use
raw cue text while the AI branch used normalized text, allowing ASS/HTML markup to reach system TTS.
The branch now uses the same `TextCleaner` output in both modes; isolated emulator timing passed
in Phase 6, while physical-device audio-quality acceptance remains NOT VERIFIED.

Phase 3 pure UTF-8 JVM subset: PASS — 27 tests covering text normalization, timeline ordering and
seek epochs, cue de-duplication, rate policy and lossless text splitting. Static source check also
confirms raw `job.text` is no longer passed to speech.

Phase 4 pure UTF-8 AI subset: PASS — 24 tests covering PCM sanitization/clipping, rate adaptation,
lossless Unicode segmentation, stale-PCM cancellation after stop, bounded lookahead, timeout,
provider failure and terminal completion behavior. Native sherpa invocation, AudioTrack and
isolated-emulator sync now have Phase 6 evidence; physical-device sync and audio quality remain
NOT VERIFIED.

Phase 5 remediation: PASS — `ModelStore` rejects redirected roots while accepting the Windows 8.3
parent alias used by the JVM test path; `RuntimeHost` rejects a redirected `files/voices` root; and
Binder death callbacks are bound to the active peer generation. The full Android suite is now 182
tests with zero failures.

### P2 — Service-owned progress executor was not shut down

`AniSubService` owns a non-daemon single-thread executor for DownloadManager progress polling but
did not shut it down in `onDestroy()`. Repeated bind/unbind or service teardown can retain a worker
and pending callbacks longer than the service lifetime.

Status: FIXED in this checkout.

### P2 — Android build/release evidence is workstation-dependent

The repository still does not contain a Gradle wrapper and the native JNI payload is fetched into
an ignored directory, so a clean machine cannot reproduce the build without the owner toolchain.
This workstation now has a verified SDK/JDK/Gradle path and produced debug APKs plus 182 passing
Android unit tests. Lint and unsigned release build also pass; release signing is not claimed.

Status: PARTIALLY CLOSED for local debug/unit evidence; OPEN for reproducible release tooling.

Phase 5 follow-up: the SDK was installed under `D:/LongLeo/AndroidSdk`, native payload verification
passed, and both runtime/contract-client APK builds passed. See
[`ANISUB-PHASE5-2026-12-02.md`](../tasks/ANISUB-PHASE5-2026-12-02.md).

### P2 — Product documentation overstates readiness

README and roadmap text mix implemented Android narration, staged voice catalogs, emulator evidence,
and pending hardware/release gates. The repository does record many limitations, but the top-level
product description still reads as if the TV product is broadly ready.

Status: OPEN. The next documentation pass should label every capability as `PASS`, `NOT VERIFIED`,
`PENDING_REVIEW` or `BLOCKED` and remove release-like wording from unverified paths.

## Architecture disposition

Keep the current protocol, caller trust boundary, model integrity checks and bounded session logic.
Continue treating Android narration as the first product. Keep translation, OCR/ASR and true
multi-speaker dubbing behind separate capability gates. Do not make AniBox depend on an unverified
provider or edit AniBox as part of this repository task.

## Next work

1. Decide the Android-TV translation provider/gate.
2. Restore a reproducible Android build path and fetch native artifacts only into ignored storage.
3. Run a signed-release verification and APK signer gate on the verified Android toolchain.
4. Perform the remaining signed-release and physical-device integration pass for install, voice
   consent, Binder handshake, narration, pause, seek, reconnect and model rollback; the isolated
   emulator pass is recorded in Phase 6.
5. Only then evaluate true dubbing as a separate pre-rendered artifact pipeline.
