# Implementation Plan: F-019 — Cài đặt (kèm F-021 nhắc cập nhật)

**Trạng thái:** Đã duyệt 2026-12-08; chọn theo đề xuất ở cả ba Open Questions.

Spec: [`docs/specs/f-019-settings/spec.md`](../../specs/f-019-settings/spec.md) (rev 1, đã duyệt 2026-12-06) · Spec liên quan: [`f-018`](../../specs/f-018-app-lock/spec.md) (L1 bước 5, `lock_setup_at`, cờ L6, đích sau khi mở khoá), [`f-005`](../../specs/f-005-quick-update/spec.md) (bảng `quick_update`, route `quick-update`), [`f-017`](../../specs/f-017-backup-restore/spec.md) (dòng "Sao lưu tự động") · Plan trước: [`f-017`](../f-017-backup-restore/plan.md)

## Overview

Phần lớn S-S1 đã có trên `main`. F-008 dựng vỏ màn; F-009, F-018, F-017 thêm dòng của chúng. Bảng `app_setting` đã có từ `Migration5To6`, và database đang ở version 8. Phần còn lại của F-019 gồm:

1. **F-021 trọn vẹn:**
   - cài đặt `update_reminder_days` (R1);
   - quy tắc nhắc (R2, R3);
   - việc kiểm tra định kỳ bằng WorkManager và đồng bộ lịch (R4);
   - thông báo (R8);
   - gỡ thông báo khi lưu cập nhật nhanh (R5);
   - chạm thông báo thì qua khoá rồi vào cập nhật nhanh (R6);
   - hỏi quyền thông báo (R7);
   - dòng "Nhắc cập nhật" và hộp thoại của nó.
2. **S-S1 đúng spec:** nhóm "Nhắc nhở"; dòng "Sao lưu tự động" trong nhóm "Dữ liệu"; nhóm "Dữ liệu" theo thứ tự của spec.

**Không đổi cấu trúc database.** `update_reminder_days` chỉ là một dòng mới trong `app_setting`. Spec ghi: thiếu dòng thì dùng mặc định, migration không chèn dòng. File backup của F-017 tự mang khoá này theo.

Thứ tự làm:
1. Bốn nền độc lập: cài đặt R1 (T1), quy tắc R2/R3 (T2), thông báo và quyền manifest (T4), nhóm "Dữ liệu" (T10).
2. Ghép quy tắc với dữ liệu thật (T3); hai đường đi từ thông báo: chạm mở (T6), gỡ khi lưu (T7).
3. Worker, lịch, đồng bộ khi khởi động (T5).
4. Dòng "Nhắc cập nhật" (T8), rồi hỏi quyền (T9).
5. Nghiệm thu và kiểm trên máy (T11).

## Hiện trạng (đọc lại repo 2026-12-08)

- **Màn S-S1:**
  - `presentation/settings/SettingsScreen.kt` (263 dòng; đã quá 200, nên T8 tách phần mới ra file riêng);
  - các nhóm hiện có: Hiển thị, Bảo mật, Dữ liệu (theo thứ tự Ngưỡng số liệu cũ, Nhóm tài sản, Sao lưu và khôi phục), Giới thiệu, chân trang;
  - dòng "Phiên bản" lấy `versionName` ("0.1.0"), dòng "Cấu trúc dữ liệu" lấy `AHA_DATABASE_VERSION`. Điều kiện thành công 1, 2, 3, 4 của spec về các dòng này đã có test trong `SettingsScreenTest`.
- **Lối vào:** bánh răng ở S0 đã có (commit `77330dc`).
- **Cài đặt đi theo backup:**
  - `AppSettingsRepository` (domain) và `RoomAppSettingsRepository` (data), mới có `hide_amounts`;
  - `AppSettingDao` có `observe(key)`, `get(key)`, `upsert`.
- **Cài đặt riêng máy:** `DeviceSettingsStore` có `lock_setup_at` (`DeviceSettings.lockSetupAt`). `last_reminder_at` chưa có.
- **Mốc đếm ngày:** `QuickUpdateDao` chỉ có `observeLatest()`, sắp theo `valuation_date`. R2 cần `MAX(saved_at)`, nên phải thêm truy vấn.
- **Tài sản đang theo dõi:** `AssetDao` mới đếm `TRACKED` theo từng nền tảng. R3c cần truy vấn trên toàn bảng.
- **WorkManager và `hilt-work`:** đã có từ F-017, gồm `AhaApplication: Configuration.Provider` và mẫu `WorkManagerAutoBackupScheduler`.
- **L1 (F-018):** `SetPinScreen.kt` hỏi "Mở bằng vân tay?" rồi gọi `onFinished` (`AppLockGate` → `manager::onPinSet`). R7 nối vào giữa hai bước này.
- **Manifest:** `ManifestPermissionsTest.ALLOWED` chưa có `POST_NOTIFICATIONS`. App có `minSdk` 26 và `targetSdk` 37.
- **Điều hướng:** `QuickUpdateRoutes.QUICK_UPDATE = "quick-update"`. `MainActivity` chưa đọc `Intent`, `AhaApp` chỉ được vẽ khi `Unlocked`.

## Architecture Decisions

