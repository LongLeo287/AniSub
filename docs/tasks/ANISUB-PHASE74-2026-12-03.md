# AniSub Phase 74 — authenticated contract-client emulator smoke

## Scope

- **Owner:** AniSub root integration
- **Allowed files:** `docs/tasks/ANISUB-PHASE74-2026-12-03.md`, `docs/evidence/phase74-contract-client.md`, `docs/evidence/phase74-contract-client.png`, `docs/roadmap.md`
- **Non-goals:** no AniBox edits; no protocol changes; no caller-trust weakening; no model/catalog/release changes; no physical-device or acoustic claim
- **Seam under test:** separate `com.anibox.tv.debug` Messenger client → `AniSubService`, including HELLO, OPEN, timeline CUES, PLAY, STARTED/FINISHED callbacks and CLOSE

## Acceptance

1. Build exactly one x86 debug AniSub APK and one contract-client debug APK.
2. Install both on the isolated API 34 TV emulator.
3. The client runs under a separate UID and completes a `vi → vi` four-cue session with no missing or duplicate callback in the visible harness log.
4. A cross-language `en → vi` attempt fails closed with `TRANSLATE_MODEL_MISSING` when the consented translation model is absent; it must not silently fall back.
5. Stop the emulator and remove the exact temporary Gradle build directories after collecting evidence.

## Rollback

Documentation/evidence-only packet. Remove the Phase 74 packet, evidence note, screenshot and roadmap entry; no runtime rollback is required.

## Result

- Build/install: PASS.
- `vi → vi`, 4 cues: PASS; visible client log contains STARTED/FINISHED for `c0`–`c3`.
- `en → vi`, 12 cues without translation model: PASS fail-closed behavior (`TRANSLATE_MODEL_MISSING`, then stale work rejected).
- Signed release, physical TV, model download and AniBox-owned playback: NOT VERIFIED in this packet.
