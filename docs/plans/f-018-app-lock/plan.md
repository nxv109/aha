# Implementation Plan: F-018 — Khoá app

**Trạng thái:** Đã duyệt 2026-12-07 (bản tóm tắt; chọn theo đề xuất ở các Open Questions).

Spec: [`docs/specs/f-018-app-lock/spec.md`](../../specs/f-018-app-lock/spec.md) (rev 1, đã duyệt 2026-12-06) · Spec liên quan: [`f-019`](../../specs/f-019-settings/spec.md) (màn Cài đặt, R7 hỏi quyền thông báo), [`f-017`](../../specs/f-017-backup-restore/spec.md) (dùng cờ L6 và `DeviceSettingsStore`) · Plan sau: [`f-017`](../f-017-backup-restore/plan.md)

## Overview

Mở app phải qua PIN 6 số, tuỳ chọn vân tay. App tự khoá khi chạy nền từ 1 phút (đổi được), che màn đa nhiệm và chặn chụp màn hình ở bản release. Gồm ba màn: **L1** đặt PIN lần đầu, **L2** màn khoá, **L3** đổi PIN (từ Cài đặt), cùng logic tự khoá, `FLAG_SECURE`, lưu PIN.

Không đổi database. Trạng thái khoá là riêng máy, lưu ở `SharedPreferences` `aha_device` qua `DeviceSettingsStore`, không đi theo file backup.

Thứ tự làm:
1. Thư viện và nền (T1), phép tính PIN (T2), bàn phím (T3): song song.
2. Đặt PIN lần đầu (T4), rồi cổng khoá bọc app (T5).
3. Mở khoá bằng PIN và khoá tạm (T6), rồi tự khoá (T7), đổi PIN (T11).
4. Vân tay (T9, T10) và hai hàng trong Cài đặt (T12).
5. Nghiệm thu và kiểm trên máy (T13).

## Hiện trạng repo (đã kiểm 2026-12-07 trên nhánh `feat/f-014-reports`, base `main` d89925c)

- `MainActivity.kt` (21 dòng): `ComponentActivity`, `enableEdgeToEdge()`, `setContent { AhaTheme { AhaApp() } }`. Chưa có khoá, `FLAG_SECURE`, lifecycle observer. `AhaApplication.kt` chỉ có `@HiltAndroidApp`.
- `presentation/AhaApp.kt`: `AhaScaffold` + `NavigationBar`; `NavHost` ở `core/navigation/AhaNavHost.kt:35`, `startDestination = OVERVIEW`.
- **Màn Cài đặt đã có:** `presentation/settings/SettingsScreen.kt` (mục Hiển thị, Dữ liệu, Giới thiệu; comment dòng 68 ghi mỗi chức năng sau tự thêm hàng), `SettingsRows.kt` (`NavRow`, `SwitchRow`, `InfoRow`, `GroupedRow`, `Section`), `SettingsViewModel.kt`; route `SettingsRoutes.SETTINGS = "settings"` ở `core/navigation/SettingsNavigation.kt`, đăng ký ở `AhaNavHost.kt:161`. Nên L3 và hai hàng của F-018 thêm thẳng vào màn này, không cần lối vào tạm.
- `Clock` (`core/common/Clock.kt`, `nowMillis()`) và `CoreModule.kt` có sẵn. **Chưa có** `MonotonicClock`.
- Không có `SharedPreferences` hay DataStore nào; `app_setting` là bảng trong DB (không dùng cho khoá, vì sẽ đi theo backup).
- `libs.versions.toml` chưa có `androidx.biometric` / `androidx.fragment`. `app/build.gradle.kts` chỉ khai báo build type `release`, chưa bật `buildConfig`.
- `NoPermissionsManifestTest.kt` khẳng định danh sách quyền đã gộp **rỗng** (trừ `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`); thêm `androidx.biometric` là đỏ.
- **25** chỗ `createAndroidComposeRule<MainActivity>()` trong `app/src/test` (đếm bằng `grep -rn "createAndroidComposeRule<MainActivity>" app/src/test | wc -l`; 25 file trong `presentation/**`). Mọi lần mở `MainActivity` trong test sẽ gặp màn khoá khi có cổng.
- Test dùng Robolectric: `@HiltAndroidTest`, `@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")`; `InMemoryDatabaseModule` (`@TestInstallIn`) thay `DatabaseModule`. Mẫu test màn: `SettingsScreenTest.kt` (`createComposeRule()` + `AhaTheme`).
- Kover chỉ tính `com.aha.wealth.domain` và `com.aha.wealth.data` (≥ 90% dòng, ≥ 80% nhánh). `core/security/` và `presentation/lock/` **không** tính Kover, nên luật khoá phải nằm ở `domain/lock/` để được đo.
- Chuỗi giao diện ở `app/src/main/res/values/strings.xml` (tiếng Việt, một locale).

## Architecture Decisions

