# AniSub Phase 85 — standalone Android Gradle wrapper

## Task packet

### Scope

Make `apps/android` self-buildable without invoking a wrapper from the AniBox
checkout. Reuse the standard Gradle wrapper implementation and pin the
repository's existing Gradle `8.11.1` distribution; do not change Android
runtime or AniBox code.

### Allowed files

- `apps/android/gradlew`;
- `apps/android/gradlew.bat`;
- `apps/android/gradle/wrapper/gradle-wrapper.jar`;
- `apps/android/gradle/wrapper/gradle-wrapper.properties`;
- `apps/android/README.md`;
- `docs/evidence/phase85-standalone-wrapper.md`;
- this task packet;
- `docs/roadmap.md`.

### Non-goals

- No AniBox source, wrapper or build configuration changes.
- No dependency/version upgrade.
- No release signing, publication or source refactor.
- Keep generated Gradle output out of the retained worktree.

### Acceptance

1. AniSub's own `apps/android/gradlew.bat` reports the pinned Gradle version.
2. A single controlled debug/test build through the local wrapper passes.
3. Existing root checks and `git diff --check` pass.
4. Exact build directories are removed and verified absent afterward.

### Rollback

Delete only the four wrapper files plus the README/evidence/task/roadmap
changes from this phase. No product source rollback is required.
