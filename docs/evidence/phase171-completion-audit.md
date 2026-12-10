# Phase 171 evidence — AniSub completion audit

Date: 2026-12-06

This matrix is reconciled against the current source, latest phase receipts and
the Definition of 100% in `docs/anisub-100-percent-blueprint.md`.

| Requirement | Status | Current authoritative evidence | Missing gate / boundary |
|---|---|---|---|
| AniSub-owned module boundaries and dependency direction | PASS (source-level) | `docs/system-design.md`, `docs/file-map.md`, Android/Rust module layout | Real release integration does not change ownership rules |
| Subtitle normalization, bounded timeline and stale-result invalidation | PASS (source/test) | Phase 166 control-lane receipt; Android JVM suites; root `40/40` | Physical playback still required for acoustic claim |
| Translation lifecycle and translation-to-narration routing | PARTIAL | Phase 165 ML Kit/model and contract evidence; Phase 92/95 restart/retirement receipts | Real-device quality/latency and signed-pair playback |
| TTS/AI engine lifecycle and callback exactly-once behavior | PARTIAL | Phase 164 emulator voice-pack session; Phase 166 `99/99`; model restart/rollback receipts | Signed target device acoustic, thermal, RAM and long-session gates |
| Model integrity, quota, atomic install, quarantine and rollback | PASS (source/emulator lifecycle) | Phases 83, 86, 97, 113–123; current model tests | Signed catalog/data publication and target-device rollback |
| Android caller trust and protocol major 1/minor 2 compatibility | PASS (source/JVM) | `CallerTrustReleaseGateTest`, `ContractTest`, `ProtocolMinor2Test`, `AniBoxClientCompatibilityTest`, `AniBoxParserCompatTest` | Real signed AniSub + released signed AniBox installation |
| GPUI Rust owner UI and bounded JNI bridge | PASS (emulator) | Phase 169 RED/GREEN, four-ABI rebuild, API-34 x86 screenshot; DPAD_CENTER/ENTER opened Settings | Physical TV/accessibility evidence |
| Android TV states and D-pad UX | PARTIAL | Rust render-plan tests, Settings UI tests, Phase 169 screenshot/input receipt | Target hardware focus/accessibility/acoustic review |
| Bilingual projection | PARTIAL | Phase 80/82 owner projection and Phase 165 translation contract | Live signed AniBox bilingual cue screenshot/playback |
| OCR/ASR Android capture | BLOCKED by boundary | Phase 158 metadata-only producer seams | Authorized consented frame/audio producer from player boundary |
| Hard-subtitle masking/removal | NOT AniSub-owned | Blueprint and system-design boundary | Must be implemented by player/compositor owner, not AniSub |
| Windows/Chrome companion parity | PARTIAL / outside APK critical path | Existing desktop/adapter docs and tests | Installed-browser and supported-profile runtime evidence |
| Rust/Java/root test, typecheck, lint and format gates | PASS (current source) | Rust tests/format/clippy, Android `408/408` + `lintDebug`, root `40/40` + `15 modules` | No open source gate found in this audit |
| Release packaging | PASS (unsigned preflight) | Phase 170 `assembleRelease`, R8 and native integrity | Production signing material |
| Signed APK installation and real target playback | BLOCKED / NOT VERIFIED | Phase 170 `release Config: null`; unsigned APK rejected by `apksigner` | Owner-provided production signer and target device |

## Current conclusion

AniSub is materially implemented and verified through source, JVM, Rust and
API-34 emulator gates, but it is not a 100% production-release artifact. The
remaining blockers are external/contract-bound rather than a reason to loosen
tests: production signing, real target hardware and a live released AniBox
pair. OCR/ASR capture and hard-sub masking remain explicitly gated by ownership
and consent boundaries.

AniBox was not modified in this phase.
