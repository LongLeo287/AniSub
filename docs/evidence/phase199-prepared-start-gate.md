# Phase 199 evidence — prepared-cue start gate

Date: 2026-12-10 (Asia/Saigon)

## Final timing path

The remaining emulator drift was caused by prepared PCM being submitted while
the media clock continued. `AudioTrack` startup could therefore put
`STARTED` hundreds of milliseconds after the subtitle boundary even though
`prepared=true`.

The final path is now:

1. a prepared timeline cue reaches its media boundary;
2. AniSub sends `SYNC_HOLD` and preserves the cue across the client `PAUSE`;
3. AniSub submits the already-prepared cue while the client clock is stopped;
4. `STARTED` is emitted only after accepted PCM;
5. AniSub sends `PREROLL_READY`, and the client resumes the media clock.

Supporting fixes in the same timing series:

- paused startup promotes a bounded 90-second lookahead while live playback
  remains five seconds;
- `PREROLL_READY` counts the full admitted startup window;
- normal output completion keeps the writer armed between cues;
- each Job reuses the exact AI rate selected during prefetch and resets it on
  rebase/restore;
- stale or changed revisions cannot use the started-cue PLAY exception.

The attempted lower AudioTrack buffer in Phase 198 was rolled back after a
replay regressed timing; it is not part of the final APK.

## Verification

- TDD RED/GREEN was recorded for the startup lookahead, full-window gate,
  output ordering/lifecycle, stable rate, and prepared-boundary gate.
- AniSub `testDebugUnitTest`: **PASS**, 458 tests / 63 suites, 0 failures, 0
  errors.
- AniSub `lintDebug`: **PASS**.
- Contract client `testDebugUnitTest` + `lintDebug`: **PASS**, 3 tests / 1
  suite, 0 failures, 0 errors.
- Emulator ABI x86 debug APK assemble/install: **PASS** on `emulator-5554`.
- Fresh AniBox debug contract replay: **PASS**. `c0..c11` all produced one
  `STARTED` and one `FINISHED`; no `ERROR` or `EXPIRED`. Media deltas were
  +8ms to +39ms. The trace showed a bounded `SYNC_HOLD` → speech `STARTED` →
  `PREROLL_READY` cycle for each cue, with no unbounded loop.
- `git diff --check`: **PASS** (only the existing LF-to-CRLF warning for the
  dirty Java file).

## Boundary

This is emulator evidence using the isolated synthetic contract client and the
installed AniBox debug package. It does not prove every real provider, acoustic
latency on physical hardware, signed-release installation, or the mandatory
physical-device release gate. AniBox source was not modified.
