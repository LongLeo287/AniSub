# AniSub Phase 11 — Messenger event decoder and trust-preserving bridge groundwork

## Scope

Extract the bounded callback decoding rules needed by a future Rust/GPUI host
without allowing the standalone feasibility APK to bypass `CallerPolicy`.
The decoder accepts only service callback fields; binding, same-signer checks
and lifecycle ownership remain explicit integration responsibilities.

## Required gates

- Add JVM tests before the decoder implementation and record the expected red
  run.
- Reject oversized payloads, wrong protocol major, missing session/revision,
  malformed cue IDs and unknown event kinds without throwing into UI code.
- Run Gradle unit tests, lint and assemble; rerun Rust fmt/check/test/clippy.
- Do not claim service integration until a real trusted package is used and a
  Binder session is observed on an isolated device.

## Security boundary

The standalone `com.anisub.gpui` spike is not a trusted AniBox caller. Do not
add it to `CallerPolicy` merely to make the spike connect. Production GPUI must
either be packaged with the AniSub owner UID or use a separately reviewed,
same-signer client identity.

## Acceptance

1. Decoder tests cover valid `STARTED`, `FINISHED`, `ERROR`, `CAPABILITIES`,
   stale/malformed payloads and unknown event types.
2. Decoder output is immutable/bounded and contains no subtitle text unless a
   separately validated local cue snapshot attaches it.
3. Existing AniSub caller-trust and Android service tests remain unchanged and
   green.

## Recorded results — 2026-12-02

- TDD red run: `:app:testDebugUnitTest` failed before
  `ServiceEventDecoder` existed with unresolved-symbol errors.
- Implemented `ServiceEventDecoder` as a UI-independent strict parser. It
  accepts bounded `STARTED`, `FINISHED`, `ERROR` and sessionless
  `CAPABILITIES`; wrong major, unknown types, malformed fields and oversized
  identifiers are rejected.
- Green run: `:app:testDebugUnitTest` passes 4/4; `:app:lintDebug` reports
  0 errors and 3 pre-existing spike polish warnings; `:app:assembleDebug`
  succeeds. The JVM test uses `org.json` only on the test classpath because
  Android's local-test `JSONObject` stubs are intentionally nonfunctional.
- Phase status: **DECODER PASS / BINDER-JNI OPEN**. No trust policy was widened;
  `com.anisub.gpui` is still not an authorized AniSub service caller.
