# ShieldLock

Ứng dụng khóa ứng dụng cá nhân trên Android, chạy **100% cục bộ** (không tài khoản, không đám mây, không dùng Internet), tối ưu pin tối đa và hỗ trợ giao diện **Tiếng Việt / English** tự động Sáng / Tối.

Phù hợp khi bạn mở khóa điện thoại đưa cho con hoặc người khác dùng tạm mà vẫn muốn giữ an toàn cho các ứng dụng công việc, nhắn tin, email, ngân hàng...

---

## Tính năng nổi bật

- **2 chế độ khóa thông minh**:
  - **Mở khóa theo phiên (Mặc định):** Xác thực mở khóa **1 lần duy nhất** để dùng toàn bộ ứng dụng đã chọn cho đến khi **tắt màn hình** (có thêm nút **Khóa ngay** trên trang chủ và thanh thông báo để khóa lại tức thì trước khi đưa máy cho con).
  - **Khóa ngay khi thoát:** Tự động khóa lại mỗi ứng dụng ngay sau khi bạn thoát ra màn hình chính hoặc chuyển sang ứng dụng khác.
- **Vân tay / Khuôn mặt + Mã PIN riêng:** Hỗ trợ sinh trắc học có sẵn trên máy kết hợp mã PIN dự phòng 4 hoặc 6 chữ số (lưu băm bảo mật `PBKDF2WithHmacSHA256` kèm muối ngẫu nhiên cục bộ). Tự khóa tạm 30 giây nếu nhập sai 5 lần liên tiếp.
- **Tự bảo vệ ứng dụng:** Yêu cầu xác thực mỗi khi mở chính **ShieldLock**, kèm thẻ gợi ý khóa nhanh ứng dụng **Cài đặt hệ thống (Settings)** để tránh trẻ vô tình tắt quyền hoặc gỡ app.
- **Tối ưu pin tối đa (*Zero-Idle*):** Bộ giám sát tự động **dừng hoàn toàn (0% CPU)** khi tắt màn hình, khi phiên đang mở khóa (chế độ mặc định), hoặc khi tạm tắt bảo vệ.
- **Quyền riêng tư tuyệt đối:** Không yêu cầu quyền `INTERNET`, không quảng cáo, không thu thập dữ liệu, không dùng `AccessibilityService`, không dùng `QUERY_ALL_PACKAGES`.
- **Giao diện hiện đại:** Tự động theo chế độ Sáng / Tối của máy, chuyển đổi nhanh Tiếng Việt / English ngay trên màn hình chính.

---

## 1. Cài đặt nhanh bằng file APK (dành cho người dùng)

> **Lưu ý:** Bản cài đặt `.apk` sẽ được tác giả cập nhật tại mục **Releases** của kho mã nguồn này.

1. Tải file **`ShieldLock.apk`** (hoặc **`ShieldLock-debug.apk`**) mới nhất từ mục **Releases** về điện thoại Android.
2. Nhấn mở file `.apk` vừa tải -> nếu máy hỏi quyền, bật **Cho phép cài đặt ứng dụng không rõ nguồn gốc** -> chọn **Cài đặt**.
3. Mở **ShieldLock** lần đầu và thực hiện 2 bước thiết lập nhanh:
   - Tạo **Mã PIN dự phòng** (4 hoặc 6 chữ số) và bật **Vân tay / Khuôn mặt** (nếu máy hỗ trợ).
   - Cấp 2 quyền hệ thống tiêu chuẩn: **Truy cập dữ liệu sử dụng (Usage Access)** và **Hiển thị trên ứng dụng khác (Display over other apps)**.
4. *(Khuyên dùng)* Bật **Thông báo** (để có nút *Khóa ngay* nhanh), chọn **Không hạn chế pin** để Android không tự tắt dịch vụ nền, và bật khóa ứng dụng **Cài đặt hệ thống** ngay từ gợi ý trên trang chủ.

### Mẹo cho Android 13 / 14 / 15 nếu nút cấp quyền bị mờ
Với file APK cài ngoài cửa hàng ứng dụng, Android có thể tạm khóa quyền nhạy cảm:
1. Vào **Cài đặt → Ứng dụng → ShieldLock**.
2. Nhấn biểu tượng **⋮ (ba chấm)** ở góc trên bên phải → chọn **Cho phép cài đặt bị hạn chế (Allow restricted settings)**.
3. Quay lại **ShieldLock** và cấp quyền bình thường.

---

## 2. Tự build file APK từ mã nguồn trên máy tính

### Yêu cầu tối thiểu
- **JDK 17** trở lên (hoặc cài sẵn **Android Studio** — đã đi kèm sẵn JDK & SDK).
- **Android SDK** (`platform-tools` và `build-tools`).

