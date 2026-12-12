# AniSub roadmap

2026-12-02 AniSub repository audit and Phase 7 checkpoint:
startup/bind no longer kicks voice or translation downloads; retry controllers are paused until
explicit opt-in, store reset does not resume one implicitly, and the consent contract has a JVM
test. Node syntax/34 tests, the legacy 4,296-case Java gate, Android Gradle unit tests (182),
native integrity verification, ARM debug APK, emulator-only x86 debug APK and isolated contract
client APK, lint and unsigned release build all pass on the owner workstation. The isolated
Android TV API 30 x86 emulator now exercised the real Binder contract and verified English
sherpa-onnx runtime: 8/8, 12/12 and 16/16 cues each started and finished without an error; post-fix
start deltas were at most 118/16/104 ms respectively. This is emulator functional evidence only.
Physical-device audio quality, production AniBox interoperability and signed release acceptance
remain **NOT VERIFIED**. ML Kit Translation on Android TV remains a provider/legal **BLOCKED** gate. No AniBox
source, release signing or device claim is part of this checkpoint. See [audit](audits/2026-12-02-repository-audit.md) and
[Phase 1 task](tasks/ANISUB-PHASE1-2026-12-02.md).
[Phase 2 task](tasks/ANISUB-PHASE2-2026-12-02.md) removes a debug-only caller-trust bypass; the
same package/signer policy now applies before every service Bundle decode. A separate test-only
`com.anibox.tv.debug` contract client replaces the old in-process Messenger shortcut; runtime and
client APK builds pass, while isolated emulator interoperability remains pending device evidence.
[Phase 3 task](tasks/ANISUB-PHASE3-2026-12-02.md) aligns system and AI speech on normalized cue
text; timeline/rate correctness still requires Android playback evidence.
[Phase 4 task](tasks/ANISUB-PHASE4-2026-12-02.md) validates stale-PCM cancellation, bounded
inference/output, lossless segmentation and rate limits in the pure JVM layer; native/device
performance remains pending.
[Phase 5 task](tasks/ANISUB-PHASE5-2026-12-02.md) verifies the pinned native payload, restores a
local Android build path and passes the runtime/contract-client debug builds plus 182 Android unit
tests; isolated emulator interoperability and signed release acceptance remain pending.
[Phase 6 task](tasks/ANISUB-PHASE6-2026-12-02.md) records the isolated emulator contract run and
the known-end rate correction. Read-only source review confirms AniBox's direct Media3 path wraps
visible text cues with a bounded end window before sending; hardware/acoustic/production-player/
signed-release gates remain open.
[Phase 7 task](tasks/ANISUB-PHASE7-2026-12-02.md) adds direct AniBox debug-player evidence: the
Vietnamese pack loaded in sherpa-onnx, the basic fixture produced 5/5 ordered cue appearances and
5/5 accepted/shown speech lifecycles, and pause/seek cancellation was observed. A dense 12-cue
fixture exposed the remaining producer-contract gap: direct Media3 sends a visible snapshot with
synthetic end windows, not real cue end/timeline data. AniSub now expires known-end active work and
reports removed snapshot cues as `ERROR/EXPIRED`, but dense narration remains **NOT PASSED** until
the producer supplies timing data and the path is reverified. A later audio-enabled AVD check loaded
VAIS-1000 through sherpa-onnx and AudioFlinger and completed an 8/8 Vietnamese contract session
(STARTED delta +8..+20 ms, no ERROR/EXPIRED); a fresh direct-player recheck returned `cues=0`, so
it is not promoted as new direct-player PASS evidence.

[Phase 8 task](tasks/ANISUB-PHASE8-2026-12-02.md) records the new TDD/typecheck/lint/screenshot
gates and adds a renderer-agnostic Rust UI state boundary; its implementation and later
`ScreenModel` tests pass the Rust fmt/check/test/clippy gates. [Phase 9](tasks/ANISUB-PHASE9-2026-12-02.md)
now proves a minimal GPUI Rust Android host on an isolated API 34 x86 TV AVD: Vulkan/GL adapters
were enumerated, GPUI opened the window, and the inspected screenshot renders the title, status and
active cue. This is a **SPIKE PASS**, not a production UI migration: `SettingsActivity`, AniBox
playback wiring, release-size trimming, physical arm64 runtime and subtitle/audio correctness
remain open. The original API 30 AVD is not a valid GPUI renderer gate because it exposes no ES 3
surface and no physical Vulkan device. See the [Phase 9 evidence](tasks/ANISUB-PHASE9-2026-12-02.md).

[Phase 10](tasks/ANISUB-PHASE10-2026-12-02.md) adds a typed Rust `ServiceEvent` boundary with
session/revision checks and a no-empty-cue rule; its test-first red run and 7/7 Rust tests pass.
It is **BOUNDARY PASS / WIRING OPEN**: Android Messenger/JNI delivery, same-signer lifecycle,
real service events and SettingsActivity migration remain unimplemented.

[Phase 11](tasks/ANISUB-PHASE11-2026-12-02.md) adds a strict Java Messenger callback decoder with
test-first evidence and 4/4 JVM tests. It is **DECODER PASS / BINDER-JNI OPEN**. The standalone
GPUI package remains intentionally unauthorized by `CallerPolicy`; the next integration must
package the Rust UI with the AniSub owner UID or introduce a separately reviewed same-signer
identity rather than weakening caller trust.

[Phase 12](tasks/ANISUB-PHASE12-2026-12-02.md) adds the narrow owner UID/package/signature rule;
the external release allow-list remains exactly `com.anibox.tv`. [Phase 13](tasks/ANISUB-PHASE13-2026-12-02.md)
packages GPUI into the owner APK and wires Java Messenger → bounded decoder → JNI → Rust
`RuntimeState`; targeted tests, clippy, x86 TV AVD render and screenshot passed before generated
outputs were cleaned. This is **OWNER-BRIDGE SPIKE PASS / PRODUCTION ACCEPTANCE OPEN**: no full
AniBox session event proof, dense timing pass, physical audio pass or signed release claim.

2026-10-08 ANISUB-005 ([task](tasks/ANISUB-005.md)): **in progress**, isolated
`codex/anisub-005` branch from `f0b77f5`. Catalog/voice manager and additive Messenger 1.2
selection are being implemented with strict older-AniBox compatibility and one-model residency
gates. Intake evidence: 119 Android JUnit tests, 4,296 legacy admission checks, 34 Node tests,
debug build/lint pass. These are baseline results, not validation of the new implementation.
No AniBox changes, release, signing, commit or push in this task.

ANISUB-005 corrective checkpoint (2026-10-08): 134 Android JUnit tests pass (15 added vs intake),
debug build passes, lint 0 errors / 1 warning, legacy admission 4,296 and Node 34 tests pass.
Old-version cleanup protects LKG; catalog error recovery and voice admission tests added.
This was an intermediate checkpoint, not whole-task acceptance.

ANISUB-005 next checkpoint: 142 JUnit tests pass; bounded optional voice metadata/schema and
TV voice manager + AI reading controls implemented. API-34 offline D-pad/BACK smoke covers
inventory, actions, reading menus and safe download confirmation. ARM debug APK 37,091,130
bytes (+36,001 vs intake); six native entries unchanged. Catalog/storage/residency full matrix,
Cake publication availability, independent review and physical voice quality remain pending.
No AniBox client behavior is claimed for stored priority/duck preferences. Final wording rebuild
also passes; latest ARM debug APK is 37,181,719 bytes (+126,590 vs intake). See task evidence.

2026-10-08 VOICE-002 ([research](research/VOICE-002-2026-10-08.md)): primary-source
documentation complete; no additional clean-provenance male/southern/central voice below
approximately 80 MB admitted. Cake sid0/sid2 are the already owner-approved candidates;
synthetic voice-source rights/consent remain undisclosed. Consented recording and Piper
fine-tuning plan documented. No model download, training or P650 benchmark performed.

2026-10-07 ANISUB-004 ([task](tasks/ANISUB-004.md)): protocol **major 1 / minor 2** — softsub
translated on the TV (ML Kit Translate, consented models) into the voice language (vi/en), English
Piper voice pack `en-ljspeech-medium` (release `voices-en-v1` staged, not published), cues sent ahead
as a timeline with 90 s lookahead pre-translation. Evidence: 105 JUnit, gate 4,296, Node 34, lint
clean, emulator sessions on time (see apps/android/README.md). P650 hardware pending.

2026-10-07 ANISUB-AI-001 (owner reassigned AniSub to Claude; [task](tasks/ANISUB-AI-001.md)):
Android on-device AI narration implemented as the shipping **major 1 / minor 1** contract
(sherpa-onnx 1.13.8 + Piper `vi_VN-vais1000-medium`, consented verified voice-pack download,
TV settings screen, runtime same-signer trust without install-time permission). Evidence: 65 JUnit
tests, legacy 4,296-check gate, Node 30 tests, debug/lint/unsigned release builds, host x86-64 RTF
0.056-0.076. Emulator and P650 hardware measurements are pending. Major 2 remains future work.

Standalone Android M1: written System Design approved by user on 2026-10-07.
[Implementation plan](superpowers/plans/2026-10-07-android-m1.md) drafted/self-reviewed;
plan review/execution confirmation pending. No new AI code/native/model installation from this
planning stage. Tasks remain unchecked until implementation and evidence pass.

Current ownership (2026-10-07): build AniSub standalone; Claude owns the AniBox addon. No further
AniBox edits are part of this task. The separate Android companion already implements private
same-signature Messenger major 1 and system-TTS testing, not AI inference. See
[Android README](../apps/android/README.md),
[runtime design](superpowers/specs/2026-10-07-anisub-runtime-design.md) and
[addon contract](android-addon-contract.md). v2 remains a draft, not implemented.

Next Android milestones are staged: (1) verified Vietnamese AI voice, bounded model management
and negotiated settings; (2) contextual translation/terminology; (3) permissioned OCR/ASR fallback;
(4) verified optional voice/language packs and multi-speaker experiments. These are pending gates,
not a declaration of complete realtime, regional-voice or dubbing support.

2026-10-07 live-ASR corrective slice: rolling recognition/boundary context, bounded
clause assembly, live utterance retention with explicit backpressure, next-wave synthesis
during playback and compact audio-loss counters. Host compilation, 40 WPF scheduler
checks and 30 core tests pass. See live-asr-fix-validation.md for final ASR measurements
and rollout limits; this is not whole-YouTube realtime/semantic-quality acceptance.

External desktop implementation 2026-10-07: real no-player Windows host, direct Chrome companion
and native broker, selected-window OCR including local Vietnamese Latin model, continuous
selected-process ASR capture + Whisper Small, real JP→EN→VI→Turbo 48k sample, 25 regional presets.
See external-desktop.md and full-desktop-validation.md. This supersedes the earlier source-only
selector slice, not its historical evidence. Chrome installation smoke, every-game graphics,
speaker-separated dubbing, portable release and signed automatic updates remain pending.

Source/voice slice implemented and tested (2026-10-07): read-only Auto/manual window selection
and 11 installed North/South male/female preset controls reaching real synthesis. Selection
is not yet an external-media input adapter; Central voice, universal multilingual pronunciation
and captured-app narration are pending. See source-voice-validation.md for bounded tests,
independent review and explicit limitations.

| Phase | Status | Deliverable and acceptance |
|---|---|---|
| 0: design/workspace | Done: documents and folders | ownership, protocol draft, explicit implementation status; AniBox hooks removed |
| Research snapshot 2026-10-06 | Done: static source/document review only | sheet corpus screened; selected code/license findings and conditional shortlist in research/README.md; no engine acceptance implied |
| 1: portability/contracts | Partial: Node fixture + independent Android Java test host | bounded DTO/version/negative fixtures; private Messenger is not shared semantic protocol interop; production core/provider choice pending |
| 2: standalone fake runtime | Implemented/tested no-model subset; independent review pending | direct cue → fake translation → virtual speech and lifecycle/backpressure regressions run in Node; no real output/transport/AniBox dependency |
| 3: model-manager | Partial: Windows pinned installer | two explicit approved packs, complete artifact/digest verification + atomic install; corrupt/missing-manifest checks. Production leases/storage/OOM/repair pending |
| 3b: model update lifecycle | Pending | signed catalog, compatibility gates, immutable versions, staged promotion/new-session leases and rollback fixtures; no arbitrary code updates |
| 4: direct-text providers | Partial: real Windows CPU sample passed | Marian EN→VI + VieNeu Nano pinned, three synthetic translations + real WAV and process/UI smoke; representative quality, memory and p95 gates pending |
| 5: Android APK/service | Partial: major 1.2 AI narration (sherpa-onnx, on-device ML Kit translation, vi/en voices) + system-TTS test; hardware pending | 4,296 Java assertions, debug build/lint pass as recorded in Android README; AI/model manager, production settings/transport and hardware voice/resource acceptance pending; no AIDL yet |
| 6: OCR/ASR fallback | Partial: real Windows selected-input adapters | continuous process-only capture, VI/EN OCR, Whisper Small; synthetic source isolation and approved JP sample pass; capture/quality matrix pending |
| 7: AniBox addon | Client work delegated by user to Claude | AniSub supplies documented versioned contract; current major 1 test is separate from planned v2; addon/runtime compatibility and device voice/ducking evidence remain distinct |
| Windows product host | Implemented prototype; not packaged production | WPF player/SRT/VTT/overlay/controls, offline worker, revision guard and WAV ducking; 9 assertions + real player/AI smoke passed; codecs/long-video/package gates pending |
| Chrome companion | Implemented source and broker; installed-browser smoke pending | explicit main-frame TextTrack VI/EN, real Windows broker/AI pipe smoke, permission/privacy/lifecycle fixtures; no universal-site claim |
| Realtime narration/dubbing | Partial: preset narration from direct cues | short-waveform RTF measured, output requested and paused/duck restored; no acoustic latency/long-video realtime/ASR/multi-speaker/lip-sync claim |

Sync007 implemented/tested: bounded prefetch/pre-open, complete-line optional video holds,
full-wave atempo<=1.35,16-step Nano, voice-only preparation, leases and smooth ducking.
Evidence:9 parser +20 timeline/ramp +16 actual async fixture +30 existing Node assertions;
real AI smoke, first90s movie segment and final-source >60s re-test through former252s fault
region pass. Earlier fault's exact cause is unproven; whole-film/human quality remains pending.
See narration-sync-validation.md.

2026-10-07 real-film narration slice: added explicit Vietnamese-subtitle session launcher
(`Narrate-Slime.cmd` / `Start-Narration.ps1`) and AppWindow start method. Uses selected embedded
SubRip track 4 (362 cues), VI→VI/no translation. A separate Japanese-only stream-copy cache
is needed because original MKV defaults to Vietnamese audio and WPF has no audio-track selector.
Original media unchanged; this is not general automatic embedded-track integration or full-film
quality acceptance. Launch execution evidence is recorded in narration-session-validation.md.

Windows fixture executes phase-2 coordination semantics; a separate Android test companion now
exists, while shared production portability and real AI-provider acceptance remain open.
A fake provider validates coordination and cannot
establish real recognition/translation/voice quality or realtime performance. No phase is marked
complete solely because its class names exist. Commit/push/release and remote repo creation have
not occurred. Host/device evidence is recorded separately.

2026-10-07: Windows manual content profiles and request-scoped, source-gated terminology are implemented; see content-policy.md. Contextual translation, game dialogue/HUD classification and end-to-end semantic quality remain pending. Console/controller work is excluded. See content-policy-validation.md for current test evidence.

Prioritize Android direct-text Vietnamese narration/model lifecycle now; preserve the existing
Windows prototype and Chrome companion without claiming Android parity. Contextual translation,
captured-media fallback and multi-speaker dubbing follow measured provider/device acceptance.
Prepare the AniSub contract for Claude; do not implement or modify the AniBox addon here. Performance and
package-size budgets are proposed gates, never completed features. Model freshness is evaluated
without sacrificing known-good stability, resource quotas or an active video's deadlines.

2026-12-02 Phase 14: owner GPUI is modeled as a read-only observer of the
same-signature AniSub service. AniBox remains the sole command peer; observer
connect/disconnect cannot replace or reset the AniBox session, and bounded
`STARTED.text` is sent only to the owner UI. TDD routing/payload/integration gates,
with exact owner UID/package/signature required for the observer role; full Android
unit tests and lint pass. Real AniBox-session UI evidence, dense timing,
physical/acoustic, signed release and upstream optional platform-view integration
remain open; no completion claim is made.

2026-12-02 Phase 15: system TTS now receives the same cleaned subtitle text as
the AI path, preventing ASS/SSA/HTML transport markup from being spoken. TDD
source gate, full Android unit tests and lint pass. This does not close the
stronger no-drop guarantee for impossible dense slots; playback hold/mixing and
real AniBox session evidence remain open.

2026-12-02 Phase 16: one controlled x86 AniSub APK and one controlled current-source
AniBox debug APK were installed on the API-34 emulator; all generated AniSub and
AniBox build directories were removed immediately afterwards. The final AniBox
APK identity matched its local build, but the player fixture remained in a
buffering/import transition, retained `anisub=FAILED`, and emitted no AniSub
speech event. A separate controlled test-client probe did establish the
Messenger/Binder transport (`CAPABILITIES`, `hasBound=true`), but the AI voice
pack was absent so no speech lifecycle was claimed. The current-source
integration boundary is therefore **not passed**.
See [Phase 16 evidence](tasks/ANISUB-PHASE16-2026-12-02.md).

2026-12-02 Phase 17: the pinned Vietnamese VAIS-1000 pack was installed and
verified on the API-34 x86 emulator; native sherpa-onnx speech reached
`STARTED/FINISHED`, and an external same-signer Binder client completed 4/4
timeline cue lifecycles with no `ERROR/EXPIRED`. This does not prove AniBox A/V
sync because the client clock is synthetic. The current-source AniBox fixture
then hit a `MainActivity` ANR before subtitle selection, so full AniBox
integration remains **not passed**. See [Phase 17 evidence](tasks/ANISUB-PHASE17-2026-12-02.md).

2026-12-02 Phase 18: plain visible `CUES` snapshots now reconcile pending
non-timeline speech; a pending cue that disappears emits `ERROR/EXPIRED` and is
never narrated after the snapshot moves on. Already accepted active speech
continues under the existing complete-line contract. Timeline batches remain
independent.
TDD red-then-green evidence and the full 204-test JVM suite plus `lintDebug`
passed; generated build output was removed. This closes a service-side stale
snapshot defect, but does not yet pass dense capacity or real AniBox A/V sync.
See [Phase 18 evidence](tasks/ANISUB-PHASE18-2026-12-02.md).

2026-12-02 Phase 19: the built-in debug broadcast still does not load the
subtitle fixture, so a temporary direct `PlayerActivity` instrumentation
harness was used. `adb reverse` made the local MP4 reachable; the final device
run passed `OK (1 test)` and recorded `debug_subtitle_selected`, a real
`anisub_text_cue`, `voice_ready`, and `anisub_text_speech STARTED/FINISHED`
with 489 ms / 958 ms cue lag. AniBox needed a minimal integration fix to keep
an unverified manual subtitle across a same-source reload without persisting it
or weakening automatic exact-encode checks. Targeted typed subtitle tests
(16/16), debug APK assembly and lint passed. Full unit-suite retry was stopped
after a Robolectric thread leak reached `OutOfMemoryError`, so it is not a
PASS. Temporary harness/build artifacts were removed; the direct emulator
fixture gate is **PASS**, while dense multi-cue, real HLS/provider, long-video,
physical/acoustic and signed-release gates remain open. See
[Phase 19 evidence](tasks/ANISUB-PHASE19-2026-12-02.md).
See [Phase 19 evidence](tasks/ANISUB-PHASE19-2026-12-02.md).

2026-12-02 Phase 20: fixed a concrete AniBox adapter no-drop defect for
identical subtitle text at different media positions. TDD RED reproduced the
missing second cue; GREEN passed the focused test and the full
`AniSubPlayerAddonTest` class. The adapter now uses an explicit text plus 500 ms
position-bucket key, preserving short annotation updates without collapsing
later repeated lines. The identity now prefers Media3 `CueGroup.presentationTimeUs`
and only uses the bounded position bucket when that timestamp is unknown. This is a small deterministic state/control-flow slice
informed by 12-factor-agents, not a framework rewrite. `lintDebug` passed. The
unknown Media3 cue end, dense capacity, real provider, long-video, physical and
signed-release gates remain open. See
[Phase 20 evidence](tasks/ANISUB-PHASE20-2026-12-02.md).

