# Implementation Plan: F-001 — Quản lý nền tảng (kèm Phần 0: Nền móng)

**Trạng thái:** Đã duyệt 2026-12-05 (chọn Room 3).

Spec: [`docs/specs/f-001-platform-management/spec.md`](../../specs/f-001-platform-management/spec.md) · Brief: [`docs/requirements/aha-wealth/brief.md`](../../requirements/aha-wealth/brief.md)

## Overview

Dựng project Android từ con số 0 (repo hiện chỉ có README, PRD, brief, spec) rồi làm F-001: tạo, sửa, lưu trữ, khôi phục, xoá nền tảng với danh sách và màn chi tiết. Phần 0 đi trước vì mọi thứ phụ thuộc vào nó; F-001 được cắt theo lát dọc từ domain → database → giao diện.

## Hiện trạng repo và máy (đã kiểm tra 2026-12-05)

- Chưa có file Gradle, mã nguồn hay test nào. Mọi đường dẫn trong kế hoạch là **file mới**.
- Máy phát triển **chưa có JDK, Android SDK, Android Studio, Gradle** (`java -version` báo không có Java runtime; `ANDROID_HOME` trống; không có `~/Library/Android/sdk`). Task 0 xử lý việc này.
- `.gitignore` đã có sẵn mẫu Android (bỏ qua `build/`, `.gradle/`, `local.properties`, `*.jks`...).
- Các lệnh trong spec (`./gradlew ...`) chỉ tồn tại sau Task 1.

## Architecture Decisions

| Quyết định | Lý do |
|---|---|
| Phiên bản đã tra (bảng dưới), ghim trong `gradle/libs.versions.toml` | Spec yêu cầu tra thật, không đoán |
| **Room 3.0.3** (`androidx.room3`), driver `BundledSQLiteDriver` (`androidx.sqlite:sqlite-bundled`) | Người dùng chọn 2026-12-05: Room 3 hỗ trợ Kotlin Multiplatform, để ngỏ đường làm app iOS sau này; Room 2 chỉ còn vá lỗi. Room 3 bắt buộc có `SQLiteDriver`; bản bundled chạy giống nhau trên Android, iOS và JVM của test. Hệ quả: chỉ dùng KSP; DAO phải là `suspend` hoặc trả `Flow`; converter dùng `@ColumnTypeConverter`; không dùng LiveData/RxJava/SupportSQLite |
| Chưa tách module Multiplatform | YAGNI: iOS chưa nằm trong phạm vi. Hilt, `java.math.BigDecimal`, `java.text.Collator`, Robolectric đều chỉ có trên Android/JVM; khi làm iOS sẽ phải thay. Để chuyển dễ: `domain/` không import `android.*` |
| Giữ **Navigation Compose** như spec | Spec đã duyệt; một app 4 tab không cần đổi thư viện điều hướng |
| `PlatformUsageReader` có bản cài đặt `NoAssetsPlatformUsageReader` trả về `0` / `false` | Đúng với dữ liệu khi chưa có bảng tài sản (spec R4/R6); F-002 thay bằng truy vấn thật |
| Mọi test chạy bằng `./gradlew testDebugUnitTest` (Robolectric cho DAO và Compose) | Spec, Testing Strategy |

### Phiên bản đã tra

| Thành phần | Phiên bản | Nguồn |
|---|---|---|
| Android Gradle Plugin | 9.5.3 | developer.android.com — Android Gradle plugin API reference |
| Kotlin | **2.4.21** (Task 1: 2.5.0 làm Hilt 2.61 báo lỗi "Metadata version 2.5.0, maximum supported 2.4.0"; lên 2.5 khi Dagger hỗ trợ) | Maven Central `org.jetbrains.kotlin` |
| KSP | 2.3.15 | Maven Central `com.google.devtools.ksp` |
| Compose BOM | 2026.12.00 (cần `compileSdk` ≥ 37.1) | Google Maven `androidx.compose:compose-bom` |
| `compileSdk` / `targetSdk` | 37.2 / 37 (`platforms;android-37.2`) | sdkmanager |
| Gradle wrapper | 9.9.3 | services.gradle.org |
| `androidx.core:core-ktx` / `androidx.activity:activity-compose` | 1.19.1 / 1.13.0 | Google Maven |
| Room 3 (`androidx.room3:room3-runtime`, `room3-compiler` qua KSP, plugin `androidx.room3`) | 3.0.3 (2026-09-09) | developer.android.com/jetpack/androidx/releases/room3 |
| `androidx.sqlite:sqlite-bundled` | 2.7.1 (đúng bản Room 3.0.3 yêu cầu trong file `.module`) | Google Maven |
| Dagger / Hilt | 2.61 | Maven Central `com.google.dagger` |
| AndroidX Hilt (`hilt-lifecycle-viewmodel-compose`, nơi có `hiltViewModel()` từ 1.3) | 1.4.0 | Google Maven `androidx.hilt` |
| Robolectric | 4.18.1 | Maven Central `org.robolectric:robolectric` |
| `hilt-android-testing` (chỉ cho test, qua `kspTest`) | 2.61 (cùng Dagger) | Maven Central `com.google.dagger` |
| `androidx.sqlite:sqlite-bundled-jvm` (chỉ cho test) | 2.7.1 | Google Maven |
| JUnit / `androidx.test:core-ktx` | 4.13.2 / 1.7.0 | Maven Central, Google Maven |
| kotlinx-coroutines-test / Turbine | 1.11.0 / 1.2.1 | Maven Central |
| Kover / Spotless / ktlint | 0.9.11 / 8.12.0 / 1.8.0 | Gradle Plugin Portal, Maven Central |
| Navigation Compose / `lifecycle-runtime-compose` | 2.10.2 / 2.11.1 (2.12 còn alpha) | Google Maven |

## Dependency Graph

```
T0 Môi trường (người dùng)
 └─ T1 Khung Gradle + Activity rỗng
     └─ T2 Bộ công cụ test & định dạng
         ├─ T3 Theme thương hiệu ──┐
         │                         ├─ T4 Khung điều hướng 4 tab ─┐
         ├─ T5 Hạ tầng lõi (Clock, IdGenerator, NameNormalizer, MoneyText)
         │     └─ T6 Domain nền tảng + tạo nền tảng
         │           └─ T7 Database v1 + repository
         │                 └─ T8 Danh sách nền tảng (cần T4) ──┐
         │                       └─ T9 Form thêm nền tảng       │
         │                             └─ T10 Chi tiết + sửa    │
         │                                   └─ T11 Lưu trữ / khôi phục / xoá
         │                                         └─ T12 Khớp danh sách với bản mẫu
```

Song song được: **T3 ∥ T5** (sau T2, không chung file); **T4 ∥ T6/T7** (T4 cần T3; T6 cần T5).

## Task List

### Phase 0: Môi trường

#### Task 0: Cài môi trường phát triển (người dùng làm)

**Description:** Cài Android Studio (kèm JDK JetBrains Runtime và SDK Manager), SDK Platform bản mới nhất + Build-Tools, và Gradle để sinh wrapper lần đầu.

**Acceptance criteria:**
- [x] `java -version` chạy được (JDK 17 trở lên, ví dụ JBR đi kèm Android Studio, đặt qua `JAVA_HOME`).
- [x] `ANDROID_HOME` trỏ tới SDK (mặc định `~/Library/Android/sdk`) và có ít nhất một `platforms/android-*`.
- [x] `gradle --version` chạy được (ví dụ `brew install gradle`), chỉ dùng một lần để sinh wrapper.

