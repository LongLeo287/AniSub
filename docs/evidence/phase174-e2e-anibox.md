# Phase 174 — Real AniBox A/V E2E evidence (2026-12-08)

## Environment

- Target: `AniBox_TV_API34_X86_DEBUG`, `emulator-5554`, Android API 34, x86.
- AniBox: `com.anibox.tv`, version `2.9.6.3`, versionCode `22`.
- AniSub: `com.anisub.runtime`, version `0.4.0`, versionCode `5`.
- Physical device: not used.
- AniBox source was observed read-only; no AniBox files were changed.

## Evidence matrix

| Gate | Result | Evidence |
|---|---|---|
| Real video identity and playback | PASS | AniBox player showed `PSYREN`, `TẬP 2 · TAVOO`; Media3 logged `state=PLAYING`, 1080p video, 44.1 kHz stereo audio, and `audioPositionAdvancing`. |
| Visible Vietnamese subtitle | PASS for the observed source | Psyren frame visibly contained Vietnamese hardsub. The player options identified the source as a video that already has Vietnamese subtitles. See `phase174-player-after-skip.png` and `phase174-anisub-chip-after-click.png`. |
| Vietnamese selectable text track | NOT VERIFIED / absent on observed sources | Psyren had no usable Vietnamese text-track selection. A second real source (`Thái Cổ Thần Tôn`, Tập 1) exposed only `application/cea-608` with `language=null`, `selected=false`; the UI showed only `Luồng 1`, not `vi`. See `phase174-track-selected.png`. |
| Trusted AniBox ↔ AniSub binding | PASS | `AniSubLink: connect trust=TRUSTED`, service connection, and `HELLO`/`CAPABILITIES` were observed. |
| Background softsub resolution | FAIL for both observed sources | AniSub was explicitly enabled. Logs showed `softsub_animetosho_failed UnknownHostException`, `softsub_external ... found=6 matched=0`, `softsub_resolved none`, and `SOFTSUB_NOT_FOUND`. No usable cue timeline entered the playback session. |
| Voice pack/model readiness | PASS as an installation/readiness gate | Harness status reported VAIS Vietnamese pack `READY`, translation model `vi=ready`, and the engine loaded `READY lang=vi`. |
| Actual voice audio completion | FAIL | A real VAIS speak request reached `speak vi STARTED`, then reproduced `speak failed TIMEOUT`; AudioFlinger logged `BUFFER TIMEOUT`. No `FINISHED` callback was observed for that request. A second short Vietnamese request reproduced the same timeout. |
| Subtitle/voice synchronization | NOT VERIFIED | No real subtitle cue was resolved and no same-session voice `FINISHED` event existed. Phase 173's 4/4 contract callbacks are not reused as playback synchronization evidence. |
| No subtitle loss/duplication | NOT VERIFIED | There was no real subtitle timeline to compare against voice events. |

## Reproduction notes

1. Entered the real AniBox player and verified the Psyren episode frame and Vietnamese hardsub visually.
2. Selected the AniSub player action. The UI showed `AniSub: Đang tìm phụ đề…`, then the state changed to `AniSub: Chưa tìm được phụ đề cho tập này`.
3. Tested another real AniBox title. Its HLS track list contained video, audio, and a CEA-608 track with no language metadata; it was not a Vietnamese text track. AniSub correctly did not OCR or narrate the burned-in/unknown-language picture.
4. Reinstalled/verified the debug-only VAIS and ML Kit state, then ran a real local voice request. Engine loading succeeded, but audio delivery timed out twice on this emulator.

## Conclusion

The requested claim — “voice đúng, sub đúng, video đúng, không lệch sub + hình, không sai sub, không bỏ sub” — is **not met** by this emulator run. Video playback and visible hardsub work, and the trust boundary works. The two release-blocking gaps are:

- a real Vietnamese softsub/text-track is unavailable in the tested AniBox sources (network lookup also failed), so no valid cue timeline can be narrated;
- the real VAIS audio request times out after `STARTED`, with no `FINISHED` callback.

The correct next engineering tasks are to provide a deterministic real softsub fixture/provider path for emulator E2E and to diagnose the AudioFlinger/voice deadline path before attempting a sync pass. Do not mark AniSub complete or ship a release from this evidence.
