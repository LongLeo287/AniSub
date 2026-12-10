# Phase 56 default AI voice resolution evidence

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

## Finding and fix

The real emulator smoke before this phase synthesized successfully but logged
`voice_ready id=null` when the caller omitted `voiceId`. The pack resolver had
already selected VAIS; only the reported resident ID was wrong. This could make
the settings/runtime status omit the actual resident voice.

The fix records the resolved `VoiceCatalog.Voice.id` after `pack.voice(...)`
selects the default, while preserving explicit IDs.

## TDD and source gates

- RED: `DefaultPackProtectionTest.defaultVoiceResolutionReportsTheCatalogVoiceId`
  failed to compile because the resolver helper did not exist.
- GREEN: focused `DefaultPackProtectionTest` passed.
- Full Android unit suite: `238` tests, `0` failures, `0` errors.
- `lintDebug`: PASS, `0` errors and one pre-existing/non-blocking
  `RedundantLabel` warning in `AndroidManifest.xml`.
- `verifyNativeLibs` passed during the debug build.
- Debug x86 APK assembled once after the source fix and was removed after use.

## Real AI emulator smoke

The patched debug x86 APK was installed with `adb install -r`, preserving the
already verified VAIS pack. The debug harness ran the real sherpa-onnx CPU path:

```text
engine LOADING lang=null
voice_ready id=vais1000 language=vi
engine READY lang=vi
speak vi STARTED
speak vi FINISHED, audio 3569 ms; segments=1 discarded=0 failures=0 rtf=0.149
```

This proves the diagnostic now reports `vais1000` and that the patched APK can
load the installed model and produce a completed on-device AI utterance on the
API 34 x86 emulator. It is not a physical acoustic or P650 performance result.

The emulator's installed model and token files also matched the pinned catalog
digests: model `df1512ef...83b809f`, tokens
`87c8ef66...e47430b9` (full values are in `voice-catalog.json`).

## Cleanup and boundary

The AniSub process was stopped and both exact Android build output directories
were removed. No AniBox source, settings, catalog, token, or provider URL was
changed. Physical acoustic timing, signed release, compatibility matrix, and
publication remain **OPEN**.