2026-12-02 Phase 21: the producer-side timeline gap is now wired. The current
subtitle file rendered by `PlayerActivity`, including a runtime-only manual
selection for an unverified source, is passed into `SoftsubReader` and exposed
as a highest-priority exact stream candidate. A same-source runtime file change
also resets a completed empty search through `selectedSubtitleKey()`. AniSub
parses the real cue `start/end` intervals instead of relying on Media3 visible
snapshot windows. Targeted resolver/addon/persistence tests and `lintDebug`
passed. The exact-file device gate passed on `emulator-5554` (x86 API 34): a
runtime-only manual SRT produced real cue intervals and `STARTED`/`FINISHED`
for all ten fixture cues; the earlier five-cue fallback and instrumentation
`VerifyError` are retained as non-PASS attempts. Dense, HLS/provider,
long-video, pause/seek, physical/audio, and signed-release gates remain
pending. See
[Phase 21 evidence](tasks/ANISUB-PHASE21-2026-12-02.md).

2026-12-02 Phase 22: the corrected dense fixture exposed a terminal deadline
defect: started speech was being stopped and reported `ERROR/EXPIRED` when it
crossed the visual subtitle end. TDD RED/GREEN added the explicit active-speech
deadline policy; 28 related JVM tests and `lintDebug` passed, with zero lint
errors and one existing manifest warning. The rebuilt runtime APK installed,
but the post-fix device rerun produced no resolver result (`found=false`) after
one host force-stop race, so no post-fix device speech claim is made and dense
no-drop remains **OPEN**. See
[Phase 22 evidence](tasks/ANISUB-PHASE22-2026-12-02.md).

2026-12-02 Phase 23: the AniBox runtime-only manual subtitle retention bug was
fixed with a test-first logical-source policy, so a catalog object rebuild no
longer drops the selected file for the same provider source. The focused
AniBox subtitle/player slice and `lintDebug` passed. A real emulator run then
resolved the exact stream subtitle (`cues=12`, `timeline=true`, `synced=true`)
and, after voice-engine warm-up, produced one `STARTED` and one `FINISHED` for
all twelve dense cues with zero `ERROR/EXPIRED`. The dense warm-runtime gate is
**PASS**; cold startup/preroll, HLS/provider, pause/seek, long-video drift,
physical audio and signed-release gates remain open. See
[Phase 23 evidence](tasks/ANISUB-PHASE23-2026-12-02.md).

2026-12-02 Phase 24: cold-start preroll now holds automatic exact-subtitle
playback until `aiEngine.state=READY`, pauses through the player control path,
and releases with a clock re-sync. Runtime timeline promotion also happens in
the same `PLAY` turn, avoiding the 500 ms tick losing short first cues. AniBox
targeted tests/lint and runtime timeline tests passed. A real cold emulator run
recorded 12/12 STARTED, 12/12 cue ids with FINISHED, and 0 ERROR/EXPIRED, but
one cue emitted a duplicate/out-of-order FINISHED event. The strict lifecycle
gate is therefore **OPEN**; exactly-once event ordering, HLS/provider,
pause/seek, long-video drift, physical audio and signed-release gates remain
open. See [Phase 24 evidence](tasks/ANISUB-PHASE24-2026-12-02.md).

2026-12-02 Phase 25: the AniBox client now enforces exactly-once timeline
 lifecycle admission and rejects terminal-before-start callbacks. TDD RED/GREEN
 tests passed, the full AniSub session package passed, and `lintDebug` passed
 with 0 errors. A fresh cold emulator run recorded 12/12 accepted STARTED,
 12/12 accepted FINISHED, ordered per-cue lifecycle, and 0 accepted
 ERROR/EXPIRED events. The strict client lifecycle gate is **PASS** for the
 tested dense fixture. HLS/provider, pause/seek, long-video drift, physical
 audio, and signed-release gates remain open. See [Phase 25 evidence](tasks/ANISUB-PHASE25-2026-12-02.md).

2026-12-02 Phase 26: pause/seek now clears client timeline terminal state per
playback revision and refuses stale terminal callbacks from cancelled revisions.
TDD RED/GREEN, the full AniSub unit package, Java compilation and `lintDebug`
passed with 0 errors. The state-machine gate is **PASS** at unit level, but the
scripted emulator media-key run did not yield a deterministic pause/resume
trace. A later direct-player `seek 0` run moved from position 1118 to 0,
refused the stale cancellation terminal, and replayed `t1-0` with an accepted
STARTED/FINISHED pair. Real seek replay is therefore **PASS** for the direct
fixture; real pause/resume, HLS/provider, long-video drift, physical audio and
signed-release gates remain **OPEN**. See [Phase 26 evidence](tasks/ANISUB-PHASE26-2026-12-02.md).

2026-12-02 Phase 28: a native local HLS playlist reached AniBox/Media3 and
opened the same exact external subtitle file through the timeline path
(`source=fixture-hls`, `cues=12`, `minor=2`, `timeline=true`). The dense HLS
run then exposed two real pre-START `EXPIRED` drops (`t1-2`, `t1-6`) while the
single-speaker queue was catching up. HLS transport/wiring is observed working,
but HLS dense no-drop and provider variability remain **OPEN**. See [Phase 28
evidence](tasks/ANISUB-PHASE28-2026-12-02.md).

2026-12-02 Phase 29: timeline promotion now retains a current-epoch cue that
became late behind an active utterance instead of expiring it before STARTED.
TDD RED/GREEN, the full runtime unit suite, Java compile and `lintDebug` passed.
The rebuilt runtime was installed and an HLS rerun reached the timeline path but
hit a Media3 buffering/PAUSE transition before a stable speech lifecycle, so
HLS dense no-drop remains **OPEN**; the new admission policy is only unit-level
verified so far. See [Phase 29 evidence](tasks/ANISUB-PHASE29-2026-12-02.md).

2026-12-02 Phase 30: a direct MP4 regression isolated transport from the late
cue scheduler. AniBox resolved the exact 12-cue timeline; the first late cue
was retained and later produced an accepted `STARTED`/`FINISHED` pair. The run
then paused at 7264ms and was not resumed, so this is **INCONCLUSIVE**, not a
no-drop PASS. Temporary files, build directories and device overrides were
removed. Pause/resume replay remains **OPEN**. See
[Phase 30 evidence](tasks/ANISUB-PHASE30-2026-12-02.md).

2026-12-02 Phase 31: `PAUSE` no longer silently discards a timeline cue that
was promoted but had not emitted `STARTED`. TDD RED/GREEN added the explicit
retention policy; full unit tests and `lintDebug` passed with zero lint errors.
One controlled direct-MP4 emulator run then confirmed that `t1-0` received an
accepted `STARTED`/`FINISHED` pair after PAUSE/PLAY while the old callback was
refused. The complete 12/12 no-drop count was not claimed because the short
fixture later replayed a new playback epoch. The device no-drop gate remains
**OPEN**. See
[Phase 31 evidence](tasks/ANISUB-PHASE31-2026-12-02.md).

2026-12-02 Phase 32: the AI timeline now has a test-first preroll handshake:
AniSub prepares the first cue's PCM while paused and guards `PREROLL_READY` by
session; AniBox defers the exact softsub startup hold for that handshake. The
full AniSub unit/lint/package checks passed, and AniBox Java compilation,
`lintDebug`, and packaging passed. AniBox's full unit suite was attempted but
hit unrelated UI/catalog `OutOfMemoryError`, so it is not reported as PASS.
The corrected local HLS run resolved all 12 exact cues with `timeline=true`
and `synced=true`, and had no observed pre-start `EXPIRED`/cue `ERROR`, but the
700ms dense fixture still outran the single-speaker queue: only t1-0…t1-5
completed before media end and t1-6 was cut off by STOP. Therefore HLS
transport is evidenced, but dense no-drop remains **OPEN**. See
[Phase 32 evidence](tasks/ANISUB-PHASE32-2026-12-02.md).

2026-12-02 Phase 33: the already-built APKs passed a realistic HLS fixture
with 12 exact timeline cues spaced 3 seconds apart: `12/12 STARTED`,
`12/12 FINISHED`, and zero accepted `ERROR/EXPIRED` events. This is a
no-drop fixture PASS, not a strict synchronization PASS. Narration lateness
accumulated and `t1-9` started 246ms after its cue ended, so the deadline/no-
drift gate remains **OPEN**. No build was run in this phase; temporary HLS,
device overrides, reverse port, and server were cleaned up. See
[Phase 33 evidence](tasks/ANISUB-PHASE33-2026-12-02.md).

2026-12-02 Phase 34: a warm debug-harness measurement on the existing APK
isolated the sustained bottleneck: model load `6623ms`, warm single-cue audio
`1665ms`, and pipeline `RTF=1.694` on the emulator. This is slower than the
proposed `RTF<=0.7` realtime gate and explains the accumulated HLS lateness.
No build was run and no build artifact was left. The next gate is a measured
voice/engine benchmark on target hardware plus an explicit degraded-timing
policy; queue growth or silent playback/rate changes are not accepted fixes.
See [Phase 34 evidence](tasks/ANISUB-PHASE34-2026-12-02.md).

2026-12-02 Phase 35: a test-first Vietnamese VIVOS x_low candidate improved
the emulator warm RTF from `1.694` to roughly `0.68–0.75`. The HLS run exposed
and fixed a real AniBox integration bug where Media3 buffering was treated as
user PAUSE, replaying old timeline cues. A bounded prefetch change increased
look-ahead from 2 to 4. The final emulator fixture completed `12/12 STARTED`,
`12/12 FINISHED`, with zero accepted `ERROR/EXPIRED` and no replay observed;
this is a no-drop lifecycle PASS only. `t1-1` still started 308ms after its
window, so strict deadline/no-drift, target hardware, pause/seek, long-video
and release gates remain **OPEN**. See [Phase 35 evidence](tasks/ANISUB-PHASE35-2026-12-02.md).

2026-12-02 Phase 36: the startup handshake now waits for every cue already
promoted into the initial timeline window, not only the first prepared cue.
The old one-worker race could release video while cue 2 was still being
synthesized. TDD RED/GREEN, full AniSub tests/lint, targeted AniBox tests/lint,
and a 12-cue emulator contract session passed; STARTED deltas were 29–56 ms
with 12/12 STARTED and 12/12 FINISHED. This is still a runtime/scheduling
PASS, not the final picture-synchronized HLS acceptance; that gate remains
**OPEN**. See [Phase 36 evidence](tasks/ANISUB-PHASE36-2026-12-02.md).

2026-12-02 Phase 37: AniBox now preserves a positive Media3 subtitle
`presentationTimeUs` as the narration `startMs`; TDD RED/GREEN caught and
fixed the zero-timestamp compatibility case. AniBox's AniSub test package and
lint passed, and AniSub's full test/lint command passed. A fresh device HLS
rerun selected the exact SRT track and emitted the first Media3 cue, but no
AniSub `OPEN/CUES/STARTED` lifecycle followed `voice_ready`, so the run is
INCONCLUSIVE and strict HLS sync remains **OPEN**. See
[Phase 37 evidence](tasks/ANISUB-PHASE37-2026-12-02.md).

2026-12-02 Phase 38: fixed the preroll deadlock caused by checking all eight
promoted service-queue jobs while the single inference pipeline can prepare
only four ahead. TDD RED/GREEN, full AniSub unit/lint/package checks, and a
fresh emulator run passed the complete handshake: `CAPABILITIES`, `OPEN`,
`CUES`, `PREROLL_READY`, automatic release, then `12/12 STARTED` and
`12/12 FINISHED` on the realistic fixture with no observed accepted errors or
duplicates. This closes the handshake/no-silent-drop fixture gate, not the
strict sync gate: the same run still accumulated up to roughly 3.2s lateness
on the emulator. See [Phase 38 evidence](tasks/ANISUB-PHASE38-2026-12-02.md).

2026-12-02 Phase 39: fixed a real replay after `SYNC_HOLD`: `PAUSE` was
restoring an unstarted timeline job while the restarted timeline promoted the
same cue again. TDD RED/GREEN removed that duplicate path. A fresh emulator
fixture then produced `12/12 STARTED`, `12/12 FINISHED`, zero refused
callbacks, and zero accepted `ERROR/EXPIRED` events; two runtime holds both
recovered through `PREROLL_READY`. Post-hold starts stayed within ±201ms, but
the cold first cue was +516ms, so strict full-session sync remains **OPEN**.
Temporary voice/device/build artifacts were removed. See [Phase 39 evidence](tasks/ANISUB-PHASE39-2026-12-02.md).

2026-12-02 Phase 40: isolated the optional VIVOS cold-start result from the
default VAIS path with temporary service timing traces, then removed the
traces. The default voice completed the realistic 12-cue fixture with
`12/12 STARTED`, `12/12 FINISHED`, zero refused callbacks, zero accepted
`ERROR/EXPIRED`, and five recovered `SYNC_HOLD` pauses. AniBox-observed cue
offsets were between `-152ms` and `+154ms`, closing the strict-sync fixture
gate on `emulator-5554`. User pause/resume, seek, long-video, target hardware
and signed/release gates remain **OPEN**. See [Phase 40 evidence](tasks/ANISUB-PHASE40-2026-12-02.md).

2026-12-02 Phase 41: a real media-key pause/resume was exercised after
`t1-1` finished, at media position about `5746ms`, followed by resume around
`5769ms`. `t1-2` continued once at `7046ms`; the complete fixture still had
`12/12 STARTED`, `12/12 FINISHED`, zero refused callbacks and zero accepted
errors/expiries. This closes the user pause/resume fixture gate. Long-video,
target hardware, acoustic and signed/release gates remain **OPEN**. See
[Phase 41 evidence](tasks/ANISUB-PHASE41-2026-12-02.md).

2026-12-02 Phase 42: a 24-cue fixture spanning 1–70 seconds completed on the
emulator with `24/24 STARTED`, `24/24 FINISHED`, 24 unique IDs, zero refused
callbacks and zero accepted `ERROR/EXPIRED` events across 10 automatic
`SYNC_HOLD` recoveries. This closes the long-session no-drop/no-replay fixture
gate. Start offsets ranged from `-16ms` to `+274ms`; the cold first cue was
slightly above the ±250ms strict criterion, so long-session strict timing
remains **OPEN**. See [Phase 42 evidence](tasks/ANISUB-PHASE42-2026-12-02.md).

2026-12-02 Phase 43: current source passed `lintRelease` and `assembleRelease`
with R8, producing the expected unsigned ARM release APK. No keystore or
signing key exists in the workspace, so signed installation, same-signer
production interoperability and publication remain **OPEN**. The release
build directory was removed after verification. See [Phase 43 evidence](tasks/ANISUB-PHASE43-2026-12-02.md).

2026-12-02 Phase 44: added a test-first 250 ms early-wake guard at the speech
deadline. Full AniSub test/lint/debug assembly passed, then a same-signer
12-cue emulator session completed `12/12 STARTED`, `12/12 FINISHED`, with zero
refusals/errors and `+150…+190ms` start deltas. Build and test-device artifacts
were removed after the check. An extended 24-cue contract session then ran for
about 78 seconds with `24/24 STARTED`, `24/24 FINISHED`, zero errors/replays and
`+47…+70ms` start deltas. This confirms the changed service/runtime path; the
authoritative AniBox/Media3 70-second rerun, physical acoustic timing and
signed release remain **OPEN**. See [Phase 44 evidence](tasks/ANISUB-PHASE44-2026-12-02.md).

2026-12-03 Phase 45: added a test-first bounded output warm-up so the audio
sink is prepared during engine load rather than on the first cue. Focused
GREEN tests and the full AniSub unit-test, lint and debug-assemble command
passed; the debug APK installed and the VAIS voice pack was present. The
same-signer 24-cue runtime session completed `24/24 STARTED`, `24/24 FINISHED`,
zero `ERROR/EXPIRED`, one recovered `SYNC_HOLD`, and `+8…+212ms` synthetic
clock deltas. The authoritative AniBox/Media3 rerun is still **OPEN** because
the emulator currently fails the remote HLS source before subtitle startup;
no picture-sync, physical-acoustic or release claim is made. See [Phase 45
evidence](tasks/ANISUB-PHASE45-2026-12-03.md).

2026-12-03 Phase 46: the installed runtime was exercised through AniBox's
real Media3 native player using a long HTTPS MP4 and the 12-cue soft-sub
fixture. Media3 reached `first_frame` and `PLAYING`; AniBox resolved exactly
12 cues with `synced=true`, and the device recorded `12/12 STARTED`,
`12/12 FINISHED`, zero `ERROR/EXPIRED`, all callbacks accepted/matched/trusted.
The ordered Media3 position samples estimate speech starts at about `-1…+59ms`
from their cue boundaries, within the ±250ms criterion. This closes the
native MP4 A/V/no-drop fixture gate, but remote HLS/provider, physical
acoustic, signed-release and publication gates remain **OPEN**. See [Phase 46
evidence](tasks/ANISUB-PHASE46-2026-12-03.md).

2026-12-03 Phase 47: repeated the native MP4 path with the full 24-cue,
1–70-second fixture after explicitly enabling the AniSub player chip and
starting a clean AniBox/AniSub session. Media3 reached `first_frame` and
`ready`; AniBox resolved `24` cues with `synced=true`, and the device recorded
`24/24 STARTED`, `24/24 FINISHED`, zero `ERROR/EXPIRED`, with every callback
accepted/matched/trusted. Ordered Media3 samples estimate about `+20…+30ms`
start offset across the long window. This closes the long native MP4 no-drop
and A/V timing fixture gate. Remote HLS/provider, physical acoustic,
signed-release and publication gates remain **OPEN**. See [Phase 47 evidence]
(tasks/ANISUB-PHASE47-2026-12-03.md).

2026-12-03 Phase 48: a correctly staged public Unified Streaming HLS sample
reached Media3 `first_frame` and `ready`; AniBox resolved exactly 24 soft-sub
cues with `synced=true` and AniSub completed the handshake/voice warm-up.
The lifecycle window then recorded `25 STARTED` and `25 FINISHED` for the
24-cue fixture, with zero `ERROR/EXPIRED`, alongside several observed
PAUSE/PLAY transitions and a short BUFFERING interval after the intentional
PLAY. HLS admission is **PASS**, but HLS no-duplicate/no-drop correctness is
**FAIL/OPEN** until the extra lifecycle pair can be attributed and fixed.
Physical acoustic, signed-release and publication gates remain **OPEN**. See
[Phase 48 evidence](tasks/ANISUB-PHASE48-2026-12-03.md).

2026-12-03 Phase 49: hardened AniSub pause/resume lifecycle handling after the
Phase 48 extra-pair finding. Test-first policy now distinguishes PAUSE from
SEEK, retains bounded not-yet-started work, preserves preroll through resume
revisions, prevents stale provider callbacks from terminating restored work,
and keeps `SYNC_HOLD`/`PREROLL_READY` live while paused. Full JVM tests,
`lintDebug` and `assembleDebug` passed. A fresh post-fix AniBox/Media3 public
Unified Streaming HLS run reached `first_frame`/`ready`, resolved 24 cues with
`synced=true`, and recorded `24/24 STARTED`, `24/24 FINISHED`, zero
ERROR/EXPIRED/BACKPRESSURE events, zero refused callbacks, and no duplicate
lifecycle pair after one PLAY from position 0. The real HLS fixture gate is
**PASS** for this revision. Physical acoustic, signed-release and publication
gates remain **OPEN**. See [Phase 49 evidence](tasks/ANISUB-PHASE49-2026-12-03.md).

2026-12-03 Phase 50: GPUI Rust code-quality verification passed for both the
renderer-agnostic `ui` crate and the `apps/gpui-android` host: `cargo fmt
--check`, locked tests, and clippy with `-D warnings`. This is a source/test
gate only; no Android APK was rebuilt and no new visual render is claimed.
Generated Rust target directories were removed after the checks. Physical
acoustic, signed-release, production AniBox interoperability, and publication
gates remain **OPEN**. See [Phase 50 evidence](tasks/ANISUB-PHASE50-2026-12-03.md).

2026-12-03 Phase 51: closed a GPUI NativeActivity lifecycle defect found by
audit. The host now calls the Java bridge's idempotent `stop()` after the GPUI
application loop returns, preventing a stale owner Messenger observer after
activity recreation. Test-first RED/GREEN evidence is recorded; the focused
Android owner integration test passed 5/5, and GPUI format/tests/clippy passed.
No APK was built for this source-only fix. Physical acoustic, signed-release,
production AniBox interoperability, and publication gates remain **OPEN**.
See [Phase 51 evidence](tasks/ANISUB-PHASE51-2026-12-03.md).

