# AniSub Phase 20 — deterministic visible-cue identity

## Scope

Close one concrete no-drop defect at the AniBox adapter boundary: two visible
subtitle cues with identical text must remain distinct when they occur at
different media positions. This slice follows the useful 12-factor-agents
principles for this product: keep the adapter small, keep control flow owned by
the product, and make the state key explicit instead of relying on a framework
or an implicit callback identity.

Reference: <https://github.com/humanlayer/12-factor-agents>.

## TDD

- RED: added `sameCuePresentationTimeDoesNotRepeatAfterALateSnapshotUpdate`;
  it failed because the adapter used only the player position bucket, so a
  late annotation snapshot could be read again. The existing repeated-text
  regression was updated to carry distinct `CueGroup.presentationTimeUs` values.
- GREEN: the adapter now keys a visible snapshot by text plus
  `CueGroup.presentationTimeUs` (with the old 500 ms bucket only when Media3
  reports an unknown presentation time). Short annotation updates remain one
  visible cue, while a later repeated line gets a new AniSub cue ID.

The change is limited to the AniBox adapter. It does not increase runtime queue
capacity, relax subtitle timing validation, or turn an unknown Media3 cue end
into a claimed exact end.

## Verification

- Targeted RED observed after compiling the test: one test failed at the
  repeated-cue assertion.
- Targeted GREEN:
  `AniSubPlayerAddonTest.sameCuePresentationTimeDoesNotRepeatAfterALateSnapshotUpdate`
  and `identicalTextAtANewMediaPositionIsANewCue` passed.
- Regression class:
  `AniSubPlayerAddonTest` passed.
- `:app:lintDebug` passed.
- Java compilation passed as part of the targeted unit-test tasks.
- The first attempt used Java 11 and failed before Gradle configuration; the
  verification was rerun with the installed Microsoft JDK 17 required by the
  Android Gradle Plugin.

## Remaining acceptance gates

This closes only the repeated-identical-visible-cue defect. Overall acceptance
remains **OPEN**: Media3 visible snapshots still do not provide a real cue
`endMs`, dense speech capacity is not proven, and real HLS/provider, long-video
drift, physical/acoustic output, and signed-release gates remain outstanding.
No APK or device claim is made from this unit-test-only slice.
