# AniSub Phase 82 — live bilingual owner-UI emulator gate

## Task packet

### Scope

Run the existing debug AniSub APK, owner-only GPUI NativeActivity and the
separate same-signer contract client together on the API34 x86 TV emulator.
Capture evidence that a live `STARTED` event carrying original plus spoken text
is projected as two bounded lines in the owner UI, while the external client
still completes its cue lifecycle.

### Allowed files

- existing debug build outputs and emulator state;
- `docs/evidence/phase82-live-bilingual-ui.md`;
- `docs/evidence/phase82-live-bilingual-ui.png`;
- this task packet;
- `docs/roadmap.md`.

### Non-goals

- No AniBox source or installation changes.
- No protocol, service, JNI, Rust, model or UI source changes.
- No signed-release or physical-TV claim.
- No raw subtitle text, credentials or capture data in logs/evidence beyond
  the bounded visible fixture line required for the screenshot.

### Acceptance

1. Build/install the existing debug AniSub and separate contract client once.
2. Start the owner GPUI surface through AniSub Settings and connect the
   contract client as the external peer.
3. Observe a live bilingual owner projection and a complete external cue
   lifecycle without duplicate/missing terminal events.
4. Inspect and retain one screenshot; record device/build boundaries honestly.
5. Stop the emulator and remove exact generated build directories afterward.

### Rollback

Delete only the Phase82 evidence and packet/roadmap entry. No product source
rollback is required.
