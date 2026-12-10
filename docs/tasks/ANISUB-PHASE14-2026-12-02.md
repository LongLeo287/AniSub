# AniSub Phase 14 — owner observer không chiếm kết nối AniBox

## Mục tiêu

Giữ AniBox là command peer duy nhất của `AniSubService`, đồng thời cho phép
GPUI owner APK nhận event để hiển thị trạng thái/subtitle mà không reset session,
không gửi command và không làm mất kết nối AniBox khi observer disconnect.

## TDD

- Thêm `ServicePeerRouterTest` trước implementation:
  - owner observer không thay thế AniBox command peer;
  - event tới cả hai peer, nhưng đánh dấu owner để payload text chỉ gửi cho owner;
  - owner disconnect không làm mất AniBox;
  - thay observer không làm rơi AniBox.
- Thêm gate trong `ServiceEventPayloadTest` để `STARTED.text` có thể bị loại bỏ
  cho external peer.
- Thêm gate trong `GpuiOwnerIntegrationTest` để HELLO của bridge có role
  `owner-ui`.
- Chạy đỏ trước implementation, sau đó chạy xanh targeted tests.

## Implementation

- Thêm `ServicePeerRouter<T>` với một external command peer và một owner observer.
- `AniSubService`:
  - nhận `HELLO.role=owner-ui` vào observer channel;
  - role `owner-ui` yêu cầu exact owner UID/package/signature; AniBox chỉ giữ
    external command role dù cùng signing certificate;
  - chỉ external peer được gửi `OPEN/CUES/PLAY/...`;
  - event/capabilities broadcast qua router;
  - event `STARTED.text` chỉ được serialize cho owner observer;
  - observer death/unbind chỉ gỡ observer, không reset AniBox session.
- `AniSubNativeBridge` đánh dấu HELLO là `owner-ui`.
- Giữ external AniBox trust allow-list và owner same-UID/same-signer gate không đổi.

## Verification

- TDD red đã quan sát: missing `ServicePeerRouter`, thiếu overload payload và
  thiếu owner role đều làm test fail đúng kỳ vọng.
- Targeted routing/payload/owner tests: PASS.
- Full Android `:app:testDebugUnitTest` và `:app:lintDebug`: PASS.
- Không build APK mới trong phase này; output Gradle đã được `gradle clean`
  dọn ngay sau verification. Không giữ thêm `build/` hoặc `target/`.

## Giới hạn còn mở

- Chưa có runtime proof với AniBox thật đang mở session để thấy event `STARTED`
  đồng thời trên GPUI owner UI.
- Chưa đạt dense direct-player timing, physical/acoustic quality, signed release
  và full default-ABI release build.
- Cảnh báo optional `GpuiPlatformView` của upstream `gpui-mobile` vẫn cần audit
  trước release nếu AniSub sử dụng platform-view, dù GPUI window hiện đã render.
