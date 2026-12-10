# AniSub Phase 6 — emulator timing and runtime completion

Date: 2026-12-02

## Objective

Establish real Android evidence for the authenticated AniBox contract, on-device
AI voice-pack loading, cue delivery, and start/finish timing. Resolve any
confirmed cause of late cues without allowing silent drops or stale terminal
events.

## Scope

- Android TV API 30 x86 emulator, isolated AVD `anisub-phase6-tv-api30`.
- Debug AniSub plus the test-only same-signer contract client.
- English sherpa-onnx voice pack already installed through the explicit debug
  harness consent path.
- Content-free timing instrumentation in the test client and runtime tests.

## Allowed files

- `apps/android/app/src/main/**` only when required for the runtime fix.
- `apps/android/app/src/test/**` for regression coverage.
- `apps/android/contract-client/**` for test-only evidence instrumentation.
- This task packet and the Phase 6 evidence documentation.

## Non-goals

- No AniBox source changes, production signing, publishing, or deployment.
- No claim of subjective audio quality from a `-no-audio` emulator.
- No claim of physical-device or real-AniBox interoperability until those are
  separately exercised.

## Acceptance criteria

1. The contract client binds only after trust and Android package visibility
   rules are satisfied.
2. A bounded AI session starts and finishes every accepted cue, or reports an
   explicit per-cue error; no cue may disappear silently.
3. Timing is measured from the test client's PLAY anchor to the runtime's
   first-PCM `STARTED` event, with `FINISHED` timestamps recorded as well.
4. Any timing fix has targeted regression tests and the full Android suite,
   lint, debug/release build checks rerun.
5. Evidence distinguishes emulator functional proof from physical-device,
   acoustic, and live AniBox proof still outstanding.

## Result

Implemented the known-end auto-rate correction in `RatePolicy` with a bounded
absolute 1.8x ceiling, added the dense-slot regression test, and instrumented the
test-only client with content-free `FINISHED` timing. The evidence report is
[`docs/evidence/android-phase6-runtime.md`](../evidence/android-phase6-runtime.md).

The isolated emulator runs completed 8/8, 12/12, and 16/16 cues with no
`ERROR`/`EXPIRED`; post-fix maximum start deltas were 118 ms, 16 ms, and 104 ms.
The Android suite, lint, debug/release builds, Node checks, and legacy gate also
passed. Physical-device, acoustic, signed-release, production-AniBox, and ML Kit
provider/legal gates remain open.

The canonical AniBox workspace was also tested read-only: its AniSub package
suite passed 351/351 tests. Protocol minor 2 is compatible. The direct Media3
adapter initially creates a cue with `endMs=-1`, then `AniSubPlayerAddon.onCues()`
wraps it with the bounded `speakWindowMs(text)` end before sending it; the
known-end rate policy therefore applies to that path as well. Production
player coverage is still open: the direct path sends only the currently visible
snapshot and must be exercised with dense/multi-cue tracks to verify that its
bounded admission/backpressure behavior never loses a subtitle.

## Rollback

Revert only the Phase 6 instrumentation/fix hunks and remove this packet; leave
the pre-existing Phase 1–5 audit and verification evidence intact.