2026-12-03 Phase 52: closed a GPUI owner-bridge late-callback race. The Java
bridge now rejects callbacks from inactive/replaced instances and serializes
JNI emission and sends with the active-owner lock. TDD RED/GREEN passed; the
full Android unit suite passed `236/236` with zero failures/errors and
`lintDebug` passed. No APK was assembled. Physical acoustic, signed-release,
production device interoperability, and publication gates remain **OPEN**.
See [Phase 52 evidence](tasks/ANISUB-PHASE52-2026-12-03.md).

2026-12-03 Phase 53: tightened the strict timing policy for an unprepared
timeline cue. If playback has crossed `startMs` but the cue is still within its
visible `endMs`, AniSub now requests `SYNC_HOLD` instead of submitting speech
late; an already-ended cue does not create an indefinite hold. TDD RED/GREEN
passed, the full Android unit suite passed `237/237`, and `lintDebug` passed.
The debug x86 APK also assembled successfully for an emulator attempt, but the
exact 24-cue AniBox/HLS harness was unavailable without modifying AniBox, so no
runtime timing result is claimed. APK/build outputs were removed. Physical
acoustic timing and sustained real-player verification remain **OPEN**. See
[Phase 53 evidence](tasks/ANISUB-PHASE53-2026-12-03.md).

2026-12-03 Phase 54: completed the corrected real Media3 Unified Streaming HLS
runtime receipt using the exact 24-cue fixture. AniBox resolved `24` cues with
`timeline=true` and `synced=true`; one clean Play from position 0 recorded
`24/24 STARTED`, `24/24 FINISHED`, `24` unique cue IDs, zero duplicates, zero
filtered runtime error/refused/backpressure/expired events, and `+5…+32ms`
start offsets. The debug HLS subtitle/no-drop/timing fixture gate is **PASS**
for the tested revisions. The earlier unordered attempt was excluded from the
receipt. Physical acoustic timing, signed-device release verification,
compatibility gates, and publication remain **OPEN**. Build/temp outputs were
removed after verification. See [Phase 54 evidence](evidence/phase54-hls-runtime.md).

2026-12-03 Phase 55: exercised the installed AniSub/AniBox Media3 HLS session
through normal `PAUSE → PLAY` and an explicit paused `SEEK` to 10 seconds.
Normal resume continued after the retired cue without replay; the explicit
seek replayed the requested cue sequence once. The bounded pause/seek fixture
recorded zero filtered runtime errors and observed `+1…+26ms` starts in the
normal-resume segment. The emulator pause/resume/seek lifecycle gate is **PASS**
for the tested debug revisions. Physical acoustic timing, signed-device
release verification, compatibility gates, and publication remain **OPEN**.
See [Phase 55 evidence](evidence/phase55-pause-seek-runtime.md).

2026-12-03 Phase 56: corrected default AI voice reporting. When `voiceId` is
omitted, the engine now exposes the resolved catalog voice instead of `null`.
TDD RED/GREEN passed; the full Android suite passed `238/238`, `lintDebug`
passed with zero errors, and one post-fix x86 emulator smoke loaded the real
sherpa-onnx VAIS pack, reported `voice_ready id=vais1000`, and completed speech
with RTF `0.149`. The debug build outputs were removed. Physical acoustic/P650,
signed-device release, compatibility-matrix, and publication gates remain
**OPEN**. See [Phase 56 evidence](evidence/phase56-default-voice.md).

2026-12-03 Phase 57: bounded the post-install AI voice-pack smoke validation.
The smoke task now has a finite wait, cooperative cancellation, and a guarded
final promotion. A timeout quarantines the model version as `CORRUPT` instead
of deleting files that a late native lease may still reference; ordinary smoke
failures retain remove-on-failure behavior. TDD RED/GREEN passed; the full
Android suite passed `239/239` with zero failures/errors/skips, and `lintDebug`
passed with zero errors and one existing/non-blocking warning. No APK was
rebuilt and no build output was retained. Physical acoustic/P650, signed-device
release, compatibility-matrix, and publication gates remain **OPEN**. See
[Phase 57 evidence](evidence/phase57-smoke-timeout.md).

2026-12-03 Phase 58: connected the normal AI engine load deadline to native
warm-up cancellation. `LOAD_DEADLINE_MS` and `unload()` now signal a
per-generation token; sherpa warm-up observes it and a cancelled late result
cannot be promoted to READY. TDD RED/GREEN passed; the full Android suite
passed `240/240` with zero failures/errors/skips, and `lintDebug` completed
successfully with zero errors and one existing/non-blocking warning. No APK was
rebuilt for the source gate; one bounded post-change x86 emulator smoke then
loaded VAIS and completed a real utterance with RTF `0.147`. Physical
acoustic/P650, signed-device release, compatibility-matrix, and publication
gates remain **OPEN**. See [Phase 58 evidence](evidence/phase58-load-cancellation.md).

2026-12-03 Phase 59: removed the redundant `NativeActivity` label so the GPUI
surface inherits the application label without changing visible UI behavior.
TDD RED/GREEN passed; the full Android unit suite passed `241/241` with zero
failures/errors/skips, and `lintDebug` completed with zero errors and zero
warnings. No APK was rebuilt. Physical acoustic/P650, signed-device release,
compatibility-matrix, and publication gates remain **OPEN**. See [Phase 59
evidence](evidence/phase59-lint-clean.md).

2026-12-03 Phase 60: revalidated the current Rust/GPUI crates after the latest
Android changes. Both crates passed `cargo fmt --check`; `ui` passed `5/5`
tests and locked clippy, while `apps/gpui-android` passed `3/3` tests and
locked clippy with `-D warnings`. Generated Cargo targets were removed after
the checks. This is a source/test receipt, not new visual or acoustic evidence;
signed release, physical acoustic/P650, compatibility matrix, and publication
remain **OPEN**. See [Phase 60 evidence](evidence/phase60-gpui-revalidation.md).

2026-12-03 Phase 61: ran one release packaging preflight. `assembleRelease`,
R8, native digest verification, release ABI packaging, GPUI inclusion, and
debug-harness exclusion passed. The result is explicitly **NOT VERIFIED** for
signing: `keystore.properties` and local `.jks` are absent, and `apksigner`
rejected `app-release-unsigned.apk`. No key was generated and no release was
installed or published. Exact build outputs were removed. See [Phase 61
evidence](evidence/phase61-release-preflight.md).

2026-12-03 Phase 62: ran the required compatibility suites on the current
revision: `AniBoxClientCompatibilityTest`, `CallerTrustReleaseGateTest`,
`ContractTest`, `ProtocolMinor2Test`, and `AniBoxParserCompatTest` passed
`41/41` with zero failures/errors. Root syntax and contract tests also passed
`34/34`. This is parser/trust/contract evidence only; the signed-device
release gate remains **NOT VERIFIED**. See [Phase 62 evidence](evidence/phase62-compatibility-gates.md).

2026-12-03 Phase 63: fixed a no-drop regression in `PLAYBACK_SPEED` handling.
Revision-changing speed controls now retain admitted bounded work before the
generic cancellation path, rebase pending jobs to the new revision, and avoid
replaying an already-started cue; same-revision speed anchors use the same
retention policy. Admission and retention reserve capacity for an active cue
that has not started and enforce the combined `queue` + `pausedQueue` bound,
so a speed change cannot evict the last admitted timeline cue. TDD RED/GREEN
and source-wiring regression tests passed; the full Android JVM suite passed
`244/244` with zero failures/errors/skips and `lintDebug` reported no issues.
Root syntax/contract tests passed `34/34`. No APK was assembled and generated
Gradle build directories were removed. Physical acoustic/P650, signed-device
release, compatibility-matrix and publication gates remain **NOT VERIFIED**.
See [Phase 63 task](tasks/ANISUB-PHASE63-2026-12-03.md).

2026-12-03 Phase 64: fixed late timeline expiry in AniSub. A cue whose known
`endMs` has passed is now reported `EXPIRED` and never enters speech, including
when a live cue precedes it while promotion room is zero/full. Live cues skipped
by quota remain unhandled for the next promotion; unknown-end grace, seek epoch,
ordering, duplicate and bounds behavior remain unchanged. TDD RED/GREEN passed;
the full Android JVM suite passed `246/246` with zero failures/errors/skips and
`lintDebug` reported no issues. Root syntax/contract tests passed `34/34`.
No APK was assembled and generated Gradle build directories were removed.
Physical acoustic/P650, signed-device release, compatibility-matrix and
publication gates remain **NOT VERIFIED**. See [Phase 64 task](tasks/ANISUB-PHASE64-2026-12-03.md).

2026-12-03 Phase 65: created the AniSub-only 100% blueprint and implementation
handoff. It records verified versus partial/unverified capabilities, module
ownership and dependency direction, runtime/model/UI/provider boundaries,
core invariants, AniBox-dependent prerequisites, release gates and the ordered
next tracks. This is a design foundation, not implementation or production
readiness evidence. See [Phase 65 task](tasks/ANISUB-PHASE65-2026-12-03.md)
and [AniSub 100% blueprint](anisub-100-percent-blueprint.md).

Phase 65 reconciliation: historical Android minor-1/system-TTS statements in
`system-design.md`, `file-map.md` and `protocol.md` are now explicitly marked;
current Android minor-2/AI/model behavior remains governed by the addon
contract, source and evidence. Windows OCR/ASR and Android OCR/ASR are listed
as separate maturity tracks.

2026-12-03 Phase 66: deepened the Rust UI state/event seam without changing
the GPUI renderer, Android Java/JNI bridge, protocol or AniBox. `RuntimeState`
now models bounded Disconnected, Connecting, ConsentRequired, Downloading,
Ready, Paused, Narrating and Error transitions; `ScreenModel` projects only
phase-valid, bounded data. TDD RED/GREEN covered late completion, progress
clamping/monotonicity and reset, stale-event rejection, error recovery and the
500-character cue cap. Rust UI tests passed `18/18`; GPUI Android bridge tests
passed `3/3`; rustfmt and clippy with `-D warnings` passed. No renderer,
screenshot, emulator, physical-device, signed-release or publication gate is
claimed. Temporary Rust target directories were removed after validation. See
[Phase 66 task](tasks/ANISUB-PHASE66-2026-12-03.md).

2026-12-03 Phase 67: added the pure `ModelCompatibility` gate for model
metadata already persisted by the store. It fails closed for missing runtime
identity, checks inclusive Android API and provider API ranges, enforces the
declared ABI allowlist while permitting an explicit empty portable-model list,
and returns only stable enum reasons. TDD RED/GREEN was recorded; the final
Android JVM suite passed `249/249` with zero failures/errors and `lintDebug`
passed. Independent review passed with no P0-P3 findings. This phase does not
claim that a native loader/device has exercised the gate; device, signed APK,
native smoke, acoustic, rollback-on-hardware and publication gates remain
NOT VERIFIED. See [Phase 67 task](tasks/ANISUB-PHASE67-2026-12-03.md).

2026-12-03 Phase 68: enforced the model compatibility decision at the AI voice
load seam. Runtime ABI selection now respects Android's ordered ABI list and
fails closed when no declared ABI intersects; `AiSpeechEngine` checks Android
API, ABI, provider and provider API after integrity lease acquisition but before
`EspeakData.prepare` or `SherpaSynthesizer` construction. Incompatibility keeps
the stable `MODEL_INCOMPATIBLE` reason and follows the existing lease cleanup
path. TDD RED/GREEN covered missing ABI selection and the error-code mapping;
the final Android JVM suite passed `251/251` with zero failures/errors and
`lintDebug` passed. Independent review passed with no P0-P3 findings. Native
device, signed APK, acoustic, rollback-on-hardware and publication gates remain
NOT VERIFIED. See [Phase 68 task](tasks/ANISUB-PHASE68-2026-12-03.md).

2026-12-03 Phase 69: added a bounded renderer-agnostic TV focus graph to the
Rust UI core. `ScreenModel::focus_graph()` exposes only the safe action for
Disconnected, ConsentRequired, Ready/Narrating, Paused and Error; connecting
and downloading expose no action. D-pad movement is safe on empty graphs and
deterministically wraps for all four directions. TDD RED/GREEN completed; the
Rust UI suite passed `20/20`, GPUI Android tests passed `3/3`, rustfmt and
clippy passed, and independent review passed with no P0-P3 findings. No GPUI
renderer, screenshot, emulator, physical-device or accessibility-rendering
gate is claimed. See [Phase 69 task](tasks/ANISUB-PHASE69-2026-12-03.md).

2026-12-03 Phase 70: implemented the first GPUI Android visual slice from the
tested Rust UI seam. `RenderPlan` bounds title/status/cue content, maps safe
phase actions to Vietnamese labels, supplies a readable placeholder and caps a
long cue at 240 code points with an ellipsis so the focus affordance remains
visible. The GPUI NativeActivity now uses a real `FocusHandle`/`Focusable`
surface, focuses itself when opened through AniSub Settings, and renders the
action affordance through the plan. TDD RED/GREEN passed; Rust UI passed
`20/20`, GPUI Android passed `9/9`, format/clippy passed, Android target check
passed, Gradle `assembleDebug`, `testDebugUnitTest` and `lintDebug` passed, and
root syntax/contract tests passed `34/34`. A real x86/API26 native build was
packaged and the emulator screenshot was visually checked at
`docs/evidence/phase70-gpui-final.png`. x86/API23 native linking remains
NOT VERIFIED because the installed NDK lacks `libnativewindow` for that API.
Action dispatch, live AniBox playback, physical TV, signed-release,
compatibility-matrix and publication gates remain NOT VERIFIED. See
[Phase 70 task](tasks/ANISUB-PHASE70-2026-12-03.md).

2026-12-03 Phase 71: wired the owner-only `CAPABILITIES` callback through the
Java decoder, JNI queue and Rust/GPUI projection without forwarding raw JSON,
cue IDs or subtitle text. Capability states are bounded to connecting, ready,
downloading and error; readiness cannot create a playback session or a fake
Pause action. Added an owner-only session `CLOSE` event so a later capability
update cannot be masked by a stale playback session. `engine-unavailable`
fails closed and malformed `tts` types cannot claim READY. TDD RED/GREEN was
recorded for the decoder, Rust state, focus graph, bridge and close lifecycle.
Final Rust UI passed `23/23`, GPUI Android `13/13`, Android JVM tests and
`lintDebug` passed, native x86/API26 packaging passed, and the emulator GPUI
screen was visually checked at
`docs/evidence/phase71-gpui-final.png`. x86/API23 native linking, physical TV,
signed-release, real AniBox narration, acoustic sync, compatibility matrix and
publication remain NOT VERIFIED. See
[Phase 71 task](tasks/ANISUB-PHASE71-2026-12-03.md).

2026-12-03 Phase 72: hardened translation scheduler cancellation. Reset and
source rebase now cancel scheduler-owned timeout callbacks for bounded in-flight
jobs, including jobs removed by `forget()`. A stale callback from an older
generation/token returns without mutating the current generation's timeout
tracking. TDD RED/GREEN covered reset, source rebase, forgotten jobs and the
same-Item stale-callback race; the focused scheduler suite passed `16/16`.
Full Android `testDebugUnitTest` and `lintDebug` passed, and independent review
was CLEAN. No provider cancellation, protocol, AniBox or UI behavior is claimed;
real-device timing and signed-release gates remain NOT VERIFIED. See
[Phase 72 task](tasks/ANISUB-PHASE72-2026-12-03.md).

2026-12-03 Phase 73: completed the next GPUI UX slice. `RenderPlan` now keeps
active cue text separate and exposes bounded phase-specific body messages for
disconnected, connecting, consent, downloading, ready, paused, narrating-empty
and error states; the renderer consumes only this projection. TDD RED/GREEN
passed; Rust UI `23/23`, GPUI Android `18/18`, rustfmt and clippy passed.
The updated x86 native library and debug APK packaged successfully, and the
Settings-launched NativeActivity rendered the new connecting message in the
self-checked screenshot `docs/evidence/phase73-gpui-final.png`. Direct shell
launch remained denied by `exported=false` as intended. Physical TV, live AniBox
narration, acoustic synchronization, signed release and publication remain NOT
VERIFIED. See [Phase 73 task](tasks/ANISUB-PHASE73-2026-12-03.md).

2026-12-03 Phase 74: ran the separate same-signer contract-client against the
debug AniSub APK on an isolated API34 x86 TV emulator. Build/install passed;
the client ran under a separate UID and the service received HELLO, OPEN, CUES,
PLAY and CLOSE after caller trust without weakening that gate. The `vi → vi` four-cue session
produced exactly one STARTED and FINISHED for each cue, with STARTED deltas of
77/60/51/59 ms. A clean `en → vi` attempt failed closed with
`TRANSLATE_MODEL_MISSING` and stale work was rejected. Evidence and a visual
self-check are in [Phase 74 evidence](evidence/phase74-contract-client.md) and
`docs/evidence/phase74-contract-client.png`. Signed release, real AniBox pair,
model-download, physical-TV, acoustic and publication gates remain NOT VERIFIED.
See [Phase 74 task](tasks/ANISUB-PHASE74-2026-12-03.md).

2026-12-03 Phase 75: completed the explicit debug ML Kit model-download path on
the API34 x86 TV emulator (`vi=ready`, 13,171 ms), then translated 24 fixed
samples (cold 1,180 ms; warm mean 133 ms; warm max 197 ms). A separate-UID
`en → vi` contract-client session started and finished all four timeline cues
once, with STARTED deltas of 143/132/131/132 ms. This proves the consented
translation/runtime path on the emulator only; semantic quality, physical-TV
performance, signed release and real AniBox playback remain NOT VERIFIED.
The AVD packages/model data and exact temporary build directories were removed.
See [Phase 75 evidence](evidence/phase75-translation.md) and
[Phase 75 task](tasks/ANISUB-PHASE75-2026-12-03.md).

2026-12-03 Phase 76: fixed the owner-bridge disconnect lifecycle. A service
disconnect now emits a bounded local `DISCONNECTED` event; each binder connection
uses a fresh reply `Messenger` and generation so late replies from the previous
connection are dropped. Rust now requires a current CAPABILITIES handshake before
accepting playback callbacks, retires the session on disconnect and exposes a
bounded `SERVICE_DISCONNECTED` Error state. Unknown/late STARTED callbacks cannot
reopen the UI. TDD RED/GREEN was recorded; GPUI Rust passed `21/21`, Android JVM
`264/264`, lint, fmt, clippy, native x86 and debug APK assembly passed. No
Messenger wire/AniBox change was made. See [Phase 76 evidence](evidence/phase76-disconnect.md)
and [Phase 76 task](tasks/ANISUB-PHASE76-2026-12-03.md).

2026-12-03 Phase 77: extracted the owner-bridge connection generation into a
bounded pure-Java seam. Connect advances the generation; disconnect and unbind
invalidate it; reply admission rejects a late previous-generation callback
before event decoding. TDD RED/GREEN was recorded. Full Android JVM tests passed
`266/266`, `lintDebug` passed, root checks passed (`11` modules and `34/34`),
and `git diff --check` passed. No AniBox, protocol, permission, model, or UI
layout change was made. Real Binder reconnect timing remains a device-level
gate. See [Phase 77 evidence](evidence/phase77-generation.md) and
[Phase 77 task](tasks/ANISUB-PHASE77-2026-12-03.md).

2026-12-03 Phase 78: bounded asynchronous model-download progress sampling.
`AniSubService` now admits only one `downloadProgress()` read per model
generation through a thread-safe `ModelProgressGate`; invalidation prevents a
late old-generation completion from releasing a newer sample slot. TDD
RED/GREEN was recorded. Full Android JVM tests passed `269/269`, `lintDebug`
reported zero issues, root checks passed (`11` modules and `34/34`), and
`git diff --check` passed. No AniBox, protocol, permission, model-catalog or
UI-layout change was made. Direct service destroy/executor-rejection timing is
NOT VERIFIED without Android instrumentation. See [Phase 78 evidence](evidence/phase78-progress-gate.md)
and [Phase 78 task](tasks/ANISUB-PHASE78-2026-12-03.md).

2026-12-03 Phase 79: extracted the bounded progress worker/read/dispatcher
lifecycle into the pure-Java `ModelProgressSampler`. It covers provider
exception, worker rejection, dispatcher rejection and stale-generation
completion without retaining payloads or releasing a newer generation's slot.
TDD RED/GREEN was recorded; the post-fix independent review was CLEAN. Full
Android JVM tests passed `273/273`, `lintDebug` reported zero issues, root
checks passed (`11` modules and `34/34`), and `git diff --check` passed. No
AniBox, protocol, permission, model-catalog or UI-layout change was made.
Physical/device instrumentation remains NOT VERIFIED. See [Phase 79 evidence](evidence/phase79-progress-sampler.md)
and [Phase 79 task](tasks/ANISUB-PHASE79-2026-12-03.md).

