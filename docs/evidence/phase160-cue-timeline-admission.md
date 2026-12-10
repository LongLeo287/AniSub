# AniSub Phase 160 — Fail-closed cue timeline admission

Date: 2026-12-06  
Scope: AniSub cue timeline boundary and service error mapping; no AniBox or
protocol change.

## Outcome

PASS. `CueTimeline.add()` now rejects malformed data before touching its maps
or counters. This closes a real crash path where `text=null` previously reached
`text.length()`, and prevents invalid identifiers or media ranges from entering
the scheduling timeline.

The service maps the new `INVALID` result to `ERROR/MALFORMED`; capacity
exhaustion remains `ERROR/BACKPRESSURE`, so invalid input cannot be confused
with resource pressure.

## TDD record

1. RED: malformed timeline tests failed to compile because `AddResult.INVALID`
   did not exist.
2. RED: the service source test also required the missing invalid-to-MALFORMED
   mapping.
3. GREEN: added validation and mapping; focused timeline/source tests passed.

Validation covers null/empty/oversized IDs, null/oversized text, null language,
negative/out-of-range starts, invalid ends, and end-before-start. Existing
duplicate and full-capacity behavior remains unchanged.

## Verification

| Gate | Result |
|---|---|
| Focused `CueTimelineTest` + service source test | PASS |
| Android JVM suite | PASS — 400/400 across 53 XML suites |
| Android `lintDebug` | PASS |
| Root tests | PASS — 40/40 |
| Root check | PASS — 15 modules |
| Diff whitespace check | PASS; Git reported only the existing LF/CRLF normalization warning |
| Independent worker review | NOT VERIFIED — focused self-review only |

## Safety boundary

Wire validation remains unchanged and still runs before the service reads
payloads. This timeline-level validation is defense in depth for internal
callers and future producer paths; it does not advertise OCR/ASR or alter
AniBox compatibility.
