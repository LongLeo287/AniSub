# Phase 58 bounded AI load cancellation evidence

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

## Finding and fix

The engine's `LOAD_DEADLINE_MS` changed the public state to `FAILED`, but the
native sherpa warm-up still received an always-false cancellation callback. A
slow native generation could therefore continue after the deadline and keep a
model lease or loader generation alive unnecessarily.

The load path now owns a per-generation cancellation token. The deadline and
`unload()` signal that token, the sherpa warm-up observes it, and a cancelled
warm-up is rejected before pipeline creation/promotion. The existing generation
check still discards late results and prevents an old load from becoming READY
after a newer session.

## TDD and source gates

- Task packet written before the source test:
  `docs/tasks/ANISUB-PHASE58-2026-12-03.md`.
- RED: `AiSpeechEngineSourceTest` failed because the deadline/unload token and
  cancellation-aware warm-up were absent.
- GREEN: focused `AiSpeechEngineSourceTest` passed.
- Full Android unit suite: `240` tests, `0` failures, `0` errors, `0` skipped.
- `lintDebug`: BUILD SUCCESSFUL, `0` errors and one existing/non-blocking
  `RedundantLabel` warning in `AndroidManifest.xml`.
- Static scan found no remaining unbounded voice warm-up `() -> false` or
  `CountDownLatch.await()` in Android main Java sources.

## Real emulator smoke

One bounded debug x86 APK was assembled, installed with `adb install -r`, and
run on `emulator-5554` with the existing verified VAIS pack. The real
sherpa-onnx CPU path completed:

```text
voice_ready id=vais1000 language=vi
engine READY lang=vi
speak vi STARTED
speak vi FINISHED, audio 3526 ms; segments=1 discarded=0 failures=0 rtf=0.147
```

The APK SHA-256 was
`B72592A9F7DF92BE08174D45483D00E0E507F0E88FDFF89BF022AA803B8157F3`.
This is emulator execution evidence, not physical acoustic/P650 evidence.

## Cleanup and boundary

No AniBox source, protocol, subtitle scheduling, catalog, URL, token, signing,
or release asset was changed. The emulator app was force-stopped and the exact
Android build output directories were removed. Physical acoustic/P650,
signed-device, compatibility-matrix, and publication gates remain **OPEN**.
