# Phase 173 evidence — AniBox 2.9.6.3 emulator validation

Date: 2026-12-08  
Target: `AniBox_TV_API34_X86_DEBUG`, API 34 x86, `emulator-5554`  
Physical device: **NOT USED**

## Package and launch

- `com.anibox.tv`: versionCode `22`, versionName `2.9.6.3` — PASS.
- `com.anisub.runtime`: versionCode `5`, versionName `0.4.0` — PASS.
- Current AniSub debug APK built with `:app:assembleDebug -PemulatorAbi=x86`
  and installed successfully — PASS.
- Real AniBox launched at `com.anibox.tv/.MainActivity` and reached its home
  screen — PASS.
- Real AniBox entered `com.anibox.tv.player.PlayerActivity` and reported a
  PLAYING media session for the selected episode — PASS.

## Real AniBox ↔ AniSub boundary

The real AniBox process logged a trusted connection to
`com.anisub.runtime/.AniSubService`, sent `HELLO`, and received
`CAPABILITIES`. This validates the caller-trust and service-binding boundary on
the emulator.

The live selected source was Vietsub and the AniBox startup gate reported
`exact=false`; AniSub therefore did not force narration into that playback.
This is the expected fail-closed behavior, not a missing-cue claim.

The AniBox AniSub settings screen showed:

- AniSub `v0.4.0` installed;
- VAIS-1000 Piper Vietnamese voice ready;
- default AI narration enabled;
- movie-volume reduction `30%`;
- reading speed `1.0x`.

## Model and runtime session

- Vietnamese VAIS pack: `64017617/64017617`, verified, `READY` — PASS.
- ML Kit models: `vi=ready`, `en=ready` — PASS.
- Same-signer test client session: `HELLO/OPEN/CUES/PLAY/CLOSE` — PASS.
- Cues: `4/4` STARTED and `4/4` FINISHED, exactly one pair per cue — PASS.
- STARTED deltas: `10/271/289/8 ms`; maximum `289 ms`; no missing or duplicate
  callback — PASS.
- A first run correctly returned `TRANSLATE_MODEL_MISSING` before the consented
  model download; that error was resolved by installing the model and was not
  bypassed.

The debug harness convenience command could not discover the test-only client
because the production manifest intentionally queries only `com.anibox.tv`.
The client activity was launched explicitly by ADB for this emulator-only
validation; no production visibility or trust rule was weakened.

## Visual evidence

- [AniBox AniSub ready state](phase173-anibox-anisub-ready2.png)
- [AniBox live player](phase173-anibox-playback3.png)
- [Contract session callbacks](phase173-contract-session4.png)

All three screenshots were opened and visually inspected.

## Gates not claimed by this phase

Signed release installation, physical-device acoustic/thermal/RAM behavior,
and owner-run real-device acceptance remain **NOT VERIFIED** by design.
