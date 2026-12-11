# Phase 225 evidence — truthful hardsub activation state

## Result

PASS on source and emulator inspection. Settings now derives the OCR row from
the live `MediaProjectionSubtitleProducer` ownership state. A stopped or failed
producer clears the state; a persisted preference alone no longer makes the UI
claim that capture is active.

## Verification

- Focused source tests passed during the RED/GREEN cycle.
- Full Android JVM tests and `lintDebug` passed after Phase 226: 522 tests,
  0 failures, 0 skipped.
- Emulator settings inspection showed `Đọc phụ đề in hình (OCR): Tắt` before
  consent and enabled it only after the MediaProjection producer started.

## Limits

This phase does not claim OCR accuracy, voice quality, physical-device audio,
provider coverage, signed-release, or release-gate verification.
