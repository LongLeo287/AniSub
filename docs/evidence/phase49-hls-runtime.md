# Phase 49 HLS runtime receipt

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

Environment: AniSub debug APK version `2.9.6.3` / versionCode `22`, installed
on `emulator-5554` API 34, same-signer debug AniBox package. AniBox source was
not modified.

Fixture: public Unified Streaming HLS sample
`https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8`
with the bounded 24-cue SRT fixture spanning 1–70 seconds.

Procedure: launch a fresh AniBox/Media3 player session; import/select the SRT
over the local test HTTP server; seek to 0 while paused; enable AniSub while
paused; wait for `voice_ready`; issue one PLAY; observe through the final cue.

Observed:

- Media3: `first_frame` and `ready`.
- AniBox: `softsub_resolved found=true cues=24`, `synced=true`, AniSub OPEN.
- AniSub lifecycle: `24/24 STARTED`, `24/24 FINISHED`.
- Accepted errors: `0` ERROR, `0` EXPIRED, `0` BACKPRESSURE.
- Refused callbacks: `0`; observed callbacks were `accepted=true`,
  `matched=true`, `trusted=true`.
- Duplicate lifecycle pair: not observed.

Conclusion: real HLS no-drop/no-duplicate fixture gate PASS for the Phase 49
source revision. This does not close physical acoustic timing, signed release,
or publication gates.
