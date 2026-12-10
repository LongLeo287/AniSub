# AniSub Phase 84 — Android TV D-pad settings

Date: 2026-12-03

## Result

PASS for the API34 x86 TV emulator D-pad gate. Starting from AniSub Settings,
TV `DPAD_DOWN` navigation brought the clickable parent row for `Mở giao diện
GPUI` into focus; `DPAD_CENTER` launched the non-exported owner NativeActivity.

Evidence:

- [Settings focus dump](phase84-dpad-settings.xml) records the GPUI launch
  row as `clickable=true`, `focusable=true`, `focused=true`; its child label is
  `Mở giao diện GPUI`.
- [GPUI screenshot](phase84-dpad-gpui.png) was visually inspected and shows
  the Rust surface in its bounded `Đang kết nối` state with the expected
  `Đang chờ AniBox kết nối…` message.

## Boundaries

- This is emulator-only D-pad evidence. It does not prove physical remote
  hardware, TalkBack/accessibility semantics, or final signed release UX.
- No build, source, AniBox, protocol, model or release asset changed.
- The emulator was stopped after capture; only the XML focus receipt and the
  single screenshot were retained.
