# AniSub Phase 51 — GPUI owner bridge lifecycle

## Task packet

- **Allowed files:** `apps/gpui-android/src/lib.rs`, the focused GPUI owner
  integration test, and this phase's task/evidence/roadmap documentation.
- **Non-goals:** no AniBox edits, no protocol-field changes, no model/catalog
  changes, no release/signing changes, and no new APK unless required for the
  focused verification.
- **Acceptance:** the GPUI host must release its owner Messenger binding when
  the GPUI application loop returns; a regression test must fail before the
  fix and pass afterward; Rust formatting, tests, and clippy must remain clean.
- **Rollback:** revert only the stop-call and its focused test/docs; preserve
  all unrelated dirty worktree changes.

## Risk

Without an explicit stop on the native host's return path, a destroyed or
recreated NativeActivity can leave the Java bridge bound and retain the owner
observer. That can produce stale callbacks or an owner observer that is not the
current GPUI surface.

## Result

The test-first lifecycle fix is complete. The focused Android test passed 5/5;
GPUI format, tests, clippy, and the `x86_64-linux-android` target check passed.
No APK was built for this source-only fix, and unrelated worktree changes
remain untouched.

See [Phase 51 evidence](../evidence/phase51-gpui-lifecycle.md).

