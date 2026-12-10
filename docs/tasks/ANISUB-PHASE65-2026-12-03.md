# AniSub Phase 65 — 100% product blueprint and ownership baseline

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

## Task packet

### Problem

AniSub has accumulated Android runtime, Rust/GPUI, Windows prototype,
provider/model and protocol work. The implementation is useful but the current
documents do not provide one traceable target for ownership, maturity, UX,
model lifecycle, external gates and the remaining delivery phases.

### Allowed files

- `docs/anisub-100-percent-blueprint.md`
- `docs/system-design.md`
- `docs/file-map.md`
- `docs/protocol.md`
- this task packet and the matching `docs/roadmap.md` evidence entry

### Non-goals

- No AniBox source, addon, player, catalog, credentials or protocol consumer
  changes.
- No source moves, dependency changes, build/CI changes or release metadata.
- No claim that a proposed target is implemented or production-ready.

### Acceptance

- Every AniSub-owned capability has an explicit maturity state and evidence
  boundary.
- Android runtime, GPUI/UI, model/engine, provider, protocol/security,
  Windows prototype and release gates have clear ownership and dependency
  direction.
- OCR/ASR, hard-sub masking and bilingual display are separated into
  AniSub-owned work versus AniBox-dependent prerequisites.
- The implementation handoff contains ordered phases, acceptance gates,
  rollback boundaries and unresolved blockers.
- Historical Android statements in canonical docs are explicitly marked and
  linked to the current observed implementation.
- The blueprint is reviewed independently and does not modify executable code.

### Rollback

Delete only the Phase 65 blueprint/task/roadmap hunks. Preserve all existing
source, tests, evidence and earlier phase records.