2026-12-03 Phase 80: completed the owner-UI bilingual cue projection. The
service now sends bounded original plus translated spoken text only to its
authenticated owner UI observer; external AniBox/client events retain the
legacy payload shape. The strict Java decoder rejects malformed, empty or
oversized optional spoken text, and the Rust projection combines both lines
only for the current session/revision with the existing bounds. TDD RED/GREEN
was recorded; full Android JVM tests passed `277/277`, `lintDebug` reported no
issues, Rust UI/GPUI tests passed, rustfmt and clippy passed, native x86/API26
packaging passed, and the Settings-launched x86/API34 NativeActivity screenshot
was visually self-checked at `docs/evidence/phase80-bilingual-ui.png`. The
screenshot proves the rendered GPUI connection state, while bilingual live
AniBox playback remains NOT VERIFIED. Physical TV, signed release, real-pair
compatibility and acoustic timing remain NOT VERIFIED. See [Phase 80 evidence](evidence/phase80-bilingual-ui.md)
and [Phase 80 task](tasks/ANISUB-PHASE80-2026-12-03.md).

2026-12-03 Phase 81: fixed a translation source-rebase correctness hole. When
language detection changes the source after a cue was already translated, the
scheduler now invalidates every old result, including the `source == target`
case; empty cues remain immediately complete without provider work. TDD RED/GREEN
covered the stale `en → vi` result and empty-cue rebase. Independent review
requested and received explicit empty-cue coverage. Full Android JVM tests passed
`279/279`, `lintDebug` reported no issues, root checks passed (`11` modules and
`34/34`), and `git diff --check` passed. No AniBox, protocol, model, UI or
release change was made; no screenshot was required. See [Phase 81 evidence](evidence/phase81-translation-source-rebase.md)
and [Phase 81 task](tasks/ANISUB-PHASE81-2026-12-03.md).

2026-12-03 Phase 82: completed the live owner-UI emulator gate using the
existing debug APK and a separate same-signer contract client. After explicit
debug-harness preparation of the Vietnamese VAIS voice pack and ML Kit `vi`
translation model, an `en → vi` cue rendered live in the GPUI NativeActivity as
two lines (`Where are you going?` and `Bạn đi đâu thế`). The external client
recorded exactly one `STARTED` at `8008/8000 ms` and one `FINISHED` at
`8797 ms`. The screenshot was visually inspected at
`docs/evidence/phase82-live-bilingual-ui.png`. This is emulator-only evidence:
physical TV/acoustic synchronization, signed release, real released AniBox
pair, and publication remain NOT VERIFIED. No AniBox or product source changed;
temporary build directories were removed after capture. See [Phase 82 evidence](evidence/phase82-live-bilingual-ui.md)
and [Phase 82 task](tasks/ANISUB-PHASE82-2026-12-03.md).

2026-12-03 Phase 83: completed the model-plane process-restart gate without a
new build or reinstall. The existing API34 x86 AVD retained the verified
Vietnamese VAIS pack after a cold AniSub process stop/start, and the separate
contract client then completed an `en → vi` cue with one `STARTED` at
`8022/8000 ms` and one `FINISHED` at `8934 ms`. The clean post-restart logcat
contained no `install-pack` or `mlkit-download` command marker, while the
service reported `voice_ready` and the Settings dump reported pack integrity.
This is emulator-only persistence evidence; physical TV, thermal/RAM,
acoustic, signed release and released AniBox-pair gates remain NOT VERIFIED.
See [Phase 83 evidence](evidence/phase83-model-restart.md) and
[Phase 83 task](tasks/ANISUB-PHASE83-2026-12-03.md).

2026-12-03 Phase 84: completed the Android TV D-pad emulator gate using the
existing installed APK. Twelve `DPAD_DOWN` inputs reached the focused,
clickable `Mở giao diện GPUI` parent row; `DPAD_CENTER` launched the owner
NativeActivity and the screenshot was visually self-checked in
`docs/evidence/phase84-dpad-gpui.png`. This remains emulator-only evidence;
physical remote/accessibility, signed release and target-device gates remain
NOT VERIFIED. No build or product source changed. See [Phase 84 evidence](evidence/phase84-dpad.md)
and [Phase 84 task](tasks/ANISUB-PHASE84-2026-12-03.md).

2026-12-03 Phase 85: made the Android checkout independently buildable by adding
its own standard Gradle wrapper pinned to `8.11.1`. One controlled local-wrapper
run passed `testDebugUnitTest` (`279/279`), `lintDebug`, and x86 `assembleDebug`;
root checks passed (`11` modules and `34/34`) and `git diff --check` passed. The
generated `app/build` and `android/build` directories were removed and verified
absent. The wrapper JAR checksum matched the official checksum. This is a
build-bootstrap gate only: signed release, physical TV, and real signed
AniBox/AniSub playback remain NOT VERIFIED. No AniBox file or product runtime
source changed. See [Phase 85 evidence](evidence/phase85-standalone-wrapper.md)
and [Phase 85 task](tasks/ANISUB-PHASE85-2026-12-03.md).

2026-12-04 Phase 86: closed the persisted model rollback slice. A promoted model
now rotates the previous known-good identity into one generation-matched,
quota-accounted `rollback.0`/`rollback.1` sidecar; the legacy `registry.*` payload
stays readable by older code. Current-model corruption or removal promotes the
candidate, failed quarantine persistence can be retried, and cleanup is serialized
with the shared ModelStore pointer decision. TDD RED first showed the missing
rollback seam; GREEN then passed `ModelStoreTest` `20/20`, `VoicePackManagerTest`
`20/20`, and the full Android JVM suite `283/283`. `lintDebug` had `0` issues,
root checks passed (`11` modules and `34/34`), the independent review was PASS,
and `git diff --check` passed. Generated build directories were removed after
validation. This is still source/emulator lifecycle evidence only: signed release,
physical TV, acoustic timing and real signed AniBox/AniSub playback remain NOT
VERIFIED. See [Phase 86 evidence](evidence/phase86-model-rollback.md) and
[Phase 86 task](tasks/ANISUB-PHASE86-2026-12-04.md).

2026-12-04 Phase 87: added bounded translation recovery. Each cue gets at most
two provider attempts in one scheduler generation; `PROVIDER_FAILED` and timeout
retry once, while model-missing and unavailable errors remain fail-closed. Late
callbacks remain rejected by generation/token guards. TDD RED/GREEN was recorded;
the focused scheduler suite passed `24/24`, independent review was PASS, the
full Android JVM suite passed `289/289`, `lintDebug` reported `0` issues, root
checks passed (`11` modules and `34/34`), and `git diff --check` passed. Generated
build directories were removed after validation. This is source/emulator
lifecycle evidence only; signed release, physical-TV timing and real signed
AniBox/AniSub playback remain NOT VERIFIED. See [Phase 87 evidence](evidence/phase87-translation-recovery.md)
and [Phase 87 task](tasks/ANISUB-PHASE87-2026-12-04.md).

2026-12-04 Phase 88: closed a queued timeline deadline hole. A known-ended,
not-yet-started cue is now expired before speech submission, including when it
waited in the queue for translation or AI synthesis; unknown/future-end cues are
retained and already-started audio is not cut. TDD RED/GREEN was recorded; the
implementer's broader focused group passed `61/61`; root replay of the four
selected suites passed `60/60`; independent review was PASS, the full Android
JVM suite passed `292/292`, `lintDebug`
reported `0` issues, root checks passed (`11` modules and `34/34`), and
`git diff --check` passed. Generated build directories were removed after
validation. Physical-TV timing, signed release and real signed AniBox/AniSub
playback remain NOT VERIFIED. See [Phase 88 evidence](evidence/phase88-queued-deadline.md)
and [Phase 88 task](tasks/ANISUB-PHASE88-2026-12-04.md).

2026-12-04 Phase 89: added a fail-closed GPUI native integrity gate. A checked-in
manifest pins size and SHA-256 for `libanisub_gpui.so` and `libgpui_mobile.so`
across ARM and emulator ABIs; `verifyGpuiNativeLibs` now runs before `preBuild`
alongside the existing sherpa gate. TDD RED/GREEN was recorded (`4` source-gate
tests with `3` RED failures, then `4/4` GREEN); the independent review was PASS,
full Android JVM passed `296/296`, `lintDebug` reported `0` issues, root checks
passed (`11` modules and `34/34`), and `git diff --check` passed. No APK or native
binary was built or changed; generated build directories were removed. Signing,
physical-TV and real signed AniBox/AniSub playback remain NOT VERIFIED. See
[Phase 89 evidence](evidence/phase89-gpui-native-integrity.md) and
[Phase 89 task](tasks/ANISUB-PHASE89-2026-12-04.md).

2026-12-04 Phase 90: closed the GPUI model-readiness gap with an explicit,
bounded `MODEL_MISSING` state. TDD RED/GREEN covered the new Java decoder,
Rust state, focus graph and render plan; a second integration RED/GREEN caught
the live capability shape where `voicePack` is `ERROR` but `voices.vi` is
`MISSING` when the private store has no status object. The final Android JVM
suite passed `299/299`, `lintDebug` passed with `0` issues, Rust tests passed
(`27/27` UI and `23/23` GPUI host), fmt/clippy/root checks passed, and the
independent review found no actionable P0–P2 issue. One x86/API26 GPUI native
build and one final x86 debug APK were used for the emulator UI self-check;
the screenshot visibly showed `Chưa có gói giọng AI` with no stale cue/action.
Physical TV, signed release and real signed AniBox/AniSub narration remain
**NOT VERIFIED**. See [Phase 90 evidence](evidence/phase90-model-missing-ui.md)
and [Phase 90 task](tasks/ANISUB-PHASE90-2026-12-04.md).

2026-12-04 Phase 91: made the GPUI owner-observer projection fail closed for
controls. Because the current Messenger bridge is read-only, `ScreenModel` now
uses an explicit empty focus graph; Pause/Resume/Retry are no longer advertised
without an authorized command path, while the future command-capable planning
seams remain independently tested. TDD RED/GREEN passed; the full UI Rust suite
passed `28` integration tests, the GPUI suite passed `23/23`, formatting and
clippy gates passed, root checks passed (`11` modules and `34/34`), and
`git diff --check` passed. One native x86 build and one x86 debug APK were used
for the emulator self-check; the screenshot shows the model-missing screen with
no dead action control. Generated build/target directories are removed after
the final validation. Physical TV, signed release and real signed
AniBox/AniSub narration remain **NOT VERIFIED**. See
[Phase 91 evidence](evidence/phase91-owner-observer-controls.md) and
[Phase 91 task](tasks/ANISUB-PHASE91-2026-12-04.md).

2026-12-04 Phase 92: closed the translation model restart-reconciliation gap.
Persisted ML Kit model names are now display hints only; non-English models stay
`MISSING` until the composition root's read-only provider refresh confirms them.
Refresh callbacks carry refresh and mutation generations, so stale snapshots
cannot overwrite a newer download/delete result. TDD RED/GREEN passed, the
full Android JVM suite passed `304/304`, `lintDebug` reported `0` issues, root
checks passed (`11` modules and `34/34`), and `git diff --check` passed. The
independent review's initial P2 race finding was fixed and re-reviewed PASS.
No APK/native build was needed because UI/native payloads were unchanged.
Physical TV, signed release and real signed AniBox/AniSub narration remain
**NOT VERIFIED**. See [Phase 92 evidence](evidence/phase92-translation-reconciliation.md)
and [Phase 92 task](tasks/ANISUB-PHASE92-2026-12-04.md).

2026-12-04 Phase 93: closed two fail-closed bounds in `CueTimeline.window`.
Zero or negative capacity and reversed media ranges now return no cues, while
valid windows retain their existing behavior. TDD RED/GREEN was recorded; the
full Android JVM suite passed `306/306`, `lintDebug` reported `0` issues, root
checks passed (`11` modules and `34/34`), `git diff --check` passed, and the
independent review was PASS. No APK/native build was needed and generated
artifacts will be removed after this validation. Physical TV, signed release
and real signed AniBox/AniSub narration remain **NOT VERIFIED**. See
[Phase 93 evidence](evidence/phase93-timeline-window-bounds.md) and
[Phase 93 task](tasks/ANISUB-PHASE93-2026-12-04.md).

2026-12-04 Phase 94: made narration start history generation-safe. Reusing a
cue ID after stop/seek can no longer inherit `started` state from the retired
epoch; the synchronous stop observation remains atomic under the pipeline lock.
TDD RED/GREEN was recorded, the full Android JVM suite passed `307/307`,
`lintDebug` reported `0` issues, root checks passed (`11` modules and `34/34`),
`git diff --check` passed, and independent review was PASS. No APK/native build
was needed. Physical TV, signed release and real signed AniBox/AniSub narration
remain **NOT VERIFIED**. See
[Phase 94 evidence](evidence/phase94-generation-scoped-start-history.md) and
[Phase 94 task](tasks/ANISUB-PHASE94-2026-12-04.md).

2026-12-04 Phase 95: retired translation-scheduler items whenever speech
admission ends through expiry, provider failure, skipped/failed preroll,
snapshot retirement or cancellation. PAUSE-retained jobs remain translatable
until PLAY restoration. TDD RED/GREEN was recorded; the full Android JVM suite
passed `309/309`, `lintDebug` reported `0` issues, root checks passed (`11`
modules and `34/34`), `git diff --check` passed, and independent review was
PASS. No APK/native build was needed. Physical TV, signed release and real
signed AniBox/AniSub narration remain **NOT VERIFIED**. See
[Phase 95 evidence](evidence/phase95-translation-retirement.md) and
[Phase 95 task](tasks/ANISUB-PHASE95-2026-12-04.md).

2026-12-04 Phase 96: made the Rust UI reducer fail closed for stale cue errors.
An error for an older cue can no longer replace a current narration state;
global errors and active-cue errors remain visible. TDD RED/GREEN was recorded;
UI Rust tests passed `29/29`, GPUI Rust tests passed `23/23`, format/check and
clippy passed, root checks passed (`11` modules and `34/34`), and
`git diff --check` passed. This was reducer-only, so no APK/native build or
screenshot was needed. Physical TV, signed release and real signed
AniBox/AniSub narration remain **NOT VERIFIED**. See
[Phase 96 evidence](evidence/phase96-stale-ui-error.md) and
[Phase 96 task](tasks/ANISUB-PHASE96-2026-12-04.md).

2026-12-04 Phase 97: made model quarantine recovery durable across an immediate
restart after registry rename failure. A newer staged registry is adopted only
for a newly recorded corruption with an exact-generation rollback sidecar; a
missing or mismatched sidecar now fails startup closed with `MODEL_CORRUPT`.
Interrupted installs retain their previous committed-registry behavior.
TDD RED/GREEN was recorded, the full Android JVM suite passed `311/311`,
`lintDebug` reported `0` issues, root checks passed (`11` modules and `34/34`),
Rust UI/GPUI tests, format and clippy passed, `git diff --check` passed, and
independent review was PASS after the sidecar follow-up. No APK/native build
was needed. Physical TV, signed release and real signed AniBox/AniSub narration
remain **NOT VERIFIED**. See [Phase 97 evidence](evidence/phase97-quarantine-recovery.md)
and [Phase 97 task](tasks/ANISUB-PHASE97-2026-12-04.md).

2026-12-04 Phase 98: closed the voice-pack manager shutdown lifecycle race.
Downloads after shutdown are rejected, executor rejection cannot resurrect a
closed manager as `READY`, late worker notifications are suppressed, and
repeated shutdown is idempotent. TDD RED/GREEN was recorded, the full Android
JVM suite passed `314/314`, `lintDebug` reported `0` issues, root checks passed
(`11` modules and `34/34`), `git diff --check` passed, and independent review
was PASS after the lifecycle follow-ups. No APK/native build was needed.
Physical TV, signed release and real signed AniBox/AniSub narration remain
**NOT VERIFIED**. See [Phase 98 evidence](evidence/phase98-manager-shutdown.md)
and [Phase 98 task](tasks/ANISUB-PHASE98-2026-12-04.md).

2026-12-04 Phase 99: closed the translation scheduler overflow under urgent
pressure. Admission now evicts only completed or non-urgent lookahead work;
when all `MAX_ITEMS` entries are running/urgent, a new cue is rejected with
`BACKPRESSURE` before its text is retained. TDD RED/GREEN was recorded, the
full Android JVM suite passed `315/315`, `lintDebug` reported `0` issues, root
checks passed (`11` modules and `34/34`), `git diff --check` passed, and
independent review was PASS. No APK/native build was needed. Physical TV,
signed release and real signed AniBox/AniSub narration remain **NOT VERIFIED**.
See [Phase 99 evidence](evidence/phase99-translation-backpressure.md) and
[Phase 99 task](tasks/ANISUB-PHASE99-2026-12-04.md).

2026-12-04 Phase 100: fixed narration completion on a stalled PCM sink. The
pipeline now emits `finished` only after every accepted frame is reported
played; a bounded drain deadline/stall with remaining PCM emits `TIMEOUT` and
halts the sink. TDD RED/GREEN was recorded, the full Android JVM suite passed
`316/316`, `lintDebug` reported `0` issues, root checks passed (`11` modules and
`34/34`), `git diff --check` passed, and independent review was PASS. No
APK/native build was needed. Physical TV, signed release and real signed
AniBox/AniSub narration remain **NOT VERIFIED**. See
[Phase 100 evidence](evidence/phase100-pcm-drain.md) and
[Phase 100 task](tasks/ANISUB-PHASE100-2026-12-04.md).

2026-12-04 Phase 101: made speech terminal outcomes exactly once. A failure
after `STARTED` now emits only `FINISHED/FAILED`; an unstarted failure remains
one `ERROR`, preventing duplicate AniBox cleanup for the same utterance. TDD
RED/GREEN was recorded, the full Android JVM suite passed `317/317`,
`lintDebug` reported `0` issues, root checks passed (`11` modules and `34/34`),
`git diff --check` passed, and independent review was PASS. No APK/native build
was needed. Physical TV, signed release and real signed AniBox/AniSub narration
remain **NOT VERIFIED**. See [Phase 101 evidence](evidence/phase101-terminal-once.md)
and [Phase 101 task](tasks/ANISUB-PHASE101-2026-12-04.md).

2026-12-04 Phase 102: removed the orphan terminal on pre-`STARTED`
cancellation. `cancel()` now emits `FINISHED/CANCELLED` only for speech that
the provider actually started; seek/revision cancellation of a not-yet-started
job is silent and cannot be followed by a stale callback. TDD RED/GREEN was
recorded, the full Android JVM suite passed `318/318`, `lintDebug` reported
`0` issues, root checks passed (`11` modules and `34/34`), `git diff --check`
passed, and independent review was PASS. No APK/native build was needed.
Physical TV, signed release and real signed AniBox/AniSub narration remain
**NOT VERIFIED**. See [Phase 102 evidence](evidence/phase102-prestart-cancel.md)
and [Phase 102 task](tasks/ANISUB-PHASE102-2026-12-04.md).

2026-12-04 Phase 103: made `OPEN` admission retryable under temporary runtime
backpressure. `SessionGate` now has a non-mutating preflight and a commit step;
the service acquires residency before committing the new session and releases
residency if the commit ever fails. TDD RED/GREEN was recorded, the full
Android JVM suite passed `321/321`, `lintDebug` reported `0` issues, root
checks passed (`11` modules and `34/34`), `git diff --check` passed, and
independent review was PASS. No APK/native build was needed. Physical TV,
signed release and real signed AniBox/AniSub narration remain **NOT VERIFIED**.
See [Phase 103 evidence](evidence/phase103-open-admission.md) and
[Phase 103 task](tasks/ANISUB-PHASE103-2026-12-04.md).

2026-12-04 Phase 104: revalidated the Rust/GPUI crates and removed generated
artifacts. `ui` passed format, `29/29` tests and clippy with `-D warnings`;
`apps/gpui-android` passed format, `23/23` tests and the same clippy gate.
Only the two exact Rust `target` directories were cleaned; no source or AniBox
file changed. Physical TV/accessibility, signed APK and live AniBox narration
remain **NOT VERIFIED**. See [Phase 104 evidence](evidence/phase104-rust-gpui.md)
and [Phase 104 task](tasks/ANISUB-PHASE104-2026-12-04.md).

