# AniSub Phase 42 — 70-second long-video fixture

Date: 2026-12-02

## Scope

Exercise the timeline, bounded queue and repeated `SYNC_HOLD` recovery over a
longer media window than the 12-cue fixture. The fixture contains 24 cues from
1s through 70s, spaced three seconds apart.

## Device evidence

On `emulator-5554`, with the default VAIS voice:

```text
unique cue IDs       24
accepted STARTED     24/24
accepted FINISHED    24/24
refused callbacks    0
accepted ERROR/EXPIRED 0
SYNC_HOLD recoveries 10
```

The accepted start offsets ranged from `-16ms` to `+274ms`. The complete
offset list is recorded by the device log; representative tail cues were:

```text
t1-19 +150ms
t1-20 +125ms
t1-21 +115ms
t1-22  +19ms
t1-23  +78ms
```

This closes the 70-second no-drop/no-replay fixture gate. It does not close
the strict long-session timing gate: the first cold-start cue was `+274ms`,
slightly above the current ±250ms criterion, while the shorter default-voice
fixture in Phase 40 reached `+154ms` maximum.

## Cleanup

The temporary preference override, device SRT/selection files and reverse
mapping were removed. No build was run in this phase and no build directory
was left behind.
