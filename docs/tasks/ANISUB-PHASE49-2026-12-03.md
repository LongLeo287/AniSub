# AniSub Phase 49 — pause/resume lifecycle hardening

## Finding and TDD

Phase 48's public HLS run admitted the real Media3 stream and resolved all 24
timeline cues, but emitted 25 `STARTED`/`FINISHED` pairs after unexpected
`PAUSE`/`PLAY`/`BUFFERING` transitions. The first RED test added a pause policy
that distinguished `PAUSE` from `SEEK`; it failed to compile until the policy
existed. A second RED test covered retaining an unstarted cue across pause; it
also failed to compile before the retention policy was implemented.

Targeted tests now cover:

- `PAUSE` does not reopen the cue epoch; `SEEK` does;
- a started cue is never requeued, while an unstarted non-expired cue is;
- provider start state remains observable after a terminal callback is queued;
- provider stop reports start state as one pipeline control operation.
- a provider failure for the cue holding playback releases the client-side
  preroll gate instead of leaving AniBox waiting forever.

## Implementation

- Added a bounded `pausedQueue` for work retired by `PAUSE` but not yet audible.
- `PLAY` restores that queue once; `SEEK`, `STOP`, `CLOSE`, and new sessions
  clear it. `CUES`/`PLAY` revision changes rebase pending jobs without reopening
  the cue epoch.
- Preroll synthesis and `PREROLL_READY` inspect both normal and paused work, so
  a single `SYNC_HOLD` cue cannot deadlock while waiting for `PLAY`.
- Retained submitted jobs receive a fresh speech id before re-prerolling; the
  id is then kept through `PLAY` so prepared PCM is not invalidated by restore.
- Provider start history is bounded to 512 ids. AI and system-TTS stop paths
  report provider start state atomically enough to prevent a late `STARTED` or
  `onStop` callback from replaying or terminating a restored cue.
- A held cue identity survives a `CUES` revision transition; an already-sent
  HOLD is retained through a late PAUSE when the cue has not started.
- Prefetch failures are surfaced as bounded provider errors instead of leaving
  AniBox waiting forever for `PREROLL_READY`. Timeline work is ordered before
  snapshot work for both synthesis and resume.
- When the failed cue is the active `SYNC_HOLD` cue in the same session and
  revision, AniSub sends `ERROR` followed by `PREROLL_READY`, clears the hold
  gate result while retaining the hold identity until `PLAY`, and lets AniBox
  resume with an explicit missing-speech event.
- `PAUSE` retains that hold identity while pending work still exists, and an
  empty provider waveform is classified as `PROVIDER_FAILED` rather than a
  synthesized-but-never-playable cue.
- Hold identity is keyed by subtitle `cueId` plus session/revision, not the
  per-attempt speech utterance id; a paused retry therefore still releases the
  client gate if its provider fails. A bounded 10-second preroll deadline
  reports `TIMEOUT` when synthesis never returns.
- Preparation failures (including translation errors) are handled before the
  PCM readiness check. A live hold also blocks speech submission until the
  readiness handshake completes; terminal completion releases the handshake if
  the cue finishes before a late PAUSE.
- `PREROLL_READY` is tracked separately from the live hold. READY does not
  authorize submission; only `PLAY` clears the hold. The hold records session
  and revision, invalidates a READY from r1 when r2 arrives, and emits READY
  for r2 even when the old revision's only cue was already removed.
- Snapshot-only jobs are excluded from that decision, so a valid visible
  snapshot cue cannot prevent a completed timeline handshake from emitting
  READY for the current revision.
- If PAUSE backpressure rejects the held timeline cue, the reject path also
  emits the terminal error and releases the held client gate; it cannot leave
  a HOLD without a surviving job.
- After READY, PAUSE preserves prepared PCM when no speech is active; the
  pipeline is not stopped, so PLAY can reuse the preroll without reopening a
  second HOLD.

## Verification

- RED evidence: targeted compile failures for the missing pause policy and
  missing pause-retention policy were observed before their implementations.
- RED evidence: `ActiveSpeechDeadlineTest` first failed to compile for the
  missing failed-hold release policy; it passed after the implementation.
- RED evidence: the hold-retention and empty-wave tests failed before their
  policy/validation code existed; both passed after implementation.
- RED evidence: the stalled-preroll deadline test first failed to compile;
  it passed after the bounded timeout policy was added.
- RED evidence: the held-submission test first failed to compile; it passed
  after the drain gate was added.
- RED evidence: the revision-aware READY test first failed to compile; it
  passed after session/revision tracking was added.
- RED evidence: the snapshot-only handshake test first failed to compile; it
  passed after READY gating was limited to `timelineWindow`.
- RED evidence: the held-retain rejection test first failed to compile; it
  passed after backpressure/expiry rejection released the gate.
- RED evidence: the prepared-preroll pause test first failed to compile; it
  passed after the no-active-speech pause path preserved the pipeline.
- GREEN targeted: `ActiveSpeechDeadlineTest` and `NarrationPipelineTest` passed.
- Full app gate passed:
  `:app:testDebugUnitTest :app:lintDebug :app:assembleDebug`.
- `git diff --check` passed.
- The debug APK from this source revision was installed on the API 34 AniBox
  emulator (`emulator-5554`) with the existing same-signer debug packages.
- Fresh post-fix AniBox/Media3 HLS run used the public Unified Streaming HLS
  sample and the 24-cue fixture spanning 1–70 seconds. Media3 reached
  `first_frame`/`ready`; AniBox resolved `24` cues with `synced=true`.
- After enabling AniSub while paused at position 0 and issuing one PLAY, the
  device recorded `24/24 STARTED` and `24/24 FINISHED`, `0` ERROR/EXPIRED/
  BACKPRESSURE events, `0` refused callbacks, and all observed callbacks were
  accepted/matched/trusted. No duplicate lifecycle pair was observed.
- This closes the real HLS no-duplicate/no-drop fixture gate for this revision.
  The earlier Phase 48 `25/24` result was reproduced as an interaction-
  contaminated run, not retained as a post-fix failure.
- No physical P650 run, signed release run, acoustic measurement, or publication
  was performed.

## Cleanup

The temporary player selection, device fixture, reverse mappings, emulator run,
and generated `apps/android/app/build` plus `apps/android/build` directories were
removed/stopped after verification. No AniBox source was changed.

## Result

**Source, unit/build, native MP4, and real HLS fixture gates PASS for this
revision. Physical acoustic timing, signed-release interoperability, and
publication remain OPEN.**