- **`AppLockManager` trong `domain/lock/`** giữ `AppLockState` (`NeedsSetup` / `Locked` / `Unlocked`), nhận `DeviceSettings` (interface trong domain; bản thật là `DeviceSettingsStore` ở `core/security/`), `MonotonicClock`, `Clock`. Domain không import `android.*`.
- **Cổng khoá thay hẳn cây giao diện (L7):** `AppLockGate` chọn giữa `SetPinScreen` / `UnlockScreen` / `AhaApp` và bọc `AhaApp` trong `SaveableStateHolder` để nav và sheet đang mở sống qua lúc khoá.
- **Đường qua cho test, không có đường tắt ở main:** `AppLockManager` lấy trạng thái ban đầu qua một provider; một module `@TestInstallIn` trong `src/test` mặc định cho "đã mở khoá", test của chính F-018 đổi nó. 25 luồng cũ không phải sửa. Không có cờ nào ở `src/main` cho phép bỏ qua khoá, kể cả debug (Boundaries).
- **`FLAG_SECURE` theo resource bool theo build type** (`src/debug/res/values/` = false, `src/main/res/values/` = true), không bật `buildConfig`.
- **Hộp thoại và trình chọn của chính app đi qua `ExternalFlowGuard` (L6)** (bật trước khi mở, tắt khi có kết quả). F-017 và F-019 dùng lại.
- **Băm PIN ngoài luồng giao diện** (`@DefaultDispatcher`); PBKDF2 100.000 vòng, đo lại trên máy ở T13 (mục tiêu ≤ 300 ms trên máy tầm trung; đổi số vòng là việc "Ask first").
- **Mỗi file code dưới 200 dòng.**

## Dependencies

| Wave | Task | Blocked by | Parallel with |
|------|------|------------|---------------|
| 0 | T1 Thư viện, `FragmentActivity`, test manifest theo danh sách cho phép | - | T2, T3 |
| 0 | T2 Lưu và băm PIN, luật khoá tạm | - | T1, T3 |
| 0 | T3 Bàn phím số và sáu chấm | - | T1, T2 |
| 1 | T4 L1: đặt PIN lần đầu | T2, T3 | T8 |
| 1 | T8 `FLAG_SECURE` theo build type | T1 (chung `MainActivity.kt`) | T4 |
| 2 | T5 `AppLockGate` + `AppLockManager`, đường qua cho test | T4 | - |
| 3 | T6 L2: mở khoá bằng PIN, khoá tạm | T5 | - |
| 4 | T7 Tự khoá (L5), cờ trình chọn (L6), giữ trạng thái (L7) | T6 | T11 |
| 4 | T11 L3: đổi PIN + hàng "Đổi mã PIN" | T6 | T7 |
| 5 | T9 L9: mở khoá bằng vân tay | T7 | - |
| 6 | T10 Hỏi bật vân tay sau khi đặt PIN | T9 | T12 |
| 6 | T12 Hàng "Mở bằng vân tay", "Tự khoá sau" trong Cài đặt | T7, T9, T11 | T10 |
| 7 | T13 Nghiệm thu và kiểm trên máy | all | - |

Critical path: T2 → T4 → T5 → T6 → T7 → T9 → T10 → T13

T9 chờ T7 vì hộp vân tay là "màn hệ thống của chính app", phải dùng `ExternalFlowGuard` (L6) của T7. T7 và T11 cùng sửa `AppLockManager` / `SettingsNavigation.kt` ở chỗ khác nhau; làm tuần tự nếu hai người cùng làm.

## Task List

### Phase 1: Nền

#### Task 1: Thư viện, `FragmentActivity`, test manifest theo danh sách cho phép

**Description:** Prefactor làm trước để các task sau không vấp.
- Thêm `androidx.biometric:biometric` (bản ổn định mới nhất lúc làm; ghi số phiên bản vào commit) vào `libs.versions.toml` và `app/build.gradle.kts`.
- `MainActivity` đổi từ `ComponentActivity` sang `FragmentActivity` (`BiometricPrompt` cần nó; `androidx.fragment` đi theo thư viện).
- `NoPermissionsManifestTest` đổi tên `ManifestPermissionsTest`: so **đúng bằng** danh sách cho phép (`USE_BIOMETRIC`, `USE_FINGERPRINT`, cộng quyền chữ ký riêng của app) và kiểm riêng không có `INTERNET`.

**Acceptance criteria:**
- [x] Manifest đã gộp có đúng `USE_BIOMETRIC`, `USE_FINGERPRINT`; không có `INTERNET`.
- [x] Mọi test cũ, kể cả 25 luồng `MainActivity`, vẫn xanh với `FragmentActivity` (1127 test, 0 lỗi).
- [x] Quyền gộp khác danh sách thì `ManifestPermissionsTest` đỏ (đã thấy đỏ khi `androidx.biometric` chưa vào mà danh sách đã có hai quyền của nó).

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "com.aha.wealth.ManifestPermissionsTest"`
- [x] Cổng đầy đủ: `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Blocked by:** None — can start now.

**Files likely touched:**
- `gradle/libs.versions.toml`
- `app/build.gradle.kts`
- `app/src/main/java/com/aha/wealth/MainActivity.kt`
- `app/src/test/java/com/aha/wealth/NoPermissionsManifestTest.kt` → `ManifestPermissionsTest.kt` (đổi tên)

**Estimated scope:** S.

#### Task 2: Lưu và băm PIN, luật khoá tạm

**Description:**
- `core/security/DeviceSettingsStore.kt` (mới): bọc `SharedPreferences` `aha_device` (`MODE_PRIVATE`), đủ các khoá của spec (`pin_hash`, `pin_salt`, `pin_iterations`, `biometric_enabled`, `auto_lock`, `failed_attempts`, `lockout_until`, `lock_setup_at`). Triển khai interface `DeviceSettings` đặt ở `domain/lock/`.
- `core/security/PinHasher.kt` (mới): PBKDF2WithHmacSHA256, salt 16 byte `SecureRandom`, khoá 256 bit, so bằng `MessageDigest.isEqual`, đọc `pin_iterations` từ store.
- `domain/lock/PinRules.kt` (L2), `LockoutPolicy.kt` (L4, mẫu trong spec), `SetPinUseCase.kt` (L3, L11: `lock_setup_at` chỉ ghi lần đầu), `VerifyPinUseCase.kt` (L4: đếm sai, ghi `lockout_until`, đúng thì về 0).
- Module Hilt cho store và hasher.

