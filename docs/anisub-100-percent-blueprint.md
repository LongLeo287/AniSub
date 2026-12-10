# AniSub 100% blueprint

Date: 2026-12-03 (Asia/Ho_Chi_Minh)  
Status: target foundation, not a production-readiness claim

This document is the implementation handoff for AniSub-owned work. It does not
authorize or modify AniBox. A capability is complete only when its source,
tests, platform evidence and release gate are all green; a passing unit test is
not hardware or acoustic proof.

## 1. Product boundary

AniSub owns:

- cue normalization, deduplication, timeline admission and media-clock logic;
- language detection, local translation and speech synthesis;
- voice/model catalog, integrity, storage quota, leases, rollback and smoke
  validation;
- authenticated Android service transport and callback lifecycle;
- the standalone Rust/GPUI user interface and its Android bridge;
- Windows/Chrome provider adapters where they remain explicitly supported;
- privacy, bounded queues, diagnostics and test/release evidence.

AniSub does not own:

- AniBox video playback, media catalog, source URLs or player settings;
- video-frame/audio capture from another application;
- hard-subtitle removal in the video compositor;
- AniBox installation, update catalog or release publication.

## 2. Verified baseline and maturity

State vocabulary: `IMPLEMENTED` means source and focused tests exist;
`PARTIAL` means an important platform or integration gate is missing;
`PROPOSED` means target design only; `UNVERIFIED` means the evidence is stale or
not available; `BLOCKED` means an external prerequisite prevents completion.

| Capability | Current state | Evidence boundary | Target definition of done |
|---|---|---|---|
| Android narration runtime | PARTIAL | Android JVM suite and emulator receipts; no physical acoustic proof | signed APK narrates real playback without late/duplicate/missing cue |
| Subtitle normalization and timeline | IMPLEMENTED | pure-Java tests, Phase 63/64 receipts | property/integration coverage for all control and expiry transitions |
| Translation | PARTIAL | ML Kit adapter, model lifecycle tests | consented model install plus real-device latency/quality gate |
| AI TTS engine | PARTIAL | sherpa/Piper source and smoke tests; TV RTF pending | voice load, synthesis, cancellation and thermal/RAM gate on target TV |
| Voice/model lifecycle | IMPLEMENTED/PARTIAL | integrity, atomic install, lease and rollback tests | signed catalog/data release, restart/update/rollback evidence |
| Android caller trust | IMPLEMENTED/PARTIAL | source and compatibility tests | real signed AniSub + signed client installation test |
| Rust/GPUI state bridge | IMPLEMENTED/PARTIAL | Rust tests, clippy, x86/API34 emulator render and screenshot; physical TV/accessibility still pending | rendered TV UI screenshot plus input/focus/accessibility checks on the target profile |
| Android TV UX/settings | PARTIAL | source and lint evidence | complete loading/ready/error/empty/update states with D-pad navigation |
| Bilingual text output | IMPLEMENTED/PARTIAL | owner-only bounded original+spoken projection in Phase 80; external AniBox payload remains unchanged; no live real-AniBox cue screenshot yet | real signed pair and consumer compatibility fixture with a live bilingual cue |
| OCR input — Windows | IMPLEMENTED/PARTIAL | Windows capture/OCR adapters and tests; app/source selection remains gated | supported Windows profile has reproducible local OCR evidence and explicit unsupported cases |
| OCR input — Android | CONTRACT/PARTIAL/BLOCKED | bounded metadata-only producer seam and redacted fixture policy; no Android frame capture permission | only after an authorized bounded frame producer exists |
| ASR input — Windows | IMPLEMENTED/PARTIAL | Windows process-audio/Whisper adapters and tests; timestamp quality is limited | supported Windows profile has bounded capture and segment-quality evidence |
| ASR input — Android | CONTRACT/PARTIAL/BLOCKED | bounded metadata-only producer seam and timestamp/confidence policy; no Android audio capture permission | only after an authorized bounded audio producer exists |
| Hard-sub masking | NOT ANI-SUB OWNED | compositor belongs to player | only expose OCR cues/regions; no video mutation in AniSub |
| Windows prototype | PARTIAL | local harness and provider tests | explicit supported profile, no implication of Android parity |
| Release/signing | BLOCKED | unsigned/preflight evidence | owner-provided signing key and real-device release gate |

## 3. Target architecture

```text
                           AniSub APK boundary
┌──────────────────────────────────────────────────────────────────┐
│ GPUI Rust UI                                                     │
│  ScreenModel · focus/navigation · settings · status/error states  │
└───────────────┬──────────────────────────────────────────────────┘
                │ JNI/native bridge, bounded event queue
┌───────────────▼──────────────────────────────────────────────────┐
│ Android transport                                                │
│ CallerTrust · Messenger router · sequence/revision guards        │
└───────────────┬──────────────────────────────────────────────────┘
                │ deep runtime interface
┌───────────────▼──────────────────────────────────────────────────┐
│ Session runtime                                                   │
│ SessionGate · CueIntake · CueTimeline · ClockAnchor              │
│ TranslationScheduler · NarrationPipeline · SpeechLifecycle       │
└──────┬───────────────────┬───────────────────┬──────────────────┘
       │                   │                   │
┌──────▼─────┐     ┌───────▼──────┐    ┌───────▼─────────┐
│ Translation │     │ TTS/Audio    │    │ Model plane     │
│ ML Kit/local│     │ sherpa/Piper │    │ catalog/store   │
│ language ID │     │ system test  │    │ integrity/lease │
└─────────────┘     └──────────────┘    └─────────────────┘
```