**Verification:**
- [x] Ba lệnh trên in phiên bản, không báo lỗi.

**Kết quả (2026-12-05):** Xong. Cài qua Homebrew: OpenJDK 21.0.13.1 (`JAVA_HOME` trong `~/.zshrc`), Gradle 9.9.3, Android command-line tools; SDK tại `~/Library/Android/sdk` gồm `platforms;android-37.0`, `build-tools;37.0.0`, `platform-tools`. Chưa cài Android Studio và máy ảo (máy còn ~18 GB trống); kiểm tay trên thiết bị thật qua `adb` hoặc cài sau.

**Blocked by:** None — có thể bắt đầu ngay.

**Files likely touched:** không có (cấu hình máy; `local.properties` do Android Studio tạo, đã bị `.gitignore` bỏ qua).

**Estimated scope:** XS

### Phase 1: Nền móng (Phần 0 của spec)

#### Task 1: Khung Gradle build được với Activity rỗng

**Description:** Tạo project một module `:app`, namespace/applicationId `com.aha.wealth`, `minSdk 26`, `compileSdk`/`targetSdk` = SDK mới nhất đã cài. Tra và ghim các phiên bản còn thiếu trong bảng trên. Hilt được bật (`@HiltAndroidApp`, `@AndroidEntryPoint`). Manifest không khai báo quyền nào.

**Acceptance criteria:**
- [x] `./gradlew assembleDebug` thành công; app mở ra màn trắng trên máy ảo/thiết bị. *(Build xong; chưa mở trên máy vì chưa có thiết bị/máy ảo.)*
- [x] Mọi phiên bản nằm trong `gradle/libs.versions.toml`, không có số phiên bản viết thẳng trong `build.gradle.kts`.
- [x] Room 3 được cấu hình qua plugin `androidx.room3` với `room3 { schemaDirectory("$projectDir/schemas") }`, `exportSchema = true`. *(`exportSchema` nằm trên `@Database`, đặt ở Task 7.)*

**Verification:**
- [x] `./gradlew assembleDebug`
- [x] Manual: `./gradlew installDebug`, app mở không crash. *(Điện thoại thật Android 15, 2026-12-05.)*

**Kết quả (2026-12-05):** Build được. Ghi chú cho Task 2: manifest đã merge có 2 quyền do thư viện thêm vào, không phải quyền người dùng thấy: `com.aha.wealth.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (quyền chữ ký do `androidx.core` tự khai báo cho chính app) và `android.permission.DUMP` bảo vệ receiver của `profileinstaller`. AC "danh sách quyền rỗng" của Task 2 cần sửa thành "không có `uses-permission` nào ngoài quyền chữ ký của chính app". `allowBackup="false"` để dữ liệu chỉ rời máy qua file backup (NFR Privacy).

**Blocked by:** Task 0

**Files likely touched (mới):**
- `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `gradle/wrapper/*`, `gradlew`, `gradlew.bat`
- `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/aha/wealth/AhaApplication.kt`, `MainActivity.kt`

**Estimated scope:** M (phần lớn là file cấu hình sinh một lần)

#### Task 2: Bộ công cụ test, độ phủ và định dạng

**Description:** Thêm JUnit4, kotlinx-coroutines-test, Turbine, Robolectric, Compose UI Test (chạy trên Robolectric), Kover (ngưỡng 90% dòng / 80% nhánh cho `com.aha.wealth.domain..` và `com.aha.wealth.data..`), Spotless + ktlint. Test đầu tiên kiểm manifest đã merge không có quyền nào.

**Acceptance criteria:**
- [x] `NoPermissionsManifestTest` đọc manifest đã merge (qua `PackageManager` trên Robolectric) và khẳng định không có quyền nào ngoài quyền chữ ký `<package>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` do `androidx.core` tự khai báo (xem ghi chú Task 1); thêm thử `INTERNET` vào manifest thì test đỏ.
- [x] `./gradlew spotlessCheck` và `./gradlew koverVerifyDebug` chạy được.
- [x] `.editorconfig` cấu hình ktlint cho Compose (cho phép tên hàm `@Composable` viết hoa).
- [x] `SqliteDriverSmokeTest` mở `BundledSQLiteDriver().open(":memory:")`, chạy `SELECT 1` và ra kết quả 1 trong `testDebugUnitTest`.

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverVerifyDebug`

**Kết quả (2026-12-05):** Xong, 2/2 test xanh.
- Rủi ro driver đã xảy ra đúng như dự đoán: `sqlite-bundled` bản Android chỉ có `.so` cho điện thoại, test JVM báo `UnsatisfiedLinkError`. Khắc phục bằng `testImplementation` bản `sqlite-bundled-jvm` (có thư viện native cho macOS/Linux), không cần lùi về `AndroidSQLiteDriver`.
- Đã kiểm hai chiều: thêm `INTERNET` thì `NoPermissionsManifestTest` đỏ ở dòng assert; thêm khoảng trắng thừa thì `spotlessCheck` báo lỗi.
- `koverVerifyDebug` đang qua vì chưa có lớp nào trong `domain`/`data`; ngưỡng bắt đầu có tác dụng từ Task 6.

**Blocked by:** Task 1

**Files likely touched (mới):** `app/build.gradle.kts` (sửa), `gradle/libs.versions.toml` (sửa), `.editorconfig`, `app/src/test/java/com/aha/wealth/NoPermissionsManifestTest.kt`

**Estimated scope:** S

#### Task 3: Theme thương hiệu

**Description:** Theme Material 3 **sáng và tối** (người dùng chốt 2026-12-05), đổi theo cài đặt hệ thống, không dùng màu động. Màu theo vai trò lấy từ bộ token `docs/design/aha-design-tokens.md` (bản nháp v0.1; mọi giá trị nằm trong `Color.kt` để sửa một chỗ khi token được duyệt). Font Manrope variable (giấy phép SIL OFL) đóng gói trong `res/font/`, kèm file giấy phép trong `assets/licenses/`. Kiểu chữ cho số tiền bật `tnum`. Nền cửa sổ trước khi Compose vẽ cũng theo sáng/tối để không chớp trắng.

**Acceptance criteria:**
- [x] `AhaThemeTest` (Robolectric) đọc `MaterialTheme.colorScheme` bên trong `AhaTheme`: chế độ sáng có `primary #202C28`, `background #EAE7DC`, `tertiary #B89A70`; chế độ tối có `primary #A9B6A9`, `background #141C19`, `surface #202C28`.
- [x] `AhaTheme()` không truyền tham số đi theo hệ thống: chạy với cấu hình `night` thì ra bảng màu tối.
- [x] Typography dùng Manrope từ `res/font/` (không có font tải qua mạng — `GoogleFont` provider không được dùng); cỡ chữ đúng token (vd. `bodyLarge` 16sp/24sp).

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "*AhaThemeTest*"`

**Blocked by:** Task 2

**Kết quả (2026-12-05):** Xong, 6 test mới, toàn bộ 45 test xanh; `lintDebug` 0 lỗi.
- Font: `Manrope[wght].ttf` từ `github.com/google/fonts` (`ofl/manrope`, SHA-256 `3ae11c49…6ae6`), lưu thành `res/font/manrope_variable.ttf`; đã kiểm bảng ký tự có đủ chữ có dấu tiếng Việt và `₫`. Bốn độ đậm 400/500/600/700 lấy từ một file variable (`FontVariation`, cần API 26 — đúng `minSdk`).
- Material không có vai trò `accent`: `accent`/`onAccent` của token map vào `tertiary`/`onTertiary` (đúng mục 8 của token). Token không định nghĩa `secondary`; đặt `secondary` = `primary` và `secondaryContainer` = `primaryContainer` vì thanh điều hướng của Material 3 tô chỉ báo tab bằng `secondaryContainer`, còn token muốn chỉ báo tab dùng `primaryContainer`. `onError` không có trong token, dùng giá trị mặc định của Material 3.
- Chưa làm màu mở rộng (`gain`, `loss`, `warning`, `accentText`, `chart.*`) và `AhaDimens`: F-001 chưa dùng tới; thêm ở chức năng đầu tiên cần.
- `MoneyText` luôn bật `tnum` trên kiểu chữ được truyền vào; có sẵn `AmountHero` / `AmountLarge` / `AmountMedium`.
- Nền cửa sổ (`res/values*/themes.xml`) theo sáng/tối nên lúc mở app không chớp trắng ở chế độ tối.
- Bộ token đã commit ở `d4613f9` (`docs/design/aha-design-tokens.md`); khi token đổi chỉ cần sửa `Color.kt` / `Type.kt`.

**Files likely touched (mới):** `core/designsystem/Color.kt`, `core/designsystem/Type.kt`, `core/designsystem/Theme.kt`, `app/src/main/res/font/manrope_*.ttf`, `app/src/test/.../core/designsystem/AhaThemeTest.kt`

**Estimated scope:** S

#### Task 4: Khung điều hướng 4 tab

**Description:** Thanh điều hướng dưới với Tổng quan / Tài sản / Mục tiêu / Lịch sử. Tab Tài sản mở màn có mục chuyển "Tài sản | Nền tảng" (chưa có nội dung). Ba tab còn lại hiện "Sắp có". Mọi chuỗi trong `strings.xml`.

**Acceptance criteria:**
- [x] Mở app thấy đúng 4 tab với đúng nhãn; chạm từng tab chuyển màn.
- [x] Tab Tổng quan, Mục tiêu, Lịch sử hiện "Sắp có"; tab Tài sản hiện mục chuyển "Tài sản | Nền tảng".

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "*AhaNavigationTest*"` (Compose UI Test trên Robolectric)