2026-12-04 Phase 105: closed the readiness-wording audit for the two entry
READMEs. Both now state `PARTIAL / NOT RELEASE VERIFIED` next to the Android
description and explicitly retain the physical-TV, signed-pair, provider/legal
and publication gates. This was documentation-only; no source, protocol,
AniBox, catalog or release file changed. See [Phase 105 evidence](evidence/phase105-readiness-wording.md)
and [Phase 105 task](tasks/ANISUB-PHASE105-2026-12-04.md).

2026-12-04 Phase 106: made voice-store reset safe across the native engine
loader boundary. Reset now waits for ordered engine release before deleting the
voice root, rejects duplicate/reset-time admissions, serializes the relevant
runtime operations on the host monitor, and rechecks the reset gate in queued
catalog application. TDD RED/GREEN was recorded, the full Android JVM suite
passed `326/326`, `lintDebug` passed with no issues, root checks passed (`11`
modules and `34/34`), `git diff --check` passed, and independent review was
PASS. No APK/native build was needed. Physical TV, signed release and real
signed AniBox/AniSub narration remain **NOT VERIFIED**. See
[Phase 106 evidence](evidence/phase106-reset-store-safety.md) and
[Phase 106 task](tasks/ANISUB-PHASE106-2026-12-04.md).

2026-12-04 Phase 107: made the Rust/GPUI observer bridge fail closed on queue
overflow. A saturated bounded queue now clears stale UI events and exposes one
sanitized `BRIDGE_BACKPRESSURE` disconnect instead of silently dropping a
subtitle lifecycle event while leaving stale UI visible. TDD RED/GREEN was
recorded; `ui` passed format, `29/29` tests and clippy, while
`apps/gpui-android` passed format, `24/24` tests and clippy. Root checks passed
(`11` modules and `34/34`), `git diff --check` passed, and independent review
was PASS. No APK/native build was needed. See
[Phase 107 evidence](evidence/phase107-gpui-queue-overflow.md) and
[Phase 107 task](tasks/ANISUB-PHASE107-2026-12-04.md).

2026-12-04 Phase 108: made ML Kit translation-model deletion fail closed. Local
leftovers and verified state are retired only after a successful provider
delete; a failed delete preserves the model and still reports `done(false)`.
TDD RED/GREEN was recorded, the full Android JVM suite passed `327/327`,
`lintDebug` passed with no issues, root checks passed (`11` modules and
`34/34`), `git diff --check` passed, and independent review was PASS. No
APK/native build was needed. See
[Phase 108 evidence](evidence/phase108-mlkit-delete-failure.md) and
[Phase 108 task](tasks/ANISUB-PHASE108-2026-12-04.md).

2026-12-04 Phase 109: reset cue identity at `EPISODE_CHANGE` and
`SOURCE_CHANGE` boundaries. Reused local subtitle ids from a new episode or
source can no longer be suppressed by the previous content's rolling duplicate
history; `SEEK` remains a fresh epoch while pause and speed-control behavior is
preserved. TDD RED/GREEN was recorded, the full Android JVM suite passed
`328/328`, `lintDebug` passed with no issues, root checks passed (`11` modules
and `34/34`), `git diff --check` passed, and independent review was PASS. No
APK/native build was needed. Physical TV, signed release and real signed
AniBox/AniSub narration remain **NOT VERIFIED**. See
[Phase 109 evidence](evidence/phase109-content-boundary-cue-epoch.md) and
[Phase 109 task](tasks/ANISUB-PHASE109-2026-12-04.md).

2026-12-04 Phase 110: fixed terminal AI-engine failure liveness. The failure
path now drains queued cues before the playback/active-speech early return and
releases only the current preroll hold, so a stale prior readiness flag cannot
suppress a new content hold. TDD RED/GREEN covered the missing predicate,
branch ordering, and stale-flag regression. The full Android JVM suite passed
`331/331`, `lintDebug` passed with `0` issues, root checks passed (`11` modules
and `34/34`), `git diff --check` passed, and independent review was PASS. The
generated app output was cleaned with `:app:clean`. No APK/native build was
needed. Physical TV, signed release and real signed AniBox/AniSub narration
remain **NOT VERIFIED**. See [Phase 110 evidence](evidence/phase110-preroll-engine-failure.md)
and [Phase 110 task](tasks/ANISUB-PHASE110-2026-12-04.md).

2026-12-05 Phase 111: closed the translation-pending sync-hold gap. A playing
timeline cue now requests the existing bounded hold before the `WAIT` return;
revisioned `PAUSE` retires pending work once; old clients that ignore additive
`SYNC_HOLD` are bounded by a playing-only compatibility timeout; and timed-out
suppression is bounded per session/revision/cue without re-blocking an unknown-
end cue. Paused clients retain the stalled-preroll `TIMEOUT` path, while
provider failures after hold release use normal queue retirement. TDD RED/GREEN
was recorded; the full Android JVM suite passed `342/342`, `lintDebug` reported
`0` issues, root checks passed (`11` modules and `34/34`), `git diff --check`
passed, and independent review was PASS. Generated build outputs were cleaned;
no APK/native build was needed. Physical TV, signed release and live signed
AniBox/AniSub narration remain **NOT VERIFIED**. See [Phase 111 evidence]
(evidence/phase111-translation-sync-hold.md) and [Phase 111 task]
(tasks/ANISUB-PHASE111-2026-12-05.md).

2026-12-05 Phase 112: hardened the GPUI owner bridge against forward-revision
and cross-connection stale events. Valid forward `STARTED`/`FINISHED` events
advance the same-session revision only after validation; mismatched terminal or
cue-scoped error events cannot strand the active cue; session replacement retires
the old session; bounded retired history fails closed; and the existing Java
connection generation now crosses the private JNI boundary. The Rust queue is
cleared at native activity start/stop, overflow preserves generation, and Java
generation exhaustion fails closed without wraparound. TDD RED/GREEN was
recorded; Rust all-target tests passed `34/34`, clippy/format passed, Android
focused bridge tests passed `16/16`, the full Android JVM suite passed `345/345`,
`lintDebug` reported `0` issues, root checks passed (`11` modules and `34/34`),
`git diff --check` passed, and independent review was PASS. No APK/native build
was performed. Physical TV, signed release and live signed AniBox/AniSub
narration remain **NOT VERIFIED**. See [Phase 112 evidence]
(evidence/phase112-gpui-generation-bridge.md) and [Phase 112 task]
(tasks/ANISUB-PHASE112-2026-12-05.md).

2026-12-06 Phase 113 implementation: made explicit model removal usable below
the normal download reserve while preserving quota, ownership, lease and crash
recovery rules. Registry/rollback metadata is admitted at its actual peak;
metadata commits before payload deletion; and staged quarantine is promoted
before later transactions can reuse `registry.tmp`, including same-instance
retry and promotion-failure paths. Focused `ModelStoreTest` passed `29/29`, the
full Android JVM suite passed `352/352`, `lintDebug` reported `0` issues, root
checks passed (`11` modules and `34/34`), and `git diff --check` passed. No
APK/native build was produced. The root audit passed its scoped checks, but the
requested independent review is **NOT VERIFIED** because the reviewer worker
exhausted its workspace credit. Physical TV, signed release and live signed
AniBox/AniSub narration remain **NOT VERIFIED**. See [Phase 113 evidence]
(evidence/phase113-model-removal-low-space.md) and [Phase 113 task]
(tasks/ANISUB-PHASE113-2026-12-05.md).

2026-12-06 Phase 114: quarantined an installed voice-pack candidate when the
native smoke callback throws before success. The previous known-good version
remains selectable, while restart cannot promote the failed candidate merely
because it was installed before the process failed. TDD RED/GREEN was recorded;
the focused regression passed `1/1`, `VoicePackManagerTest` passed `24/24`, the
full Android JVM suite passed `353/353`, `lintDebug` reported `0` issues, root
checks passed (`11` modules and `34/34`), and `git diff --check` passed. No
APK/native build was produced. Scoped root review found no P0/P1 issue, but
independent worker review remains **NOT VERIFIED** because the worker workspace
exhausted its credit. Physical TV, signed release and live signed AniBox/AniSub
narration remain **NOT VERIFIED**. See [Phase 114 evidence]
(evidence/phase114-native-smoke-quarantine.md) and [Phase 114 task]
(tasks/ANISUB-PHASE114-2026-12-06.md).

2026-12-06 Phase 115: made ML Kit translation-model deletion generation-safe.
An old provider callback now fails closed before removing local leftovers or
retiring verified state when a newer model mutation has begun. TDD RED/GREEN was
recorded; focused translation restart tests passed `7/7`, the full Android JVM
suite passed `355/355`, `lintDebug` reported `0` issues, root checks passed
(`11` modules and `34/34`), and `git diff --check` passed. No APK/native build
was produced. Scoped review found no P0/P1 issue, but independent worker review
remains **NOT VERIFIED** because the worker workspace exhausted its credit.
Physical TV, signed release and live signed AniBox/AniSub narration remain
**NOT VERIFIED**. See [Phase 115 evidence]
(evidence/phase115-translation-delete-generation.md) and [Phase 115 task]
(tasks/ANISUB-PHASE115-2026-12-06.md).

2026-12-06 Phase 116: made model-progress sample tokens fail closed at numeric
exhaustion instead of wrapping to a reusable stale value. TDD RED/GREEN was
recorded; focused `ModelProgressGateTest` passed `3/3`, the full Android JVM
suite passed `356/356`, `lintDebug` reported `0` issues, root checks passed
(`11` modules and `34/34`), and `git diff --check` passed. No APK/native build
was produced. Scoped review found no P0/P1 issue, but independent worker review
remains **NOT VERIFIED** because the worker workspace exhausted its credit.
Physical TV, signed release and live signed AniBox/AniSub narration remain
**NOT VERIFIED**. See [Phase 116 evidence]
(evidence/phase116-progress-token-exhaustion.md) and [Phase 116 task]
(tasks/ANISUB-PHASE116-2026-12-06.md).

2026-12-06 Phase 117: made a null TTS PCM result fail the current cue instead
of advancing through and silently dropping later segments. TDD RED/GREEN was
recorded; the focused regression passed `1/1`, `NarrationPipelineTest` passed
`19/19`, the full Android JVM suite passed `357/357`, `lintDebug` reported `0`
issues, root checks passed (`11` modules and `34/34`), and `git diff --check`
passed. No APK/native build was produced, and the Android `app` build output
was cleaned after verification. Scoped review found no P0/P1 issue, but
independent worker review remains **NOT VERIFIED** because the worker
workspace exhausted its credit. Physical TV, signed release and live signed
AniBox/AniSub narration remain **NOT VERIFIED**. See [Phase 117 evidence]
(evidence/phase117-null-tts-result.md) and [Phase 117 task]
(tasks/ANISUB-PHASE117-2026-12-06.md).

2026-12-06 Phase 118: made native warm-up output part of the engine load gate.
`AiSpeechEngine` now rejects `null` or empty warm-up PCM before exposing the
pipeline or promoting the voice pack to `READY`. TDD RED/GREEN was recorded;
the focused regression passed `1/1`, the full Android JVM suite passed
`358/358`, `lintDebug` reported `0` issues, root checks passed (`11` modules
and `34/34`), and `git diff --check` passed. No APK/native build was produced.
Scoped review found no P0/P1 issue, but independent worker review remains
**NOT VERIFIED** because the worker workspace exhausted its credit. Physical
TV, signed release and live signed AniBox/AniSub narration remain
**NOT VERIFIED**. See [Phase 118 evidence]
(evidence/phase118-warmup-output.md) and [Phase 118 task]
(tasks/ANISUB-PHASE118-2026-12-06.md).

2026-12-06 Phase 119: made narration admission reject null or empty utterance
IDs before they enter the worker/history lifecycle. TDD RED/GREEN was
recorded; the focused regression passed `1/1`, `NarrationPipelineTest` passed
`20/20`, the full Android JVM suite passed `359/359`, `lintDebug` reported `0`
issues, root checks passed (`11` modules and `34/34`), and `git diff --check`
passed. No APK/native build was produced. Scoped review found no P0/P1 issue,
but independent worker review remains **NOT VERIFIED** because the worker
workspace exhausted its credit. Physical TV, signed release and live signed
AniBox/AniSub narration remain **NOT VERIFIED**. See [Phase 119 evidence]
(evidence/phase119-narration-id-boundary.md) and [Phase 119 task]
(tasks/ANISUB-PHASE119-2026-12-06.md).

2026-12-06 Phase 120: bounded Android cue media timestamps with the same
`MAX_MEDIA_MS = 10^12` domain used by session clocks. TDD RED/GREEN was
recorded; the focused regression passed `1/1`, `ProtocolMinor2Test` passed
`7/7`, the full Android JVM suite passed `360/360`, `lintDebug` reported `0`
issues, root checks passed (`11` modules and `34/34`), and `git diff --check`
passed. No APK/native build was produced. Scoped review found no P0/P1 issue,
but independent worker review remains **NOT VERIFIED** because the worker
workspace exhausted its credit. Physical TV, signed release and live signed
AniBox/AniSub narration remain **NOT VERIFIED**. See [Phase 120 evidence]
(evidence/phase120-cue-time-bounds.md) and [Phase 120 task]
(tasks/ANISUB-PHASE120-2026-12-06.md).

2026-12-06 Phase 121: bounded provider calls retired by translation generation
resets. `TranslationScheduler` now caps stale in-flight attempts at `8` and
reports `BACKPRESSURE` for new pending work when the cap is full; stale
callbacks remain discard-only. TDD RED/GREEN was recorded; the focused
regression passed `1/1`, `TranslationSchedulerTest` passed `27/27`, the full
Android JVM suite passed `361/361`, `lintDebug` reported `0` issues, root
checks passed (`11` modules and `34/34`), and `git diff --check` passed. No
APK/native build was produced. Scoped review found no P0/P1 issue, but
independent worker review remains **NOT VERIFIED** because the worker
workspace exhausted its credit. Physical TV, signed release and live signed
AniBox/AniSub narration remain **NOT VERIFIED**. See [Phase 121 evidence]
(evidence/phase121-retired-translation-bound.md) and [Phase 121 task]
(tasks/ANISUB-PHASE121-2026-12-06.md).

2026-12-06 Phase 122: invalidate a stale auto-download retry when a success
callback arrives before the installed-state callback. TDD RED/GREEN was
recorded; the focused regression passed `1/1`, `AutoDownloaderTest` passed
`7/7`, the full Android JVM suite passed `362/362`, `lintDebug` reported `0`
issues, root checks passed (`11` modules and `34/34`), and `git diff --check`
passed. No APK/native build was produced. Scoped review found no P0/P1 issue,
but independent worker review remains **NOT VERIFIED** because the worker
workspace exhausted its credit. Physical TV, signed release and live signed
AniBox/AniSub narration remain **NOT VERIFIED**. See [Phase 122 evidence]
(evidence/phase122-auto-downloader-success.md) and [Phase 122 task]
(tasks/ANISUB-PHASE122-2026-12-06.md).

2026-12-06 Phase 123: serialized pack-download admission with the existing
`ResidencyGate` maintenance owner. TDD RED/GREEN was recorded; the focused
regression passed `1/1`, the full Android JVM suite passed `363/363`,
`lintDebug` reported `0` issues, root checks passed (`11` modules and `34/34`),
and `git diff --check` passed. No APK/native build was produced. Scoped review
found no P0/P1 issue, but independent worker review remains **NOT VERIFIED**
because the worker workspace exhausted its credit. Physical TV, signed release
and live signed AniBox/AniSub narration remain **NOT VERIFIED**. See
[Phase 123 evidence](evidence/phase123-pack-maintenance-admission.md) and
[Phase 123 task](tasks/ANISUB-PHASE123-2026-12-06.md).

2026-12-06 Phase 124: prevented stale PCM writes after a re-entrant
`listener.started()` callback retires the active utterance. TDD RED/GREEN was
recorded; the focused regression passed `1/1`, the full Android JVM suite
passed `364/364`, `lintDebug` reported `0` issues, root checks passed (`11`
modules and `34/34`), and `git diff --check` passed. No APK/native build was
produced. Scoped review found no P0/P1 issue, but independent worker review
remains **NOT VERIFIED** because the worker workspace exhausted its credit.
Physical TV, signed release and live signed AniBox/AniSub narration remain
**NOT VERIFIED**. See [Phase 124 evidence]
(evidence/phase124-reentrant-stop-pcm.md) and [Phase 124 task]
(tasks/ANISUB-PHASE124-2026-12-06.md).

2026-12-06 Phase 125: re-verified the Rust/GPUI host gates without source
changes. `ui` passed `29` Cargo tests and `apps/gpui-android` passed `34`;
`cargo fmt --check` and `cargo clippy --all-targets -D warnings` passed for
both crates. No APK/native packaging was produced, and no emulator was
connected for this receipt. Physical TV, signed release and live signed
AniBox/AniSub narration remain **NOT VERIFIED**. See [Phase 125 evidence]
(evidence/phase125-gpui-host-verification.md) and [Phase 125 task]
(tasks/ANISUB-PHASE125-2026-12-06.md).

2026-12-06 Phase 126: serialized ML Kit translation model mutations by
rejecting deletion while any model download is active. TDD RED/GREEN was
recorded; the focused regression passed `1/1`, the full Android JVM suite
passed `365/365`, `lintDebug` reported `0` issues, root checks passed (`11`
modules and `34/34`), and `git diff --check` passed. No APK/native build was
produced. Scoped review found no P0/P1 issue, but independent worker review
remains **NOT VERIFIED** because the worker workspace exhausted its credit.
Physical TV, signed release and live signed AniBox/AniSub narration remain
**NOT VERIFIED**. See [Phase 126 evidence]
(evidence/phase126-translation-mutation-serialization.md) and [Phase 126 task]
(tasks/ANISUB-PHASE126-2026-12-06.md).

2026-12-06 Phase 127: made ML Kit translation model mutation single-flight in
both directions. TDD RED/GREEN was recorded; the focused regression passed
`1/1`, the full Android JVM suite passed `366/366`, `lintDebug` reported `0`
issues, root checks passed (`11` modules and `34/34`), and `git diff --check`
passed. No APK/native build was produced. Scoped review found no P0/P1 issue,
but independent worker review remains **NOT VERIFIED** because the worker
workspace exhausted its credit. Physical TV, signed release and live signed
AniBox/AniSub narration remain **NOT VERIFIED**. See [Phase 127 evidence]
(evidence/phase127-translation-single-flight.md) and [Phase 127 task]
(tasks/ANISUB-PHASE127-2026-12-06.md).

2026-12-06 Phase 128: ran one controlled current-source unsigned release
packaging preflight. `:app:assembleRelease` passed (`47` actionable tasks);
the APK was `com.anisub.runtime` version `0.4.0`/versionCode `5`, packaged
`arm64-v8a` and `armeabi-v7a`, included both GPUI native libraries for each ABI,
and excluded `DebugHarnessActivity`. `apksigner` correctly rejected the
unsigned artifact, so signing remains **NOT VERIFIED**. `:app:clean` passed and
`apps/android/app/build` was removed. No key, install, publication or AniBox
change was made. See [Phase 128 evidence]
(evidence/phase128-release-packaging.md) and [Phase 128 task]
(tasks/ANISUB-PHASE128-2026-12-06.md).

2026-12-06 Phase 129: made bounded pending speech admission stable by media
`startMs` instead of transport arrival order. This protects snapshot batches
that arrive out of order while preserving equal-start arrival order; timeline
promotion and pause restoration use the same seam. TDD RED/GREEN was recorded,
including a lint correction for minSdk 23 compatibility. The final focused test
passed, the full Android JVM suite passed `367/367`, `lintDebug` passed with
`0` issues, root checks passed (`11` modules and `34/34`), Rust `ui` passed
`29` tests and `apps/gpui-android` passed `34`, both with format/clippy gates,
and `git diff --check` passed. All generated outputs were cleaned. No AniBox
or protocol change was made. Physical TV, signed release and live signed
AniBox/AniSub narration remain **NOT VERIFIED**. See [Phase 129 evidence]
(evidence/phase129-snapshot-cue-order.md) and [Phase 129 task]
(tasks/ANISUB-PHASE129-2026-12-06.md).

