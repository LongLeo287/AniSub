# Phase 55 pause/seek runtime evidence

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

## Scope

The current installed AniSub debug APK was run through the existing AniBox
debug Media3 HLS harness with the restored 24-cue fixture. This phase made no
APK build and no source edit.

## Evidence

### Normal pause/resume

The log recorded:

```text
06:47:31.005 AniSubService: receive type=PAUSE
06:47:33.088 AniSubService: receive type=PLAY
06:47:35.165 ... STARTED cue=t1-17 pos=52016 start=52000
06:47:36.085 ... FINISHED cue=t1-17
06:47:38.166 ... STARTED cue=t1-18 pos=55020 start=55000
06:47:39.014 ... FINISHED cue=t1-18
06:47:41.147 ... STARTED cue=t1-19 pos=58001 start=58000
```

The pause occurred after `t1-16` had finished. No already-retired cue was
reopened after the normal resume. The subsequent sequence continued through
`t1-22` without a duplicate lifecycle pair.

### Explicit seek

The earlier bounded seek segment recorded:

```text
06:46:15.876 AniSubService: receive type=SEEK
06:46:15.887 AniBox: debug_cues count=0 position=10000
06:46:49.046 AniSubService: receive type=PLAY
06:46:49.070 ... STARTED cue=t1-3 pos=10005 start=10000
06:46:49.839 ... FINISHED cue=t1-3
06:46:52.065 ... STARTED cue=t1-4 pos=13026 start=13000
06:46:55.066 ... STARTED cue=t1-5 pos=16024 start=16000
```

The replay occurred only after the explicit seek to 10 seconds, matching the
intended new-position semantics.

## Audit

| Check | Result |
|---|---|
| Normal PAUSE/PLAY observed | PASS |
| Retired cue replayed by PAUSE/PLAY | none observed |
| Explicit SEEK replayed requested position | PASS |
| Duplicate lifecycle pair in bounded segment | 0 observed |
| Filtered runtime errors | 0 observed |
| Timing in normal-resume segment | +1…+26 ms |

## Boundary

**PASS:** emulator pause/resume and explicit-seek lifecycle behavior for the
tested debug revisions.

**NOT VERIFIED:** physical acoustic output, real signed-device release gate,
AniBox release compatibility matrix, and publication.

