# AniSub Phase 159 — Direct-text-first input routing

Date: 2026-12-06  
Scope: AniSub-owned input source selection; no capture, AniBox, or wire change.

## Outcome

PASS for the routing-policy slice. `InputRouter` now chooses exactly one input
source before a session starts:

1. direct client text;
2. authorized and available OCR;
3. authorized and available ASR;
4. `NONE` when no safe source exists.

The policy is pure and bounded. It does not request permissions, capture media,
or silently switch sources after an in-flight provider failure; session
generation handling remains responsible for retiring that work.

## TDD record

1. RED: `InputRouterTest` failed to compile before `InputRouter` existed.
2. GREEN: implemented the direct-text/OCR/ASR ordering and fail-closed `NONE`
   decision; the focused suite passed.

## Verification

| Gate | Result |
|---|---|
| Focused `InputRouterTest` | PASS |
| Android JVM suite | PASS — 398/398 across 53 XML suites |
| Android `lintDebug` | PASS |
| Root tests | PASS — 40/40 |
| Root check | PASS — 15 modules |
| Diff whitespace check | PASS |
| Independent worker review | NOT VERIFIED — focused self-review only |

Architecture references:

- [task packet](../tasks/ANISUB-PHASE159-2026-12-06.md)
- [module map](../file-map.md)
- [100% blueprint](../anisub-100-percent-blueprint.md)

## Remaining gate

OCR/ASR are still not usable on Android until an authorized bounded producer
exists. Hard-subtitle masking remains player/compositor-owned and is outside
AniSub.