2026-12-06 Phase 130: removed raw subtitle/translation and full Messenger
payload dumps from the debug harness diagnostics. Translation logs retain only
latency and outcome; session logs retain parsed type/code. TDD RED/GREEN was
recorded, the full Android JVM suite passed `369/369`, `lintDebug` passed with
`0` issues, root checks passed (`11` modules and `34/34`), Rust format checks
passed, and `git diff --check` passed. Phase 129's current Rust test/clippy
receipt remains applicable because no Rust source changed. Generated outputs
were cleaned. No AniBox or protocol change was made. Physical TV, signed
release and live signed AniBox/AniSub narration remain **NOT VERIFIED**. See
[Phase 130 evidence](evidence/phase130-debug-privacy.md) and [Phase 130 task]
(tasks/ANISUB-PHASE130-2026-12-06.md).

2026-12-06 Phase 131: made ML Kit translation download admission recoverable
when the background executor rejects a task after the `downloading` state was
reserved. TDD RED/GREEN was recorded; the focused regression passed `10/10`,
the full Android JVM task passed, `lintDebug` passed, root checks passed
(`34/34` and `11` modules), `git diff --check` passed, and all generated
outputs were cleaned. No AniBox or protocol change was made. Physical TV,
signed release and live signed AniBox/AniSub narration remain **NOT VERIFIED**.
See [Phase 131 evidence](evidence/phase131-translation-admission-recovery.md)
and [Phase 131 task](tasks/ANISUB-PHASE131-2026-12-06.md).

2026-12-06 Phase 132: serialized voice-pack deletion and download admission
across the entire deletion transaction. A deterministic concurrency test held
payload removal and reproduced the old concurrent-download admission; the
`deleteInFlight` reservation now closes that window and is released on every
exit path. TDD RED/GREEN was recorded; the focused suite passed `25/25`, the
full Android JVM suite passed `371/371`, lint passed, root checks passed
(`34/34` and `11` modules), and generated outputs were cleaned. No AniBox or
protocol change was made. Physical TV, signed release and live signed
AniBox/AniSub narration remain **NOT VERIFIED**. See [Phase 132 evidence]
(evidence/phase132-voice-mutation-gate.md) and [Phase 132 task]
(tasks/ANISUB-PHASE132-2026-12-06.md).

2026-12-06 Phase 133: hardened translation callback delivery against a closed
or rejecting executor. A TDD regression reproduced the leaked
`RejectedExecutionException`; the scheduler now enters its existing bounded
provider-failure path so no request remains `RUNNING`. The focused suite passed
`28/28`, the full Android JVM suite passed `372/372`, lint passed, root checks
passed (`34/34` and `11` modules), and generated outputs were cleaned. No AniBox
or protocol change was made. Physical TV, signed release and live signed
AniBox/AniSub narration remain **NOT VERIFIED**. See [Phase 133 evidence]
(evidence/phase133-translation-delivery-rejection.md) and [Phase 133 task]
(tasks/ANISUB-PHASE133-2026-12-06.md).

2026-12-06 Phase 134: completed the GPUI Downloading projection. The render
plan now shows bounded/clamped model or voice-pack progress from the existing
state bridge while retaining the generic fallback for unknown progress. TDD
RED/GREEN was recorded; focused GPUI tests passed `15/15`, full
`apps/gpui-android` tests passed `36`, `ui` passed `29`, both Rust format and
clippy gates passed, Android JVM/lint passed, root checks passed (`34/34` and
`11` modules), and generated outputs were cleaned. No AniBox or protocol
change was made. Physical screenshot, signed release and live signed
AniBox/AniSub narration remain **NOT VERIFIED**. See [Phase 134 evidence]
(evidence/phase134-gpui-download-progress.md) and [Phase 134 task]
(tasks/ANISUB-PHASE134-2026-12-06.md).

2026-12-06 Phase 135: retired the old AI engine loader during RuntimeHost store
reset and catalog replacement. `releaseThen` invalidates active work, orders
native release before the host continuation, and shuts down the obsolete
executor; new loads are rejected after retirement. TDD RED/GREEN was recorded,
the full Android JVM suite passed `374/374`, lint passed, root checks passed
(`34/34` and `11` modules), and no release APK was assembled. No AniBox or
protocol change was made. Physical TV, signed release and live signed
AniBox/AniSub narration remain **NOT VERIFIED**. See [Phase 135 evidence]
(evidence/phase135-engine-executor-retirement.md) and [Phase 135 task]
(tasks/ANISUB-PHASE135-2026-12-06.md).

2026-12-06 Phase 136: made the translation delivery boundary fail closed when
the Android main handler rejects a post. The previous `handler::post` method
reference discarded the boolean rejection result; the service now throws a
bounded `RejectedExecutionException` so the scheduler retires the request.
TDD RED/GREEN was recorded, the full Android JVM suite passed `375/375`, lint
passed, root checks passed (`34/34` and `11` modules), and no APK was
assembled. No AniBox or protocol change was made. Physical TV, signed release
and live signed AniBox/AniSub narration remain **NOT VERIFIED**. See
[Phase 136 evidence](evidence/phase136-translation-handler-rejection.md) and
[Phase 136 task](tasks/ANISUB-PHASE136-2026-12-06.md).

2026-12-06 Phase 137: made translation control-lane closure terminal and
bounded. A rejected timeout lane can no longer escape after admission with a
`RUNNING` cue, and a rejected delivery no longer retries provider work from
the provider callback thread. TDD RED/GREEN was recorded; the focused suite
passed `29/29`, the full Android JVM suite passed `376/376`, lint passed, root
checks passed (`34/34` and `11` modules), and no APK was assembled. Generated
outputs were cleaned. No AniBox or protocol change was made. Physical TV,
signed release and live signed AniBox/AniSub narration remain **NOT VERIFIED**.
See [Phase 137 evidence](evidence/phase137-translation-control-lane-closure.md)
and [Phase 137 task](tasks/ANISUB-PHASE137-2026-12-06.md).

2026-12-06 Phase 138: completed the Android production boundary for
translation timeout scheduling. The service now propagates a rejected
`Handler.postDelayed` instead of silently discarding its boolean result, so
the scheduler's bounded closed-lane retirement path is reachable on a quitting
main looper. TDD RED/GREEN was recorded; the focused source suite passed
`7/7`, the full Android JVM suite passed `377/377`, lint passed, root checks
passed (`34/34` and `11` modules), and no APK was assembled. The app and Rust
build outputs were cleaned; the Gradle root diagnostics directory remains
approximately 126 KB. No AniBox or protocol change was made. Physical TV, signed
release and live signed AniBox/AniSub narration remain **NOT VERIFIED**. See
[Phase 138 evidence](evidence/phase138-translation-timeout-rejection.md) and
[Phase 138 task](tasks/ANISUB-PHASE138-2026-12-06.md).

2026-12-06 Phase 139: made AI voice loading fail closed when the main looper
rejects its load deadline. The per-load token is cancelled, the generation is
retired, the state becomes sanitized `FAILED`, and native work is not started.
TDD RED/GREEN was recorded; the focused source suite passed `5/5`, the full
Android JVM suite passed `378/378`, lint passed, root checks passed (`34/34`
and `11` modules), and no APK was assembled. The app and Rust build outputs
were cleaned; the Gradle root diagnostics directory remains approximately 126
KB. No AniBox or protocol change was made. Physical TV, signed release and live
signed AniBox/AniSub narration remain **NOT VERIFIED**. See [Phase 139
evidence](evidence/phase139-ai-load-deadline-rejection.md) and [Phase 139
task](tasks/ANISUB-PHASE139-2026-12-06.md).

2026-12-06 Phase 140: made AI loader task admission fail closed during engine
replacement. If the dedicated executor rejects after `LOADING` admission, the
load token and generation are retired, the deadline is removed, and the
engine reaches sanitized `FAILED` without starting native work. TDD RED/GREEN
was recorded; the focused source suite passed `6/6`, the full Android JVM suite
passed `379/379`, lint passed, root checks passed (`34/34` and `11` modules),
and no APK was assembled. The app and Rust build outputs were cleaned; the
Gradle root diagnostics directory remains approximately 126 KB. No AniBox or
protocol change was made. Physical TV, signed release and live signed
AniBox/AniSub narration remain **NOT VERIFIED**. See [Phase 140 evidence]
(evidence/phase140-ai-loader-admission-rejection.md) and [Phase 140 task]
(tasks/ANISUB-PHASE140-2026-12-06.md).

2026-12-06 Phase 141: made resident AI native release fail closed when the
loader executor rejects cleanup. `unload()` now stops the pipeline, submits one
bounded release task, and runs that same task inline on rejection so the
synthesizer and lease cannot be lost. TDD RED/GREEN was recorded; the focused
source suite passed `7/7`, the full Android JVM suite passed `380/380`, lint
passed, root checks passed (`34/34` and `11` modules), and no APK was
assembled. The app and Rust build outputs were cleaned; the Gradle root
diagnostics directory remains approximately 126 KB. No AniBox or protocol
change was made. Physical TV, signed release and live signed AniBox/AniSub
narration remain **NOT VERIFIED**. See [Phase 141 evidence]
(evidence/phase141-ai-native-release-fallback.md) and [Phase 141 task]
(tasks/ANISUB-PHASE141-2026-12-06.md).

2026-12-06 Phase 142: made the AI smoke-test continuation fail closed when
`unloadThen()`'s loader task is rejected. The supplied callback now runs once
inline through the existing bounded path, so its latch cannot wait for the
outer smoke timeout solely because the executor closed. TDD RED/GREEN was
recorded; the focused source suite passed `8/8`, the full Android JVM suite
passed `381/381`, lint passed, root checks passed (`34/34` and `11` modules),
and no APK was assembled. The app and Rust build outputs were cleaned; the
Gradle root diagnostics directory remains approximately 126 KB. No AniBox or
protocol change was made. Physical TV, signed release and live signed
AniBox/AniSub narration remain **NOT VERIFIED**. See [Phase 142 evidence]
(evidence/phase142-ai-smoke-continuation-fallback.md) and [Phase 142 task]
(tasks/ANISUB-PHASE142-2026-12-06.md).

2026-12-06 Phase 143: made engine retirement preserve the host completion
callback when the loader rejects its final task. Shutdown and the replacement
continuation are now one bounded retire operation; rejection runs that same
operation inline, preventing `storeResetting` or `catalogApplying` from being
left pending. TDD RED/GREEN was recorded; the focused source suite passed
`9/9`, the full Android JVM suite passed `382/382`, lint passed, root checks
passed (`34/34` and `11` modules), and no APK was assembled. The app and Rust
build outputs were cleaned; the Gradle root diagnostics directory remains
approximately 126 KB. No AniBox or protocol change was made. Physical TV,
signed release and live signed AniBox/AniSub narration remain **NOT VERIFIED**.
See [Phase 143 evidence](evidence/phase143-ai-retirement-continuation-fallback.md)
and [Phase 143 task](tasks/ANISUB-PHASE143-2026-12-06.md).

2026-12-06 Phase 144: re-ran the current offline full-gate verification after
Phase 143. Android unit tests and lint, root checks, and both Rust crates'
test/format/clippy gates passed. A single current-source release packaging
preflight also passed and produced the expected unsigned APK; `apksigner`
correctly rejected it, and `:app:clean` removed it. The temporary Rust target
was cleaned with `cargo clean`, removing `4,935` files (`2.8 GiB`); no product
source or AniBox file changed. The repository has no signer candidate and
`adb devices` is empty, so signed APK installation, physical-TV/UI screenshot
evidence, model download, acoustic timing, and live signed AniBox narration
remain **NOT VERIFIED**. See [Phase 144 evidence]
(evidence/phase144-full-gate-verification.md) and [Phase 144 task]
(tasks/ANISUB-PHASE144-2026-12-06.md).

2026-12-06 Phase 145: closed the Gradle wrapper provenance gap. The wrapper
now pins the official SHA-256 for Gradle 8.11.1 and a root integration test
also verifies the checked-in wrapper JAR checksum. TDD RED/GREEN was recorded;
the focused test passed `2/2`, root tests passed `36/36`, syntax checks covered
`12` modules, and the wrapper ran offline with JDK 17. No product source,
dependency version, AniBox file, protocol, catalog, signing configuration or
APK changed. See [Phase 145 evidence]
(evidence/phase145-gradle-wrapper-provenance.md) and [Phase 145 task]
(tasks/ANISUB-PHASE145-2026-12-06.md).

2026-12-06 Phase 146: hardened release-manifest generation to require both
Android v1 and v2 signature schemes before writing `anisub.json`. TDD
RED/GREEN was recorded; the focused source test passed `1/1`, the unsigned/
malformed negative smoke exited before manifest creation, root tests passed
`37/37`, and syntax checks covered `13` modules. No signing key, APK
publication, AniBox/protocol/catalog/version change was made. See [Phase 146
evidence](evidence/phase146-release-manifest-signer-gate.md) and [Phase 146
task](tasks/ANISUB-PHASE146-2026-12-06.md).

2026-12-06 Phase 147: verified the GPUI Android integration at the merged
manifest boundary. `processDebugMainManifest --offline` passed the native
integrity tasks, and the merged manifest retained `NativeActivity`, the pinned
`anisub_gpui` library name, and `exported=false` for the owner-only surface.
The follow-up clean removed generated Gradle output. This is manifest wiring
evidence only; rendering, accessibility, physical-TV and live AniBox playback
remain **NOT VERIFIED**. See [Phase 147 evidence]
(evidence/phase147-gpui-manifest-integration.md) and [Phase 147 task]
(tasks/ANISUB-PHASE147-2026-12-06.md).

2026-12-06 Phase 148: added exact-set validation to the sherpa and GPUI native
integrity gates. A selected ABI now rejects unmanifested regular files before
packaging while required files still require pinned size and SHA-256 matches.
TDD RED/GREEN was recorded; the focused source test passed `2/2`, root tests
passed `39/39`, syntax checks covered `14` modules, and both offline Gradle
integrity tasks plus `lintDebug` passed under JDK 17 with `D:\Android\Sdk`. No
APK was assembled; app build output was cleaned. Signed installation, physical-TV/UI screenshots, model download,
acoustic timing, and live signed AniBox narration remain **NOT VERIFIED**. See
[Phase 148 evidence](evidence/phase148-native-integrity-exact-set.md) and
[Phase 148 task](tasks/ANISUB-PHASE148-2026-12-06.md).

2026-12-06 Phase 149: closed a Track B2 gap in voice-pack validation. The
native smoke path now checks the verified manifest's Android API, runtime ABI,
provider and provider API before preparing espeak data or constructing the
sherpa synthesizer, matching the normal load gate. TDD RED/GREEN was recorded;
the focused source suite passed `10/10`, the full Android JVM suite passed
`383/383` across `51` suites, and `lintDebug` passed. No APK was assembled and
generated Android output was cleaned. Signed installation, physical-TV/UI
screenshots, target-device model download, acoustic timing and live signed
AniBox narration remain **NOT VERIFIED**. See [Phase 149 evidence]
(evidence/phase149-smoke-compatibility-gate.md) and [Phase 149 task]
(tasks/ANISUB-PHASE149-2026-12-06.md).

2026-12-06 Phase 150: closed a translation model lifecycle race. ML Kit
download callbacks now retain and atomically validate their mutation generation
before changing verified model state, persisting hints or reporting success;
obsolete callbacks cannot overwrite a newer refresh/mutation. TDD RED/GREEN was
recorded; the focused source suite passed `11/11`, the full Android JVM suite
passed `384/384` across `51` suites, and `lintDebug` passed. No APK was
assembled; generated Android output was cleaned. Signed installation,
physical-TV/UI screenshots, target-device model download, provider
quality/latency, acoustic timing and live signed AniBox narration remain
**NOT VERIFIED**. See [Phase 150 evidence]
(evidence/phase150-translation-download-generation.md) and [Phase 150 task]
(tasks/ANISUB-PHASE150-2026-12-06.md).

2026-12-06 Phase 151: closed a prefetch identity race in the narration pipeline.
`speak()` now revalidates normalized cue segments and synthesis speed before
reusing same-ID PCM, so updated subtitle text or playback speed cannot play stale
audio. TDD RED/GREEN was recorded; focused narration tests passed `23/23`, the
full Android JVM suite passed `386/386`, `lintDebug` passed, and native integrity
prerequisites passed. No APK was kept and no AniBox/protocol/model/catalog/UI
file changed. Signed installation, UI screenshot evidence, target-device model
download, acoustic timing and live signed AniBox narration remain **NOT
VERIFIED**. See [Phase 151 evidence]
(evidence/phase151-prefetch-identity.md) and [Phase 151 task]
(tasks/ANISUB-PHASE151-2026-12-06.md).

2026-12-06 Phase 152: fixed an emulator-reproduced GPUI JNI callback crash.
The owner bridge now converts typed `jstring` arguments through the callback
call-frame environment with `JString::mutf8_chars`, avoiding the singleton
formatter path that invalidated the observed reference. TDD RED/GREEN was
recorded; the focused GPUI suite passed `23/23`, the cross-target Rust release
build and clippy passed, the full Android JVM suite passed `387/387` across
`51` suites, `lintDebug` passed, root tests passed `39/39`, and root checks
covered `14` modules. A single rebuilt x86 debug APK was installed on the
API-34 emulator; the GPUI NativeActivity opened, initialized WGPU and stayed
alive for 10 seconds without JNI/process-fatal errors. The temporary x86
integrity substitution was restored and generated output was cleaned. Physical
device, signed release, model download, provider quality/latency and live
signed AniBox narration remain **NOT VERIFIED**. See [Phase 152 evidence]
(evidence/phase152-gpui-jni-callback.md) and [Phase 152 task]
(tasks/ANISUB-PHASE152-2026-12-06.md).

2026-12-06 Phase 153: closed a voice-pack cancellation lifecycle gap. A
post-install cancellation or non-timeout smoke failure now retires the
candidate through one fail-closed helper: removal is attempted first, and an
I/O/quota failure quarantines the candidate as `CORRUPT` before the registry
snapshot is refreshed. TDD RED/GREEN was recorded; the focused voice-pack suite
passed `23/23`, the full Android JVM suite passed `388/388` across `51` suites,
`lintDebug` passed, root tests passed `39/39`, and root checks covered `14`
modules. No APK was assembled and generated output is being cleaned. Physical
device, signed release, real model download, provider timing and live signed
AniBox narration remain **NOT VERIFIED**. See [Phase 153 evidence]
(evidence/phase153-cancel-candidate.md) and [Phase 153 task]
(tasks/ANISUB-PHASE153-2026-12-06.md).

2026-12-06 Phase 154: closed a model-acquisition race during voice-pack
verification. Normal `acquire()` can no longer select a catalog candidate while
its download/update is busy; it fails closed, while `installed()` projects the
persisted last-known-good version. Native smoke now uses an exact-directory
candidate seam, and successful update cleanup receives the promoted candidate
explicitly. TDD RED/GREEN was recorded; the focused voice-pack suite passed
`28/28`, the full Android JVM suite passed `389/389` across `51` suites,
`lintDebug` passed, root tests passed `39/39`, and root checks covered `14`
modules. No APK was assembled and generated output is being cleaned. Physical
device, signed release, real model download, provider timing and live signed
AniBox narration remain **NOT VERIFIED**. See [Phase 154 evidence]
(evidence/phase154-candidate-acquire.md) and [Phase 154 task]
(tasks/ANISUB-PHASE154-2026-12-06.md).

2026-12-06 Phase 155: fixed translation model-delete observer recovery. The
ML Kit delete callback still persists only after a verified provider success,
but now always notifies the runtime observer after any terminal callback,
including failure and stale-generation results. TDD RED/GREEN was recorded;
the full Android JVM suite passed `390/390` across `51` suites, `lintDebug`
passed, root tests passed `39/39`, and root checks covered `14` modules. No APK
was assembled and generated output is being cleaned. Physical device, signed
release, real model download, provider timing and live signed AniBox narration
remain **NOT VERIFIED**. See [Phase 155 evidence]
(evidence/phase155-translation-delete-notify.md) and [Phase 155 task]
(tasks/ANISUB-PHASE155-2026-12-06.md).

2026-12-06 Phase 156: closed GPUI native source/artifact drift. The Gradle
native integrity gate now pins the SHA-256 of `apps/gpui-android/src/lib.rs`
alongside the exact four-ABI library digests, so a source fix cannot silently
be omitted from the packaged APK. The stale-artifact failure was reproduced
first as a fatal JNI local-reference error; after rebuilding all ABIs, one x86
debug APK was installed on the API-34 emulator and the GPUI NativeActivity
stayed alive for 10 seconds without JNI fatal, SIGABRT, or process-death
markers. TDD RED/GREEN was recorded; root tests passed `40/40`, root checks
covered `15` modules, Android JVM tests passed `390/390`, `lintDebug` passed,
Rust UI/GPUI tests passed `65/65`, and Rust format/clippy passed. Settings and
GPUI screenshots were captured and inspected. Generated build outputs were
cleaned after evidence capture. Physical device, signed release, real model
download, provider timing and live signed AniBox narration remain **NOT
VERIFIED**. See [Phase 156 evidence]
(evidence/phase156-gpui-artifact-sync.md) and [Phase 156 task]
(tasks/ANISUB-PHASE156-2026-12-06.md).