| Quyết định | Lý do |
|---|---|
| Domain `reminder/` gồm `ReminderPolicy` (thuần, nhận `ZonedDateTime`) và `CheckUpdateReminderUseCase` (gom đầu vào, gọi policy, gửi rồi ghi `last_reminder_at`) | Đúng Project Structure của spec. Mọi biên của R3 test được không cần Android. |
| Cổng `ReminderSource` (mốc cập nhật nhanh, có tài sản `TRACKED`), `ReminderNotifier` (`show(days)`, `cancel()`), `NotificationAccess` (`enabled()`), `ReminderScheduler` (`sync(enabled)`) đặt trong domain; bản Android ở `data/reminder/` | Domain không import `android.*`. Use case và ViewModel test được bằng đồ giả. |
| Lịch R4: `PeriodicWorkRequest` 6 giờ, tên `update_reminder`, `KEEP`; không có `initialDelay` | Lần đầu chạy ngay khi được xếp lịch. Vì vậy kiểm trên máy được bằng cách xoá hàng đợi WorkManager rồi mở app (F-017 cho thấy `cmd jobscheduler run` không ép được việc định kỳ chưa tới hạn). |
| Đồng bộ lịch khi khởi động ở `MainActivity.onCreate` (khi `savedInstanceState == null`), qua `SyncReminderScheduleUseCase`; nó đọc `update_reminder_days` rồi gọi `sync`. *(Đổi khi làm T5: plan ban đầu đặt ở `AhaApplication.onCreate`, nhưng mọi test Robolectric không Hilt chạy với `AhaApplication` thật và sẽ đụng WorkManager cùng Room.)* | R4 "mỗi lần app khởi động, kể cả sau khôi phục". Sau khôi phục app khởi động lại qua `MainActivity`, nên giá trị 60 trong file được áp dụng; chạm thông báo cũng mở `MainActivity`. Tiến trình chỉ chạy worker thì không cần đồng bộ. |
| Đích từ thông báo: extra `aha.destination = "quick-update"` trong `PendingIntent` (`FLAG_IMMUTABLE`, `singleTop`). `MainActivity` chép extra vào `PendingDestination` (ViewModel gắn với Activity, giữ qua xoay màn bằng `SavedStateHandle`). `AhaApp` đọc rồi xoá đích khi vẽ, tức là sau khi mở khoá. | R6. `AhaApp` chỉ được vẽ khi `Unlocked`, nên "chờ mở khoá" có sẵn mà không cần theo dõi `AppLockState` riêng. |
| Hỏi quyền (R7) đặt trong `NotificationPermissionPrompt` (composable dùng chung): hộp thoại giải thích → `RequestPermission`; gọi ở L1 sau hỏi vân tay, và ở S-S1 sau khi lưu một số ngày | Một chỗ giữ câu chữ và luồng. Từ chối thì không tự hỏi lại. |
| Dòng "Nhắc cập nhật" và hộp thoại ở file mới `presentation/settings/ReminderSettings.kt`. `SettingsViewModel` thêm `reminder: StateFlow<ReminderRow>`. | `SettingsScreen.kt` đã quá 200 dòng, nên phần mới không làm nó dài thêm. |

## Dependencies

| Wave | Task | Blocked by | Song song với |
|---|---|---|---|
| 1 | T1 Cài đặt `update_reminder_days` (R1) | - | T2, T4, T10 |
| 1 | T2 `ReminderPolicy` (R2, R3) | - | T1, T4, T10 |
| 1 | T4 Thông báo, kênh, quyền manifest (R8) | - | T1, T2, T10 |
| 1 | T10 Nhóm "Dữ liệu" theo spec, thêm "Sao lưu tự động" | - | T1, T2, T4 |
| 2 | T3 `CheckUpdateReminderUseCase` trên dữ liệu thật | T1, T2 | T6, T7 |
| 2 | T6 Chạm thông báo → khoá → cập nhật nhanh (R6) | T4 | T3, T7 |
| 2 | T7 Lưu cập nhật nhanh gỡ thông báo (R5) | T4 | T3, T6 |
| 3 | T5 Worker, lịch 6 giờ, đồng bộ khi khởi động (R4) | T3, T4 | - |
| 4 | T8 Dòng và hộp thoại "Nhắc cập nhật" | T1, T5 | - |
| 5 | T9 Hỏi quyền thông báo (R7) | T8 | - |
| 6 | T11 Nghiệm thu và kiểm trên máy | T1–T10 | - |

Critical path: T1 → T3 → T5 → T8 → T9 → T11

Chung file khi làm song song:
- T8 và T10 cùng sửa `SettingsScreen.kt` và `SettingsViewModel.kt`;
- T6 sửa `MainActivity.kt` và `AhaApp.kt`;
- T4 và T5 cùng sửa `AndroidManifest.xml` hoặc `ManifestPermissionsTest.kt`, nhưng chỉ T4 thêm quyền;
- T9 sửa `SetPinScreen.kt`.

Theo `/nxv:build auto` thì làm tuần tự theo số.

## Task List

### Phase 1: Nền

#### Task 1: Cài đặt `update_reminder_days` (R1)

**Description:**
- `domain/settings/UpdateReminderDays.kt` (mới): `CHOICES = listOf(14, 30, 45, 60)`, `OFF = 0`, `DEFAULT = 30`; `parse(text: String?)`: thiếu → 30; "0" → 0; một số trong `CHOICES` → số đó; giá trị khác → 30.
- `AppSettingsRepository`: thêm `observeReminderDays(): Flow<Int>` và `suspend setReminderDays(days: Int)` (chỉ nhận 0 hoặc một số trong `CHOICES`); bản Room dùng khoá `update_reminder_days`.

