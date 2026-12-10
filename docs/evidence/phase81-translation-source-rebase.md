# AniSub Phase 81 — translation source rebase

Date: 2026-12-03 (Asia/Ho_Chi_Minh)

## Scope and result

`TranslationScheduler.setSource()` now invalidates every non-empty cue result
when the detected source language changes. This includes the source-equals-
target case: a stale `en → vi` result cannot survive a corrected `vi` source
epoch. Empty cues remain immediately complete without invoking the provider.

## TDD

- RED: the new regression test failed because `result("same")` still returned
  the old translated line after `setSource("vi")`.
- GREEN: source rebase now resets each item to the new generation, clears its
  result/error, and restores empty cues to `DONE` with an empty result.
- Focused scheduler suite: PASS after the fix, including stale-result and
  empty-cue rebase coverage.

## Review

An independent read-only review confirmed the stale-result cause and checked
generation, timeout, cache and `forget()` lifecycle invariants. It requested an
explicit empty-cue assertion; that assertion was added and the focused suite
was rerun successfully. No P0–P3 issue remains in this packet.

## Verification

- Full Android JVM tests: PASS, `279/279`, 0 failures, 0 errors.
- Android `lintDebug`: PASS, no issues.
- `node scripts/check.mjs`: PASS, 11 modules.
- `node scripts/test.mjs`: PASS, 34/34.
- `git diff --check`: PASS.

No AniBox source was edited.

UI screenshot was not required: this packet changes only the translation
scheduler and its JVM tests, with no visible UI change.
