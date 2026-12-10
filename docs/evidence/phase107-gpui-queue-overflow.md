# Phase 107 evidence — fail-closed GPUI bridge overflow

Date: 2026-12-04

## Result

PASS. A full Rust observer queue is now replaced by one sanitized
`DISCONNECTED` event with code `BRIDGE_BACKPRESSURE`. The old queue and the
incoming event are not retained, so the owner UI cannot silently continue from
an incomplete subtitle lifecycle. No subtitle, spoken text, session id or
credential is included in the overflow event. AniSub runtime speech and the
AniBox wire contract are unchanged.

## TDD and validation

- Focused Rust RED: `cargo test --test bridge_queue` failed because the full
  queue remained at 32 entries.
- Focused Rust GREEN: the same test passed, 1/1.
- `apps/gpui-android`: format PASS, 24/24 tests PASS, clippy `-D warnings`
  PASS.
- `ui`: format PASS, 29/29 tests PASS, clippy `-D warnings` PASS.
- Root `node scripts/check.mjs`: PASS, 11 modules.
- Root `node scripts/test.mjs`: PASS, 34/34.
- `git diff --check`: PASS.
- Independent review: PASS, no actionable P0–P2 finding.

No APK/native build or screenshot was required; this was a bounded bridge
failure-policy change without a layout change. Physical TV/accessibility and
signed release evidence remain NOT VERIFIED.
