# AniSub Phase 52 — reject late GPUI bridge callbacks

## Task packet

- **Allowed files:** `AniSubNativeBridge.java`, its focused owner integration
  test, and this phase's task/evidence/roadmap documentation.
- **Non-goals:** no AniBox edits, no protocol changes, no model/catalog changes,
  no release/signing changes, and no APK packaging beyond the focused unit test.
- **Acceptance:** callbacks belonging to an inactive bridge instance must not
  reach JNI after `stop()` or replacement; the test must fail before the fix and
  pass afterward; existing Android and Rust gates remain clean.
- **Rollback:** revert only the bridge guard and focused test/docs; preserve all
  unrelated dirty worktree files.

## Risk

`ServiceConnection` and Messenger replies are asynchronous. A callback already
queued on the main looper can arrive after NativeActivity teardown. If it is
forwarded to JNI, the Rust queue can observe a stale session before the new
owner surface has established its current session.

## Result

Implemented and verified with TDD. The focused owner test passed 6/6; the full
Android unit-test task passed 236/236 with zero failures/errors, and `lintDebug`
passed. No APK was assembled and no AniBox source was changed.

See [Phase 52 evidence](../evidence/phase52-gpui-late-callback.md).

