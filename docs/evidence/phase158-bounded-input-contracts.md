# AniSub Phase 158 — Bounded OCR/ASR input contracts

Date: 2026-12-06  
Scope: AniSub-owned input boundary only. No AniBox source, wire payload,
Android capture permission, model dependency, or raw media path was added.

## Outcome

PASS for the contract slice. AniSub now has a pure Java OCR/ASR producer seam
that can be composed with a future authorized source without silently granting
capture capability. The contract carries bounded metadata, not frame pixels or
PCM; it validates consent, producer authorization, session generation,
timestamps, text length, and confidence.

The capability remains `CONTRACT/PARTIAL/BLOCKED`: no OCR/ASR producer is wired
and no Android screen/audio capture is advertised or enabled.

## TDD record

1. RED: `InputContractsTest` was added before the implementation and failed to
   compile because `InputContracts` did not exist.
2. GREEN: implemented the metadata-only contract and bounded admission; the
   focused suite passed.
3. RED: a late-result test was added and failed because there was no
   generation-aware result validator.
4. GREEN: added `validResult(result, currentGeneration)`; stale callbacks are
   now rejected by policy.

## Contract behavior

- frame metadata is bounded to 1920×1080 and 2 MiB;
- audio metadata is bounded to 8–48 kHz, at most two channels, 10 seconds and
  2 MiB;
- both kinds require an authorized producer and explicit consent;
- requests from a retired generation return `STALE`;
- recognition results require bounded cue ID/text, ordered media times,
  finite confidence in `[0,1]`, and the current generation;
- `toString()` and the public contract do not expose raw media bytes;
- no Android capture API or permission was introduced.

## Verification

| Gate | Result |
|---|---|
| Focused `InputContractsTest` | PASS |
| Android JVM suite | PASS — 394/394 across 52 XML suites |
| Android `lintDebug` | PASS |
| Root tests | PASS — 40/40 |
| Root check | PASS — 15 modules |
| Diff whitespace check | PASS |
| Independent worker review | NOT VERIFIED — this lane performed a focused self-review |

Updated architecture references:

- [task packet](../tasks/ANISUB-PHASE158-2026-12-06.md)
- [module map](../file-map.md)
- [system design](../system-design.md)
- [100% blueprint](../anisub-100-percent-blueprint.md)

## Remaining gate

An authorized, bounded frame/audio producer is still required before enabling
OCR/ASR on Android. Hard-subtitle masking remains player/compositor-owned and
is not implemented in AniSub.