2026-12-06 Phase 157: completed a controlled release preflight. The current
source produced one unsigned ARM release APK with GPUI/sherpa integrity gates,
R8 and release packaging all passing; `aapt2` reported package
`com.anisub.runtime`, version `0.4.0` / versionCode `5`, target SDK 34 and the
expected ARM ABIs. `apksigner` rejected the artifact because it was unsigned,
and `make-release-manifest.mjs` failed closed without producing `anisub.json`.
No keystore or signing material exists in the workspace, so signed APK,
physical-device installation, model/voice download and live signed AniBox
narration remain **NOT VERIFIED**. The temporary APK/build output was removed.
See [Phase 157 evidence]
(evidence/phase157-release-preflight.md) and [Phase 157 task]
(tasks/ANISUB-PHASE157-2026-12-06.md).

2026-12-06 Phase 158: added the bounded Android OCR/ASR input contracts. The
new pure-Java seam accepts only redacted frame/audio metadata, requires explicit
consent and producer authorization, bounds dimensions/audio duration/bytes and
recognition text, and rejects stale generations before callbacks can be used.
No capture permission, MediaProjection, microphone path, model dependency,
AniBox payload or hard-sub compositor was added. TDD RED/GREEN was recorded;
the focused test passed, the full Android JVM suite passed `394/394` across
`52` suites, `lintDebug` passed, root tests passed `40/40`, and root checks
covered `15` modules. OCR/ASR remains **CONTRACT/PARTIAL/BLOCKED** until an
authorized bounded producer exists; hard-sub masking remains player-owned.
See [Phase 158 evidence]
(evidence/phase158-bounded-input-contracts.md) and [Phase 158 task]
(tasks/ANISUB-PHASE158-2026-12-06.md).

2026-12-06 Phase 159: added the direct-text-first input router. A session now
selects exactly one source in the documented order: direct text, authorized
OCR, authorized ASR, or fail-closed `NONE`. The policy is pure and does not
request capture permissions or switch sources after an in-flight provider
failure. TDD RED/GREEN was recorded; the focused test passed, the full Android
JVM suite passed `398/398` across `53` suites, `lintDebug` passed, root tests
passed `40/40`, and root checks covered `15` modules. OCR/ASR remains
**CONTRACT/PARTIAL/BLOCKED** until an authorized producer exists, and hard-sub
masking remains player-owned. See [Phase 159 evidence]
(evidence/phase159-input-routing.md) and [Phase 159 task]
(tasks/ANISUB-PHASE159-2026-12-06.md).

2026-12-06 Phase 160: hardened the cue timeline admission boundary. Malformed
IDs, text, languages and media ranges are now rejected before timeline state
mutation, including null text that previously could throw at `text.length()`.
The service reports `ERROR/MALFORMED` distinctly from `ERROR/BACKPRESSURE`.
TDD RED/GREEN was recorded; the focused tests passed, the full Android JVM
suite passed `400/400` across `53` suites, `lintDebug` passed, root tests passed
`40/40`, and root checks covered `15` modules. No AniBox/protocol behavior was
changed. See [Phase 160 evidence]
(evidence/phase160-cue-timeline-admission.md) and [Phase 160 task]
(tasks/ANISUB-PHASE160-2026-12-06.md).

2026-12-06 Phase 161: added pre-download model compatibility admission. The
Android composition root now injects a `ModelCompatibility`-backed gate into
each voice-pack manager; an incompatible API/ABI/provider pack is rejected
before network, staging or registry mutation, while the installed version
remains usable. Post-install smoke and load-time checks remain in place as
independent defenses. TDD RED/GREEN was recorded; focused verification passed.
Full Android JVM passed `403/403` across `53` suites, `lintDebug` passed, root
tests passed `40/40`, root checks covered `15` modules, and generated Gradle
outputs were cleaned. No AniBox/protocol behavior changed. Physical device,
signed release, real model download, provider timing and live signed AniBox
narration remain **NOT VERIFIED**. See [Phase 161 evidence]
(evidence/phase161-pre-download-compatibility.md) and [Phase 161 task]
(tasks/ANISUB-PHASE161-2026-12-06.md).

2026-12-06 Phase 162: closed the missing voice-update projection in the
owner-observer UI path. `Capabilities` now emits the optional minor-2
`voices.<lang>.updateAvailable` marker, the bounded Java decoder projects it as
`UPDATE_AVAILABLE` with ERROR/DOWNLOADING/MODEL_MISSING safety precedence, and
Rust/GPUI renders `Có bản cập nhật` plus the settings-directed body without
opening a playback session or exposing an unbacked action. TDD RED/GREEN was
recorded. Rust UI passed `30/30`, GPUI Android passed `36/36`, fmt/check/clippy
passed, Android JVM passed `406/406` across `53` suites, `lintDebug` passed,
root tests passed `40/40`, and root checks covered `15` modules. The changed
GPUI source was rebuilt for all four ABI artifacts at API 26, integrity
verification passed, and the x86/API34 emulator opened the real GPUI
NativeActivity; the screenshot was visually inspected. Physical device,
signed release, real model download and live signed AniBox narration remain
**NOT VERIFIED**. See [Phase 162 evidence]
(evidence/phase162-gpui-update-state.md) and [Phase 162 task]
(tasks/ANISUB-PHASE162-2026-12-06.md).

2026-12-06 Phase 163: revalidated the current HEAD on the isolated API-34 x86
emulator with the DEBUG same-signer contract client. Both debug APKs built and
installed; the service accepted the caller and received the bounded
HELLO/OPEN/CUES/PLAY/CLOSE sequence. The clean runtime returned
`VOICE_PACK_MISSING`, then rejected obsolete work as `STALE`, so transport and
fail-closed lifecycle behavior passed but 4-cue narration `STARTED/FINISHED`
timing remains **NOT VERIFIED** without a voice pack. The screenshot was
visually inspected. Signed release, physical device, model download, acoustic
timing and live signed AniBox narration remain **NOT VERIFIED**. See [Phase 163
evidence](evidence/phase163-contract-current-head.md) and [Phase 163 task]
(tasks/ANISUB-PHASE163-2026-12-06.md).

2026-12-06 Phase 164: closed the emulator voice-pack and AI callback gate.
Using the DEBUG-only consent path, the pinned Vietnamese VAIS pack downloaded
`64017617` bytes, passed integrity verification and native smoke, then reached
`READY`. The same-signer contract client completed 4/4 AI cues with exactly one
`STARTED`/`FINISHED` pair per cue; start deltas were `33/279/20/21 ms` (mean
`88 ms`, max `279 ms`) on API-34 x86. The client UI screenshot was inspected and
test app data was cleared afterward. This remains emulator-only evidence:
signed release, physical-TV acoustic/thermal/RAM gates, long-session behavior
and live signed AniBox playback remain **NOT VERIFIED**. See [Phase 164
evidence](evidence/phase164-voicepack-contract.md) and [Phase 164 task]
(tasks/ANISUB-PHASE164-2026-12-06.md).

2026-12-06 Phase 165: closed the current-head emulator translation-to-
narration gate. The consented ML Kit Vietnamese model reported `vi=ready` and
`en=ready`; the checked-in synthetic provider smoke returned `24/24 ok` with
cold `158 ms`, warm mean `132 ms`, warm max `200 ms`. An English-input,
Vietnamese-voice contract session completed 4/4 cue callback pairs with no
translation-missing, duplicate or missing callback; start deltas were
`79/330/321/73 ms`, all inside the 2.5 s cue windows. Screenshot was inspected
and test app data was cleared. Translation quality, signed release,
physical-TV behavior and live signed AniBox playback remain **NOT VERIFIED**.
See [Phase 165 evidence](evidence/phase165-translation-contract.md) and [Phase
165 task](tasks/ANISUB-PHASE165-2026-12-06.md).
2026-12-06 Phase 166: replayed the current control-lane JVM suites for
pause/resume, seek/source epoch retirement, playback-speed rebase, narration
cancellation, timeline bounds and released-client wire compatibility. All six
suites passed: `99/99`, failed `0`, skipped `0`. This is source-level evidence;
physical-TV input, signed release, acoustic/thermal/RAM behavior and live signed
AniBox playback remain **NOT VERIFIED**. See [Phase 166 evidence]
(evidence/phase166-control-lane.md) and [Phase 166 task]
(tasks/ANISUB-PHASE166-2026-12-06.md).

2026-12-06 Phase 167: closed the smallest GPUI ownership gap with a bounded
local `OpenSettings` route. `MODEL_MISSING` and `UPDATE_AVAILABLE` expose only
that local action; GPUI invokes an explicit Android `SettingsActivity` intent,
with no Messenger command, protocol change or AniBox edit. TDD RED/GREEN was
recorded. Rust UI passed `31/31`, GPUI Android `37/37`, fmt/check/clippy passed,
Android JVM and `lintDebug` passed, root tests passed `40/40`, and root checks
covered `15` modules. The API-34 x86 GPUI screenshot was visually inspected.
The source/test/visual gates pass, but a clean DPAD Settings-to-NativeActivity
transition was not reproduced reliably in this emulator session and remains
**NOT VERIFIED**. Physical TV, signed release, real model download and live
signed AniBox narration remain **NOT VERIFIED**. See [Phase 167 evidence]
(evidence/phase167-gpui-local-settings.md) and [Phase 167 task]
(tasks/ANISUB-PHASE167-2026-12-06.md).

2026-12-06 Phase 168: added a debug-only, DUMP-protected `open-gpui` harness
command so the owner APK's non-exported GPUI `NativeActivity` can be launched
deterministically on the emulator. The source privacy test passed `3/3`; no
production manifest, protocol, caller-trust or AniBox behavior changed. The
first real launch exposed a GPUI dispatch panic, so the DPAD acceptance gate
was carried forward into Phase 169 rather than reported as complete. See
[Phase 168 evidence](evidence/phase168-debug-gpui-launch.md) and [Phase 168
task](tasks/ANISUB-PHASE168-2026-12-06.md).

2026-12-06 Phase 169: fixed the reproduced GPUI `SIGABRT` caused by registering
`Window::on_key_event` during `Render` before an active dispatch node existed.
TDD RED/GREEN passed (`17` focused render-plan tests); all four native ABIs
were rebuilt and integrity metadata updated. The fresh API-34 x86 debug APK
kept `NativeActivity` alive, rendered the `MODEL_MISSING` action, and opened
the local `SettingsActivity` for both `DPAD_CENTER` and `ENTER`. The emulator
screenshot was visually inspected. Signed release, physical TV, real model
download on a signed build, acoustic/thermal/RAM behavior and live signed
AniBox narration remain **NOT VERIFIED**. See [Phase 169 evidence]
(evidence/phase169-gpui-dispatch-panic.md) and [Phase 169 task]
(tasks/ANISUB-PHASE169-2026-12-06.md).

2026-12-06 Phase 170: ran one controlled current-source release preflight
after the Phase 169 native artifact refresh. `signingReport` passed but showed
`release Config: null`; the only configured signer is the debug keystore.
`assembleRelease` passed with all native-integrity/R8 packaging gates, while
`apksigner` and `make-release-manifest.mjs` correctly rejected the unsigned
APK. Build output was cleaned and no release manifest was produced. The
production signer, signed installation, physical-TV run and live signed AniBox
narration remain **NOT VERIFIED**. See [Phase 170 evidence]
(evidence/phase170-release-preflight.md) and [Phase 170 task]
(tasks/ANISUB-PHASE170-2026-12-06.md).

2026-12-06 Phase 171: completed a requirement-by-requirement audit against the
blueprint Definition of 100%. Source/JVM/Rust/emulator gates are separated from
physical, signed-release and live signed-pair gates. The audit confirms no
remaining source gate can be truthfully closed by reusing unsigned or emulator
evidence; production signing, target hardware and released AniBox pairing stay
**BLOCKED/NOT VERIFIED**, while OCR/ASR capture and hard-sub masking remain
explicit ownership boundaries. See [Phase 171 evidence]
(evidence/phase171-completion-audit.md) and [Phase 171 task]
(tasks/ANISUB-PHASE171-2026-12-06.md).

2026-12-06 Phase 172: added a secret-free owner signing seam. Release builds
accept all four `ANISUB_RELEASE_*` environment values, preserve the ignored
`keystore.properties` fallback only when no ENV is present, and fail closed on
partial ENV without logging credentials. TDD RED/GREEN passed; independent
review caught and the implementation fixed mixed-source and empty-ENV signing
risks. A
temporary test keystore produced an APK verified with v1/v2 signing, while the
full Android JVM suite passed `409/409` and `lintDebug` passed. Temporary key,
APK and build output were removed. Production signing and real target gates
remain **NOT VERIFIED**. See [Phase 172 evidence]
(evidence/phase172-release-signing-env.md) and [Phase 172 task]
(tasks/ANISUB-PHASE172-2026-12-06.md).

2026-12-08 Phase 173: validated the current AniSub debug APK on the
`AniBox_TV_API34_X86_DEBUG` emulator with real AniBox `v2.9.6.3`. AniBox
launched, entered the real player, and completed a trusted HELLO/CAPABILITIES
handshake with AniSub. The AniSub settings surface reported `v0.4.0`, the
Vietnamese VAIS voice as ready, AI narration enabled, 30% movie-volume
reduction, and 1.0x reading speed. The consented VAIS and ML Kit `en/vi`
models reached ready state; a same-signer 4-cue contract session completed
4/4 STARTED and 4/4 FINISHED callbacks with start deltas `10/271/289/8 ms`.
The live AniBox source reported `exact=false`, so narration was not forced into
that Vietsub playback. No physical device was used. Signed-release,
physical-acoustic/thermal/RAM and owner-run real-device gates remain **NOT
VERIFIED**. See [Phase 173 evidence]
(evidence/phase173-anibox-2.9.6.3-emulator.md) and [Phase 173 task]
(tasks/ANISUB-PHASE173-2026-12-08.md).

2026-12-08 Phase 174: ran the missing real A/V E2E audit on the same emulator.
The real AniBox player rendered video and visible Vietnamese hardsub, and the
AniBox↔AniSub trust handshake passed. The observed sources did not provide a
usable Vietnamese text track or resolved softsub: AniSub recorded an external
lookup `UnknownHostException`, zero matched candidates, and
`SOFTSUB_NOT_FOUND`. The VAIS model loaded and reached `speak STARTED`, but
audio delivery reproduced `speak failed TIMEOUT` with an AudioFlinger buffer
timeout and no `FINISHED` event. Therefore subtitle/voice synchronization,
no-drop behavior, acoustic correctness and live narration remain **NOT
VERIFIED/FAILED**; this phase is a release blocker, not a completion claim.
See [Phase 174 evidence](evidence/phase174-e2e-anibox.md) and [Phase 174 task]
(tasks/ANISUB-PHASE174-2026-12-08.md).

2026-12-08 Phase 175: fixed the API 34 short-utterance voice startup path. The
AudioTrack start threshold is one frame on API 31+, `play()` failures propagate,
and the PCM drain gate was preserved. TDD RED/GREEN passed; the full Android JVM
suite later passed `412/412`, `lintDebug` reported no issues, and the x86 AVD
replay reached `STARTED -> FINISHED` for short and long Vietnamese fixtures.
This closes the isolated emulator voice failure, not softsub/video
synchronization. See [Phase 175 evidence]
(evidence/phase175-voice-output.md) and [Phase 175 task]
(tasks/ANISUB-PHASE175-2026-12-08.md).

2026-12-08 Phase 176: removed residual AudioFlinger cleanup timeouts by using
`AudioTrack.stop()` for halt/reset/release. TDD RED/GREEN passed, and a single
fresh x86 APK replay showed both short and long voice fixtures finish with zero
failures and no `BUFFER TIMEOUT`. Real AniBox softsub resolution and exact
subtitle-to-video timing remain open gates; AniSub is not yet 100% complete.
See [Phase 176 evidence](evidence/phase176-voice-cleanup.md) and [Phase 176 task]
(tasks/ANISUB-PHASE176-2026-12-08.md).

2026-12-08 Phase 186: separated the stable internal snapshot dedupe identity
from the latest AniBox transport cue identity. This fixes the re-emitted
snapshot path where AniSub correctly avoided duplicate speech but returned a
stale callback ID that AniBox refused. TDD RED/GREEN passed, full Android JVM
tests and `lintDebug` passed, and the final warmed API-34 x86 replay completed
5/5 accepted `STARTED` and 5/5 accepted `FINISHED` callbacks with no
`ERROR`/`EXPIRED`/`TIMEOUT` events. The AVD UI was visually checked in
landscape. Signed-release, physical-device and external-provider gates remain
**NOT VERIFIED**. See [Phase 186 evidence]
(evidence/phase186-snapshot-callback-identity.md) and [Phase 186 task]
(tasks/ANISUB-PHASE186-2026-12-08.md).

2026-12-08 Phase 188: implemented the missing Android hardsub producer. Settings now requests
explicit MediaProjection consent; AniSubService starts a foreground capture session; the producer
mirrors a bounded display, crops the subtitle ROI, uses latest-frame/250 ms cadence and one
in-flight local Latin/Chinese ML Kit OCR request, then injects accepted cues into the existing
session/revision narration queue. TDD RED/GREEN, full JVM tests, lint, x86 debug build/install
and the AVD capture startup gate passed after fixing the API-34 callback-order crash. The AniBox
replay still had no playable source, so real hardsub OCR, softsub delivery, voice correctness,
subtitle/video sync and no-drop behavior remain **NOT VERIFIED**. See [Phase 188 evidence]
(evidence/phase188-hardsub-capture.md) and [Phase 188 task]
(tasks/ANISUB-PHASE188-2026-12-08.md).