**Acceptance criteria:**
- [x] Thiếu dòng → 30; "0" → tắt; "45" → 45; "7" hoặc "abc" → 30.
- [x] Ghi 60 → `app_setting` có dòng `update_reminder_days = "60"`; Flow phát lại khi đổi.
- [x] `setReminderDays(7)` bị từ chối (`require`), không ghi gì.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "*UpdateReminderDaysTest" --tests "*RoomAppSettingsRepositoryTest"`
- [x] Cổng đầy đủ: `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Blocked by:** None — can start now.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/settings/UpdateReminderDays.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/settings/AppSettingsRepository.kt`
- `app/src/main/java/com/aha/wealth/data/settings/RoomAppSettingsRepository.kt`
- `app/src/test/java/com/aha/wealth/data/settings/RoomAppSettingsRepositoryTest.kt` (đã có, mở rộng), `UpdateReminderDaysTest.kt` (mới)
- `app/src/test/java/com/aha/wealth/domain/settings/InMemoryAppSettingsRepository.kt` (đồ giả; `grep -rln ": AppSettingsRepository" app/src/test` ra 3 file: đồ giả này, `HideAmountsFlowTest`, `GoalAcceptanceFlowTest`; hai flow test chỉ dùng nó). Bên `main` có 4 nơi dùng `AppSettingsRepository`, không cần sửa.

**Estimated scope:** S.

#### Task 2: `ReminderPolicy` (R2, R3)

**Description:**
- `domain/reminder/ReminderPolicy.kt` (mới), theo mẫu Code Style của spec.
- `ReminderInput(thresholdDays, anchor: ZonedDateTime, hasTrackedAssets, notificationsAllowed, lastReminder: ZonedDateTime?)`.
- `daysToNotify(input, now)` trả về số ngày cần báo, hoặc null khi im lặng.
- Mốc R2: `anchor` là `saved_at` lớn nhất, hoặc `lock_setup_at` khi chưa có lượt cập nhật nhanh. Use case chọn mốc ở T3; policy nhận mốc đã chọn.

**Acceptance criteria:**
- [x] Ngưỡng 30: mốc 29 ngày trước → null; 30 ngày → 30. Đếm theo ngày lịch (mốc 23:59 hôm trước tính là 1 ngày).
- [x] 08:59 → null; 09:00 → báo; 20:59 → báo; 21:00 → null.
- [x] Tắt (0), không có tài sản `TRACKED`, không có quyền → null.
- [x] Đã nhắc sau mốc 6 ngày trước → null; 7 ngày trước → báo (số ngày thật, ví dụ 37). Lần nhắc trước mốc → báo.
- [x] Mốc và `now` ở hai múi giờ khác nhau: đếm theo ngày của múi giờ máy.

**Verification:** `./gradlew testDebugUnitTest --tests "*ReminderPolicyTest"` + cổng.

**Blocked by:** None — can start now.

**Files likely touched:** `app/src/main/java/com/aha/wealth/domain/reminder/ReminderPolicy.kt` (mới), test.

**Estimated scope:** S.

#### Task 4: Thông báo nhắc, kênh, quyền `POST_NOTIFICATIONS` (R8)

**Description:**
- Domain:
  - `domain/reminder/ReminderNotifier.kt` (mới): `show(days: Long)` và `cancel()`;
  - `domain/reminder/NotificationAccess.kt` (mới): `enabled(): Boolean`.
- `data/reminder/AndroidReminderNotifier.kt` (mới):
  - kênh `update_reminder` "Nhắc cập nhật", mô tả "Nhắc khi đã lâu chưa cập nhật giá trị tài sản", `IMPORTANCE_DEFAULT`, tạo khi gửi;
  - tiêu đề "Đã {d} ngày bạn chưa cập nhật", nội dung "Chạm để cập nhật nhanh giá trị tài sản.", `setAutoCancel(true)`;
  - `PendingIntent` tới `MainActivity` kèm extra `aha.destination = "quick-update"` (`FLAG_IMMUTABLE | FLAG_UPDATE_CURRENT`);
  - một id thông báo cố định.
- `data/reminder/AndroidNotificationAccess.kt` (mới): `NotificationManagerCompat.areNotificationsEnabled()`.
- `res/drawable/ic_notification.xml` (mới): biểu tượng đơn sắc của app, vector.
- Manifest thêm `POST_NOTIFICATIONS`; `ManifestPermissionsTest.ALLOWED` thêm quyền này.
- Hilt bind trong `data/reminder/ReminderDataModule.kt` (mới).

**Acceptance criteria:**
- [x] `show(37)` → một thông báo trên kênh `update_reminder`, tiêu đề "Đã 37 ngày bạn chưa cập nhật", không có số tiền hay tên tài sản, auto-cancel, intent mang đích `quick-update` (Robolectric `ShadowNotificationManager`).
- [x] Kênh đúng tên, mô tả, mức quan trọng. `cancel()` gỡ thông báo.
- [x] `ManifestPermissionsTest` xanh với `POST_NOTIFICATIONS`; vẫn không có `INTERNET`.
- Ghi chú: app chưa có biểu tượng riêng (không có `mipmap`), nên biểu tượng nhỏ tạm dùng icon Material "update" đơn sắc (`ic_notification.xml`). Hằng số extra nằm ở `core/navigation/AppDestination.kt`. `show` không gửi gì khi Android tắt thông báo của app.

**Verification:** `./gradlew testDebugUnitTest --tests "*AndroidReminderNotifierTest" --tests "*ManifestPermissionsTest"` + cổng.

**Blocked by:** None — can start now.

**Files likely touched:**
- `domain/reminder/ReminderNotifier.kt`, `NotificationAccess.kt` (mới)
- `data/reminder/AndroidReminderNotifier.kt`, `AndroidNotificationAccess.kt`, `ReminderDataModule.kt` (mới)
- `app/src/main/res/drawable/ic_notification.xml` (mới), `strings.xml`
- `app/src/main/AndroidManifest.xml`, `app/src/test/java/com/aha/wealth/ManifestPermissionsTest.kt`

**Estimated scope:** M (≈5 file mã, cộng tài nguyên).

#### Task 10: Nhóm "Dữ liệu" theo spec, thêm dòng "Sao lưu tự động"

**Description:**
- Nhóm "Dữ liệu" theo thứ tự của spec:
  1. Sao lưu và khôi phục (dòng phụ như hiện tại);
  2. **Sao lưu tự động**: bên phải "Hằng tuần" / "Hằng tháng" / "Tắt", chạm mở S-B4 (`settings/backup/auto`);
  3. Ngưỡng số liệu cũ;
  4. Nhóm tài sản.
- `SettingsViewModel` đọc `AutoBackupSettings.period`, làm mới khi quay lại màn (đã có `refresh()` lúc resume). `SettingsRoute` nhận thêm `onOpenAutoBackup`; `SettingsNavigation.kt` nối route.

**Acceptance criteria:**
- [x] `SettingsScreenTest`: nhóm Dữ liệu có đúng bốn dòng theo thứ tự trên; "Sao lưu tự động" hiện "Tắt" khi tắt, "Hằng tuần" khi bật hằng tuần.
- [x] Chạm "Sao lưu tự động" → S-B4 (`SettingsScreenTest` kiểm lời gọi `onOpenAutoBackup`; `SettingsNavigation` nối tới `settings/backup/auto`; luồng qua `MainActivity` kiểm ở T11).
- [x] Test cũ của S-S1 (thứ tự nhóm, chân trang, phiên bản) vẫn xanh, đã sửa theo thứ tự mới.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.settings.*"` + cổng.