**Blocked by:** Task 3

**Kết quả (2026-12-05):** Xong, 3 test mới (Compose UI Test trên Robolectric, API `junit4.v2`), toàn bộ 48 test xanh.
- Navigation Compose 2.10.2 với route dạng chuỗi; không dùng route kiểu an toàn vì cần thêm plugin `kotlinx.serialization` ngoài Tech Stack.
- Icon lấy từ `material-icons-core` (có trong Compose BOM): Tổng quan `Home`, Tài sản `List`, Mục tiêu `Star`, Lịch sử `DateRange`. Là icon tạm, đổi khi có thiết kế màn hình.
- Chuyển tab giữ trạng thái từng tab (`saveState`/`restoreState`); mục chọn "Tài sản | Nền tảng" nhớ qua xoay màn (`rememberSaveable`), mặc định "Tài sản".
- `MainActivity` bật `enableEdgeToEdge()`; `Scaffold` lo phần thụt lề cho thanh trạng thái và thanh điều hướng hệ thống. Tên app trong manifest chuyển sang `@string/app_name`.

**Files likely touched (mới):** `core/navigation/TopLevelDestination.kt`, `core/navigation/AhaNavHost.kt`, `presentation/AhaApp.kt`, `presentation/assets/AssetsTabScreen.kt`, `res/values/strings.xml`, test `presentation/AhaNavigationTest.kt`; sửa `MainActivity.kt`

**Estimated scope:** M

#### Task 5: Hạ tầng lõi — thời gian, ID, chuẩn hoá tên, hiển thị tiền

**Description:** `Clock` và `IdGenerator` (interface + bản hệ thống, cung cấp qua Hilt), `NameNormalizer` (`displayName`: cắt hai đầu, gộp khoảng trắng; `key`: NFC + `lowercase(Locale.ROOT)`), `MoneyText` hiển thị `BigDecimal` theo `vi-VN` (`1.234.567 ₫`).

**Acceptance criteria:**
- [x] `NameNormalizer`: `"  Ví   MoMo "` → hiển thị `"Ví MoMo"`; `key("VÍ MOMO") == key("ví momo")`; chuỗi tổ hợp dấu (NFD) và dựng sẵn (NFC) cho cùng `key`.
- [x] Bộ định dạng tiền: `0` → `"0 ₫"`, `1234567` → `"1.234.567 ₫"`, số âm có dấu trừ; VND làm tròn đến đồng.
- [x] `IdGenerator` hệ thống sinh UUID hợp lệ, hai lần gọi khác nhau.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "com.aha.wealth.core.*"`

**Blocked by:** Task 2

**Kết quả (2026-12-05):** Xong, 16 test mới, toàn bộ 18 test xanh.
- Định dạng tiền tách thành `MoneyFormatter.formatVnd` (thuần Kotlin, test được) và composable `MoneyText` gọi nó. Dấu phân cách hàng nghìn, dấu trừ và ký hiệu đặt cứng, không phụ thuộc dữ liệu locale của máy, để JVM và Android ra cùng kết quả.
- Giữa số và `₫` là khoảng trắng không ngắt dòng (U+00A0), để `₫` không bị đẩy xuống dòng riêng. Làm tròn `HALF_UP` (0,5 đồng lên 1); số âm làm tròn về 0 hiện `0 ₫`.
- `NameNormalizer` coi tab, xuống dòng và khoảng trắng không ngắt là khoảng trắng; `key` tự gọi `displayName` trước khi chuẩn hoá.
- ktlint tách `class X @Inject constructor()` thành nhiều dòng, trái với mẫu code của spec. Đã tắt rule `standard:annotation` (trong `.editorconfig` cho IDE và trong `editorConfigOverride` của Spotless, vì Spotless không đọc tuỳ chọn tắt rule từ `.editorconfig`).

**Files likely touched (mới):** `core/common/Clock.kt`, `core/common/IdGenerator.kt`, `core/common/NameNormalizer.kt`, `core/common/CoreModule.kt`, `core/designsystem/MoneyText.kt` (+ test cho từng file logic)

**Estimated scope:** M

### Checkpoint: Nền móng
- [x] `./gradlew spotlessCheck testDebugUnitTest koverVerifyDebug assembleDebug` xanh
- [x] App mở trên thiết bị: 4 tab, đúng màu và font, không quyền nào *(Điện thoại Android 15, 2026-12-05: font Manrope hiện đủ dấu, sáng/tối theo hệ thống, chỉ có quyền chữ ký nội bộ của AndroidX. Phát hiện ô nổi tab đang chọn ở chế độ tối trùng màu thanh tab `#2A3833`; session thiết kế đã sửa thành `#44564E` trong `aa91178`, kiểm lại trên máy thấy rõ.)*
- [x] Người dùng xem qua trước khi sang F-001 *(Người dùng cho làm tiếp Task 8, 2026-12-05.)*

### Phase 2: F-001

#### Task 6: Domain nền tảng và tạo nền tảng

**Description:** Mô hình `Platform`, `PlatformType` (7 loại), `PlatformStatus`, `PlatformInput`, `PlatformError`/`PlatformResult`, interface `PlatformRepository` (gồm `findByNameKey`, `insert`, `update`, `delete`, `observeAll`, `getById`), `PlatformValidation`, `CreatePlatformUseCase` như đoạn mẫu trong spec. Test dùng repository trong bộ nhớ.

