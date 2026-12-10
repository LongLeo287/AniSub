# AniSub Phase 15 — speech input fidelity

## Finding

`AniSubService` đã tạo `job.clean` bằng `TextCleaner`, nhưng nhánh system TTS
vẫn truyền `active.text` nguyên bản cho engine. ASS/SSA override, HTML tag hoặc
line-break markup vì vậy có thể bị đọc thành tiếng, trái với contract minor 2.

## TDD và sửa lỗi

- Viết `AniSubSpeechSourceTest` trước implementation.
- Chạy test đỏ: source vẫn chứa `engine.speak(active.text, ...)`.
- Đổi system branch sang `engine.speak(active.spoken, ...)`; `active.spoken` được
  gán từ `job.clean` trong `prepare()`.
- Đổi `STARTED.text` của owner observer sang `job.clean`, để GPUI hiển thị subtitle
  sạch thay vì transport markup; AniBox external peer không nhận text này.
- Chạy lại targeted test xanh.

## Verification

- Full Android `:app:testDebugUnitTest`: PASS.
- Full Android `:app:lintDebug`: PASS.
- Không build APK trong phase này; output Gradle đã được clean sau verification.

## Giới hạn không che giấu

- Runtime vẫn phát `ERROR/EXPIRED` nếu một cue đến quá muộn hoặc không thể fit
  vào known end window. Điều này giúp không đọc lệch hình nhưng chưa chứng minh
  yêu cầu mạnh hơn “mọi cue đều được đọc”. Để đạt cả hai điều kiện khi subtitle
  dày, cần playback hold hoặc speech mixing/concurrent output ở boundary AniBox;
  AniSub hiện quảng bá `clientHoldSupported=false` và chưa được phép tự sửa AniBox.
