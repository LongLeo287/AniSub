# AniSub Phase 13 — owner APK GPUI Messenger/JNI bridge

## Mục tiêu

Đưa GPUI Rust vào cùng APK `com.anisub.runtime`, bind `AniSubService` bằng owner
UID/package/signature, decode callback có bounds, rồi chuyển event qua JNI vào
Rust state/UI. Không cấp trust cho package spike `com.anisub.gpui`.

## TDD và implementation

- Test đỏ trước cho `ServiceEventPayload`, `NativeServiceEventDecoder` và
  `GpuiOwnerIntegrationTest`.
- Implement payload serializer: chỉ `STARTED` mang `text`, tối đa 500 UTF-16
  units; event tổng tối đa 16,384 units.
- Implement Java `AniSubNativeBridge`: explicit bind tới owner service, HELLO,
  strict decode, callback native; `System.loadLibrary("anisub_gpui")` để Java
  resolver thấy JNI symbol của `NativeActivity`.
- Implement bounded Rust bridge queue, session/revision guard, local text gate,
  và GPUI polling task cập nhật `RuntimeState`/`ScreenModel`.
- Thêm entry point GPUI từ `SettingsActivity`; NativeActivity `exported=false`.

## Kết quả đã có

- Rust bridge integration test: 2/2 PASS; host `cargo clippy --all-targets
  -- -D warnings` PASS; Android `cargo check --target aarch64-linux-android`
  PASS trước cleanup.
- Owner Android targeted tests PASS cho trust, payload, decoder và manifest;
  build/lint x86 emulator APK PASS trước cleanup.
- API 34 TV AVD x86: NativeActivity chạy trong package `com.anisub.runtime`,
  GPUI chọn Vulkan adapter, `NATIVE_INITIALIZED=true`, JNI callback không còn
  `UnsatisfiedLinkError`; screenshot đã inspect bằng mắt:
  `docs/evidence/phase13-gpui-owner.png`.
- Rebuilt source GPUI native libraries for `arm64-v8a`, `armeabi-v7a`, `x86`
  và `x86_64`; chỉ các `.so` cần cho source packaging được giữ lại sau cleanup.

## Chưa đạt / không tuyên bố PASS

- Chưa có một session AniBox thật chạy đồng thời để chứng minh `STARTED` text
  đi tới màn hình GPUI; CAPABILITIES/sessionless callback đã đi qua bridge nhưng
  không mở session UI — đúng theo guard.
- GPUI log còn cảnh báo optional `dev.gpui.mobile.GpuiPlatformView` không tìm
  thấy dù window Vulkan render được; cần audit upstream integration trước release.
- Dense direct-player timing, physical device/acoustic quality, signed release,
  production AniBox interoperability và full default-ABI APK build vẫn mở.
