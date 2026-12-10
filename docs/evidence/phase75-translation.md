# Phase 75 evidence — consented translation model and cross-language smoke

Date: 2026-12-03. Device: isolated `AniBox_TV_API34_X86_DEBUG` emulator, x86,
no audio. The two test packages were uninstalled before the emulator was stopped;
temporary Gradle build directories were removed.

## Model download

The debug-only `mlkit-download vi` path reported:

```text
mlkit-download vi started=true available=true reason=null
mlkit-download vi ok=true in 13171 ms; models={vi=ready, en=ready, ...}
```

This is evidence that the explicit test download path completed and the runtime
recognized the model. It is not a release catalog or physical-device download gate.

## Translation scheduler

The fixed debug corpus produced 24 outputs (12 cold pass + 12 warm/cache pass):

```text
translate summary: first(cold)=1180 ms, warm mean=133 ms, warm max=197 ms, n=24
```

The output was present for every fixed sample. The screenshot is a visual self-check:
[phase75-translation.png](phase75-translation.png). The sample text is not a
quality benchmark; human/linguistic review and target-TV latency remain open.

## Cross-language service session

After the model was ready, the separate `com.anibox.tv.debug` client ran `en → vi`
with four timeline cues. The visible client log recorded:

```text
STARTED c0 elapsed=8143ms expected=8000ms delta=143ms
FINISHED c0 elapsed=8958ms
STARTED c1 elapsed=11132ms expected=11000ms delta=132ms
FINISHED c1 elapsed=12925ms
STARTED c2 elapsed=14131ms expected=14000ms delta=131ms
FINISHED c2 elapsed=16076ms
STARTED c3 elapsed=17132ms expected=17000ms delta=132ms
FINISHED c3 elapsed=18980ms
```

Result: 4/4 cues started once and finished once. The service log showed the
separate caller UID and the translation model loading; no caller-trust bypass was
used. This is emulator transport/timing evidence, not acoustic synchronization.

## Not verified here

Translation semantic quality, P650/physical-TV performance, thermal/RAM behavior,
voice-pack download in this packet, signed release pairing, real AniBox playback,
capture/OCR/ASR and publication remain NOT VERIFIED.
