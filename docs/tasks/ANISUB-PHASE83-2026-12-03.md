# AniSub Phase 83 — model state survives process restart

## Task packet

### Scope

Reuse the already-installed debug AniSub APK, debug contract client and the
same API34 x86 TV AVD from Phase82. Restart the AniSub process, verify that the
consented VAIS voice pack and ML Kit `vi` model remain ready, then run one
`en → vi` contract cue without repeating a download.

### Allowed files

- emulator state and existing installed debug APKs;
- `docs/evidence/phase83-model-restart.md`;
- `docs/evidence/phase83-contract.xml`;
- this task packet;
- `docs/roadmap.md`.

### Non-goals

- No AniBox source or installation changes.
- No product source, protocol, model catalog or UI layout changes.
- No new Gradle build and no release/signing/physical-TV claim.
- No deletion of emulator app data before the restart check.

### Acceptance

1. Boot the existing AVD without rebuilding or reinstalling.
2. Confirm installed voice/model state after a cold AniSub process restart.
3. Run the separate contract client once with `en → vi`; record one complete
   cue lifecycle and absence of a new debug download command.
4. Stop the emulator and retain only the bounded evidence receipt/XML.

### Rollback

Delete only the Phase83 evidence, packet and roadmap entry. No product source
rollback is required.