2026-12-10 Phase 189: unified direct softsub and consented hardsub OCR behind one
`SubtitleInputPipeline` in `AniSubService`. Direct `CUES` now pass through the
same normalization, session/revision and bounded dedupe seam as OCR; recent
softsub wins across OCR timestamp bucket boundaries, `endMs=-1` remains valid,
and enabling capture no longer clears live dedupe state. TDD RED/GREEN, 443 JVM
tests, lint, x86 debug build/install and the final AVD OCR fixture passed. The
available AniBox source still did not play, so real softsub/hardsub playback,
voice/video timing and no-drop behavior remain **NOT VERIFIED**. See [Phase 189
evidence](evidence/phase189-unified-ingress.md) and [Phase 189 task]
(tasks/ANISUB-PHASE189-2026-12-10.md).
2026-12-10 Phase 190: added a debug-only burned-in subtitle fixture, bounded OCR
diagnostics, ROI upscale, opaque-buffer handling, and a frame-active fixture
under TDD. Focused source tests, full Android unit tests/lint, debug
build/install, MediaProjection 960x540 creation, live ML Kit frame processing,
and live hardsub admission pass on the emulator: later frames report a live ROI
signal, `hardsub ocr accepted`, and `hardsub accepted`. The isolated contract
client also shows `STARTED/FINISHED`, but its synthetic clock has multi-second
deltas, so exact subtitle/video/voice timing remains **NOT VERIFIED**. Softsub
contract evidence remains a separate PASS. See [Phase 190 evidence]
(evidence/phase190-hardsub-live.md).
2026-12-10 Phase 191: fixed the isolated contract-client timing harness. It now
models `SYNC_HOLD -> PREROLL_READY -> PLAY`, reports media-clock deltas instead
of wall-clock deltas, and closes only after the synthetic media position reaches
the end. TDD RED/GREEN, runtime full unit tests/lint, contract-client build/lint,
and an emulator replay all pass: c0..c11 each produced STARTED/FINISHED with no
ERROR/EXPIRED and final media deltas of +28..+96ms. This is synthetic media-clock
evidence only; real AniBox/provider, signed-release, acoustic, and physical
device gates remain **NOT VERIFIED**. See [Phase 191 evidence]
(evidence/phase191-contract-clock.md) and [Phase 191 task]
(tasks/ANISUB-PHASE191-2026-12-10.md).
2026-12-10 Phase 192: fixed the runtime starvation path where an AniBox PAUSE
acknowledging `SYNC_HOLD` stopped the AI pipeline before prefetched PCM was
ready. A held, non-active pause now preserves bounded preroll and PLAY restores
it; normal pause/active-speech cancellation remains unchanged. TDD RED/GREEN,
full runtime tests/lint, contract-client tests/lint, and a fresh-process
emulator replay pass: all c0..c11 reached STARTED/FINISHED with no
ERROR/EXPIRED, and the runtime trace shows one hold followed by twelve
submit/start/finish pairs. Translation startup still produced +12..+502ms
media deltas, so exact translated A/V timing remains **NOT VERIFIED**. See
[Phase 192 evidence](evidence/phase192-sync-hold-prefetch.md) and [Phase 192
task](tasks/ANISUB-PHASE192-2026-12-10.md).
2026-12-10 Phase 193: added a bounded 90-second paused startup promotion
horizon while retaining the five-second live horizon. The focused CueIntake
RED/GREEN test passed; this was followed by the full-window correction in
Phase 194. See [Phase 193 task](tasks/ANISUB-PHASE193-2026-12-10.md).
2026-12-10 Phase 194: fixed `PREROLL_READY` to count the complete admitted
startup window rather than only the inspected prepared prefix. RED/GREEN,
full tests/lint, build, and emulator replay passed; diagnostics confirmed
`window=8 prepared=8`. See [Phase 194 task]
(tasks/ANISUB-PHASE194-2026-12-10.md).
2026-12-10 Phase 195–197: stabilized output ordering/lifecycle and cached the
per-cue AI rate so prepared PCM is not regenerated at submit. Each phase had a
RED/GREEN focused test; full tests/lint and debug builds passed. See the
[Phase 195](tasks/ANISUB-PHASE195-2026-12-10.md), [Phase 196]
(tasks/ANISUB-PHASE196-2026-12-10.md), and [Phase 197]
(tasks/ANISUB-PHASE197-2026-12-10.md) packets.
2026-12-10 Phase 198: the lower AudioTrack buffer experiment was rolled back
after replay regression; it is not part of the final artifact.
2026-12-10 Phase 199: added the prepared-cue boundary start gate. A fresh
emulator replay reached all c0..c11 with no ERROR/EXPIRED and media deltas
+8..+39ms. Full AniSub tests/lint, Contract Client tests/lint, debug build and
emulator installation pass. Real provider/acoustic, signed-release, and
physical-device gates remain NOT VERIFIED. See [Phase 199 evidence]
(evidence/phase199-prepared-start-gate.md) and [Phase 199 task]
(tasks/ANISUB-PHASE199-2026-12-10.md).
2026-12-10 Phase 200: hardened the hardsub admission seam against repeated
long-visible lines and out-of-order ML Kit callbacks. A line remains suppressed
until a different line or reset is observed; older/equal media-time callbacks
are rejected as stale. TDD RED/GREEN passed, an independent reviewer found and
closed the callback-order gap, full Android JVM tests passed, and `lintDebug`
passed. This is an input-admission correctness gate; OCR character accuracy
and real-provider acoustic timing remain separate evidence gates. See
[Phase 200 evidence](evidence/phase200-hardsub-persistent-dedupe.md) and
[Phase 200 task](tasks/ANISUB-PHASE200-2026-12-10.md).
2026-12-10 Phase 201: retired in-flight hardsub OCR callbacks when capture is
stopped. Delivery is now gated atomically, listener code runs outside the
coordinator monitor to avoid stop/callback lock inversion, and captured frames
are recycled in `finally` even when listeners throw. TDD RED/GREEN, independent
review, full Android JVM tests, and `lintDebug` pass. See [Phase 201 evidence]
(evidence/phase201-retire-inflight-hardsub.md) and [Phase 201 task]
(tasks/ANISUB-PHASE201-2026-12-10.md).
2026-12-10 Phase 202: closed the writer race where a concurrent stop/seek could
re-arm the sink and emit one stale PCM chunk after the current-generation check.
The writer now rechecks after `play()` and serializes the non-blocking write with
the generation guard. TDD RED/GREEN, independent review, full Android JVM tests,
and `lintDebug` pass. See [Phase 202 evidence]
(evidence/phase202-stale-pcm-stop-race.md) and [Phase 202 task]
(tasks/ANISUB-PHASE202-2026-12-10.md).
2026-12-10 Phase 203: added a regression gate for the approved Cake Piper
speaker boundary. A temporary five-speaker RED check correctly failed against
the current catalog; the retained GREEN check locks the two approved voices
(sid0/sid2) and keeps sid1/sid3/sid4 out until provenance/owner approval exists.
Full Android unit tests (465) and `lintDebug` pass. This does not establish
acoustic quality, automatic character casting, TVB-style acting, or real AniBox
timing. See [Phase 203 evidence](evidence/phase203-cake-speaker-catalog.md) and
[Phase 203 task](tasks/ANISUB-PHASE203-2026-12-10.md).
2026-12-10 Phase 204: mapped an ONNX speaker/catalog mismatch from generic
`PROVIDER_FAILED` to explicit `MODEL_INCOMPATIBLE`. The classifier is
cycle-safe across wrapped causes and preserves corrupt, missing-pack, native,
and generic error codes. TDD RED/GREEN, 466 Android unit tests, `lintDebug`,
and independent review pass. This is an error-boundary gate, not acoustic or
real AniBox timing evidence. See [Phase 204 evidence]
(evidence/phase204-speaker-model-mismatch.md) and [Phase 204 task]
(tasks/ANISUB-PHASE204-2026-12-10.md).
2026-12-10 Phase 205: ran the current debug APK on the API 34 x86 TV emulator.
The UI listed only approved Cake sid0/sid2; the pack downloaded and verified;
real sherpa-onnx smoke produced non-empty 22,050 Hz PCM for both speakers; and
preview selection resolved to `cake-ngoc-lan` and `cake-quang-huy`. This is
emulator functional evidence only: acoustic quality, P650, real AniBox timing,
physical device, and signed release remain NOT VERIFIED. See [Phase 205
evidence](evidence/phase205-cake-voice-emulator.md) and [Phase 205 task]
(tasks/ANISUB-PHASE205-2026-12-10.md).
2026-12-10 Phase 206: made hard-subtitle capture ordering explicit. The
projection clock rejects backward media positions without poisoning its cadence
state, while SessionGate rejects same-revision playback discontinuities so a
legitimate seek creates the new capture generation required to accept the new
position. TDD RED/GREEN, full Android JVM tests (468), `lintDebug`, and
independent review pass. OCR accuracy, real AniBox timing, acoustic quality,
physical-device, and signed-release gates remain NOT VERIFIED. See [Phase 206
evidence](evidence/phase206-projection-clock-order.md) and [Phase 206 task]
(tasks/ANISUB-PHASE206-2026-12-10.md).
2026-12-10 Phase 207: fixed permanent hardsub suppression for a line that
reappears after a confirmed blank interval. Two distinct newer empty OCR frames
end the visible run; one, stale, duplicate-position, or failed recognition does
not. TDD RED/GREEN, full Android JVM tests (470), `lintDebug`, and independent
review pass. OCR visual accuracy and real-device blank classification remain
NOT VERIFIED. See [Phase 207 evidence]
(evidence/phase207-hardsub-repeat-gap.md) and [Phase 207 task]
(tasks/ANISUB-PHASE207-2026-12-10.md).
2026-12-10 Phase 208: fixed same-bucket hardsub re-admission after a confirmed
blank interval. The reset removes only an hardsub-owned key, preserves a
softsub-owned key, and keeps a high-water mark across blank observations so an
older OCR callback cannot narrate after reset. TDD RED/GREEN, full Android JVM
tests (472), `lintDebug`, and independent review pass. See [Phase 208 evidence]
(evidence/phase208-hardsub-key-release.md) and [Phase 208 task]
(tasks/ANISUB-PHASE208-2026-12-10.md).
2026-12-10 Phase 209: moved hardsub pipeline admission behind the active
capture coordinator. OCR adapters now emit recognition events without mutating
state; stopped callbacks cannot alter dedupe state, and recognized callbacks
recycle frames even when admission throws. TDD RED/GREEN, full Android JVM
tests (475), `lintDebug`, and independent review pass. See [Phase 209 evidence]
(evidence/phase209-hardsub-admission-gate.md) and [Phase 209 task]
(tasks/ANISUB-PHASE209-2026-12-10.md).
2026-12-10 Phase 210: bound queued hardsub delivery and foreground cleanup to
the originating capture instance. Stale outcomes from stopped/replaced
captures are rejected, and a failed old start cannot remove the new capture's
foreground state. TDD RED/GREEN, full Android JVM tests (477), `lintDebug`, and
independent review pass. See [Phase 210 evidence]
(evidence/phase210-hardsub-delivery-identity.md) and [Phase 210 task]
(tasks/ANISUB-PHASE210-2026-12-10.md).
2026-12-10 Phase 211: bounded translation-model waiting. An observed stalled
DownloadManager row now fails visibly after the watchdog window, while
temporarily unknown telemetry is tolerated and continuously unavailable
telemetry has its own bounded failure. Reset/generation invalidation prevents
old progress callbacks from failing a new session. TDD RED/GREEN, full Android
JVM tests (483), `lintDebug`, and independent review pass. See [Phase 211
evidence](evidence/phase211-model-download-watchdog.md) and [Phase 211 task]
(tasks/ANISUB-PHASE211-2026-12-10.md).
2026-12-10 Phase 212: bounded the Android hardsub OCR request lifecycle.
Every OCR request now has a token and timeout; stop invalidates admission
before releasing its frame/crop, late callbacks cannot mutate a replacement
capture, and synchronous setup failures recycle intermediate bitmaps. TDD
RED/GREEN, full Android JVM tests (487), `lintDebug`, and independent review
pass. See [Phase 212 evidence](evidence/phase212-hardsub-ocr-lifecycle.md) and
[Phase 212 task](tasks/ANISUB-PHASE212-2026-12-10.md).
2026-12-10 Phase 213: unified softsub and hardsub identity across snapshot and
timeline ingress. Exact dedupe-key mapping prevents a late softsub from being
paired with the wrong OCR cue; live/admitted guards prevent replay after
bounded history eviction; timeline promotion preserves the latest transport
callback ID while using the shared internal identity. TDD RED/GREEN, full
Android JVM tests (493), `lintDebug`, and independent review pass. See
[Phase 213 evidence](evidence/phase213-cross-source-dedupe.md) and
[Phase 213 task](tasks/ANISUB-PHASE213-2026-12-10.md).
2026-12-10 Phase 214: made a revision-changing full `CUES` snapshot start a
fresh input epoch. Previous active/queued speech, timeline entries, aliased
callbacks, translations and language-detection state are retired before the
new snapshot; reused cue IDs can therefore carry new text without replaying the
old revision. Same-revision snapshots and PAUSE/PLAY retention remain intact.
TDD RED/GREEN, full Android JVM tests (495), `lintDebug`, and independent review
pass. See [Phase 214 evidence]
(evidence/phase214-revision-snapshot-epoch.md) and [Phase 214 task]
(tasks/ANISUB-PHASE214-2026-12-10.md).
2026-12-10 Phase 215: blocked delayed softsub replay after hardsub disappearance.
Confirmed empty OCR frames now retain bounded per-text high-water marks; a
softsub at or before the disappearance point is stale, while a later genuine
occurrence remains admissible. TDD RED/GREEN, full Android JVM tests (496),
`lintDebug`, and independent review pass. See [Phase 215 evidence]
(evidence/phase215-stale-softsub-after-hardsub.md) and [Phase 215 task]
(tasks/ANISUB-PHASE215-2026-12-10.md).
2026-12-10 Phase 216: made hardsub capture context coherent across the service
and projection thread. The immutable snapshot carries session/revision,
position, monotonic anchor, speed and playing state; OCR positions advance
during uninterrupted playback, and the projection thread no longer resets the
shared subtitle pipeline. TDD RED/GREEN, full Android JVM tests (499),
`lintDebug`, and independent review pass. See [Phase 216 evidence]
(evidence/phase216-coherent-capture-context.md) and [Phase 216 task]
(tasks/ANISUB-PHASE216-2026-12-10.md).
2026-12-10 Phase 217: stabilized the legacy Vietnamese voice selection against
remote catalog reordering. Production lookup now resolves explicit
`vi-vais1000-medium` for both the default pack and Vietnamese language lookup;
minimal synthetic catalogs retain a bounded compatibility fallback. TDD
RED/GREEN, full Android JVM tests (500), `lintDebug`, and independent review
pass. Voice pronunciation quality, regional coverage, TVB-era voice style,
real AniBox timing, physical-device acoustics, and signed-release gates remain
NOT VERIFIED. See [Phase 217 evidence]
(evidence/phase217-stable-legacy-voice-default.md) and [Phase 217 task]
(tasks/ANISUB-PHASE217-2026-12-10.md).
2026-12-10 Phase 218: closed the OCR-first/direct-softsub duplicate race across
adjacent 500 ms buckets. A direct cue now replaces a matching live hardsub
identity only when session, generation, normalized text and bounded visible
interval overlap all agree; bounded metadata is retired with dedupe state.
TDD RED/GREEN, full Android JVM tests (502), `lintDebug`, and independent
review pass. OCR accuracy, provider discovery, real AniBox timing,
physical-device acoustics, and signed-release gates remain NOT VERIFIED. See
[Phase 218 evidence](evidence/phase218-cross-bucket-source-dedupe.md) and
[Phase 218 task](tasks/ANISUB-PHASE218-2026-12-10.md).
2026-12-10 Phase 219: made unspecified AI voice selection deterministic. A
saved usable voice wins; otherwise the registry prefers the stable default pack
for the language and then falls back to another usable voice of that language.
Reordered catalogs therefore keep VAIS as the Vietnamese default while explicit
Cake selection remains honored. TDD RED/GREEN, full Android JVM tests (505),
`lintDebug`, and independent review pass. Pronunciation quality, regional
coverage, TVB-era voice style, real AniBox timing, physical-device acoustics,
and signed-release gates remain NOT VERIFIED. See [Phase 219 evidence]
(evidence/phase219-deterministic-default-voice.md) and [Phase 219 task]
(tasks/ANISUB-PHASE219-2026-12-10.md).
2026-12-10 Phase 220: enforced the catalog/native voice sample-rate contract
 during normal load and candidate smoke. A mismatch releases the native handle,
 returns `MODEL_INCOMPATIBLE`, and cannot promote a pack READY. TDD RED/GREEN,
 full Android JVM tests (506), `lintDebug`, and independent review pass.
 Pronunciation quality, realtime factor, real AniBox timing, physical-device
 behavior, and signed-release gates remain NOT VERIFIED. See [Phase 220
 evidence](evidence/phase220-sample-rate-compatibility.md) and [Phase 220 task]
(tasks/ANISUB-PHASE220-2026-12-10.md).
2026-12-10 Phase 221: exposed detailed voice-pack download admission errors.
Settings now preserves and renders `INCOMPATIBLE` from runtime preflight while
keeping `IN_USE` and `UNSUPPORTED` distinct; the legacy boolean API remains
compatible. TDD RED/GREEN, full Android JVM tests (508), `lintDebug`, and
independent review pass. Model policy, voice quality, real AniBox timing,
physical-device behavior, and signed-release gates remain NOT VERIFIED. See
[Phase 221 evidence](evidence/phase221-voice-download-errors.md) and [Phase
221 task](tasks/ANISUB-PHASE221-2026-12-10.md).
2026-12-10 Phase 222: broadened the local Android hardsub OCR script set.
Bundled ML Kit Latin, Chinese, Japanese and Korean recognizers now share the
same bounded ROI request and cleanup lifecycle, matching the script coverage
promised by the settings UI. TDD RED/GREEN, full Android JVM tests (510),
`lintDebug`, and independent review are required for closure. OCR character
accuracy across real anime frames, real AniBox timing, physical-device
performance, and signed-release gates remain NOT VERIFIED. See [Phase 222
evidence](evidence/phase222-local-hardsub-scripts.md) and [Phase 222 task]
(tasks/ANISUB-PHASE222-2026-12-10.md).
2026-12-11 Phase 223: added a privacy-safe verbatim/normalized-match gate to the debug hardsub
fixture. The first live emulator run correctly exposed a selector defect:
capture/admission passed but the fixed Chinese text comparison returned
`verbatimMatch=false` because a Korean recognizer hallucination won the old ensemble.
This phase is diagnostic and is closed by Phase 224, not a hardsub correctness
claim by itself. See [Phase 223 evidence]
(evidence/phase223-hardsub-ocr-exact.md) and [Phase 223 task]
(tasks/ANISUB-PHASE223-2026-12-11.md).
2026-12-11 Phase 224: fixed hardsub ensemble selection so candidates must match
the script expected by their recognizer before script-evidence/confidence/length
ranking. The fixed Chinese emulator fixture now reports `accepted=true` and
`normalizedMatch=true` with confidence `0.825`; Android JVM tests (512), `lintDebug`,
and `git diff --check` pass. Broad real-video OCR accuracy and exact AniBox
playback timing remain NOT VERIFIED. See [Phase 224 evidence]
(evidence/phase224-hardsub-selector.md) and [Phase 224 task]
(tasks/ANISUB-PHASE224-2026-12-11.md).
2026-12-11 Phase 225: made the Settings hardsub state truthful by binding it
to the live MediaProjection producer instead of a stale persisted preference.
Focused RED/GREEN, full Android JVM tests (522), `lintDebug`, and emulator
state inspection pass. See [Phase 225 evidence]
(evidence/phase225-hardsub-activation-state.md) and [Phase 225 task]
(tasks/ANISUB-PHASE225-2026-12-11.md).
2026-12-11 Phase 226: activated a bounded standalone hardsub session when AniBox
has not sent a softsub `OPEN`, kept the local clock from waiting on an absent
`SYNC_HOLD`, and admitted late local OCR results without weakening strict
external AniBox timing. On the x86 emulator with the real AniBox player and a
burned-in Vietnamese line, the production chain reached OCR ACCEPT, speech
submit, speech started, and speech finished. Full Android JVM tests (522),
`lintDebug`, and emulator production evidence pass. Physical audio, provider
coverage, signed release, and universal exact timing remain NOT VERIFIED. See
[Phase 226 evidence](evidence/phase226-hardsub-production.md) and [Phase 226
task](tasks/ANISUB-PHASE226-2026-12-11.md).
2026-12-12 Phase 227: added an explicit per-session softsub-first source policy
for the Android ingress. OCR remains the automatic fallback until an accepted
direct cue is observed; empty snapshots do not make a false availability claim.
A matching queued OCR job is replaced by a later direct cue, and late OCR uses
one bounded freshness rule for both local and AniBox sessions. Test-first RED /
GREEN, 530 JVM tests and lint passed. AniBox-first emulator integration then
kept the real AniBox player in landscape while AniSub's consented OCR service
accepted hardsub lines and completed speech output; duplicate OCR frames were
rejected. Softsub provider handoff, human acoustic review, signed release,
physical device, and universal exact timing remain NOT VERIFIED. See [Phase 227
evidence](evidence/phase227-input-source-selection.md).
2026-12-12 Phase 228: added a bounded OCR candidate-shape gate after the
AniBox-first emulator run exposed long scene-text candidates being admitted
when no subtitle was visible. Empty/no-signal frames now remain empty, while
normal one- and two-line hardsub candidates still reach speech. Test-first
RED/GREEN, 535 JVM tests, lint, x86 APK installation, and live AniBox hardsub
playback passed. Softsub provider handoff, human acoustic review, signed
release, physical device, and universal exact lip-sync remain NOT VERIFIED. See
[Phase 228 evidence](evidence/phase228-ocr-candidate-gate.md) and [Phase 228
task](tasks/ANISUB-PHASE228-2026-12-12.md).
2026-12-12 Phase 229: made the first accepted direct softsub transition
retire all queued/paused OCR work, even when OCR text differs by script or
language from the provider subtitle. Active OCR speech is preserved and a
pending held OCR cue releases its preroll gate once. Test-first RED/GREEN and
the independent review found the source transition correct. Full JVM tests (537)
and lint passed. The AniBox-first evidence passed direct transport and local
model readiness, but the installed AniBox consumer did not consume `SYNC_HOLD`,
so strict softsub end-to-end voice is FAIL for that installed pair; AniSub did
not speak late as a workaround. The final rebuilt APK was installed and
PlayerActivity stayed foreground, but no new AniSub session was established
after that reinstall, so a fresh voice run against the exact final APK is NOT
VERIFIED.
Human acoustic output, physical-device latency, signed release, and a consumer
build that handles every SYNC_HOLD remain NOT VERIFIED. See [Phase 229 evidence]
(evidence/phase229-softsub-authority.md) and [Phase 229 task]
(tasks/ANISUB-PHASE229-2026-12-12.md).
