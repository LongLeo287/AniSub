# Phase 147 — GPUI merged-manifest integration

Date: 2026-12-06  
Scope: Android manifest/native-library integration only

## PASS

- `:app:processDebugMainManifest --offline` passed.
- `verifyGpuiNativeLibs` and `verifyNativeLibs` both ran successfully.
- The merged manifest contains:
  - `android:name="android.app.NativeActivity"`;
  - `android:value="anisub_gpui"`;
  - `android:exported="false"` for the owner-only GPUI surface.
- Follow-up `:app:clean` passed; `apps/android/app/build` is absent.

This confirms APK manifest wiring, not rendering, accessibility, physical-TV
behavior or AniBox playback. No source, AniBox, protocol, catalog, version,
signing or release artifact was changed.
