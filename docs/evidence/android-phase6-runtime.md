# Android Phase 6 runtime evidence — 2026-12-02

## Environment

- Isolated Android TV API 30 x86 AVD: `anisub-phase6-tv-api30`.
- Serial used for every device command: `emulator-5556`.
- Runtime started with `-no-window -no-audio`; this is functional timing evidence,
  not an acoustic listening or speaker-quality test.
- Debug AniSub APK and the separate test-only same-signer client
  `com.anibox.tv.debug` were installed. The client is visible to the runtime on
  Android 11 through its explicit package query.
- English sherpa-onnx voice pack was installed only after an explicit debug
  harness `install-pack --lang en` action. The native log reported the verified
  voice model loading and `voice_ready`; no native-link failure occurred.

## Timing reproduction and fix

The first real 8-cue run exposed a repeatable scheduling problem: all 8 cues
started and finished, but the dense second cue finished at 14.383 s while the
next cue was due at 14.000 s. The next `STARTED` arrived at 14.413 s (+413 ms).
The same run also had a +214 ms late cue. There were no silent drops.

Root cause: known cue ends were limited to a relative auto-rate ceiling of 1.15x,
while the serial one-active-utterance pipeline could not fit dense subtitle text
in a 2.5 s slot. The fix keeps the user rate for fitting slots, uses the normal
relative adjustment first, and permits a bounded absolute rate up to 1.8x only
when a known end requires it. Text is not truncated or discarded.

## Post-fix emulator runs

The contract client measures from the PLAY monotonic anchor to the runtime's
first-PCM `STARTED` event and logs `FINISHED` elapsed time. Every accepted cue
below had exactly one `STARTED` and one `FINISHED`; no `ERROR` or `EXPIRED` reply
appeared in the UI dump.

| Run | Accepted | Started/finished | Start deltas | Result |
|---|---:|---:|---|---|
| 8 cues | 8 | 8/8 | 118, 24, 20, 20, 13, 25, 15, 19 ms | max/p95 sample 118 ms |
| 12 cues | 12 | 12/12 | 8, 11, 7, 16, 8, 14, 10, 10, 7, 12, 8, 16 ms | max/p95 sample 16 ms |
| 16 cues | 16 | 16/16 | 16, 11, 4, 5, 7, 14, 104, 13, 10, 10, 18, 6, 20, 20, 5, 7 ms | max/p95 sample 104 ms |

The 16-cue run exercises the protocol maximum of 16 cues per CUES message and
the runtime's bounded timeline/lookahead path. These are emulator samples, not a
universal device guarantee.

## Verification gates

- `testDebugUnitTest`: **PASS**, 182 tests, 0 failures, 0 errors.
- `RatePolicyTest`: **PASS**, including dense-slot bounded acceleration.
- `lintDebug`: **PASS**, zero issues.
- ARM `assembleDebug`: **PASS**.
- x86 emulator `-PemulatorAbi=x86 assembleDebug`: **PASS**.
- unsigned ARM `assembleRelease`: **PASS**.
- contract-client `assembleDebug`: **PASS**.
- Node checks: **PASS**, 11 syntax modules and 34/34 tests.
- legacy Java admission gate: **PASS**, 4,296 checks.
- Read-only AniBox canonical AniSub contract suite
  (`:app:testDebugUnitTest --tests com.anibox.tv.anisub.*`): **PASS**, 351 tests,
  0 failures, 0 errors.
- `git diff --check`: **PASS**.

## Remaining gates

This evidence does not close physical-device audio quality, signed release
acceptance, or live interoperability with the production AniBox APK. ML Kit
translation on Android TV also remains a provider/legal release gate. Those must
be resolved and exercised before claiming production readiness.

The canonical AniBox source is protocol-compatible for minor 2 (`voiceLang`,
`timeline`, and bounded cue fields). Its direct Media3 adapter creates a cue
with `endMs=-1`, but `AniSubPlayerAddon.onCues()` immediately wraps it with
`startMs + ExternalCueSource.speakWindowMs(text)` before sending, so the
known-end rate policy applies to direct text too. The direct path still sends
only the visible snapshot and its admission/backpressure behavior has not been
exercised with a real production player and dense/multi-cue track. AniBox source
remains outside this AniSub task's edit scope.
