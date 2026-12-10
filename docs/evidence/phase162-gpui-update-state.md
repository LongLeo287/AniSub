# Phase 162 evidence — voice update state reaches GPUI

Date: 2026-12-06  
Scope: AniSub only; AniBox source, credentials, provider URLs and release
metadata were not changed.

## Outcome

PASS for the scoped UI projection. The optional minor-2
`voices.<lang>.updateAvailable` marker now reaches the Rust/GPUI owner-observer
surface as `UPDATE_AVAILABLE`. The state is sessionless, bounded and
informational. The Java settings surface remains the update action owner.

## TDD record

1. RED: the new Android decoder tests failed with a capability-code mismatch,
   the minor-2 marker assertion raised `JSONException`, and the Rust test did
   not compile because `UiPhase::UpdateAvailable` did not exist.
2. GREEN: `NativeServiceEventDecoder`, `Capabilities`, `RuntimeState` and
   `RenderPlan` were implemented; focused Java and Rust tests passed.
3. Quality: Rust fmt/check/clippy passed. Android JVM and lint passed after the
   GPUI native source/artifact manifest was rebuilt and verified.

## Verification

| Gate | Result |
|---|---|
| Focused Android RED | PASS — failed before implementation |
| Focused Android GREEN | PASS |
| Rust UI | PASS — 30/30 |
| Rust GPUI Android | PASS — 36/36 |
| Rust fmt/check/clippy | PASS |
| Android JVM | PASS — 406/406 across 53 XML suites |
| Android lint | PASS — 0 reported issues |
| Root `npm test` | PASS — 40/40 |
| Root `npm run check` | PASS — 15 modules |
| GPUI native integrity | PASS — source and all four ABI pairs |
| Emulator | PASS — API 34 x86, NativeActivity resumed and visible |
| UI screenshot self-check | PASS — [phase162-gpui-update-emulator.png](phase162-gpui-update-emulator.png) |

The screenshot exercises the real GPUI NativeActivity through the existing
settings launch path. The update-specific body text is verified by the
`RenderPlan` test; the live emulator had no installed voice pack, so the
visible state was the safe `MODEL_MISSING` state rather than a fabricated
update payload.

Post-clean integrity replay also passed without rebuilding: the SHA-256 of
`apps/gpui-android/src/lib.rs` is
`08847f281f0255f58c437f1fa80b269fb58332094ac9a11857f4a1b28a46c8db`, matching
`gpui-native-artifacts.json`; all eight ABI/library size and SHA pairs match.
An independent read-only review found no actionable P0-P3 finding in the
Phase 162 scope.

## Artifact and disk hygiene

The first API-23 native attempt was rejected by NDK 27.2 because
`libnativewindow` is unavailable for that platform. The documented API-26
build path succeeded and refreshed the four ABI artifact pairs plus the
source SHA manifest. The debug APK and Gradle/Rust generated directories are
removed after this evidence is recorded.

## Remaining release gates

- signed release APK on a physical target;
- consented real voice/model download and rollback/recovery;
- live signed AniBox narration covering timing, pause, seek, speed, reconnect
  and provider failure;
- target-TV D-pad/accessibility evidence beyond the API-34 emulator.
