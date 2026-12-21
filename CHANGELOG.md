# Changelog / Nhật ký thay đổi

**English** | [Tiếng Việt](#tiếng-việt)

---

## English

### [1.1.0] - 2026-12-20

#### Improved
- **Instant Face Unlock (No 2-step confirmation by default):** Switched Android 10+ (API 29+) biometric authentication to the native platform `android.hardware.biometrics.BiometricPrompt` with `setConfirmationRequired(false)` and `BIOMETRIC_WEAK` (no `CryptoObject`), so recognized faces unlock immediately without requiring an extra confirmation tap or fingerprint press.
- **Seamless Legacy Fallback:** Older or fingerprint-only devices continue using Fingerprint or the backup 4-/6-digit PIN automatically.
- **Reliable Auto-Trigger on Window Focus:** Delayed automatic biometric prompt invocation until the lock screen window gains focus and added lifecycle-safe prompt cancellation to prevent missed or duplicate scans.
- **Hardware-Aware Icons:** Automatically displays a Face icon on face-capable phones and a Fingerprint icon on fingerprint-only devices across the PIN keypad and Settings.

#### Added
- **Device Face Unlock Settings Shortcut:** Added a shortcut under **Settings → Security** to quickly open Android Security settings if a specific OEM ROM enforces an OS-level confirmation toggle.
- **Android 13+ Restricted Settings Guide & Security Disclaimer:** Added step-by-step instructions and a clear security/liability disclaimer both on the first-launch permission screen and in `README.md`.
- **One-Click Windows Release Build (`build_apk.bat`):** Added an English-commented Windows build script that auto-detects JDK/SDK, auto-downloads Gradle 9.3.1 locally if missing, auto-manages release signing (`my-upload-key.jks`), and outputs `ShieldLock-release.apk` directly in the project root.
- **Bilingual Documentation & UI Previews:** Added English & Vietnamese `README.md` with UI preview screenshots in `docs/screenshots/`.

### [1.0.0] - Initial Release

#### Added
- **100% Local & Offline App Locker:** No `INTERNET` permission, no accounts, no cloud sync, no ads, and no `AccessibilityService` or `QUERY_ALL_PACKAGES`.
- **Two Smart Lock Modes:**
  - *Session Unlock (Default):* Authenticate once to keep selected apps unlocked until screen off, with a quick **Lock now** button on the dashboard and notification.
  - *Instant Re-lock:* Re-locks each app immediately after leaving it.
- **Zero-Idle Battery Monitor:** Foreground monitoring pauses completely when the screen turns off, while a session is unlocked, or when master protection is paused.
- **Local Security:** Salted `PBKDF2WithHmacSHA256` 4-/6-digit backup PIN with 30-second lockout after 5 consecutive wrong attempts, Self-Guard protection, and a one-tap System Settings lock suggestion.
- **Adaptive Bilingual UI:** Material 3 Light/Dark theme following system preferences and instant English / Vietnamese switching.

---

## Tiếng Việt

[English](#english) | **Tiếng Việt**

### [1.1.0] - 2026-12-20

#### Cải tiến
- **Mở khóa khuôn mặt tức thì (mặc định không hỏi xác nhận 2 lần):** Chuyển sang dùng trực tiếp `BiometricPrompt` gốc của Android 10+ (API 29+) với `setConfirmationRequired(false)` và `BIOMETRIC_WEAK` (không gắn `CryptoObject`) để nhận diện xong khuôn mặt là tự mở khóa ngay, không làm gián đoạn trải nghiệm.
- **Tương thích mượt máy đời cũ:** Thiết bị không có nhận diện khuôn mặt tự động sử dụng Vân tay hoặc Mã PIN 4/6 số như bình thường.
- **Kích hoạt quét ổn định đúng lúc:** Chờ cửa sổ màn hình khóa sẵn sàng (window focus) mới mở hộp thoại sinh trắc học và tự hủy phiên quét gọn gàng khi chuyển màn hình để tránh lỗi hủy quét hoặc gọi lặp.
- **Biểu tượng thông minh theo phần cứng:** Tự động hiển thị biểu tượng Khuôn mặt trên máy hỗ trợ Face Unlock và biểu tượng Vân tay trên máy chỉ có vân tay ở bàn phím PIN và phần Cài đặt.

#### Thêm mới
- **Lối tắt cài đặt xác nhận khuôn mặt của máy:** Thêm mục mở nhanh Cài đặt bảo mật trong **Cài đặt → Bảo mật** cho trường hợp một số dòng máy bật sẵn chế độ yêu cầu xác nhận ở mức hệ điều hành.
- **Hướng dẫn "Cho phép cài đặt bị hạn chế" (Android 13+) & Miễn trừ trách nhiệm:** Bổ sung hướng dẫn mở quyền chi tiết cùng cảnh báo bảo mật (khuyên kiểm tra mã nguồn/nhờ AI rà soát và tự build APK trên máy tính cá nhân) ở cả màn hình cấp quyền lần đầu và `README.md`.
- **Script build Release 1 chạm trên Windows (`build_apk.bat`):** Tự tìm JDK/Android SDK, tự tải Gradle 9.3.1 cục bộ nếu máy chưa có, tự quản lý khóa ký Release (`my-upload-key.jks`), và xuất sẵn file `ShieldLock-release.apk` ngay thư mục gốc.
- **Tài liệu song ngữ & Ảnh xem trước:** Hoàn thiện `README.md` tiếng Anh + tiếng Việt kèm ảnh minh họa giao diện trong `docs/screenshots/`.

### [1.0.0] - Phiên bản đầu tiên

#### Thêm mới
- **Khóa ứng dụng 100% cục bộ & ngoại tuyến:** Không quyền `INTERNET`, không tài khoản, không đám mây, không quảng cáo, không dùng `AccessibilityService` hay `QUERY_ALL_PACKAGES`.
- **2 chế độ khóa thông minh:**
  - *Mở khóa theo phiên (Mặc định):* Xác thực 1 lần để dùng toàn bộ ứng dụng đã chọn đến khi tắt màn hình, kèm nút **Khóa ngay** trên trang chủ và thanh thông báo.
  - *Khóa ngay khi thoát:* Tự khóa lại ngay khi thoát khỏi từng ứng dụng.
- **Giám sát siêu tiết kiệm pin (Zero-Idle):** Dừng hoàn toàn khi tắt màn hình, khi phiên đang mở hoặc khi tạm tắt bảo vệ.
- **Bảo mật cục bộ:** Mã PIN 4/6 số băm `PBKDF2WithHmacSHA256` kèm muối ngẫu nhiên, khóa tạm 30 giây sau 5 lần nhập sai liên tiếp, Tự bảo vệ ShieldLock và gợi ý khóa nhanh ứng dụng Cài đặt hệ thống.
- **Giao diện thích ứng song ngữ:** Material 3 tự động Sáng / Tối theo máy và chuyển đổi nhanh Tiếng Việt / English.