**Acceptance criteria:**
- [x] Validation: tên 0 ký tự (sau chuẩn hoá) → lỗi trống; 1 và 50 → hợp lệ; 51 → lỗi độ dài; ghi chú 500 → hợp lệ, 501 → lỗi; ghi chú toàn khoảng trắng → lưu `null`.
- [x] R1: tên trùng bản đang hoạt động → `NameTaken`; R2: trùng bản đã lưu trữ → `NameTakenByArchived(id, name)`; không ghi gì vào repository khi lỗi.
- [x] Tạo thành công: `status = ACTIVE`, `createdAt = updatedAt = clock`, `id` từ `IdGenerator`.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.platform.*"`

**Blocked by:** Task 5

**Kết quả (2026-12-05):** Xong, 15 test mới, toàn bộ 33 test xanh; `koverVerifyDebug` giờ đã đo thật trên `domain`.
- "Ký tự" đếm theo code point sau khi chuẩn hoá NFC (`PlatformValidation.charCount`), không theo đơn vị UTF-16: chữ "ế" gõ dạng tổ hợp vẫn là 1 ký tự, emoji 💰 là 1. Bộ đếm `x/50`, `x/500` ở Task 9 dùng chung hàm này.
- Độ dài ghi chú tính sau khi cắt khoảng trắng hai đầu, khớp với giá trị thực sự được lưu.
- Lỗi tên được báo trước lỗi ghi chú (một lỗi mỗi lần bấm Lưu, theo mẫu code của spec).
- `Platform` không mang `nameKey`; khoá được tính từ `name` qua `NameNormalizer.key` khi tra cứu và khi lưu (Task 7).
- Kover loại trừ lớp do Hilt sinh (`*_Factory`, `*_MembersInjector`, `Hilt_*`, `*_HiltModules*`), vì `CreatePlatformUseCase_Factory` làm độ phủ dòng tụt xuống 89,2%. Lần đo này cũng lộ ra nhánh "tạo khi không có ghi chú" chưa có test, đã bổ sung.

**Files likely touched (mới):** `domain/platform/Platform.kt` (gồm type/status/input), `domain/platform/PlatformResult.kt`, `domain/platform/PlatformRepository.kt`, `domain/platform/PlatformValidation.kt`, `domain/platform/CreatePlatformUseCase.kt` (+ tests, `InMemoryPlatformRepository` trong `src/test`)

**Estimated scope:** M

#### Task 7: Database v1 và repository Room

**Description:** `PlatformEntity` (bảng `platform`, unique index trên `name_key`), `PlatformDao`, `AhaDatabase` version 1 (Room 3, `setDriver(BundledSQLiteDriver())`, dispatcher IO), `DatabaseModule`, `RoomPlatformRepository` + `PlatformDataModule` (bind vào `PlatformRepository`). Schema `1.json` được sinh và commit.

**Acceptance criteria:**
- [x] Chèn hai bản ghi cùng `name_key` → DAO ném lỗi ràng buộc (index thật sự chặn). Mọi hàm DAO là `suspend` hoặc trả `Flow`.
- [x] Test DAO chạy với `Room.inMemoryDatabaseBuilder` + `BundledSQLiteDriver` trên JVM (Robolectric nếu cần `Context`).
- [x] `observeAll` phát lại khi chèn/sửa/xoá (Turbine); ánh xạ entity ↔ domain giữ đúng mọi trường, kể cả `note = null`, `archivedAt`.
- [x] `app/schemas/com.aha.wealth.core.database.AhaDatabase/1.json` tồn tại.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "com.aha.wealth.data.platform.*"`
- [x] `ls app/schemas/com.aha.wealth.core.database.AhaDatabase/1.json`

**Blocked by:** Task 6

**Kết quả (2026-12-05):** Xong, 6 test mới, toàn bộ 39 test xanh; `domain` + `data` phủ 100% dòng và nhánh.
- Test DAO chạy bằng `Room.inMemoryDatabaseBuilder<AhaDatabase>()` bản không cần `Context` (có sẵn trong artifact Android của Room 3), không cần Robolectric.
- Trên Android, `androidx.sqlite.SQLiteException` chính là `android.database.SQLException`; trong test JVM lớp này là bản giả nên mất thông báo lỗi. Test ràng buộc bắt đúng kiểu `SQLiteException` và kiểm bản ghi thứ hai không được lưu (trước khi có index, test đỏ ở `fail()`).
- `nameKey` chỉ có ở `PlatformEntity`, tính từ `name` khi ghi (`PlatformEntityMapping.kt`); `update` đổi tên thì `name_key` đổi theo.
- Kiểu enum lưu bằng tên qua bộ chuyển đổi có sẵn của Room (`TEXT`), đúng spec. Không bật `fallbackToDestructiveMigration`: đổi schema mà thiếu migration thì app báo lỗi chứ không xoá dữ liệu.
- Kover loại thêm lớp Room sinh (`*_Impl`, `*_Impl$*`) và lớp có `@dagger.Module`. Dòng ghi chú trong `CreatePlatformUseCase` viết lại thành `input.note?.let { it.trim().ifEmpty { null } }`, vì `?.` sau `trim()` sinh một nhánh null không bao giờ chạy tới.

**Files likely touched (mới):** `data/platform/PlatformEntity.kt`, `data/platform/PlatformDao.kt`, `data/platform/RoomPlatformRepository.kt`, `data/platform/PlatformDataModule.kt`, `core/database/AhaDatabase.kt`, `core/database/DatabaseModule.kt` (+ test DAO/repository)

**Estimated scope:** M

#### Task 8: Danh sách nền tảng

**Description:** `ObservePlatformsUseCase` tách đang hoạt động / đã lưu trữ và sắp xếp (tổng giá trị giảm dần, rồi tên theo `Collator` tiếng Việt). `PlatformListViewModel` + `PlatformListScreen` trong mục "Nền tảng" của tab Tài sản: dòng gồm biểu tượng loại, tên, `MoneyText` tổng (0 ₫), "N tài sản"; nhóm "Đã lưu trữ (n)" thu gọn; trạng thái trống có nút "Thêm nền tảng"; nút nổi "+".

**Acceptance criteria:**
- [x] Sắp xếp: "An", "Ăn", "Ân", "Dung", "Đông" ra đúng thứ tự đó (test use case).
- [x] Màn trống hiện câu giới thiệu và nút "Thêm nền tảng"; có dữ liệu thì hiện dòng "Vietcombank · 0 ₫ · 0 tài sản".
- [x] Nhóm "Đã lưu trữ" chỉ hiện khi có ≥ 1 bản lưu trữ, mặc định thu gọn.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "*ObservePlatformsUseCaseTest*" --tests "*PlatformList*"`

