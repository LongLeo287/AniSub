# AniSub Phase 12 — owner-only bridge trust

## Mục tiêu

Cho phép UI/native bridge được đóng gói trong chính APK `com.anisub.runtime` bind
vào `AniSubService`, nhưng không mở rộng allow-list AniBox cho một package ngoài.

## TDD

1. Thêm test đỏ cho owner UID/package/signature, foreign UID, shared UID, foreign
   package và certificate khác.
2. Chạy test trước implementation; ghi nhận lần đầu không compile vì helper chưa
   tồn tại và lần kế tiếp bắt lỗi `Process` ambiguous.
3. Implement helper policy riêng và nối service vào helper đó.
4. Chạy lại targeted unit test.

## Invariant bảo mật

- External release client vẫn chỉ là `com.anibox.tv`, cùng signer, UID sở hữu đúng
  một package.
- Internal owner bridge phải đồng thời có `sendingUid == Process.myUid()`, package
  đúng `getPackageName()`, UID sở hữu đúng một package, cùng signer.
- Không thêm `com.anisub.gpui` vào allow-list và không dùng shared UID.

## Kết quả

- `CallerPolicy.trustedOwner(...)` đã được thêm.
- `AniSubService.trusted(...)` thử owner rule hẹp trước, sau đó giữ nguyên external
  AniBox rule.
- Targeted `CallerTrustReleaseGateTest`: PASS sau khi sửa compile ambiguity bằng
  `android.os.Process.myUid()`.

## Còn mở

Native GPUI activity/Java Messenger bridge chưa được nối vào APK owner; đó là phase
tiếp theo. Phase này chỉ chứng minh trust boundary, không tuyên bố production UI.