**Blocked by:** None — can start now.

**Files likely touched:** `SettingsScreen.kt`, `SettingsViewModel.kt`, `core/navigation/SettingsNavigation.kt`, `SettingsScreenTest.kt`, `SettingsViewModelTest.kt`.

**Estimated scope:** S–M.

### Checkpoint: Nền
- [x] Cổng xanh; R1, R3 có test ở mọi biên; thông báo dựng đúng; S-S1 nhóm Dữ liệu đúng spec.

### Phase 2: Ghép với dữ liệu và luồng thông báo

#### Task 3: `CheckUpdateReminderUseCase` trên dữ liệu thật

**Description:**
- `domain/reminder/ReminderSource.kt` (mới): `suspend latestQuickUpdateAt(): Long?`, `suspend hasTrackedAssets(): Boolean`.
- Bản Room `data/reminder/RoomReminderSource.kt` (mới):
  - `QuickUpdateDao` thêm `@Query("SELECT MAX(saved_at) FROM quick_update") suspend fun latestSavedAt(): Long?`;
  - `AssetDao` thêm `@Query("SELECT EXISTS(SELECT 1 FROM asset WHERE status = 'TRACKED')") suspend fun hasTracked(): Boolean`.
- `DeviceSettings`/`DeviceSettingsStore` thêm `lastReminderAt: Long` (khoá `last_reminder_at`, 0 khi chưa nhắc).
- `CheckUpdateReminderUseCase` (`Clock`, `ZoneId`):
  1. đọc ngưỡng (T1), mốc (R2: `latestQuickUpdateAt` hoặc `lockSetupAt`), tài sản, quyền, lần nhắc;
  2. gọi `ReminderPolicy`;
  3. nếu cần báo thì `notifier.show(d)` rồi ghi `lastReminderAt = now`;
  4. trả về `Notified(d)` hoặc `Skipped`.
- Chưa đặt PIN (`lockSetupAt == 0`) và chưa có lượt cập nhật nhanh → bỏ qua.

**Acceptance criteria:**
- [x] Lượt cập nhật nhanh 30 ngày trước, 10:00, có tài sản theo dõi, có quyền → `Notified(30)`, `notifier` nhận 30, `last_reminder_at` = now.
- [x] Chạy lần hai cùng ngày → `Skipped`, không gửi lại. 7 ngày sau → `Notified(37)`.
- [x] Chưa có lượt cập nhật nhanh → đếm từ `lock_setup_at`; không có cả hai → `Skipped`.
- Ghi chú: `last_reminder_at` nằm sau interface mới `ReminderSettings` (domain/reminder), do `DeviceSettingsStore` cài, thay vì thêm vào `DeviceSettings` của khoá; nhờ vậy không phải sửa đồ giả của F-018.
- [x] DAO: `latestSavedAt` lấy `saved_at` lớn nhất, kể cả khi lượt đó có `valuation_date` cũ hơn; `hasTracked` sai khi mọi tài sản `STOPPED`.

**Verification:** `./gradlew testDebugUnitTest --tests "*CheckUpdateReminderUseCaseTest" --tests "*RoomReminderSourceTest" --tests "*DeviceSettingsStore*"` + cổng.

**Blocked by:** T1, T2.

