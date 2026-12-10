# Phase 149 evidence — smoke compatibility gate

Date: 2026-12-06

## Scope

The voice-pack smoke path now acquires the verified installed manifest and
applies the same fail-closed Android API, runtime ABI, provider and provider-API
compatibility contract as normal engine load before `EspeakData.prepare` or
`SherpaSynthesizer` construction. An incompatible candidate therefore cannot
be promoted through smoke as a READY pack and repeatedly fail later during
playback.

No AniBox, protocol, catalog, version, signing, model data, native binary, UI
or playback scheduling file was changed.

## TDD receipt

- RED: the new `AiSpeechEngineSourceTest` failed `1/10`; the smoke method had no
  compatibility gate after the method boundary.
- GREEN: the focused `AiSpeechEngineSourceTest` passed `10/10` after the gate
  was added.

## Verification

- Focused Gradle test:
  `:app:testDebugUnitTest --tests com.anisub.runtime.ai.AiSpeechEngineSourceTest`
  — PASS, `10/10`.
- Full Android JVM suite plus lint:
  `:app:testDebugUnitTest :app:lintDebug --offline` — PASS, `383/383` JVM
  tests across `51` suites, zero failures/errors; lint passed.
- Native integrity gates remained part of `preBuild` and both passed during the
  full run.

The first full command used JDK 17 and `D:\Android\Sdk`; no APK was assembled.
The generated Android output was cleaned after the receipt.

## Open gates

Signed APK installation, physical Android TV screenshots, model/voice download
on a target device, acoustic timing, provider quality and live signed AniBox
narration remain **NOT VERIFIED**.
