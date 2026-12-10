# AniSub Phase 80 — owner-UI bilingual cue projection

## Scope

- **Owner:** AniSub root integration
- **Allowed files:** owner-side event payload/decoder/bridge, `AniSubService` owner event wiring, `ui` bilingual projection, GPUI render projection, focused tests, this packet, `docs/evidence/phase80-bilingual-ui.md`, and `docs/roadmap.md`
- **Non-goals:** no AniBox edits; no external-client wire field; no protocol major/minor change; no OCR/ASR; no video compositor changes; no UI redesign outside the cue body
- **Problem:** the runtime already distinguishes normalized source cue text (`job.clean`) from translated spoken text (`job.spoken`), but the owner GPUI path forwarded only one text and could not show bilingual output.

## Acceptance

1. Owner UI `STARTED` events may carry bounded original and translated text; same-language cues do not duplicate the line.
2. External AniBox/client events never receive the owner-only translated field.
3. Malformed, oversized or empty translated text is rejected/fails closed; no sensitive data is logged.
4. Rust/UI projection displays bounded bilingual text while preserving session/revision/stale-event guards.
5. TDD RED is recorded before implementation; Android JVM, Rust test/fmt/clippy, lint and root checks pass.
6. Because visible UI behavior changes, an emulator screenshot is captured and visually self-checked.

## Rollback

Revert only the owner event field, bridge/JNI projection, UI projection, tests and evidence listed above. No AniBox or external protocol rollback is involved.

## Result

Implemented and verified. See [Phase 80 evidence](../evidence/phase80-bilingual-ui.md).
The code and tests pass the Android, Rust, lint, root and emulator UI gates;
live bilingual AniBox playback and signed/physical release gates remain open.