**Files likely touched:**
- `domain/reminder/ReminderSource.kt`, `CheckUpdateReminderUseCase.kt` (mới)
- `data/reminder/RoomReminderSource.kt` (mới), `data/quickupdate/QuickUpdateDao.kt`, `data/asset/AssetDao.kt`
- `domain/lock/DeviceSettings.kt`, `core/security/DeviceSettingsStore.kt`, đồ giả `DeviceSettings` trong `app/src/test/java/com/aha/wealth/domain/lock/LockTestData.kt` (`grep -rln ": DeviceSettings" app/src/test` ra 7 file, các flow test dùng chung đồ giả này hoặc `DeviceSettingsStore` thật)

**Estimated scope:** M.

#### Task 6: Chạm thông báo → màn khoá → cập nhật nhanh (R6)

**Description:**
- `presentation/PendingDestination.kt` (mới): ViewModel (Hilt) giữ đích trong `SavedStateHandle`; `offer(intent)` đọc extra `aha.destination` (chỉ nhận `quick-update`) rồi xoá extra khỏi intent; `consume()` trả về đích một lần.
- `MainActivity`: `onCreate` (khi `savedInstanceState == null`) và `onNewIntent` gọi `offer`.
- `AhaApp`: `LaunchedEffect` đọc `consume()` và `navigate(QuickUpdateRoutes.QUICK_UPDATE)`. `AhaApp` chỉ được vẽ khi `Unlocked`, nên điều hướng luôn đi sau màn khoá.

**Acceptance criteria:**
- [x] Flow Hilt: mở `MainActivity` với extra đích khi đang khoá → màn khoá; nhập PIN → màn cập nhật nhanh.
- [x] App đang mở và đã mở khoá, nhận `onNewIntent` → vào thẳng cập nhật nhanh. Đích dùng xong thì bỏ: xoay màn hoặc khoá rồi mở lại không mở lại màn cập nhật nhanh.
- [x] Extra lạ (không phải `quick-update`) bị bỏ qua.
- Ghi chú: ViewModel tên `PendingDestinationViewModel`, nhận chuỗi đích (`MainActivity` đọc extra rồi xoá khỏi intent). `MainActivity.onNewIntent` để `public` cho test gọi được, giống cách Android gọi khi app đang mở. Điều hướng dùng `launchSingleTop`.

**Verification:** `./gradlew testDebugUnitTest --tests "*PendingDestinationTest" --tests "*ReminderNavigationFlowTest"` + cổng.

**Blocked by:** T4 (hằng số extra và đích).

**Files likely touched:** `presentation/PendingDestination.kt` (mới), `MainActivity.kt`, `presentation/AhaApp.kt`, test flow mới.

**Estimated scope:** M.

#### Task 7: Lưu cập nhật nhanh gỡ thông báo đang hiện (R5)

**Description:** `QuickUpdateViewModel.save()`: khi `SaveQuickUpdateUseCase` trả về đã lưu thì gọi `ReminderNotifier.cancel()`. Mốc đếm mới tự có từ R2.

**Acceptance criteria:**
- [x] Lưu thành công → `cancel()` được gọi đúng một lần; lưu lỗi → không gọi.
- [x] Test cũ của `QuickUpdateViewModelTest` vẫn xanh (thêm đồ giả notifier vào chỗ dựng ViewModel; `grep -rn "QuickUpdateViewModel(" app/src/test` ra 1 chỗ, các flow test dựng qua Hilt).

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.quickupdate.*"` + cổng.

**Blocked by:** T4.

**Files likely touched:** `presentation/quickupdate/QuickUpdateViewModel.kt`, `QuickUpdateViewModelTest.kt`.

**Estimated scope:** S.

### Phase 3: Lịch kiểm tra

#### Task 5: Worker, lịch 6 giờ, đồng bộ khi khởi động (R4)

**Description:**
- `data/reminder/work/UpdateReminderWorker.kt` (mới, `@HiltWorker`): gọi `CheckUpdateReminderUseCase`, luôn `Result.success()` (lần sau chạy lại).
- `data/reminder/work/WorkManagerReminderScheduler.kt` (mới) là bản `ReminderScheduler.sync(enabled)`:
  - bật → `enqueueUniquePeriodicWork("update_reminder", KEEP, 6 giờ)`, không ràng buộc mạng hay pin;
  - tắt → `cancelUniqueWork`.
- `domain/reminder/SyncReminderScheduleUseCase.kt` (mới): đọc `update_reminder_days` (bản đầu tiên của Flow) rồi `sync(days != 0)`.
- `AhaApplication.onCreate` (sau `super`): chạy use case trên một scope nền. Đây là lúc app khởi động, kể cả lần khởi động lại sau khôi phục.

**Acceptance criteria:**
- [x] Worker (`work-testing`): đủ điều kiện → một thông báo, `last_reminder_at` được ghi; chạy lần hai → không có thông báo thứ hai.
- [x] Scheduler (`WorkManagerTestInitHelper`): bật → một việc định kỳ `update_reminder` 6 giờ, đang `ENQUEUED`; bật lần nữa → vẫn một việc (`KEEP`); tắt → không còn.
- [x] `update_reminder_days = "60"` → `sync(true)`; `"0"` → `sync(false)`; thiếu → `sync(true)`.
- [x] Khởi động `MainActivity` → đồng bộ một lần; xoay màn không đồng bộ lại (`ReminderStartupFlowTest`).
- Ghi chú: `ReminderScheduler` được bind ở module riêng `ReminderWorkModule`; test Hilt thay bằng `TestReminderWorkModule` (`RecordingReminderScheduler`), vì `HiltTestApplication` không khởi tạo WorkManager.