**Kết quả (2026-12-05):** Xong, 14 test mới, toàn bộ 71 test xanh; lint 0 lỗi. Đã mở trên điện thoại thật: màn trống hiện đúng ở cả sáng và tối.
- Tổng giá trị và số tài sản lấy từ `PlatformUsageReader.observeHoldings()` (tên theo Architecture Decisions). Bản `NoAssetsPlatformUsageReader` phát map rỗng nên mọi dòng là "0 ₫ · 0 tài sản"; F-002 thay bằng truy vấn thật. Task 11 thêm `activeAssetCount` / `hasAnyAsset` vào cùng interface này.
- Sắp xếp so tổng giá trị bằng `compareTo` (`1000000` và `1000000.00` coi là bằng nhau, rồi xếp theo tên), tên theo `Collator` `vi-VN`. Sắp xếp chuỗi thường cho ra "An, Ba, …, Ánh, Ân, Ăn, Đông", test đã đỏ đúng chỗ này.
- Trạng thái mở/thu nhóm "Đã lưu trữ" nằm trong ViewModel (màn hình không giữ trạng thái, theo spec). Mỗi dòng gộp ngữ nghĩa (`mergeDescendants`) để TalkBack đọc "tên · số tài sản · số tiền" một lần.
- Nút nổi "+" chỉ hiện khi đã có nền tảng; lúc trống chỉ có nút "Thêm nền tảng". Cả hai gọi `onAddPlatform`, **hiện chưa làm gì** cho tới Task 9 (`AhaNavHost` truyền `{}`).
- Biểu tượng loại là icon tạm từ `material-icons-core` (ngân hàng: hộp tài khoản, chứng khoán: cờ lê, quỹ: trái tim, ví: giỏ hàng, tiền mặt: ổ khoá, vàng: ghim vị trí, khác: ba chấm). Đổi khi có thiết kế; bộ icon đầy đủ (`material-icons-extended`) nằm ngoài Tech Stack nên chưa thêm.
- Lint: tắt `PluralsCandidate` cho "N tài sản" (tiếng Việt không có số nhiều); "..." trong câu giới thiệu đổi thành "…".

**Blocked by:** Task 4, Task 7

**Files likely touched (mới):** `domain/platform/ObservePlatformsUseCase.kt`, `presentation/platform/list/PlatformListViewModel.kt`, `presentation/platform/list/PlatformListScreen.kt`, `presentation/platform/PlatformTypeIcon.kt`; sửa `presentation/assets/AssetsTabScreen.kt`, `strings.xml`

**Estimated scope:** M

#### Task 9: Form thêm nền tảng

**Description:** `PlatformFormViewModel` + `PlatformFormScreen` (chế độ thêm): Tên với bộ đếm `x/50`, Loại (mặc định Ngân hàng), Ghi chú với bộ đếm `x/500`; lỗi hiện dưới đúng trường khi bấm Lưu; hỏi "Bỏ thay đổi?" khi quay lại lúc có thay đổi. Lưu xong điều hướng sang route chi tiết (màn chi tiết đầy đủ ở Task 10; ở task này route chi tiết hiện tên nền tảng).

**Acceptance criteria:**
- [x] UI test: từ màn trống → "Thêm nền tảng" → nhập "Vietcombank" → Lưu → tới route chi tiết; quay lại thấy dòng trong danh sách.
- [x] Nhập "  vietcombank  " khi đã có "Vietcombank" → dưới ô Tên hiện "Đã có nền tảng tên này"; tên trống → "Nhập tên nền tảng".
- [x] Có thay đổi chưa lưu, bấm quay lại → hộp thoại "Bỏ thay đổi?" với Bỏ / Tiếp tục sửa.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "*PlatformForm*"` (và `*AddPlatformFlowTest*`)

**Kết quả (2026-12-05):** Xong, 21 test mới, toàn bộ 94 test xanh; lint 0 lỗi. Đã thử trên điện thoại: lưu khi tên trống, chọn loại, quay lại → "Bỏ thay đổi?" → Bỏ.
- **Lỗi thật tìm được trên điện thoại** (commit riêng `fix(core)`): `NameNormalizer` dùng `Regex("(?U)\\s+")`; regex của Android không nhận cờ `(?U)` nên app crash ngay khi bấm Lưu, trong khi JVM nhận cờ đó nên mọi test vẫn xanh. Đã thay bằng vòng lặp theo `Char.isWhitespace()`, thêm test cho khoảng trắng không ngắt, khoảng trắng Unicode và emoji. Bài học: mọi task có giao diện phải mở trên máy thật trước khi commit.
- Test luồng `AddPlatformFlowTest` chạy app thật (`MainActivity`) với Hilt thật trên Robolectric; database thay bằng Room trong bộ nhớ qua `@TestInstallIn` (`InMemoryDatabaseModule`). Thêm `hilt-android-testing` cho test.
- KSP 2.3.15 hỏng bộ nhớ đệm tăng dần của `kspDebugUnitTestKotlin` sau khi có `kspTest` ("Number of loaded files in snapshots differs", lặp lại sau mỗi lần sửa test). Đặt `ksp.incremental=false` trong `gradle.properties`; thử 3 lần sửa-rồi-chạy liên tiếp đều xanh. Bỏ dòng này khi KSP sửa lỗi.
- Route: `platform/new` (form) và `platform/{platformId}` (chi tiết). Lưu xong thay form bằng màn chi tiết (`popUpTo` form), nên quay lại là về danh sách. Màn chi tiết hiện chỉ có thanh tiêu đề với tên nền tảng; Task 10 làm đầy đủ. Thanh tab dưới ẩn trên hai màn toàn trang này.
- Lỗi và bộ đếm `x/50`, `x/500` nằm trên một dòng riêng ngay dưới ô (test kiểm vị trí thật), ô vẫn được đánh dấu lỗi cho TalkBack. Bộ đếm đếm ký tự đang gõ (NFC, chưa cắt khoảng trắng) và chuyển màu đỏ khi vượt giới hạn. Sửa một ô thì lỗi của ô đó biến mất.
- R2: dưới ô Tên hiện "Nền tảng «X» đang được lưu trữ"; **nút "Khôi phục" chưa có**, vì khôi phục là Task 11 (đã nằm trong AC của Task 11).
- Chọn loại dùng `DropdownMenu` trong `ExposedDropdownMenuBox`: trình biên dịch không nhận hàm `ExposedDropdownMenu` của Material3 1.5.0 dù có trong jar.
- Test giao diện của form đặt màn hình cỡ điện thoại (`w411dp-h891dp`); màn mặc định của Robolectric chỉ khoảng 320×470 px làm danh sách loại bị cắt.

**Blocked by:** Task 8

**Files likely touched (mới):** `presentation/platform/form/PlatformFormViewModel.kt`, `presentation/platform/form/PlatformFormScreen.kt`, `presentation/platform/form/PlatformErrorText.kt` (lỗi → chuỗi); sửa `core/navigation/AhaNavHost.kt`, `strings.xml`

**Estimated scope:** M

#### Task 10: Chi tiết và sửa nền tảng

**Description:** `PlatformDetailViewModel` + `PlatformDetailScreen`: tên, loại, ghi chú, vùng tổng giá trị ("0 ₫") và vùng tài sản ("Chưa có tài sản"), menu Sửa. `UpdatePlatformUseCase` (R3); form dùng lại ở chế độ sửa.

**Acceptance criteria:**
- [x] R3: sửa "Ví MoMo" thành "VÍ MOMO" (chính nó) lưu được; sửa thành tên của nền tảng khác → `NameTaken`; `updatedAt` đổi, `createdAt` giữ nguyên.
- [x] Màn chi tiết hiện đúng tên, loại, ghi chú; "0 ₫" và "Chưa có tài sản".
- [x] Sửa xong quay lại màn chi tiết với dữ liệu mới.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "*UpdatePlatformUseCaseTest*" --tests "*PlatformDetail*" --tests "*PlatformForm*"`

