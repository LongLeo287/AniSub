# AniSub Phase 75 — consented translation model and cross-language smoke

## Scope

- **Owner:** AniSub root integration
- **Allowed files:** `docs/tasks/ANISUB-PHASE75-2026-12-03.md`, `docs/evidence/phase75-translation.md`, `docs/evidence/phase75-translation.png`, `docs/roadmap.md`
- **Non-goals:** no AniBox edits; no catalog/release change; no model artifact committed; no claim about translation quality or physical-TV performance
- **Seams:** debug-only consented ML Kit model download, fixed-sample translation scheduler, separate contract-client `en → vi` session

## Acceptance

1. Build only the AniSub x86 debug APK and the separate contract-client APK needed by the smoke.
2. Download the Vietnamese ML Kit model through the existing debug consent path.
3. Translate fixed debug samples and record cold/warm latency without treating it as a benchmark.
4. Run a separate-UID `en → vi` timeline session and verify no cue is missing or duplicated.
5. Remove emulator app/model data, stop the emulator and remove exact temporary Gradle build directories.

## Rollback

Documentation/evidence-only packet. Remove the Phase 75 packet, evidence note,
screenshot and roadmap entry; no runtime rollback is required.

## Result

- ML Kit `vi` model download: PASS; `ok=true`, 13,171 ms, model state `vi=ready`.
- Fixed-sample translation: PASS; 24 outputs, cold 1,180 ms, warm mean 133 ms,
  warm max 197 ms on the API34 x86 emulator.
- `en → vi` contract session: PASS for transport/lifecycle; 4/4 cues started and
  finished once, with STARTED deltas 143/132/131/132 ms.
- Semantic translation quality, physical-TV RTF/thermal/RAM, signed release and
  AniBox-owned playback: NOT VERIFIED.