**Verification:** `./gradlew testDebugUnitTest --tests "*UpdateReminderWorkerTest" --tests "*WorkManagerReminderSchedulerTest" --tests "*SyncReminderScheduleUseCaseTest"` + cổng.

**Blocked by:** T3, T4.

**Files likely touched:** `data/reminder/work/UpdateReminderWorker.kt`, `WorkManagerReminderScheduler.kt` (mới), `domain/reminder/ReminderScheduler.kt`, `SyncReminderScheduleUseCase.kt` (mới), `AhaApplication.kt`, `ReminderDataModule.kt`.

**Estimated scope:** M.

### Checkpoint: Nhắc chạy được
- [x] Cổng xanh. Trên máy: xoá hàng đợi WorkManager, có dữ liệu với lượt cập nhật nhanh 30 ngày trước, mở app trong khung giờ → có thông báo; chạm → màn khoá → cập nhật nhanh.

### Phase 4: Cài đặt nhắc và quyền

#### Task 8: Dòng và hộp thoại "Nhắc cập nhật" (nhóm "Nhắc nhở")

**Description:**
- `presentation/settings/ReminderSettings.kt` (mới):
  - nhóm "Nhắc nhở" nằm giữa "Bảo mật" và "Dữ liệu";
  - dòng "Nhắc cập nhật", bên phải "Sau {N} ngày" hoặc "Tắt"; khi đang bật mà R3d sai thì có dòng phụ màu `warning` "Chưa cho phép thông báo";
  - hộp thoại "Nhắc cập nhật": dòng giải thích, năm lựa chọn, "Huỷ" / "Lưu".
- Trong hộp thoại, R3d sai và đang chọn khác "Tắt" thì thêm dòng `warning` "Thông báo của Aha đang bị tắt." và nút "Mở cài đặt thông báo". Nút này mở `Settings.ACTION_APP_NOTIFICATION_SETTINGS` và giữ cờ L6 (`ExternalFlowGuard`) cho tới khi quay lại.
- `SettingsViewModel`:
  - `reminder: StateFlow<ReminderRow>` (số ngày và `notificationsAllowed`);
  - `setReminderDays(days)`: lưu rồi gọi `ReminderScheduler.sync`;
  - quay lại màn (resume, đã có) thì đọc lại `NotificationAccess`.

**Acceptance criteria:**
- [x] Mặc định dòng hiện "Sau 30 ngày". Chọn "45 ngày" → Lưu → "Sau 45 ngày", `app_setting` = "45", `sync(true)`. Chọn "Tắt" → "Tắt", `sync(false)`.
- [x] Không có quyền và đang bật → dòng phụ "Chưa cho phép thông báo"; hộp thoại có cảnh báo và nút; chọn "Tắt" trong hộp thoại thì cảnh báo ẩn.
- [x] Bấm nút → intent `ACTION_APP_NOTIFICATION_SETTINGS` đúng gói, `ExternalFlowGuard.inProgress` bật; quay lại → cờ tắt, dòng cập nhật.
- [x] Giá trị trong `app_setting` đổi từ nơi khác (khôi phục file có "60") → dòng hiện "Sau 60 ngày" (Flow).

- Ghi chú: nút "Mở cài đặt thông báo" mở intent qua `StartActivityForResult`; lúc quay lại thì tắt cờ L6 và đọc lại quyền. `notificationSettingsIntent` có test riêng. `SettingsScreen.kt` từ 263 lên 306 dòng (tham số và chỗ nối hộp thoại); phần giao diện mới nằm ở `ReminderSettings.kt` (160 dòng). Chưa tách `SettingsRoute` ra file riêng vì đó là sửa code cũ ngoài phạm vi.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.settings.*"` + cổng.

**Blocked by:** T1, T5.

**Files likely touched:** `presentation/settings/ReminderSettings.kt` (mới), `SettingsScreen.kt`, `SettingsViewModel.kt`, `strings.xml`, `SettingsScreenTest.kt`, `SettingsViewModelTest.kt`.

**Estimated scope:** M.

#### Task 9: Hỏi quyền thông báo (R7)

**Description:**
- `presentation/settings/NotificationPermissionPrompt.kt` (mới):
  - hộp thoại "Cho phép Aha nhắc cập nhật?" / "Aha gửi thông báo khi đã {N} ngày bạn chưa cập nhật nhanh. Thông báo không có số tiền." / "Để sau" / "Cho phép";
  - "Cho phép" → `ActivityResultContracts.RequestPermission(POST_NOTIFICATIONS)`, giữ cờ L6 trong lúc hộp thoại hệ thống mở;
  - kết quả nào cũng gọi `onDone`.
- Hiện khi đủ ba điều kiện: API ≥ 33, chưa được cấp quyền, và **chưa từng hỏi** (khoá riêng máy, xem Open Questions 1). Hỏi một lần thì ghi nhớ; từ chối thì không tự hỏi lại.
- L1 (`SetPinScreen.kt`): sau bước vân tay, trước `onFinished`, nếu nhắc đang bật thì hiện prompt (N lấy từ T1).
- S-S1: sau khi lưu một số ngày trong hộp thoại (T8) → hiện prompt theo cùng điều kiện.
- Android 8–12: không có prompt, chỉ dựa vào R3d.