Dependency direction:

```text
UI → bridge/transport → runtime → provider ports
runtime → protocol DTOs and model access ports
model adapters → model-manager interfaces
providers → injected ports; never create Android UI or read AniBox state
```

The Rust UI and Java runtime must communicate through a small, bounded,
revision-aware event interface. UI state is a projection, never the source of
truth for speech, playback position or model readiness.

## 4. Core invariants

1. A cue identity is spoken at most once per session/revision epoch unless an
   explicit seek/restart opens a new eligibility epoch.
2. A known-ended cue never enters speech after `endMs`; late work is reported,
   not silently discarded.
3. Control invalidation precedes async result acceptance. Stale translation,
   model, TTS and callback results cannot mutate current state.
4. Every accepted speech has one terminal outcome. Duplicate or stale terminal
   callbacks are harmless.
5. All queues, caches, model downloads and event bridges have explicit limits.
6. Subtitle text, captured media, credentials and model paths never enter
   diagnostic logs.
7. Model updates are verified, staged, atomic, load-leased and rollback-safe.
8. The UI may display only current-session data and must fail closed on malformed
   or stale service events.

## 5. Feature delivery order

### Track A — runtime correctness

- A1: finish timeline/control property coverage, including reconnect and
  provider callback races.
- A2: prove translation lookahead, cancellation, model wait and error recovery
  with deterministic integration fixtures.
- A3: prove narration output timing on target hardware; record RTF, first-audio
  latency, memory, thermal and long-session behavior.

### Track B — model and engine plane

- B1: reconcile catalog, installed descriptor and native engine lifecycle at
  process restart.
- B2: add explicit model compatibility/ABI checks and safe downgrade/rollback
  receipts.
- B3: close voice-pack publication and license evidence only after owner
  approval; never publish from an APK build task.

### Track C — Rust/GPUI product UX

- C1: replace placeholder screen copy with a tested state model: disconnected,
  connecting, model missing, downloading, ready, narrating, paused, error and
  privacy/consent states.
- C2: implement TV D-pad focus graph, readable typography, reduced-motion-safe
  feedback and bounded error recovery.
- C3: build the GPUI APK, capture screenshots on the target emulator/device and
  run visual/accessibility review. No screenshot means UI remains
  `UNVERIFIED`.

### Track D — optional input capabilities

- D1: define an AniSub-owned OCR adapter interface and test it with bounded,
  redacted frame fixtures. It remains unusable until an authorized frame
  producer exists.
- D2: define an ASR adapter interface and timestamp confidence/segment policy.
  It remains disabled without an authorized audio producer.
- D3: keep direct soft subtitle input first; OCR is fallback for hard subtitles;
  ASR is fallback when no usable subtitle text exists. Phase 159's pure router
  enforces this ordering without switching sources after an in-flight failure.

### Track E — release and operations

- E1: reproducible Android build/toolchain and dependency provenance.
- E2: signed APK install, caller trust, model download, rollback and real
  narration playback on a target device.
- E3: release checklist, evidence index, version/versionCode policy and
  recoverable rollback procedure.

## 6. External prerequisites and gates

| Gate | Owner | State | What closes it |
|---|---|---|---|
| Physical TV/P650 | owner/device | BLOCKED/UNVERIFIED | connected target and recorded run |
| Signed AniSub APK | owner/release | BLOCKED | keystore and signer verification |
| AniBox compatibility | AniBox owner + AniSub contract | PARTIAL | fixture row plus real signed pair |
| Frame/audio capture | player boundary | BLOCKED | explicit consented bounded producer |
| English/extra voice publication | owner/release | PENDING | approved data release, not automatic upload |
| GPUI screenshot review | AniSub | PASS/EMULATOR-ONLY | retain screenshot and add target-device/accessibility evidence |

These gates do not block pure-runtime unit work, but they prevent a `100%`
release claim.

## 7. Definition of 100%

AniSub is complete only when:

- all AniSub-owned source modules have one documented owner and dependency
  direction;
- runtime, model, provider, transport and UI contracts have tests at their
  public seams;
- Android JVM, Rust format/test/clippy, root syntax/contract, lint and release
  checks are green;
- GPUI has screenshot and D-pad evidence;
- a signed APK passes install, consented model download, narration, pause, seek,
  speed, reconnect and rollback on a real target;
- all unimplemented or AniBox-dependent features are explicitly gated rather
  than advertised as present.

## 8. Immediate implementation handoff

Phase 80 completed the owner-UI bilingual projection without changing the
AniBox wire contract. The next packets should close Track B1/A2 and the
real-device gates in small TDD slices: model restart/rollback evidence,
translation/TTS timing on target hardware, and signed-pair compatibility.
Phase 158 now defines the bounded, metadata-only Android OCR/ASR producer
seams and stale-result policy. OCR/ASR capture and hard-sub masking remain
explicitly gated by an authorized producer and are not silently treated as
implemented.