**Kết quả (2026-12-05):** Xong, 25 test mới, toàn bộ 119 test xanh; lint 0 lỗi; `koverVerifyDebug` đạt (con số 100% ghi lúc đầu là đọc nhầm báo cáo cũ, xem Task 11). Đã cài lên điện thoại, app mở không crash; chưa bấm thử màn chi tiết và sửa vì máy đang khoá và trên máy chưa có nền tảng nào (không lưu dữ liệu thử khi chưa có chức năng xoá). Kiểm tay đầy đủ để ở checkpoint F-001.
- Route mới `platform/{platformId}/edit`. Chạm một dòng ở danh sách (cả nhóm đã lưu trữ) mở chi tiết; menu ⋮ → "Sửa" mở form; lưu hoặc bỏ thì quay về chi tiết, màn chi tiết tự cập nhật vì nó theo dõi bản ghi (`observeById`), không cần truyền kết quả về.
- Form dùng chung cho thêm và sửa: có `platformId` trong route là chế độ sửa (tiêu đề "Sửa nền tảng", điền sẵn giá trị đã lưu, "có thay đổi" so với giá trị đã lưu). Nền tảng không còn tồn tại khi mở form hoặc khi lưu (lỗi `NotFound`) thì form tự đóng.
- R3 so trùng tên bỏ qua chính nền tảng đang sửa; trùng với bản đã lưu trữ vẫn báo kèm tên bản đó như khi thêm (dùng chung `asNameConflict()`).
- `AhaTopAppBar` (`core/designsystem`) là thanh tiêu đề có nút quay lại, dùng chung cho form và chi tiết.
- Số tiền định dạng `0 ₫` dùng khoảng trắng không ngắt (U+00A0) giữa số và `₫`; test phải viết `"0\u00A0₫"`.
- Test luồng `EditPlatformFlowTest`: tạo sẵn "Ví MoMo" → mở từ danh sách → kiểm chi tiết → Sửa thành "VÍ MOMO" → quay lại chi tiết với tên mới. Đã thử gỡ điều hướng "Sửa" thì test đỏ.

**Blocked by:** Task 9

**Files likely touched:** mới `domain/platform/UpdatePlatformUseCase.kt`, `presentation/platform/detail/PlatformDetailViewModel.kt`, `presentation/platform/detail/PlatformDetailScreen.kt`; sửa `presentation/platform/form/PlatformFormViewModel.kt`, `core/navigation/AhaNavHost.kt`

**Estimated scope:** M

#### Task 11: Lưu trữ, khôi phục, xoá

**Description:** `PlatformUsageReader` + `NoAssetsPlatformUsageReader`; `ArchivePlatformUseCase` (R4), `RestorePlatformUseCase` (R5), `DeletePlatformUseCase` (R6). Menu chi tiết: Lưu trữ / Khôi phục / Xoá (Xoá chỉ hiện khi `hasAnyAsset = false`) với hộp thoại xác nhận; dải "Đã lưu trữ". Form: lỗi R2 kèm nút "Khôi phục" → khôi phục và mở chi tiết của bản đó.