**Acceptance criteria:**
- [x] API 33 (Robolectric `@Config(sdk = [33])`), đặt PIN xong → sau bước vân tay là hộp thoại giải thích. "Cho phép" → yêu cầu quyền hệ thống được phát. "Để sau" → vào S0, không hỏi hệ thống.
- [x] Đã hỏi một lần → lần đặt lại số ngày ở S-S1 không hiện prompt nữa; dòng vẫn báo "Chưa cho phép thông báo" nếu bị từ chối.
- [x] API 32 → không có prompt ở L1.

- Ghi chú:
  - Quyết định hiện prompt nằm ở `domain/reminder/NotificationPrompt.kt` (`daysToAsk`, `onLater`, `onAsk`, `onAnswered`); `NotificationAccess` thêm `canAsk()` (API ≥ 33 và chưa cấp quyền).
  - "Để sau" và "Cho phép" đều ghi `notification_prompt_shown`, nên không tự hỏi lại.
  - Prompt vẽ ở `SetPinRoute` và `SettingsRoute`; `SettingsScreen` không thêm tham số.
  - Robolectric chạy theo targetSdk 37, nên `AppLockGateFlowTest` và `AppLockAcceptanceFlowTest` cấp sẵn `POST_NOTIFICATIONS` trong `@Before`; R7 có test riêng `SetPinNotificationFlowTest`.

**Verification:** `./gradlew testDebugUnitTest --tests "*NotificationPermissionPromptTest" --tests "com.aha.wealth.presentation.lock.*"` + cổng.

**Blocked by:** T8.

**Files likely touched:** `presentation/settings/NotificationPermissionPrompt.kt` (mới), `presentation/lock/SetPinScreen.kt`, `presentation/settings/ReminderSettings.kt`, `DeviceSettingsStore.kt` (khoá đã hỏi), `strings.xml`, test.

**Estimated scope:** M.

### Phase 5: Nghiệm thu

#### Task 11: Luồng nghiệm thu và kiểm trên máy

**Description:**
- Flow test (Hilt):
  1. bánh răng ở S0 mở S-S1, thứ tự nhóm Hiển thị → Bảo mật → Nhắc nhở → Dữ liệu → Giới thiệu;
  2. đổi "45 ngày" → dòng đổi;
  3. mở `MainActivity` với đích → khoá → cập nhật nhanh (đã có ở T6, chỉ tham chiếu).
- Kiểm trên máy (bật `stay awake` khi test, tắt khi xong; sao lưu DB trước, khôi phục sau):
  - **Quyền:** đặt PIN lần đầu trên Android 13+ → hộp thoại giải thích → hộp thoại hệ thống; từ chối → dòng cảnh báo, nút mở cài đặt thông báo, bật rồi quay lại → cảnh báo biến mất.
  - **Thông báo thật:**
    - dữ liệu có lượt cập nhật nhanh 30 ngày trước (sửa `saved_at` trên bản sao DB);
    - xoá `no_backup/androidx.work.workdb*`, mở app trong khung 09:00–21:00 → thông báo "Đã 30 ngày bạn chưa cập nhật";
    - chạm khi app đã tắt → màn khoá → cập nhật nhanh;
    - lưu cập nhật nhanh → thông báo bị gỡ.
  - **Khôi phục:** khôi phục file có `update_reminder_days = 60` → dòng "Sau 60 ngày".
  - **Giao diện:** S-S1 và các hộp thoại ở chế độ sáng và tối.

**Acceptance criteria:**
- [x] Mọi Success Criteria của spec đã có test hoặc đã kiểm trên máy (bảng đối chiếu dưới).
- [x] Database vẫn version 8; manifest không `INTERNET`; thông báo không chứa số tiền hay tên.
- [x] Độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.

- Kết quả (08/12/2026):
  - Flow test `SettingsAcceptanceFlowTest` (API 33):
    - năm nhóm đúng thứ tự;
    - "45 ngày" → hộp thoại R7 → "Để sau" → "Sau 45 ngày" và "Chưa cho phép thông báo"; lần chọn sau không hỏi lại;
    - giá trị 60 từ nơi khác → "Sau 60 ngày";
    - dòng "Sao lưu tự động" mở S-B4.
  - Cổng xanh. Độ phủ `domain` + `data`: 97,5% dòng, 92,1% nhánh. DB version 8, manifest không `INTERNET`.
  - Trên máy (Android 15, API 35; 15:45–15:53, trong khung giờ):
    - đặt PIN → hộp thoại giải thích → hộp thoại hệ thống → "Không cho phép" → S0;
    - S-S1 có dòng cảnh báo; "Mở cài đặt thông báo" mở cài đặt Android, app không khoá; bật rồi quay lại → cảnh báo biến mất;
    - "45 ngày" sau khi đã hỏi → không hỏi lại;
    - DB có lượt cập nhật nhanh 30 ngày trước, xoá hàng đợi WorkManager, mở app → thông báo "Đã 30 ngày bạn chưa cập nhật", không có số tiền;
    - tiến trình đã tắt (`am kill`), chạm thông báo → màn khoá → cập nhật nhanh;
    - lưu cập nhật nhanh khi thông báo đang hiện → thông báo bị gỡ;
    - `update_reminder_days = 60` trong DB rồi mở lại app (thay cho khôi phục file, vì khôi phục cũng thay file DB rồi khởi động lại) → "Sau 60 ngày";
    - S-S1, hộp thoại "Nhắc cập nhật" (có cảnh báo) và hộp thoại R7 ở chế độ sáng và tối.
  - Máy đã trả về trạng thái cũ (DB cùng checksum, quyền chưa cấp, `stay_on_while_plugged_in` = 0).
  - Lưu ý: `force-stop` gỡ luôn thông báo của app, nên bước "app đã tắt" dùng `am kill` sau khi về màn hình chính.

