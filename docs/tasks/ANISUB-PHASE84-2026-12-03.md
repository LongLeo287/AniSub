# AniSub Phase 84 — Android TV D-pad settings gate

## Task packet

### Scope

Reuse the installed AniSub debug APK on the API34 x86 TV AVD. Exercise the
Settings focus graph with TV D-pad input, reach the GPUI launch row and inspect
the resulting owner surface.

### Allowed files

- emulator state and already-installed debug APK;
- `docs/evidence/phase84-dpad-settings.xml`;
- `docs/evidence/phase84-dpad-gpui.png`;
- `docs/evidence/phase84-dpad.md`;
- this task packet;
- `docs/roadmap.md`.

### Non-goals

- No rebuild, source, AniBox, protocol, model or release changes.
- No physical-TV accessibility claim.

### Acceptance

1. Boot the existing AVD and open AniSub Settings.
2. Use only TV D-pad input to navigate to the GPUI launch row; the final dump
   must identify the focused clickable row.
3. Press center, inspect one GPUI screenshot and stop the emulator.

### Rollback

Delete only Phase84 evidence, packet and roadmap entry.
