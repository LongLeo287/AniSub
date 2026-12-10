# AniSub Phase 7 — production-player timing and loss audit

## Scope

Close the remaining evidence gap between the isolated AniSub Binder contract
run and actual AniBox playback. This phase is read-only against AniBox source;
AniSub changes are allowed only when a reproduced runtime defect is owned by
the service.

## Evidence so far

- Canonical AniBox AniSub tests: 351/351 passed.
- AniBox debug APK built for x86 and installed on the isolated API 30 emulator.
- AniBox and AniSub debug APK certificates match:
  `6212afc8c8855355513ea55ee1a60c0d50c011957f452ad71fd6174cbde5cc85`.
- AniBox Home could not remain alive in this run: its late home refresh crashed
  with `IllegalArgumentException: duplicate work id: tmdb.tv:109096:season-8`.
  This is an AniBox-side fixture/data failure, not evidence of an AniSub service
  failure.
- Source review confirms the direct Media3 path sends the visible cue snapshot
  and wraps the adapter's unknown end with a bounded `speakWindowMs` end. The
  remaining risk is dense/multi-cue admission/backpressure and actual playback
  lifecycle, not the previously suspected missing end field.

## Direct-player fixture result (2026-12-02)

The isolated API 30 x86 Android TV emulator `emulator-5556` ran AniBox's
debug player with `phase7-direct-fixture.srt`, imported from
`/sdcard/Download/phase7-direct-fixture.srt`, with the `vi` subtitle track
selected and the AniSub control reporting `đang bật`. The player was started at
`1000 ms` and ran at `speed=1.0`.

Observed subtitle callbacks were complete and ordered:

| Fixture cue | AniBox cue on | AniBox cue off |
| --- | ---: | ---: |
| 1 | 1261 ms | 4524 ms |
| 2 | 5014 ms | 8508 ms |
| 3 | 9002 ms | 12504 ms |
| 4 | 13007 ms | 17002 ms |
| 5 | 18011 ms | 23006 ms |

AniBox logged five `anisub_text_speech event=STARTED` and five matching
`event=FINISHED` callbacks. Every callback had `accepted=true shown=true`; no
`ERROR` or `EXPIRED` event appeared in the captured run. The native log also
shows `voice_ready id=vais1000 language=vi` and sherpa-onnx loading the
installed `vi_VN-vais1000-medium.onnx` model.

This closes the basic single-cue production-player path on the debug fixture:
subtitle selection, AniSub activation, Vietnamese native model loading, cue
ordering, and terminal speech callbacks are evidenced together. It does not
close the dense/multi-cue, pause/seek, source/episode lifecycle, acoustic
hardware, or signed-release gates below.

## Pause/seek result (2026-12-02)

The same player session was re-imported, seeked to `1000 ms`, played, paused
inside cue 1 at about `4306 ms`, then seeked while paused to `5000 ms` and
played again. Cue 1 appeared at `1372 ms`; its in-flight speech was terminated
when the session paused (`FINISHED accepted=false shown=true`). After the seek,
cue 2 appeared at `5402 ms`, cue 3 at `9019 ms`, and both were dispatched in
order. Cue 2 finished with `accepted=true shown=true`; cue 3 was terminated by
the final pause (`accepted=false shown=true`). No `ERROR` or `EXPIRED` event was
observed, and the player reported `PLAYING`/`PAUSED` transitions around both
operations. This is evidence that pause/seek invalidates in-flight speech
instead of allowing stale audio to continue; it is not a full seek stress pass.

## Audio-enabled runtime recheck (2026-12-02)

The isolated AVD was restarted with `-soundhw hda` (without `-no-audio`).
AniSub loaded the verified `vi_VN-vais1000-medium.onnx` model and the harness
reported `voice_ready`, `STARTED`, and `FINISHED` with `segments=1 discarded=0
failures=0 rtf=0.464`; Android `AudioFlinger` also opened the output stream.
The same-signer contract client ran an 8-cue Vietnamese session: all 8 cues
produced STARTED and FINISHED, with STARTED deltas from +8 to +20 ms and no
ERROR/EXPIRED result.

This is functional audio-backend and Binder timing evidence, not subjective
speaker/acoustic-quality evidence. A fresh direct-player recheck on this
audio-enabled AVD could not reproduce the earlier cue stream: after the
subtitle import AniBox reported `selected=true` but `cues=0`, so no new
direct-player speech callback is promoted from this attempt.

## Dense-cue result and service hardening (2026-12-02)

The 12-cue dense fixture used 700 ms visible windows with 100 ms gaps. AniBox
delivered the visible cue callbacks in order, but the first run showed only
five speech start/finish pairs and eight `accepted=false` callbacks. Source
inspection identified two causes: the direct Media3 path supplies a synthetic
`start + speakWindowMs` end because the visible `Cue` group has no real end, and
the runtime previously removed pending snapshot jobs without emitting a
per-cue result when an empty snapshot arrived.

AniSub now has two safeguards in `AniSubService`: a known-end active job is
stopped at its deadline, and a pending snapshot job removed because its
subtitle disappeared emits `ERROR/EXPIRED` instead of disappearing silently.
The revised debug APK built and the full Android unit suite remained
`182/182` with zero failures/errors. A post-fix dense run emitted explicit
`event=ERROR` callbacks for expired snapshot work, but did not read all 12
short cues; this is an expected capacity/timing failure for that synthetic
fixture, not a PASS.

To close the stronger “never miss a subtitle” requirement for dense real
subtitles, AniBox must provide the runtime with the actual cue end or a
timeline batch. AniSub can then enforce deadlines and report any impossible
cue explicitly; without that producer-side timing information, it cannot
guarantee both complete narration and no audio after the subtitle leaves the
screen.

## Open acceptance gates

1. Extend the debug-player fixture run to dense/multi-cue, source-change and
   episode-change cases; the basic single-cue and one pause/seek run are now
   evidenced above.
2. Prove every accepted cue has one terminal event and no subtitle is silently
   lost across those lifecycle cases. A `FINISHED accepted=false` caused by an
   explicit pause is a cancellation result and must not be counted as a normal
   completed cue.
3. Resolve the direct-player producer contract for real cue end/timeline data;
   the dense fixture remains **not passed** until that is implemented and
   verified.
4. Repeat on a physical Android TV device. Audio-enabled emulator evidence now
   covers native synthesis, AudioFlinger, and Binder timing, but not subjective
   speaker/acoustic quality.
5. Verify signed release artifacts and the production AniBox signer/install
   flow.

## Status

**Open — not a PASS.** The AniSub service and isolated contract are validated;
production player, physical audio, and signed-release evidence are still
required before the overall AniSub goal can be marked complete.