### Cách A — Windows (1 chạm bằng `build_apk.bat`)
1. Tải hoặc `git clone` mã nguồn này về máy tính (giải nén nếu tải dạng ZIP).
2. Chạy đúp file **`build_apk.bat`** ở thư mục gốc của dự án.
   - Script sẽ tự động:
     - Tìm **Java / JDK** và **Android SDK** trên máy.
     - Sao chép hoặc tạo `debug.keystore` cục bộ bằng `keytool` nếu chưa có.
     - Tự động tải và giải nén đúng phiên bản **Gradle 9.3.1** vào thư mục cục bộ `.gradle-local\` nếu máy chưa cài Gradle (tái sử dụng cho các lần build sau).
     - Build APK và xuất file **`ShieldLock-debug.apk`** ngay tại thư mục gốc.
3. Cuối quá trình, nếu bạn đã cắm điện thoại bật *Gỡ lỗi USB (USB Debugging)*, script sẽ hỏi `Y/N` để cài thẳng APK lên máy qua ADB.

### Cách B — Dùng Android Studio (Windows / macOS / Linux)
1. Mở **Android Studio** → chọn **Open** → trỏ tới thư mục dự án.
2. Chờ Gradle đồng bộ xong.
3. Chọn **Build → Build Bundle(s) / APK(s) → Build APK(s)** để xuất file `.apk` tại:
   ```text
   app/build/outputs/apk/debug/app-debug.apk
   ```
   Hoặc cắm cáp USB (bật *USB Debugging*) và nhấn **Run (▶)** để cài trực tiếp lên điện thoại.

### Cách C — Dòng lệnh (macOS / Linux)
Tại thư mục gốc của dự án, chạy:
```bash
./gradlew :app:assembleDebug
```
*(Nếu chưa có wrapper `gradlew`, có thể chạy `gradle :app:assembleDebug` với Gradle 9.3.1+.)*

File APK sau khi build nằm tại:
```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## 3. Quyền hệ thống sử dụng

| Quyền | Mục đích |
| :--- | :--- |
| `PACKAGE_USAGE_STATS` | Nhận biết ứng dụng nào đang mở để hiển thị màn hình khóa đúng lúc (theo sự kiện delta tiết kiệm pin). |
| `SYSTEM_ALERT_WINDOW` | Cho phép bật màn hình khóa ngay khi mở ứng dụng bị bảo vệ. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Giữ dịch vụ khóa hoạt động ổn định trong nền khi màn hình đang bật và chưa mở phiên. |
| `POST_NOTIFICATIONS` | Hiển thị trạng thái bảo vệ nhẹ nhàng và nút **Khóa ngay** trên thanh thông báo. |
| `RECEIVE_BOOT_COMPLETED` | Tự động bật lại bảo vệ sau khi khởi động lại máy (có thể tắt trong Cài đặt). |
| `USE_BIOMETRIC` | Xác thực vân tay hoặc khuôn mặt qua `BiometricPrompt` chuẩn của Android. |

Ứng dụng **không** khai báo quyền `INTERNET`, không gửi bất kỳ dữ liệu nào ra khỏi thiết bị của bạn.

---

## 4. Xử lý sự cố thường gặp

- **Dịch vụ nền bị dừng trên một số hãng máy (Xiaomi, OPPO, Vivo, Samsung...):**
  Vào *Cài đặt pin* của máy, đặt **ShieldLock** sang **Không hạn chế (Unrestricted)** và bật quyền **Tự khởi chạy (Autostart)** nếu có.
- **Cài đè phiên bản APK mới báo xung đột chữ ký:**
  Do mỗi máy tự build bằng `debug.keystore` riêng khác nhau, nếu chuyển từ bản tự build sang bản trong Releases (hoặc ngược lại), hãy gỡ bản cũ trước khi cài bản mới.
- **Quên mã PIN dự phòng:**
  Vì ứng dụng lưu hoàn toàn cục bộ và không dùng tài khoản đám mây, nếu quên PIN hãy gỡ cài đặt (hoặc xóa dữ liệu ứng dụng) rồi thiết lập lại từ đầu.

---

## English Summary

**ShieldLock** is a lightweight, 100% offline local Android app locker designed to protect work and messaging apps when sharing your phone. It features two smart modes (**Session Unlock until screen off** with a quick *Lock now* action, and **Instant Re-lock on exit**), **Biometric + local salted PBKDF2 PIN** unlock, self-guard protection with a one-tap suggestion to lock System Settings, zero-idle battery monitoring, and automatic Light/Dark + Vietnamese/English UI.

- **Install APK:** Download the latest APK from **Releases** (once uploaded), install it on your device, and grant *Usage Access* and *Display over other apps* (on Android 13+, enable *Allow restricted settings* from App Info if needed).
- **Build on PC:** On Windows, double-click **`build_apk.bat`** (auto-detects JDK/SDK, creates/copies `debug.keystore`, and auto-downloads Gradle 9.3.1 if missing). Or open the project in Android Studio and run **Build → Build APK(s)** (`app/build/outputs/apk/debug/app-debug.apk`).
