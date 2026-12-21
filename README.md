# ShieldLock

**English** | [Tiếng Việt](#tiếng-việt) | [Changelog](CHANGELOG.md)

---

## English

**ShieldLock** is a personal Android app locker that runs **100% locally** (no account, no cloud sync, no internet permission), optimizes battery usage with zero-idle monitoring, and supports automatic Light / Dark themes plus **English / Vietnamese** UI.

It is designed for handing your unlocked phone to your child or someone else while keeping work, messaging, email, and banking apps safely locked.

### Preview

| Shield Dashboard (Light) | Protected Apps | Lock Screen (Dark) |
| :---: | :---: | :---: |
| <img src="docs/screenshots/dashboard.jpg" alt="ShieldLock Dashboard" width="240" /> | <img src="docs/screenshots/apps.jpg" alt="ShieldLock Protected Apps" width="240" /> | <img src="docs/screenshots/lock-dark.jpg" alt="ShieldLock Lock Screen" width="240" /> |

*(UI preview mockups matching the app design; replace files in `docs/screenshots/` with device captures anytime.)*

### Key Features

- **2 Smart Lock Modes**:
  - **Session Unlock (Default):** Authenticate **once** to unlock all selected apps until the **screen turns off** (includes a quick **Lock now** button on the dashboard and notification so you can re-lock instantly before handing over the phone).
  - **Instant Re-lock:** Automatically re-locks each protected app right after you leave it or switch to another app.
- **Instant Face Unlock + Fingerprint & Backup PIN:** Configured by default with **no extra confirmation tap** (`setConfirmationRequired(false)`) using Android's native `BiometricPrompt` (Android 10+) so recognized faces unlock immediately without interruption. Older or fingerprint-only devices automatically fall back to Fingerprint or the local 4-/6-digit PIN (salted `PBKDF2WithHmacSHA256` hash, with a 30-second lockout after 5 consecutive wrong attempts).
- **Self-Guard Protection:** Always requires authentication to open **ShieldLock** itself, plus a one-tap suggestion to lock **System Settings** so children cannot accidentally disable permissions or uninstall the app.
- **Battery-Optimized (*Zero-Idle Monitoring*):** Monitoring stops completely (**0% CPU**) when the screen is off, when the session is unlocked (Session mode), or when master protection is paused.
- **Strict Local Privacy:** No `INTERNET` permission, no ads, no analytics, no `AccessibilityService`, and no `QUERY_ALL_PACKAGES`.
- **Clean Adaptive UI:** Follows system Light / Dark mode automatically and includes a quick **EN / VI** switcher right on the home screen.

### 1. Install the APK (For Users)

> **Note:** Pre-built `.apk` files will be uploaded under **Releases** in this repository.

1. Download the latest **`ShieldLock-release.apk`** from **Releases** onto your Android phone.
2. Open the downloaded `.apk` file, allow **Install unknown apps** if prompted, and tap **Install**.
3. Open **ShieldLock** for the first time and complete the quick setup:
   - Create a **backup PIN** (4 or 6 digits) and enable **Fingerprint / Face Unlock** (if available on your device).
   - Grant the two standard system permissions: **Usage Access** and **Display over other apps**.
4. *(Recommended)* Allow **Notifications** (for the quick *Lock now* action), set battery usage to **Unrestricted**, and tap the suggestion to lock **System Settings**.

#### How to Enable Restricted Settings on Android 13 / 14 / 15
For sideloaded APKs, Android temporarily blocks sensitive permission toggles until you allow restricted settings:
1. Open **Settings → Apps → ShieldLock** *(or tap **Open App Info** on the first-launch permission screen)*.
2. Tap the **⋮ (three dots)** menu in the top-right corner → select **Allow restricted settings**.
3. Confirm with your screen lock / fingerprint / PIN.
4. Return to **ShieldLock** and enable **Usage Access** and **Display over other apps** normally.

> [!WARNING]
> **Security Notice & Disclaimer**
> - Before enabling **Allow restricted settings** for **any** third-party or sideloaded app, always verify the app's source and trustworthiness carefully.
> - **Never blindly trust external APK files.** You are strongly encouraged to inspect the source code (you can also use AI tools to help audit it) and **build the APK yourself on your own PC** for maximum safety.
> - The author accepts **no responsibility or liability** for any tampered, spoofed, malicious, or virus-infected APK files obtained from untrusted or third-party sources.

### 2. Build the APK from Source (On PC)

#### Requirements
- **JDK 17+** (or **Android Studio**, which bundles JDK and Android SDK).
- **Android SDK** (`platform-tools` and `build-tools`).

#### Option A — Windows (One-Click `build_apk.bat`)
1. Clone or download and extract the repository.
2. Double-click **`build_apk.bat`** in the project root folder.
   - The script automatically:
     - Detects **Java / JDK** and **Android SDK**.
     - Uses your existing `my-upload-key.jks` (or `KEYSTORE_PATH` / `STORE_PASSWORD` / `KEY_PASSWORD` environment variables), or automatically generates a local release signing key (`my-upload-key.jks`) if missing.
     - Downloads and extracts **Gradle 9.3.1** into `.gradle-local\` if Gradle is not already installed (reused for future builds).
     - Builds the **Release APK** and copies it to **`ShieldLock-release.apk`** in the project root folder.

#### Option B — Android Studio (Windows / macOS / Linux)
1. Open **Android Studio** → **Open** → select the project root folder.
2. Wait for Gradle sync to finish.
3. Go to **Build → Build Bundle(s) / APK(s) → Build APK(s)**. The APK will be generated at:
   ```text
   app/build/outputs/apk/debug/app-debug.apk
   ```
   Or connect a phone via USB and click **Run (▶)** to install directly.

#### Option C — Command Line (macOS / Linux)
From the project root directory, run:
```bash
./gradlew :app:assembleDebug
```
*(If `gradlew` is not present, run `gradle :app:assembleDebug` using Gradle 9.3.1+.)*

The APK output path is:
```text
app/build/outputs/apk/debug/app-debug.apk
```

### 3. Permissions Used

| Permission | Purpose |
| :--- | :--- |
| `PACKAGE_USAGE_STATS` | Detects foreground app transitions using low-power delta events. |
| `SYSTEM_ALERT_WINDOW` | Displays the lock screen immediately when a protected app opens. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Keeps protection reliable while the screen is on and locked. |
| `POST_NOTIFICATIONS` | Shows lightweight protection status and the quick **Lock now** button. |
| `RECEIVE_BOOT_COMPLETED` | Automatically resumes protection after device reboot (optional in Settings). |
| `USE_BIOMETRIC` | Authenticates fingerprint or face unlock via standard Android `BiometricPrompt`. |

No `INTERNET` permission is declared. No data ever leaves your device.

### 4. Troubleshooting

- **Face Unlock still asks to tap Confirm after recognizing your face:**
  ShieldLock disables confirmation by default so Face Unlock opens apps immediately. If your phone's Android ROM still enforces a confirmation tap, open **Settings → Security → System Face Unlock confirmation** inside ShieldLock and turn off *"Always require confirmation"* in your device's Face Unlock settings.
- **Background service killed by OEM battery saver (Xiaomi, OPPO, Vivo, Samsung, etc.):**
  Set **ShieldLock** battery mode to **Unrestricted** and enable **Autostart** if your device provides it.
- **Signature conflict when updating:**
  Each PC generates its own signing key (`my-upload-key.jks` / `debug.keystore`). If switching between a self-built APK and a Release APK, uninstall the previous version first.
- **Forgot backup PIN:**
  Because all data is strictly local with no cloud account, clear app data or uninstall/reinstall **ShieldLock** to set a new PIN.

### 5. Changelog
See [CHANGELOG.md](CHANGELOG.md) for the full release history.

---

## Tiếng Việt

[English](#english) | **Tiếng Việt** | [Nhật ký thay đổi (Changelog)](CHANGELOG.md)

**ShieldLock** là ứng dụng khóa ứng dụng cá nhân trên Android, chạy **100% cục bộ** (không tài khoản, không đám mây, không dùng Internet), tối ưu pin tối đa và hỗ trợ giao diện **Tiếng Việt / English** tự động Sáng / Tối.

Phù hợp khi bạn mở khóa điện thoại đưa cho con hoặc người khác dùng tạm mà vẫn muốn giữ an toàn cho các ứng dụng công việc, nhắn tin, email, ngân hàng...

### Xem trước giao diện

| Trang chủ Bảo vệ (Sáng) | Danh sách Ứng dụng | Màn hình Khóa (Tối) |
| :---: | :---: | :---: |
| <img src="docs/screenshots/dashboard.jpg" alt="Giao diện chính ShieldLock" width="240" /> | <img src="docs/screenshots/apps.jpg" alt="Danh sách ứng dụng bảo vệ" width="240" /> | <img src="docs/screenshots/lock-dark.jpg" alt="Màn hình khóa ShieldLock" width="240" /> |

*(Ảnh minh họa giao diện sát với thiết kế thực tế của ứng dụng; bạn có thể thay bằng ảnh chụp trực tiếp từ điện thoại trong `docs/screenshots/` bất kỳ lúc nào.)*

### Tính năng nổi bật

- **2 chế độ khóa thông minh**:
  - **Mở khóa theo phiên (Mặc định):** Xác thực mở khóa **1 lần duy nhất** để dùng toàn bộ ứng dụng đã chọn cho đến khi **tắt màn hình** (có thêm nút **Khóa ngay** trên trang chủ và thanh thông báo để khóa lại tức thì trước khi đưa máy cho con).
  - **Khóa ngay khi thoát:** Tự động khóa lại mỗi ứng dụng ngay sau khi bạn thoát ra màn hình chính hoặc chuyển sang ứng dụng khác.
- **Mở khóa Khuôn mặt tức thì + Vân tay & Mã PIN riêng:** Mặc định **không yêu cầu xác nhận 2 lần** (`setConfirmationRequired(false)`) trên `BiometricPrompt` gốc của Android 10+ — nhận diện được khuôn mặt là tự mở khóa luôn để không làm gián đoạn thao tác. Máy đời cũ không có nhận diện khuôn mặt tự động dùng **Vân tay** hoặc **Mã PIN** 4/6 số (lưu băm bảo mật `PBKDF2WithHmacSHA256` kèm muối ngẫu nhiên cục bộ, khóa tạm 30 giây nếu sai 5 lần liên tiếp).
- **Tự bảo vệ ứng dụng:** Yêu cầu xác thực mỗi khi mở chính **ShieldLock**, kèm thẻ gợi ý khóa nhanh ứng dụng **Cài đặt hệ thống (Settings)** để tránh trẻ vô tình tắt quyền hoặc gỡ app.
- **Tối ưu pin tối đa (*Zero-Idle*):** Bộ giám sát tự động **dừng hoàn toàn (0% CPU)** khi tắt màn hình, khi phiên đang mở khóa (chế độ mặc định), hoặc khi tạm tắt bảo vệ.
- **Quyền riêng tư tuyệt đối:** Không yêu cầu quyền `INTERNET`, không quảng cáo, không thu thập dữ liệu, không dùng `AccessibilityService`, không dùng `QUERY_ALL_PACKAGES`.
- **Giao diện hiện đại:** Tự động theo chế độ Sáng / Tối của máy, chuyển đổi nhanh Tiếng Việt / English ngay trên màn hình chính.

### 1. Cài đặt nhanh bằng file APK (dành cho người dùng)

> **Lưu ý:** Bản cài đặt `.apk` sẽ được tác giả cập nhật tại mục **Releases** của kho mã nguồn này.

1. Tải file **`ShieldLock-release.apk`** mới nhất từ mục **Releases** về điện thoại Android.
2. Nhấn mở file `.apk` vừa tải → nếu máy hỏi quyền, bật **Cho phép cài đặt ứng dụng không rõ nguồn gốc** → chọn **Cài đặt**.
3. Mở **ShieldLock** lần đầu và thực hiện 2 bước thiết lập nhanh:
   - Tạo **Mã PIN dự phòng** (4 hoặc 6 chữ số) và bật **Vân tay / Khuôn mặt** (nếu máy hỗ trợ).
   - Cấp 2 quyền hệ thống tiêu chuẩn: **Truy cập dữ liệu sử dụng (Usage Access)** và **Hiển thị trên ứng dụng khác (Display over other apps)**.
4. *(Khuyên dùng)* Bật **Thông báo** (để có nút *Khóa ngay* nhanh), chọn **Không hạn chế pin** để Android không tự tắt dịch vụ nền, và bật khóa ứng dụng **Cài đặt hệ thống** ngay từ gợi ý trên trang chủ.

#### Hướng dẫn bật "Cho phép cài đặt bị hạn chế" trên Android 13 / 14 / 15
Với file APK cài ngoài cửa hàng ứng dụng, Android sẽ tạm khóa các quyền nhạy cảm cho đến khi bạn mở cho phép:
1. Vào **Cài đặt → Ứng dụng → ShieldLock** *(hoặc nhấn nút **Mở Thông tin ứng dụng** ngay ở màn hình cấp quyền lần đầu)*.
2. Nhấn biểu tượng **⋮ (ba chấm)** ở góc trên bên phải → chọn **Cho phép cài đặt bị hạn chế (Allow restricted settings)**.
3. Xác nhận bằng khóa màn hình / vân tay / mã PIN.
4. Quay lại **ShieldLock** và bật **Truy cập dữ liệu sử dụng** cùng **Hiển thị trên ứng dụng khác** bình thường.

> [!WARNING]
> **Lưu ý bảo mật & Miễn trừ trách nhiệm**
> - Trước khi bật **Cho phép cài đặt bị hạn chế** cho **bất kỳ** ứng dụng ngoài nào, hãy luôn kiểm tra đầy đủ độ tin cậy và nguồn gốc của ứng dụng đó.
> - **Tuyệt đối không tin tưởng hoàn toàn các file APK tải từ bên ngoài.** Bạn có thể kiểm tra mã nguồn (kể cả sử dụng các công cụ AI để hỗ trợ rà soát) và **ưu tiên tự build file APK trên máy tính cá nhân** rồi cài vào máy để đảm bảo an toàn nhất.
> - Tác giả **không chịu bất kỳ trách nhiệm nào** đối với các file APK bị giả mạo, chỉnh sửa trái phép hoặc chứa mã độc/virus từ nguồn không đáng tin cậy.

### 2. Tự build file APK từ mã nguồn trên máy tính

#### Yêu cầu tối thiểu
- **JDK 17** trở lên (hoặc cài sẵn **Android Studio** — đã đi kèm sẵn JDK & SDK).
- **Android SDK** (`platform-tools` và `build-tools`).

#### Cách A — Windows (1 chạm bằng `build_apk.bat`)
1. Tải hoặc `git clone` mã nguồn này về máy tính (giải nén nếu tải dạng ZIP).
2. Chạy đúp file **`build_apk.bat`** ở thư mục gốc của dự án.
   - Script sẽ tự động:
     - Tìm **Java / JDK** và **Android SDK** trên máy.
     - Dùng `my-upload-key.jks` sẵn có (hoặc biến môi trường `KEYSTORE_PATH` / `STORE_PASSWORD` / `KEY_PASSWORD`), hoặc tự động tạo khóa ký Release cục bộ (`my-upload-key.jks`) nếu chưa có.
     - Tự động tải và giải nén đúng phiên bản **Gradle 9.3.1** vào thư mục cục bộ `.gradle-local\` nếu máy chưa cài Gradle (tái sử dụng cho các lần build sau).
     - Build **bản Release** và đặt sẵn file **`ShieldLock-release.apk`** ngay tại thư mục gốc.

#### Cách B — Dùng Android Studio (Windows / macOS / Linux)
1. Mở **Android Studio** → chọn **Open** → trỏ tới thư mục dự án.
2. Chờ Gradle đồng bộ xong.
3. Chọn **Build → Build Bundle(s) / APK(s) → Build APK(s)** để xuất file `.apk` tại:
   ```text
   app/build/outputs/apk/debug/app-debug.apk
   ```
   Hoặc cắm cáp USB (bật *USB Debugging*) và nhấn **Run (▶)** để cài trực tiếp lên điện thoại.

#### Cách C — Dòng lệnh (macOS / Linux)
Tại thư mục gốc của dự án, chạy:
```bash
./gradlew :app:assembleDebug
```
*(Nếu chưa có wrapper `gradlew`, có thể chạy `gradle :app:assembleDebug` với Gradle 9.3.1+.)*

File APK sau khi build nằm tại:
```text
app/build/outputs/apk/debug/app-debug.apk
```

### 3. Quyền hệ thống sử dụng

| Quyền | Mục đích |
| :--- | :--- |
| `PACKAGE_USAGE_STATS` | Nhận biết ứng dụng nào đang mở để hiển thị màn hình khóa đúng lúc (theo sự kiện delta tiết kiệm pin). |
| `SYSTEM_ALERT_WINDOW` | Cho phép bật màn hình khóa ngay khi mở ứng dụng bị bảo vệ. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Giữ dịch vụ khóa hoạt động ổn định trong nền khi màn hình đang bật và chưa mở phiên. |
| `POST_NOTIFICATIONS` | Hiển thị trạng thái bảo vệ nhẹ nhàng và nút **Khóa ngay** trên thanh thông báo. |
| `RECEIVE_BOOT_COMPLETED` | Tự động bật lại bảo vệ sau khi khởi động lại máy (có thể tắt trong Cài đặt). |
| `USE_BIOMETRIC` | Xác thực vân tay hoặc khuôn mặt qua `BiometricPrompt` chuẩn của Android. |

Ứng dụng **không** khai báo quyền `INTERNET`, không gửi bất kỳ dữ liệu nào ra khỏi thiết bị của bạn.

### 4. Xử lý sự cố thường gặp

- **Nhận diện khuôn mặt xong nhưng hệ điều hành vẫn hiện nút Xác nhận:**
  ShieldLock mặc định tắt bước xác nhận 2 lần để nhận diện là mở ngay. Tuy nhiên một số hãng máy/ROM Android có cài đặt bảo mật riêng ghi đè yêu cầu này — bạn chỉ cần vào **Cài đặt → Bảo mật → Cài đặt xác nhận khuôn mặt của máy** ngay trong ShieldLock để tắt mục *"Luôn yêu cầu xác nhận"*.
- **Dịch vụ nền bị dừng trên một số hãng máy (Xiaomi, OPPO, Vivo, Samsung...):**
  Vào *Cài đặt pin* của máy, đặt **ShieldLock** sang **Không hạn chế (Unrestricted)** và bật quyền **Tự khởi chạy (Autostart)** nếu có.
- **Cài đè phiên bản APK mới báo xung đột chữ ký:**
  Do mỗi máy tự build bằng khóa ký riêng (`my-upload-key.jks` / `debug.keystore`), nếu chuyển từ bản tự build sang bản trong Releases (hoặc ngược lại), hãy gỡ bản cũ trước khi cài bản mới.
- **Quên mã PIN dự phòng:**
  Vì ứng dụng lưu hoàn toàn cục bộ và không dùng tài khoản đám mây, nếu quên PIN hãy gỡ cài đặt (hoặc xóa dữ liệu ứng dụng) rồi thiết lập lại từ đầu.

### 5. Nhật ký thay đổi (Changelog)
Xem chi tiết các bản cập nhật tại [CHANGELOG.md](CHANGELOG.md).