**Verification:** cổng đầy đủ + kiểm tay trên máy.

**Blocked by:** T1–T10.

**Files likely touched:** test flow mới trong `app/src/test/java/com/aha/wealth/presentation/settings/`, `docs/plans/f-019-settings/plan.md`.

**Estimated scope:** S.

### Checkpoint: Xong
- [x] Mọi Success Criteria của spec đã có test hoặc đã kiểm trên máy.
- [x] Người dùng duyệt trước khi mở PR. — Đã qua: PR đã được duyệt và merge (MVP release, 09/12/2026).

## Đối chiếu Success Criteria của spec

| Tiêu chí | Task |
|---|---|
| Bánh răng ở S0 mở S-S1, năm nhóm theo thứ tự, dòng chỉ hiện khi chức năng đã có | Đã có (F-008) + T8, T10, T11 |
| "Phiên bản" = `versionName`, "Cấu trúc dữ liệu" = version DB | Đã có (`SettingsScreenTest`) |
| Không có dòng tiền tệ, ngôn ngữ, định dạng, giao diện | Đã có; T11 kiểm lại |
| Chân trang "Dữ liệu chỉ nằm trên máy này. …" | Đã có |
| Đặt PIN trên Android 13+ → hộp thoại giải thích → hộp thoại hệ thống | T9, T11 |
| Từ chối → "Chưa cho phép thông báo"; "Mở cài đặt thông báo"; quay lại thì cảnh báo biến mất | T8, T9, T11 |
| 30 ngày, 10:00, có tài sản → "Đã 30 ngày…"; cùng ngày không báo lại; 7 ngày sau "Đã 37 ngày…" | T2, T3, T5, T11 |
| 22:00 không báo; "Tắt" không báo; không có tài sản theo dõi không báo | T2, T3 |
| Chạm thông báo khi app tắt → màn khoá → cập nhật nhanh | T4, T6, T11 |
| Lưu cập nhật nhanh → thông báo bị gỡ, mốc mới từ hôm nay | T7, T3 |
| "45 ngày" → "Sau 45 ngày"; khôi phục file có 60 → "Sau 60 ngày" và lịch theo 60 | T1, T5, T8, T11 |
| Database có bảng `app_setting`, migration, schema, test migration | Đã có (`Migration5To6`, F-009) |
| Cổng xanh, độ phủ ≥ 90% / 80% | mọi task |
| Manifest không `INTERNET`, test manifest khớp danh sách | T4 |
| Kiểm trên máy sáng / tối | T11 |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| WorkManager không cho ép chạy việc định kỳ chưa tới hạn (đã thấy ở F-017) | Med: khó kiểm thông báo thật trên máy | Việc định kỳ không có `initialDelay`, nên lần đầu chạy ngay khi được xếp. Trên máy: xoá hàng đợi WorkManager rồi mở app. |
| `AhaApplication.onCreate` chạy cả trong tiến trình của worker; đồng bộ lịch mỗi lần khởi động | Low | `KEEP` không đổi việc đang có; đọc một dòng `app_setting` trên scope nền, không chặn luồng chính. |
| R6 khi app đang chạy nền nhưng đã khoá | Med: có thể vào cập nhật nhanh trước khi mở khoá | `AhaApp` chỉ được vẽ khi `Unlocked`, đích được đọc trong `AhaApp`; flow test của T6 kiểm cả hai trường hợp. |
| Robolectric và quyền chạy lúc dùng (API 33) | Low | Kiểm việc phát yêu cầu (`ShadowActivity` / launcher đồ giả). Hộp thoại hệ thống thật kiểm trên máy (T11). |
| `SettingsScreen.kt` đã 263 dòng | Low | Phần mới ở file riêng (T8, T9); T10 chỉ đổi thứ tự dòng. |

## Open Questions

1. **"Chưa từng hỏi quyền" (R7, hộp thoại S-S1) cần một khoá riêng máy.** Spec chỉ thêm `last_reminder_at` vào `DeviceSettingsStore`. Android không cho biết đã từng hỏi hay chưa: `shouldShowRequestPermissionRationale` trả sai cả lúc chưa hỏi lẫn lúc bị từ chối hẳn. **Đã chốt (2026-12-08):** thêm khoá `notification_prompt_shown` (Boolean) vào `DeviceSettingsStore`. Khoá này không đi theo backup vì quyền là của từng máy.
2. **Thứ tự nhóm "Dữ liệu".** Hiện là Ngưỡng → Nhóm → Sao lưu (thứ tự các chức năng được làm); spec ghi Sao lưu và khôi phục → Sao lưu tự động → Ngưỡng → Nhóm. **Đã chốt (2026-12-08):** theo spec (T10).
3. **Dòng "Sao lưu tự động" trong S-S1.** F-017 chỉ đặt lối vào trong S-B1. Spec F-019 có dòng này ở S-S1. **Đã chốt (2026-12-08):** thêm (T10), giữ cả lối vào trong S-B1.