**Acceptance criteria:**
- [x] R4: `activeAssetCount = 3` → lỗi mang N = 3, không đổi trạng thái; `= 0` → `ARCHIVED`, `archivedAt = clock`. R5: khôi phục → `ACTIVE`, `archivedAt = null`. R6: `hasAnyAsset = true` → xoá bị từ chối; `false` → bản ghi biến mất (test domain với `PlatformUsageReader` giả ở ranh giới).
- [x] UI test: lưu trữ → biến khỏi danh sách chính, hiện trong "Đã lưu trữ (1)"; khôi phục → trở lại; xoá → về danh sách, không còn dòng đó.
- [x] UI test: thêm tên trùng một bản đã lưu trữ → thông báo kèm "Khôi phục" → chạm → mở chi tiết của bản đó, trạng thái đang hoạt động.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "*Archive*" --tests "*Restore*" --tests "*DeletePlatform*" --tests "*PlatformDetail*" --tests "*PlatformForm*"`

**Kết quả (2026-12-05):** Xong, 37 test mới, toàn bộ 156 test xanh; lint 0 lỗi; `domain` phủ 100% dòng và nhánh, `data` thiếu đúng 1 dòng nằm trong code Hilt tự sinh (`NoAssetsPlatformUsageReader_Factory`). Đã cài lên điện thoại, app mở không crash; chưa bấm thử vì máy đang khoá. Kiểm tay để ở checkpoint F-001.
- `PlatformUsageReader` thêm `activeAssetCount(id)` và `hasAnyAsset(id)` đúng như spec; `NoAssetsPlatformUsageReader` trả `0` / `false`. Test dùng chung `FakePlatformUsageReader` (đặt số tài sản đang theo dõi và tập nền tảng đã từng có tài sản).
- Ba use case trả cùng một kiểu `PlatformActionResult` (`Done`, `NotFound`, `ActiveAssetsRemain(n)`, `HasAssetHistory`). Lưu trữ và khôi phục cũng đặt `updatedAt` = đồng hồ (spec không nói, chọn vì đây là một lần đổi bản ghi). Lưu trữ lại bản đã lưu trữ hoặc khôi phục bản đang hoạt động không ghi gì, giữ `archivedAt` cũ. Xoá cũng bị chặn khi còn tài sản đang theo dõi (có tài sản thì đương nhiên đã "từng có").
- Màn chi tiết lấy thêm số tài sản đang theo dõi và cờ "được xoá" (`PlatformDetail`), nên chọn Lưu trữ khi còn tài sản sẽ báo "Còn N tài sản…" ngay thay vì hỏi xác nhận; use case vẫn kiểm lại lúc lưu. Xoá xong màn tự đóng về danh sách.
- R2 trong form: nút "Khôi phục" nằm ngay dưới lỗi của ô Tên. Chạm → khôi phục bản đó và mở chi tiết của nó, thay chỗ form (cả khi đang thêm lẫn đang sửa). Nếu bản đó đã bị xoá trong lúc ấy thì lỗi biến mất để lưu lại được.
- Test luồng `PlatformLifecycleFlowTest`: lưu trữ → "Đã lưu trữ (1)" → khôi phục → xoá → danh sách trống; và thêm tên trùng bản đã lưu trữ → "Khôi phục" → mở chi tiết, trạng thái đang hoạt động. Đã thử gỡ điều hướng sau khi khôi phục và gỡ việc đóng màn sau khi xoá thì cả hai test đỏ.
- **Sửa số liệu Task 10:** con số "phủ 100%" ghi ở Task 10 đọc từ `reportDebug.xml` cũ (`koverVerifyDebug` không tạo lại file này). Thực tế thiếu 1 nhánh: đổi sang một tên chưa ai dùng; đã thêm test ở task này. Từ giờ đọc độ phủ sau khi chạy `koverXmlReportDebug`.

**Blocked by:** Task 10

**Files likely touched:** mới `domain/platform/PlatformUsageReader.kt` (+ `NoAssetsPlatformUsageReader` trong `data/platform/`), `domain/platform/ArchivePlatformUseCase.kt`, `RestorePlatformUseCase.kt`, `DeletePlatformUseCase.kt`; sửa `presentation/platform/detail/*`, `presentation/platform/form/PlatformFormViewModel.kt`, `data/platform/PlatformDataModule.kt`

**Estimated scope:** M (ba use case nhỏ cùng khuôn; nếu quá một phiên thì tách UI ra task riêng)

#### Task 12: Khớp danh sách nền tảng với bản mẫu giao diện

**Description:** Bản mẫu (`docs/design/prototype/AssetList.dc.html`, chế độ xem "Tài khoản") ra sau khi plan được duyệt và lệch với S1 ở vài chỗ. Người dùng chốt (2026-12-05): giữ tên **"Nền tảng"**, không dùng "Tài khoản" như bản mẫu. Task này sửa spec S1 trước, rồi sửa giao diện cho khớp:
- Bỏ nút nổi "+" ở mục Nền tảng. Thêm nút viền nét đứt **"+ Thêm nền tảng"** ngay dưới nhóm đang hoạt động, trước nhóm "Đã lưu trữ". Nút nổi của tab Tài sản để dành cho "Thêm tài sản" ở F-002, như bản mẫu.
- Thêm dòng giới thiệu trên danh sách: "Nơi bạn đang giữ tài sản. Aha không lưu tên đăng nhập hay mật khẩu của các nền tảng này."
- Đặt các dòng đang hoạt động trong một khung bo góc (`surface`, `AhaRadius`), có đường kẻ ngăn giữa các dòng (`outlineVariant`). Nhóm "Đã lưu trữ" dùng cùng kiểu khung.
- Giữ biểu tượng loại ở đầu dòng (bản mẫu dùng chữ cái đầu vì không có trường loại; spec có).
- Mục "Tài sản" của tab Tài sản đang trắng: hiện "Sắp có" như các tab chưa làm, cho tới F-002.
- Sửa hai điểm từ lần kiểm tay: dải "Đã lưu trữ" ở màn chi tiết sát dòng loại bên dưới; nút "Khôi phục" trong form nhạt, trông như chữ thường (đổi sang kiểu nút có viền hoặc tonal).
- Ghi vào `docs/design/prototype/README.md`, mục "Lệch nhau đã biết": app gọi là "Nền tảng" và đầu dòng là biểu tượng loại.

Hai thứ của bản mẫu cần dữ liệu tài sản nên để F-002: dòng phụ "N tài sản · các nhóm tài sản" và tỷ lệ % trên tổng tài sản ở bên phải.

**Acceptance criteria:**
- [x] Có nền tảng: không còn nút nổi "+"; chạm "+ Thêm nền tảng" dưới danh sách thì mở form thêm. Nút nằm giữa nhóm đang hoạt động và nhóm "Đã lưu trữ" (test kiểm vị trí thật).
- [x] Có nền tảng: hiện dòng giới thiệu. Màn trống giữ nguyên câu và nút như spec.
- [x] Mục "Tài sản" hiện "Sắp có".
- [x] Màn chi tiết của bản đã lưu trữ: dải "Đã lưu trữ" cách dòng loại ít nhất `AhaSpace.md`. Nút "Khôi phục" trong form là nút có viền hoặc tonal, không phải nút chữ.
- [x] Spec S1 và README bản mẫu đã sửa như trên.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "*PlatformList*" --tests "*AssetsTab*" --tests "*PlatformDetailScreen*" --tests "*PlatformFormScreen*" --tests "*FlowTest"`
- [x] Mở trên máy thật ở cả sáng và tối, so với bản mẫu (bản mẫu là HTML, cần nhìn bằng mắt).

**Kết quả (2026-12-05):** Xong, 3 test mới, toàn bộ 159 test xanh; lint 0 lỗi; độ phủ không đổi (`domain` 100%, `data` thiếu 1 dòng trong code Hilt tự sinh). Đã xem trên điện thoại ở cả tối và sáng với hai nền tảng thử (một bản lưu trữ), rồi xoá hết.
- Nút "Thêm nền tảng" vẽ viền nét đứt bằng `drawBehind` (`DashedAddButton`), cùng file với `GroupedRow` là khung bo góc cho từng dòng: dòng đầu bo trên, dòng cuối bo dưới, giữa các dòng có đường kẻ `outlineVariant`. Nhóm "Đã lưu trữ" dùng cùng khung.
- Dải "Đã lưu trữ" giờ là một khối ngữ nghĩa (TalkBack đọc một lần); khoảng cách tới dòng loại là `AhaSpace.lg`. Test đo từ khung của dải: lúc đầu test đo từ chữ bên trong nên xanh sai, đã sửa để đỏ trước (10,3dp < 12dp).
- Nút "Khôi phục" trong form đổi sang `OutlinedButton`. Test không phân biệt được kiểu nút; tiêu chí này kiểm bằng mắt trên máy.
- `AhaNavigationTest` chạy không có Hilt nên không bấm sang mục Nền tảng được; việc "Sắp có" biến mất khi chuyển sang Nền tảng được kiểm trong `AddPlatformFlowTest`.

**Blocked by:** Task 11

**Files likely touched:** sửa `docs/specs/f-001-platform-management/spec.md` (S1), `docs/design/prototype/README.md`, `presentation/platform/list/PlatformListScreen.kt`, `presentation/platform/list/PlatformRow.kt`, `presentation/assets/AssetsTabScreen.kt`, `presentation/platform/detail/PlatformDetailScreen.kt`, `presentation/platform/form/PlatformFormScreen.kt`, `strings.xml`; test: `PlatformListScreenTest`, `PlatformDetailScreenTest`, `PlatformFormScreenTest`, các test luồng đang bấm nút nổi "Thêm nền tảng" (`PlatformLifecycleFlowTest`)

**Estimated scope:** M (nhiều file nhưng mỗi chỗ sửa nhỏ, không đụng domain hay data)

### Checkpoint: F-001 hoàn tất
- [x] `./gradlew spotlessCheck testDebugUnitTest koverVerifyDebug lintDebug assembleDebug` xanh
  - Chạy trên mã của `c6f823c` (sau đó chỉ đổi tài liệu): 159 test, 0 lỗi, 0 bỏ qua; lint 0 lỗi, 4 cảnh báo (bản Kotlin Compose plugin mới hơn bị Hilt chặn, gợi ý số nhiều không áp dụng cho tiếng Việt, `allowBackup` đã cũ, chưa có icon app); `domain` phủ 100% dòng và nhánh, `data` thiếu 1 dòng trong code Hilt tự sinh.
- [x] Mọi tiêu chí trong mục Success Criteria của spec đã đánh dấu (bảng đối chiếu dưới)
  - 2026-12-05: 16/16 đã đánh dấu trong spec, trong đó tiêu chí đầu có miễn trừ: app chưa chạy trên Android 8.0 (API 26) và bản mới nhất (API 37), chỉ chạy trên máy thật Android 15 (API 35). Người dùng chấp nhận bỏ qua ở F-001; kiểm khi có máy ảo. Tiêu chí về quyền được viết lại cho đúng thực tế (quyền chữ ký của chính app do `androidx.core` thêm, như đã ghi ở Task 1).
  - Bằng chứng từng tiêu chí:

    | Tiêu chí | Bằng chứng |
    |---|---|
    | Build; chạy trên API 26 và mới nhất | `assembleDebug` xanh; chạy được trên máy thật API 35. API 26 và 37 chưa kiểm, người dùng chấp nhận bỏ qua |
    | 4 tab, 3 tab "Sắp có" | `AhaNavigationTest`; xem trên máy |
    | Theme sáng/tối theo token, Manrope đóng gói | `AhaThemeTest`, các test so với file token (màu, chữ, khoảng cách, bo góc); `res/font/manrope_variable.ttf` + `assets/licenses/manrope-OFL.txt`; xem trên máy ở cả hai chế độ |
    | Không xin quyền nào, không `INTERNET` | `NoPermissionsManifestTest`; `aapt2 dump permissions` trên APK chỉ ra quyền chữ ký của chính app |
    | `1.json` có và được commit | `git ls-files app/schemas` |
    | `spotlessCheck testDebugUnitTest koverVerifyDebug` xanh | Cổng ở trên |
    | Thêm "Vietcombank" → S3 → dòng "· 0 ₫ · 0 tài sản" | `AddPlatformFlowTest`, `PlatformListScreenTest.platformRow_showsNameTotalAndAssetCountTogether`; trên máy làm với tên khác |
    | Chặn "  vietcombank  " và "VÍ MOMO" | `CreatePlatformUseCaseTest.nameTakenByActivePlatform_*`, `NameNormalizerTest.key_ignoresCaseIncludingVietnameseDiacritics`, `PlatformFormViewModelTest.nameOfAnActivePlatformIsReportedAsTaken`, `PlatformFormScreenTest.takenNameErrorSitsUnderTheNameField` |
    | Biên 50/51 và 500/501 | `PlatformValidationTest` (fifty/fiftyOne/fiveHundred/fiveHundredOne) |
    | Sửa trùng chính mình | `UpdatePlatformUseCaseTest.renamingToItsOwnNameInAnotherCase*`, `EditPlatformFlowTest`; trên máy |
    | Lưu trữ / khôi phục / "Đã lưu trữ (1)" | `PlatformLifecycleFlowTest`; trên máy |
    | Trùng bản lưu trữ → "Khôi phục" → mở S3 | `PlatformLifecycleFlowTest.addingTheNameOfAnArchivedPlatform*`; trên máy |
    | Lưu trữ bị chặn khi còn N tài sản | `ArchivePlatformUseCaseTest.trackedAssetsBlockArchiving*`, `PlatformDetailViewModelTest.trackedAssetsShowTheBlockInsteadOfAsking`, `PlatformDetailScreenTest.blockedArchiveSaysHowManyAssetsAreStillTracked` |
    | Xoá chỉ khi chưa từng có tài sản; xoá xong biến mất | `DeletePlatformUseCaseTest`, `PlatformDetailScreenTest.deleteIsOfferedOnlyWhenAllowed`, `PlatformLifecycleFlowTest`; trên máy |
    | Sắp xếp tên tiếng Việt | `ObservePlatformsUseCaseTest.activePlatformsAreSortedByVietnameseAlphabet`; trên máy với 2 tên |
    | "Bỏ thay đổi?" ở S2 | `PlatformFormViewModelTest.leavingWithChangesAsksFirst*`, `PlatformFormScreenTest.discardDialogOffersDiscardAndKeepEditing`; trên máy (Task 9) |
- [x] Kiểm tay trên thiết bị thật: thêm, sửa, lưu trữ, khôi phục, xoá
  - 2026-12-05, bản `f0dd438`, chế độ tối: thêm "Tét Aha" (Ví điện tử, có ghi chú) → mở chi tiết; sửa thành "Tét Aha 2" → quay lại chi tiết với tên mới; lưu trữ (hỏi xác nhận, hiện dải "Đã lưu trữ", danh sách còn "Đã lưu trữ (1)"); thêm "tét aha 2" → lỗi R2 kèm "Khôi phục" → mở đúng bản cũ; lưu trữ rồi khôi phục bằng menu; xoá (Huỷ được, xác nhận thì về danh sách trống). Không crash, log không có tên hay ghi chú. Đã xoá dữ liệu thử.
  - Chưa kiểm trên máy: báo chặn khi còn tài sản (F-001 chưa có tài sản). Chế độ sáng và thứ tự tên (2 nền tảng: "Ngân hàng A" trước "Ví") đã xem ở Task 12; thứ tự với nhiều tên có dấu ("An", "Ăn", "Ân", "Đông") mới kiểm bằng test.
  - Góp ý giao diện, chưa sửa: dải "Đã lưu trữ" sát dòng loại bên dưới; nút "Khôi phục" trong form nhạt, trông như chữ thường.
- [x] Người dùng duyệt trước khi bắt đầu F-002
  - 2026-12-05: người dùng duyệt F-001.

## Đối chiếu tiêu chí của spec → task

| Tiêu chí (spec, Success Criteria) | Task |
|---|---|
| Phần 0: build thành công, mở được trên API 26 và mới nhất | T1 |
| Phần 0: 4 tab, 3 tab "Sắp có" | T4 |
| Phần 0: 4 màu thương hiệu, Manrope đóng gói | T3 |
| Phần 0: không có quyền nào, đặc biệt `INTERNET` | T2 |
| Phần 0: `1.json` tồn tại và được commit | T7 |
| Phần 0: `spotlessCheck testDebugUnitTest koverVerifyDebug` xanh | T2, các checkpoint |
| Thêm "Vietcombank" → S3; danh sách hiện "Vietcombank · 0 ₫ · 0 tài sản" | T8, T9 |
| Chặn "  vietcombank  " và "VÍ MOMO" trùng | T5, T6, T9 |
| Biên 50/51 ký tự tên, 500/501 ký tự ghi chú | T6 |
| Sửa trùng chính mình lưu được | T10 |
| Lưu trữ / khôi phục / nhóm "Đã lưu trữ (1)" | T8, T11 |
| Trùng tên bản đã lưu trữ → "Khôi phục" | T6, T11 |
| Lưu trữ bị chặn khi `activeAssetCount > 0` | T11 |
| Xoá chỉ hiện khi `hasAnyAsset = false` | T11 |
| Sắp xếp tên tiếng Việt đúng thứ tự | T8 |
| "Bỏ thay đổi?" ở S2 | T9 |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Máy chưa có JDK/SDK/Android Studio | High | Task 0 trước mọi việc; không task nào bắt đầu khi ba lệnh kiểm tra chưa chạy được |
| AGP 9 thay đổi lớn (Kotlin tích hợp sẵn, DSL mới); nhiều hướng dẫn trên mạng còn theo AGP 8 | Med | Task 1 làm theo tài liệu chính thức của AGP 9.5; build xanh mới sang Task 2 |
| Robolectric 4.18.1 có thể chưa hỗ trợ SDK mới nhất dùng cho `targetSdk` | Med | Ghim `@Config(sdk = [...])` / `robolectric.properties` về SDK cao nhất Robolectric hỗ trợ; phát hiện ngay ở Task 2 |
| `Collator` tiếng Việt trên JVM khác thiết bị | Low | Test sắp xếp chạy trên Robolectric; kiểm tay lại ở checkpoint F-001 |
| Room 3 mới, ít ví dụ; driver bundled có thể chưa nạp được thư viện native trong test JVM/Robolectric | Med | Task 2 thêm một test mở kết nối `BundledSQLiteDriver().open(":memory:")` trong `testDebugUnitTest`, để biết sớm, không đợi Task 7; nếu driver bundled không chạy trên JVM thì test dùng `AndroidSQLiteDriver` qua Robolectric, app vẫn dùng bundled |
| Hiệu chỉnh `PlatformUsageReader` ở F-002 làm vỡ R4/R6 | Low | Test domain của T11 đã phủ cả nhánh có tài sản qua bản giả ở ranh giới; F-002 chỉ đổi bản cài đặt |

## Open Questions

Không còn cho F-001. Đã chốt Room 3.0.3 (2026-12-05); tên gọi "Nền tảng" thay cho "Tài khoản" của bản mẫu (2026-12-05).

**Ghi lại cho plan F-002** (từ bản mẫu giao diện, không thuộc F-001):
- Form thêm tài sản có nút "+ Tài khoản mới" (đổi thành "+ Nền tảng mới") để tạo nền tảng ngay trong form: form nền tảng cần mở được từ đó và trả về nền tảng vừa tạo.
- Dòng nền tảng thêm "N tài sản · các nhóm tài sản" và tỷ lệ % trên tổng tài sản (`AssetList.dc.html`).
- Nút nổi của tab Tài sản là "Thêm tài sản"; mục "Tài sản" thay "Sắp có" bằng màn trống "Chưa có tài sản nào" (`AssetListEmpty`).
- Tìm và lọc tài sản theo nền tảng (F-015), phân bổ theo nền tảng ở Tổng quan (F-007).
