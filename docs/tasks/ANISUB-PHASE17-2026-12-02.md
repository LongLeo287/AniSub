# AniSub Phase 17 — verified AI voice and external Binder speech

## Scope

Prove the missing runtime layer after Phase 16: install the pinned Vietnamese
voice pack, synthesize real Vietnamese audio, and exercise the same-signer
external Messenger/Binder client with the AI mode. Keep AniBox read-only; no
new AniSub production source was changed in this phase.

## Voice-pack evidence

On the existing API-34 x86 TV emulator (`emulator-5554`), the DEBUG harness ran
the normal catalog/install path:

```text
pack vi READY 64017617/64017617
install-pack done in 69302 ms
```

The subsequent capability snapshot reported `offline=true`, `aiVoice=true`,
voice pack `vi-vais1000-medium` in `READY`, and voice `vais1000` in `ready`.
The pack manager verified the catalog-pinned byte count and SHA-256 before
promoting it into app-private storage. The installed pack occupies about 61 MiB
on the emulator; it is a runtime asset, not a repository build output.

## Native AI speech evidence

The DEBUG harness synthesized a real Vietnamese sentence through
sherpa-onnx/Piper and AudioTrack:

```text
engine READY lang=vi after 7787 ms
speak vi STARTED after 9445 ms
speak vi FINISHED, audio 1692 ms; segments=1 discarded=0 failures=0 rtf=6.624
```

A warm follow-up also reached `STARTED`/`FINISHED` with no synthesis failure;
its diagnostics contained `discarded=2`, so this probe is not promoted as a
zero-discard benchmark. The first cold-start line above is the clean evidence.

## External Binder session

The existing test-only `apps/android/contract-client` was built once with JDK
17 and the configured Android SDK, installed, and launched with `from=vi` and
`to=vi` so the service did not need a translation model. After prewarming the
owner engine, the external client UI recorded four complete lifecycles:

```text
STARTED c0 ... delta=2763ms   FINISHED c0
STARTED c1 ... delta=2844ms   FINISHED c1
STARTED c2 ... delta=2724ms   FINISHED c2
STARTED c3 ... delta=2756ms   FINISHED c3
```

There were no `ERROR` or `EXPIRED` replies. This proves external Binder
delivery, model-backed speech, and terminal events for four timeline cues. The
client's delta is measured from its PLAY callback while the service clock is
anchored when CUES arrive; it is therefore a harness-clock offset, not a valid
AniBox A/V sync measurement. The test client uses fixed English sample text,
so this is lifecycle evidence rather than Vietnamese translation-quality
evidence.

## AniBox gate

The current-source AniBox debug APK was launched again from the stored player
fixture. It did not reach the player/subtitle stage: Android reported an ANR in
`com.anibox.tv/.MainActivity` (`167%` CPU, input dispatch timeout) and force-
finished the app. No `debug_subtitle_selected`, `OPEN/CUES`, or AniBox
`anisub_text_speech` event was observed in this attempt. This remains an
AniBox/fixture lifecycle blocker outside the AniSub source scope.

## Cleanup and status

- The external test client was uninstalled after the run.
- `apps/android/contract-client/app/build`, `build`, and `.gradle` were removed.
- No AniSub generated build output was retained.
- The verified Vietnamese voice pack remains on the emulator because it is the
  runtime dependency needed for further speech tests.

**Status: service AI/Binder speech verified; full AniBox integration, dense
no-drop timing, physical audio, and signed-release acceptance remain open.**