**Acceptance criteria:**
- [x] L2: 5 / 6 / 7 số và có chữ → chỉ 6 số `0–9` hợp lệ.
- [x] L4 ở biên: lần 4 không khoá; lần 5 khoá 30 s; lần 6 sau khi hết khoá → 60 s; trần 15 phút; đúng PIN → `failed_attempts = 0`; tạo lại `VerifyPinUseCase` với cùng store thì khoá tạm còn hiệu lực.
- [x] `PinHasher`: cùng PIN + salt → cùng hash; salt khác → hash khác; đổi `pin_iterations` mặc định thì PIN cũ (lưu với số vòng cũ) vẫn kiểm đúng.
- [x] L11: đặt PIN lần đầu ghi `lock_setup_at`; đổi PIN không ghi lại.
- [x] Không có PIN gốc hay độ dài nhập trong log hay trong store.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.lock.*"`
- [x] `./gradlew testDebugUnitTest --tests "com.aha.wealth.core.security.*"`
- [x] Cổng đầy đủ; `grep -rn "Log\\." app/src/main/java/com/aha/wealth/core/security app/src/main/java/com/aha/wealth/domain/lock` trống.

**Blocked by:** None — can start now.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/lock/DeviceSettings.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/lock/PinRules.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/lock/LockoutPolicy.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/lock/SetPinUseCase.kt`, `VerifyPinUseCase.kt` (mới)
- `app/src/main/java/com/aha/wealth/core/security/DeviceSettingsStore.kt`, `PinHasher.kt`, `SecurityModule.kt` (mới)
- `app/src/test/java/com/aha/wealth/domain/lock/*Test.kt`, `app/src/test/java/com/aha/wealth/core/security/*Test.kt` (mới)

**Estimated scope:** M. Nếu vượt 5 file mã (không tính test), tách `domain` và `core/security`.

#### Task 3: Bàn phím số và sáu chấm

**Description:** Hai composable dùng chung cho L1, L2, L3 trong `presentation/lock/`:
- `PinDots(entered: Int)`: sáu chấm, đã nhập tô `colorScheme.primary`, chưa nhập viền `outline`; mô tả cho trình đọc màn hình "Đã nhập {n} trên 6 số".
- `PinPad(onDigit, onDelete, enabled, biometricSlot)`: 3 × 4 (`1–9`, ô trống hoặc nút vân tay, `0`, xoá có mô tả "Xoá số vừa nhập"), mỗi phím ≥ `AhaSize.touchTarget`, co theo chiều cao khi chữ hệ thống phóng to, `enabled = false` thì mờ và không nhận chạm.
- Rung nhẹ hàng chấm khi sai (một tham số kích hoạt).
- Chuỗi mới vào `strings.xml`. Màu, cỡ, khoảng cách lấy từ theme (`CLAUDE.md`).

**Acceptance criteria:**
- [x] Sáu chấm có mô tả đúng ở 0, 3, 6 số.
- [x] Chạm phím gọi callback; phím xoá gọi `onDelete`; `enabled = false` thì chạm không gọi gì.
- [x] Ở màn thấp và chữ 200%, bàn phím không tràn (kiểm Robolectric với `fontScale = 2f` và chiều cao nhỏ).

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.lock.PinPadTest"`
- [x] Cổng đầy đủ.
- [x] Ghi vào báo cáo: màn này chưa có bản mẫu, cần kiểm bằng mắt trên máy (T13).

**Blocked by:** None — can start now.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/lock/PinDots.kt`, `PinPad.kt` (mới)
- `app/src/main/res/values/strings.xml`
- `app/src/test/java/com/aha/wealth/presentation/lock/PinPadTest.kt` (mới)

**Estimated scope:** S.

### Checkpoint: Nền
- [x] Cổng xanh; độ phủ `domain` ≥ 90% dòng, ≥ 80% nhánh. — Đã qua: cổng xanh lúc merge (MVP release, 09/12/2026).

### Phase 2: Đặt PIN và cổng khoá

#### Task 4: L1 — đặt PIN lần đầu

**Description:** `SetPinViewModel` (`StateFlow<UiState>`) và `SetPinScreen`:
1. "Đặt mã PIN" / "Mã PIN 6 số dùng để mở Aha."
2. Đủ 6 số → "Nhập lại mã PIN" / "Nhập lại để chắc bạn nhớ đúng." kèm nút chữ "Đặt lại".
3. Không khớp → về bước 1, lỗi "Hai lần nhập không khớp. Đặt lại mã PIN."
4. Khớp → `SetPinUseCase` (L3, L11), phát sự kiện "xong".
Dùng `PinPad`, `PinDots`. Chữ "aha" + dấu "." màu `accentText` như thanh trên S0. Chưa có bước vân tay (T10).

**Acceptance criteria:**
- [x] Nhập 123456 hai lần → lưu hash (không lưu PIN gốc), `lock_setup_at` được ghi.
- [x] Nhập lại sai → về bước 1, hiện đúng câu lỗi, các chấm xoá hết.
- [x] "Đặt lại" ở bước 2 về bước 1 mà không báo lỗi.
- [x] Băm chạy ngoài luồng giao diện; không PIN trong log.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.lock.SetPin*"`
- [x] Cổng đầy đủ.

**Blocked by:** T2, T3.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/lock/SetPinViewModel.kt`, `SetPinScreen.kt` (mới)
- `app/src/main/res/values/strings.xml`
- `app/src/test/java/com/aha/wealth/presentation/lock/SetPinViewModelTest.kt`, `SetPinScreenTest.kt` (mới)

**Estimated scope:** M.

#### Task 5: Cổng khoá bọc app và đường qua cho test

**Description:**
- `domain/lock/AppLockState.kt`, `AppLockManager.kt`: giữ trạng thái; chưa có `pin_hash` → `NeedsSetup` (L1); tiến trình mới có PIN → `Locked`; đặt PIN xong / đúng PIN → `Unlocked`.
- `presentation/lock/AppLockGate.kt`: chọn `SetPinScreen` / màn khoá (chỗ giữ cho T6: tạm là một màn trống, chưa có đường mở khoá) / `AhaApp`. `MainActivity` dựng `AhaApp` bên trong cổng. Back ở màn khoá đưa app về nền (`moveTaskToBack`), không vượt khoá.
- Provider trạng thái ban đầu + module `@TestInstallIn` trong `src/test` mặc định "đã mở khoá"; test của F-018 đổi được.
- Mọi lối vào app (launcher) đi qua cổng.

**Acceptance criteria:**
- [x] Cài mới (không PIN) → L1 → đặt PIN → vào S0 (test luồng Hilt, không dùng module mặc định).
- [x] **25 luồng `MainActivity` cũ xanh, không sửa file nào của chúng** (nhờ module test mặc định mở khoá).
- [x] Khoá chưa mở thì cây `AhaApp` không được vẽ (test: không có node nào của S0 khi ở L1).
- [x] Không có cờ hay đường bỏ qua khoá trong `src/main`.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.*"` (gồm cả 25 luồng)
- [x] Cổng đầy đủ.

**Blocked by:** T4.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/lock/AppLockState.kt`, `AppLockManager.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/lock/AppLockGate.kt` (mới)
- `app/src/main/java/com/aha/wealth/MainActivity.kt`
- `app/src/test/java/com/aha/wealth/presentation/lock/TestLockModule.kt`, `AppLockGateFlowTest.kt` (mới)

**Estimated scope:** M.

### Checkpoint: Cổng khoá
- [x] Cổng xanh, 25 luồng cũ không đổi, cài mới đi L1 → S0. — Đã qua: cổng xanh và PR được duyệt lúc merge (MVP release, 09/12/2026).
- [x] Review với người dùng trước khi làm tiếp. — Đã qua: PR đã được duyệt và merge (MVP release, 09/12/2026).

### Phase 3: Mở khoá, tự khoá, đổi PIN

#### Task 6: L2 — mở khoá bằng PIN và khoá tạm

**Description:** `UnlockViewModel` + `UnlockScreen`:
- Tiêu đề "Nhập mã PIN để mở Aha"; đủ 6 số tự kiểm (`VerifyPinUseCase`).
- Sai lần 1–4: "Mã PIN không đúng. Còn {5 − n} lần thử."; sau lần khoá tạm đầu: "Mã PIN không đúng."
- Đang khoá tạm: "Nhập sai quá nhiều lần. Thử lại sau {m:ss}." đếm ngược mỗi giây, bàn phím mờ, không nhận chạm.
- Dòng chữ nhỏ cuối màn: "Quên mã PIN? Xoá dữ liệu của Aha trong Cài đặt Android, rồi khôi phục từ file sao lưu."
- Đúng PIN → `AppLockManager` chuyển `Unlocked`.
- `failed_attempts` / `lockout_until` lưu lại nên tắt app mở lại vẫn khoá tạm.

**Acceptance criteria:**
- [x] Sai 4 lần → "Còn 1 lần thử."; sai lần 5 → "Thử lại sau 0:30", bàn phím mờ; tạo lại ViewModel / manager vẫn đếm tiếp; hết giờ, sai lần 6 → 1:00.
- [x] Trong lúc khoá tạm, chạm phím không đổi gì.
- [x] Không bao giờ xoá dữ liệu vì nhập sai.
- [x] Sáu chấm giữ chỗ dòng lỗi, bố cục không nhảy.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.lock.Unlock*"`
- [x] Cổng đầy đủ.

**Blocked by:** T5.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/lock/UnlockViewModel.kt`, `UnlockScreen.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/lock/AppLockGate.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/test/java/com/aha/wealth/presentation/lock/UnlockViewModelTest.kt`, `UnlockScreenTest.kt` (mới)

**Estimated scope:** M.

#### Task 7: Tự khoá, cờ trình chọn, giữ trạng thái

**Description:**
- `domain/lock/MonotonicClock.kt` (interface bọc `elapsedRealtime`, bản thật ở `core/common/`), `AutoLockPolicy.kt` (L5: `IMMEDIATE` = 0, `ONE_MINUTE` = 60 s, `FIVE_MINUTES` = 300 s; so `>=`).
- `MainActivity.onStop` / `onStart` báo `AppLockManager`: rời màn hình rồi quay lại sau ≥ ngưỡng thì `Locked`.
- `domain/lock/ExternalFlowGuard.kt` (L6): `externalFlowInProgress` bật ngay trước khi mở màn hệ thống, tắt khi kết quả trả về; thời gian trong đó không tính là chạy nền.
- L7: `AppLockGate` bọc `AhaApp` trong `SaveableStateHolder`; khi khoá, cây `AhaApp` rời composition, trạng thái điều hướng và sheet đang mở được giữ, mở khoá về đúng chỗ.

**Acceptance criteria:**
- [x] L5 ở biên cho cả ba ngưỡng: 59,999 s không khoá, 60 s khoá; `IMMEDIATE` khoá ở mọi lần quay lại; tiến trình mới luôn khoá.
- [x] L6: bật cờ, rời 2 phút, quay lại → không khoá; tắt cờ rồi rời > 60 s → khoá.
- [x] Luồng Hilt: ở S7, `onStop` + đồng hồ giả +61 s + `onStart` → màn khoá → PIN đúng → về S7; +30 s → không khoá.
- [x] Mở một sheet (ví dụ `ValuationSheet` ở S7), qua khoá, mở khoá → sheet còn mở. Nếu sheet nào mất trạng thái, ghi lại và sửa ở màn đó (không đổi spec).
- [x] Màn khoá không để lại node nào của `AhaApp` trong cây semantics (trình đọc màn hình).

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.lock.AutoLock*"`
- [x] `./gradlew testDebugUnitTest --tests "*AutoLockFlowTest"`
- [x] Cổng đầy đủ.

**Blocked by:** T6.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/lock/MonotonicClock.kt`, `AutoLockPolicy.kt`, `ExternalFlowGuard.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/lock/AppLockManager.kt`
- `app/src/main/java/com/aha/wealth/core/common/CoreModule.kt`
- `app/src/main/java/com/aha/wealth/presentation/lock/AppLockGate.kt`, `app/src/main/java/com/aha/wealth/MainActivity.kt`
- `app/src/test/java/com/aha/wealth/domain/lock/AutoLockPolicyTest.kt`, `app/src/test/java/com/aha/wealth/presentation/lock/AutoLockFlowTest.kt` (mới)

**Estimated scope:** M (6–7 file; nếu đụng thêm màn có sheet mất trạng thái thì tách thành task riêng).

#### Task 11: L3 — đổi mã PIN

**Description:**
- `ChangePinViewModel` + `ChangePinScreen`: có thanh trên với nút quay lại và tiêu đề "Đổi mã PIN". Bước 1 "Nhập mã PIN hiện tại" (sai tính vào L4 như ở màn khoá, khoá tạm đếm ngược tại chỗ), bước 2 "Mã PIN mới", bước 3 "Nhập lại mã PIN mới" (không khớp → về bước 2 với "Hai lần nhập không khớp. Đặt lại mã PIN.").
- Không có `ChangePinUseCase` riêng: bước 1 dùng `VerifyPinUseCase`, bước 3 dùng `SetPinUseCase` (đã sinh salt mới, giữ `lock_setup_at` theo L11, cho phép PIN mới trùng PIN cũ); `ChangePinViewModel` nối hai bước và được test cho các hành vi đó.
- Route `settings/change-pin` trong `SettingsNavigation.kt`; hàng "Đổi mã PIN" (`NavRow`) trong `SettingsScreen.kt`, nhóm "Bảo mật" mới; xong → về Cài đặt, snackbar "Đã đổi mã PIN".

**Acceptance criteria:**
- [x] PIN hiện tại sai → lỗi + trừ lượt (cùng bộ đếm với L2); đúng → đặt PIN mới hai lần → snackbar.
- [x] PIN cũ không mở được nữa; salt đổi.
- [x] Sai 5 lần ở bước 1 → khoá tạm đếm ngược tại chỗ.
- [x] `SettingsScreenTest` cũ vẫn xanh; hàng mới hiện và dẫn tới route.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "*ChangePin*" --tests "*SettingsScreenTest"`
- [x] Cổng đầy đủ.

**Blocked by:** T6.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/lock/ChangePinViewModel.kt`, `ChangePinScreen.kt` (mới)
- `app/src/main/java/com/aha/wealth/core/navigation/SettingsNavigation.kt`
- `app/src/main/java/com/aha/wealth/presentation/settings/SettingsScreen.kt`
- `app/src/test/java/com/aha/wealth/presentation/lock/ChangePin*Test.kt` (mới)

**Estimated scope:** M.

#### Task 8: `FLAG_SECURE` theo build type

**Description:** `core/security/SecureWindow.kt`: `fun apply(window, enabled)`. `MainActivity.onCreate` gọi với `resources.getBoolean(R.bool.secure_window)`. `src/main/res/values/bools.xml` = `true`, `src/debug/res/values/bools.xml` = `false`.

**Acceptance criteria:**
- [x] `enabled = true` → cờ có trên cửa sổ; `false` → không có.
- [x] Bản release bật, bản debug tắt (đọc resource theo build type; kiểm tay ở T13).

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "*SecureWindow*"`
- [x] `./gradlew assembleRelease` xanh.

**Blocked by:** T1 (chung `MainActivity.kt`).

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/core/security/SecureWindow.kt` (mới)
- `app/src/main/java/com/aha/wealth/MainActivity.kt`
- `app/src/main/res/values/bools.xml`, `app/src/debug/res/values/bools.xml` (mới)
- `app/src/test/java/com/aha/wealth/core/security/SecureWindowTest.kt` (mới)

**Estimated scope:** S.

### Phase 4: Vân tay và Cài đặt

#### Task 9: L9 — mở khoá bằng vân tay

**Description:**
- `core/security/BiometricAvailability.kt` (bọc `BiometricManager`, chỉ `BIOMETRIC_STRONG`, không `DEVICE_CREDENTIAL`, không `CryptoObject`): `NoHardware` / `NotEnrolled` / `Available`.
- `core/security/SystemBiometricPrompt.kt`: phần dính thư viện, mở `BiometricPrompt` ("Mở khoá Aha", nút phủ định "Dùng mã PIN"). `presentation/lock/BiometricPromptLauncher.kt` bọc nó bằng `ExternalFlowGuard` (T7), trả kết quả đúng một lần; tách đôi để luật L6 test được trên JVM với bản giả. T10 và T12 dùng lại `BiometricPromptLauncher`.
- `UnlockScreen`: `biometric_enabled` và `Available` → mở màn là tự hiện hộp vân tay; huỷ → còn bàn phím, nút vân tay ở góc trái dưới (mô tả "Mở bằng vân tay"); khoá tạm → nút ẩn, hộp không mở; vân tay sai không tính lượt; `canAuthenticate` không còn `SUCCESS` → chỉ PIN, `biometric_enabled` giữ nguyên.

**Acceptance criteria:**
- [x] Giả `BiometricAvailability` `NoHardware` → không nút vân tay, không tự hiện hộp.
- [x] `Available` + `biometric_enabled` → hộp tự hiện; thành công → `Unlocked`; "Dùng mã PIN" → bàn phím + nút vân tay.
- [x] Khoá tạm → nút vân tay ẩn; vân tay sai không đổi `failed_attempts`.
- [x] Hộp vân tay mở / đóng không làm `AutoLockPolicy` tính thời gian là chạy nền (L6).

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "*Biometric*" --tests "*UnlockScreenTest"`
- [x] Cổng đầy đủ; vân tay thật kiểm ở T13.

**Blocked by:** T7.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/core/security/BiometricAvailability.kt`, `SystemBiometricPrompt.kt`, `BiometricModule.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/lock/BiometricPromptLauncher.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/lock/UnlockScreen.kt`, `UnlockViewModel.kt`
- `app/src/test/java/com/aha/wealth/presentation/lock/UnlockBiometricTest.kt` (mới)

**Estimated scope:** M.

#### Task 10: Hỏi bật vân tay sau khi đặt PIN

**Description:** Sau L1 bước 4, nếu `BiometricAvailability` cho phép: hộp thoại "Mở bằng vân tay?" / "Lần sau bạn có thể mở Aha bằng vân tay thay cho mã PIN." · "Để sau" / "Bật". "Bật" → hộp vân tay; thành công mới `biometric_enabled = true`; huỷ hoặc lỗi thì giữ `false`, không báo lỗi. Bước hỏi quyền thông báo của F-021 / F-019 R7 nối tiếp sau; chưa có thì vào S0.

**Acceptance criteria:**
- [x] Máy không có cảm biến mạnh, hoặc có mà chưa đăng ký vân tay (không bật được) → không hỏi.
- [x] "Để sau" và huỷ hộp vân tay đều giữ `biometric_enabled = false`, không có thông báo lỗi.
- [x] "Bật" + thành công → `biometric_enabled = true`.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "*SetPin*Biometric*"`
- [x] Cổng đầy đủ.

**Blocked by:** T9.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/lock/SetPinViewModel.kt`, `SetPinScreen.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/test/java/com/aha/wealth/presentation/lock/SetPinBiometricTest.kt` (mới)

**Estimated scope:** S.

#### Task 12: Hàng "Mở bằng vân tay" và "Tự khoá sau" trong Cài đặt

**Description:** Trong nhóm "Bảo mật" của `SettingsScreen.kt` (cạnh hàng "Đổi mã PIN" của T11):
- Công tắc "Mở bằng vân tay" / "Dùng vân tay thay cho mã PIN". Bật → hộp vân tay, thành công mới bật; tắt → tắt ngay. Không cảm biến mạnh → ẩn hàng; có cảm biến nhưng chưa đăng ký → mờ, dòng phụ "Máy chưa đăng ký vân tay".
- Hàng "Tự khoá sau" với giá trị hiện tại bên phải → hộp thoại chọn một: "Ngay khi rời ứng dụng" / "1 phút" / "5 phút".
- `SettingsViewModel` nhận `DeviceSettings` và `BiometricAvailability`.

**Acceptance criteria:**
- [x] Ba trạng thái của công tắc vân tay (ẩn, mờ, dùng được) đều có test.
- [x] Đổi ngưỡng ghi `auto_lock`; có hiệu lực ở lần rời app kế (luồng "Ngay khi rời ứng dụng" → rời rồi quay lại ngay → khoá).
- [x] `SettingsScreenTest` và `SettingsViewModelTest` cũ vẫn xanh (chỗ tạo ViewModel đổi: `grep -rn "SettingsViewModel(" app/src` để đếm).

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "*Settings*"`
- [x] Cổng đầy đủ.

**Blocked by:** T7, T9, T11.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/settings/SettingsScreen.kt`, `SettingsViewModel.kt`
- `app/src/main/java/com/aha/wealth/presentation/settings/AutoLockDialog.kt` (mới)
- `app/src/test/java/com/aha/wealth/presentation/settings/SettingsScreenTest.kt`, `SettingsViewModelTest.kt`

**Estimated scope:** M.

### Checkpoint: Chức năng
- [x] Khoá, khoá tạm, tự khoá, vân tay, đổi PIN chạy đủ trên Robolectric; 25 luồng cũ vẫn xanh.
- [x] Review với người dùng trước khi nghiệm thu. — Đã qua: PR đã được duyệt và merge (MVP release, 09/12/2026).

### Phase 5: Nghiệm thu

#### Task 13: Luồng nghiệm thu và kiểm trên máy

**Description:**
- `AppLockAcceptanceFlowTest` (Hilt + `MainActivity`, gỡ module test mặc định mở khoá):
  1. Cài mới → L1 → đặt 123456 → S0.
  2. Đóng hẳn mở lại → L2 → PIN đúng → S0.
  3. Ở S7 xuống nền 61 s → L2 → mở khoá → S7; 30 s → không khoá.
  4. "Tự khoá sau: Ngay khi rời ứng dụng" → rời, quay lại → L2.
  5. Trình chọn của app 2 phút (qua `ExternalFlowGuard`) → quay lại không khoá.
  6. Đổi PIN: PIN cũ không mở được nữa.
- Kiểm trên máy thật, **bản release** (`./gradlew assembleRelease` rồi cài; bật `stay awake` khi test, tắt khi xong; sao lưu DB trước khi thử):
  - chụp màn hình bị chặn, màn đa nhiệm trắng; bản debug chụp được;
  - vân tay thật mở được; xoá hết vân tay → chỉ còn PIN;
  - chữ hệ thống 200%, sáng và tối (màn khoá không có bản mẫu);
  - đo thời gian kiểm PIN (mục tiêu ≤ 300 ms trên máy tầm trung; vượt thì hỏi trước khi đổi 100.000 vòng);
  - trình đọc màn hình ở L2 không đọc được nội dung màn sau.

**Acceptance criteria:**
- [x] Luồng trên xanh (`AppLockAcceptanceFlowTest`, 3 test; các luồng nhỏ hơn nằm ở `AppLockGateFlowTest`, `AutoLockFlowTest`, `ChangePinFlowTest`, `UnlockBiometricFlowTest`, `SecuritySettingsFlowTest`); database vẫn version 8 (`AHA_DATABASE_VERSION = 8`, `app/schemas` không đổi); không có `Log.` hay `println` nào trong `domain/lock`, `core/security`, `presentation/lock`, `presentation/settings`.
- [ ] Mọi Success Criteria của spec đã có test hoặc đã kiểm trên máy (bảng đối chiếu dưới). **Còn thiếu kiểm tay:** vân tay thật và xoá hết vân tay (máy thử Z2461 chưa đăng ký vân tay nào), trình đọc màn hình ở L2. → M3 (vân tay thật) và M4 (TalkBack ở L2) của MVP release, chủ sở hữu làm.
- [x] Danh sách quyền đã gộp đúng bằng danh sách cho phép, không có `INTERNET` (`ManifestPermissionsTest`).

**Verification:** cổng đầy đủ + kiểm tay trên máy.

**Blocked by:** T1–T12.

**Files likely touched:**
- `app/src/test/java/com/aha/wealth/presentation/lock/AppLockAcceptanceFlowTest.kt` (mới)
- `docs/plans/f-018-app-lock/plan.md` (ghi kết quả kiểm trên máy)

**Kết quả kiểm trên máy thật (Z2461, Android 35, 2026-12-08):**
- Bản debug: chụp màn hình được; màn đặt PIN, màn khoá, Cài đặt > Bảo mật, hộp thoại "Tự khoá sau" dựng đúng. Máy có cảm biến nhưng chưa đăng ký vân tay nên hàng "Mở bằng vân tay" mờ với "Máy chưa đăng ký vân tay", và không hỏi "Mở bằng vân tay?" sau khi đặt PIN.
- Sai PIN: "Mã PIN không đúng. Còn 1 lần thử." (lần 4); lần 5 → "Thử lại sau 0:29", bàn phím mờ; `force-stop` rồi mở lại vẫn đếm tiếp (0:18); hết giờ sai lần 6 → khoá 1 phút (còn 0:52 ở lần chụp sau).
- Chế độ tối và chữ hệ thống 200% (màn khoá): tiêu đề vừa một dòng, bàn phím co lại, chân trang xuống 3 dòng, không tràn. Chế độ sáng ở chữ thường cũng đã xem. Đã trả `font_scale` về 0,85 và chế độ sáng.
- Bản release (ký bằng khoá debug để cài đè, giữ dữ liệu): chụp màn hình ra màn đen, thẻ của Aha trong đa nhiệm trắng hoàn toàn.
- **PBKDF2 100.000 vòng: 575 đến 612 ms** (bốn lần đo, UNISOC UMS9620), vượt mục tiêu ≤ 300 ms. Người dùng quyết giữ 100.000 vòng (2026-12-08).
- Chưa kiểm: vân tay thật, xoá hết vân tay, trình đọc màn hình ở L2.
- Dọn máy: DB `aha.db` không đụng (đã sao lưu trước), chỉ xoá `shared_prefs/aha_device.xml` của app để máy về lại trạng thái chưa đặt PIN; `stayon` đã tắt (`stay_on_while_plugged_in` = 0).

**Estimated scope:** S.

### Checkpoint: Xong
- [ ] Mọi Success Criteria của spec đã có test hoặc đã kiểm trên máy. → Còn M3, M4 của MVP release, chủ sở hữu làm.
- [x] Người dùng duyệt trước khi mở PR. — Đã qua: PR đã được duyệt và merge (MVP release, 09/12/2026).

## Bổ sung rev 2 (2026-12-11): tắt / bật khoá app

Spec rev 2 thêm L12 và màn L4 (công tắc "Khoá ứng dụng"). Làm theo TDD, mỗi bước có test kiểm:

| Bước | Việc | Kiểm |
|---|---|---|
| R1 | `DeviceSettings.lockEnabled` (mặc định `true`), lưu `lock_enabled` ở `DeviceSettingsStore` | `DeviceSettingsStoreTest`: mặc định, sống qua instance mới |
| R2 | `LockStartPolicy.initialState(hasPin, lockEnabled)`; `AppLockManager.onStart` không khoá khi tắt | `AppLockManagerTest`: tiến trình mới mở thẳng, vắng 1 giờ không khoá, chưa có PIN vẫn `NeedsSetup`, bật lại thì khoá lại |
| R3 | `TurnOffLockUseCase`: kiểm PIN bằng `VerifyPinUseCase`, đúng thì tắt khoá và vân tay, giữ `pin_hash` | `TurnOffLockUseCaseTest`: đúng / sai tính lượt / khoá tạm |
| R4 | `TurnOffLockViewModel`, `TurnOffLockScreen`, route `settings/turn-off-lock` | `TurnOffLockViewModelTest`, `TurnOffLockScreenTest` |
| R5 | Hàng "Khoá ứng dụng" đầu nhóm Bảo mật, ẩn ba hàng dưới khi tắt; `SettingsViewModel.turnLockOn()` | `SettingsScreenTest`, `SecuritySettingsViewModelTest` |
| R6 | Luồng Hilt qua `MainActivity` | `TurnOffLockFlowTest`, `LockOffProcessStartFlowTest` |

Quyết định: tắt giữ nguyên PIN (bật lại không hỏi gì) để người cầm máy lúc khoá tắt không đặt được PIN của họ mà chặn chủ sở hữu; không có thông báo "Đã tắt khoá" (bản mẫu có, spec bỏ). `TurnOffLockViewModel` lặp phần đếm ngược khoá tạm của `ChangePinViewModel` và `UnlockViewModel`; chưa tách chung vì ngoài phạm vi.

## Đối chiếu Success Criteria của spec

| Tiêu chí | Task |
|---|---|
| Cài mới → L1; 123456 hai lần → hỏi vân tay → S0 | T4, T5, T10, T13 |
| Gõ lại sai → "Hai lần nhập không khớp. Đặt lại mã PIN." | T4 |
| Mở lại → L2; PIN đúng → S0; vân tay tự hiện; "Dùng mã PIN" → bàn phím | T6, T9, T13 |
| Sai 4 lần → còn 1; lần 5 → 0:30; mở lại vẫn đếm; lần 6 → 1:00 | T2, T6 |
| S7, nền 30 s → không khoá; 61 s → L2 → về S7 | T7, T13 |
| "Ngay khi rời ứng dụng" → khoá | T7, T12, T13 |
| Trình chọn file 2 phút → không khoá | T7, T13 |
| Đổi PIN: sai → lỗi và tính lượt; đúng → snackbar; PIN cũ hết hiệu lực | T11, T13 |
| Release chặn chụp, đa nhiệm trắng; debug chụp được | T8, T13 |
| Trình đọc màn hình ở L2 không đọc nội dung sau | T7, T13 |
| Cổng xanh; test manifest khớp danh sách, không `INTERNET` | T1, mọi task |
| Không log PIN; database không đổi version | T2, T13 |
| Kiểm trên máy thật sáng / tối, chữ 200% | T13 |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Thêm cổng khoá làm vỡ 25 luồng test `MainActivity` | High | T5 dựng module test mặc định mở khoá trước khi bất kỳ test nào chạm; Checkpoint "Cổng khoá" yêu cầu 25 luồng xanh không sửa |
| Sheet đang mở dở mất trạng thái khi cây `AhaApp` rời composition (L7) | Medium | Luồng Hilt ở T7 mở sheet rồi qua khoá; màn nào mất trạng thái thì sửa ở màn đó, không đổi spec; nếu sửa nhiều màn thì tách task |
| Hộp vân tay hay trình chọn làm `onStop` chạy → khoá nhầm | Medium | `ExternalFlowGuard` (L6) bao mọi lần mở; test giả `onStop` giữa chừng |
| Màn khoá không có bản mẫu | Medium | Bố cục theo spec; kiểm bằng mắt trên máy ở T13 (sáng / tối, chữ 200%) |
| PBKDF2 100.000 vòng chậm trên máy yếu | Low | Đo ở T13; muốn đổi số vòng thì hỏi trước (Boundaries) |
| `fragment` kéo theo `FragmentActivity` làm đổi hành vi `MainActivity` | Low | T1 chạy toàn bộ test trước khi làm tiếp |

## Open Questions

1. **Lối vào L3 và hai hàng Cài đặt:** spec nói F-019 dựng màn Cài đặt, nhưng màn đã có (xem Hiện trạng). Plan thêm hàng trực tiếp (T11, T12). Đề xuất: giữ như plan; F-019 sắp xếp lại nhóm sau, không phải làm lại.
2. **Lối qua khoá trong test (quyết định kiến trúc 2):** module `@TestInstallIn` mặc định mở khoá. Đề xuất: giữ; nếu muốn mọi luồng cũ đi qua L1 / L2 thật thì phải sửa 25 file, không đáng.
3. **Hỏi quyền thông báo sau L1 (F-019 R7):** T10 chỉ để chỗ nối tiếp; bước này làm ở F-019 / F-021.
