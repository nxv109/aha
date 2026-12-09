# Implementation Plan: F-017 — Backup / restore (kèm F-023 tự sao lưu định kỳ)

**Trạng thái:** Đã duyệt 2026-12-07 (bản tóm tắt; chọn theo đề xuất ở các Open Questions).

Spec: [`docs/specs/f-017-backup-restore/spec.md`](../../specs/f-017-backup-restore/spec.md) (rev 1, đã duyệt 2026-12-06) · Spec liên quan: [`f-018`](../../specs/f-018-app-lock/spec.md) (`DeviceSettingsStore`, cờ L6, màn khoá), [`f-005`](../../specs/f-005-quick-update/spec.md) (màn kết quả, B10), [`f-019`](../../specs/f-019-settings/spec.md) (màn Cài đặt) · Plan trước: [`f-018`](../f-018-app-lock/plan.md)

## Overview

File backup `.aha` là bản chụp SQLite mã hoá AES-256-GCM (khoá PBKDF2 600.000 vòng). Người dùng:
1. **Xuất** (S-B1, S-B2): đặt mật khẩu, lưu qua trình chọn file Android, có dòng "Sao lưu gần nhất" và nút "Sao lưu ngay" ở màn kết quả cập nhật nhanh.
2. **Khôi phục** (S-B3): chọn file, nhập mật khẩu, app kiểm mật khẩu / phiên bản / toàn vẹn trên DB tạm, hỏi xác nhận, tự lưu dữ liệu hiện tại, thay DB an toàn trước sự cố, khởi động lại. Có "Quay lại dữ liệu trước lần khôi phục".
3. **Tự sao lưu** (F-023, Could; S-B4): WorkManager ghi file vào thư mục đã chọn hằng tuần / hằng tháng, giữ 5 bản.

Không đổi cấu trúc database (vẫn version 8): file backup là bản chụp của chính file SQLite nên mọi bảng, kể cả `app_setting`, tự nằm trong backup.

Thứ tự làm:
1. Ba nền độc lập: chụp DB, định dạng + mật mã, thay DB an toàn (T1, T2, T6).
2. Xuất (T3, T4) và đọc / kiểm file (T5).
3. Khôi phục (T7, T8) và nhắc backup (T9).
4. Tự sao lưu: lưu trữ + Keystore (T10), WorkManager (T11), màn (T12).
5. Nghiệm thu và kiểm trên máy (T13).

**Phụ thuộc ngoài plan (F-018 phải xong trước):**
- F-018 T2 (`DeviceSettingsStore`, `DeviceSettings`) trước T3.
- F-018 T5 (`AppLockGate`) và T7 (`ExternalFlowGuard`, L6) trước T4.
- F-018 T12 chạm `SettingsScreen.kt` (nhóm "Bảo mật"); T4 và T12 của plan này thêm vào nhóm "Dữ liệu", khác chỗ nhưng cùng file: làm tuần tự.

T1, T2, T5, T6 không phụ thuộc F-018, có thể làm song song với F-018.

## Hiện trạng repo (đã kiểm 2026-12-07 trên nhánh `feat/f-014-reports`, base `main` d89925c)

**Database**
- **Room 3** (`androidx.room3` 3.0.3) + `BundledSQLiteDriver` (`androidx.sqlite:sqlite-bundled` 2.7.1); `core/database/AhaDatabase.kt`: `AHA_DATABASE_VERSION = 8`, `exportSchema = true`, 9 entity (Platform, AssetCategory, Asset, Valuation, QuickUpdate, AppSetting, Goal, GoalAllocation, Transaction).
- Migration `Migration1To2` … `Migration7To8` (`core/database/`), đăng ký trong `withAhaSetup()` (`AhaDatabaseSetup.kt`, cùng `addCallback(DefaultCategorySeed)`).
- `DatabaseModule.kt` dựng singleton: `Room.databaseBuilder<AhaDatabase>(context, context.getDatabasePath("aha.db").absolutePath)`, `setDriver(BundledSQLiteDriver())`, `setQueryCoroutineContext(Dispatchers.IO)`. Không có chỗ nào đóng / dựng lại DB.
- `app/schemas/com.aha.wealth.core.database.AhaDatabase/1.json` … `8.json`. Test migration `Migration1To2Test` … `Migration7To8Test` dùng `MigrationTestHelper(instrumentation, file = context.getDatabasePath(...), driver = BundledSQLiteDriver(), databaseClass = AhaDatabase::class)` trên file thật (Robolectric). `SqliteDriverSmokeTest` là mẫu dùng driver thô: `BundledSQLiteDriver().open(path).prepare(sql).step()`.
- Chưa có `src/test/resources`; không có `androidTest`.
- `AhaApplication.kt` chỉ có `@HiltAndroidApp`; `AndroidManifest.xml` không có quyền nào, `allowBackup="false"`.

**Giao diện**
- Màn Cài đặt đã có: `presentation/settings/SettingsScreen.kt` (nhóm Dữ liệu có `NavRow` ngưỡng cũ và nhóm), route `settings` ở `core/navigation/SettingsNavigation.kt`. Các màn con đăng ký thêm route trong `settingsGraph`.
- Màn kết quả F-005: `presentation/quickupdate/QuickUpdateSaved.kt`: `SavedSummary(summary, onDone, swingStatuses, swingActions)`; `BigSwingCard` rồi nút "Xong" (`quick_update_done`). Test: `QuickUpdateScreenTest.kt`, `QuickUpdateFlowTest.kt`.
- Snackbar: `remember { SnackbarHostState() }` + `SnackbarHost` (mẫu `DashboardRoute.kt:67`); hộp thoại: `AlertDialog` (mẫu `settings/stale/StaleThresholdDialogs.kt`); sheet: `ModalBottomSheet` (mẫu `asset/detail/ValuationSheet.kt`).
- `Clock` (`core/common/Clock.kt`) và `@DefaultDispatcher` có sẵn.

**Test**
- `@HiltAndroidTest`, `@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")`, `createAndroidComposeRule<MainActivity>()`; `InMemoryDatabaseModule` thay `DatabaseModule`.
- Kover: `domain` + `data`, ≥ 90% dòng, ≥ 80% nhánh. `data/backup/**` được đo.
- `NoPermissionsManifestTest` (F-018 T1 đổi thành `ManifestPermissionsTest`, danh sách cho phép).
- `androidx.work`, `hilt-work`, `work-testing` chưa có trong `libs.versions.toml`.

## Architecture Decisions

- **B1 chụp DB:** thử `VACUUM INTO` qua kết nối thứ hai (`BundledSQLiteDriver().open(path)`) trên file `aha.db` khi Room đang mở. Lùi sang `PRAGMA wal_checkpoint(FULL)` + chép file nếu Room 3 khoá chéo. **Quyết định ghi lại ở T1.**
- **B3.5 kiểm file:** giải mã ra file tạm trong `cacheDir`, mở bằng Room + `withAhaSetup()` (cùng bộ migration), `PRAGMA integrity_check` = `ok`, `PRAGMA foreign_key_check` rỗng, đếm dòng từng bảng; rồi `VACUUM INTO aha.db.restore` để file thay vào là một file đơn, đã ở version hiện tại, không kèm WAL. Không bước nào đụng `aha.db`.
- **B6 làm nốt việc thay DB ở `AhaApplication.onCreate`, trước `super.onCreate()`** (spec ghi `DatabaseModule`): test thay `DatabaseModule` bằng `InMemoryDatabaseModule`, nên đặt ở module thì không có luồng nào chạm tới. Logic nằm ở `DatabaseSwapper`, test riêng trên file thật. Ý nghĩa của spec giữ nguyên: chạy trước khi Room mở.
- **Khởi động lại tiến trình sau khôi phục:** `startActivity(launch intent, NEW_TASK | CLEAR_TASK)` rồi thoát tiến trình; nếu máy thật rơi intent thì dùng một activity phụ ở tiến trình riêng. Không thêm thư viện. Quyết định ở spike T6.
- **Lời nhắn sau khi khôi phục** ("Đã khôi phục từ {tên file}", "Đã quay lại dữ liệu trước lần khôi phục") nhớ qua lần khởi động bằng khoá `restore_notice` trong `DeviceSettingsStore` (đọc xong thì xoá). Spec chưa có khoá này; ghi bổ sung vào bảng khoá của spec khi làm T7.
- **Fixture backup cũ dựng lúc chạy test** bằng `MigrationTestHelper.createDatabase(2)` từ `app/schemas/.../2.json`, rồi `DatabaseSnapshotter` + `BackupCipher`; không commit file nhị phân. Mỗi lần lên version DB thêm một dòng test.
- **Domain không import `android.*`:** đọc / ghi qua interface `BackupStorage` (luồng byte), đồng hồ qua `Clock`. Lớp Android (`DocumentStorage` SAF, `KeystorePasswordVault`) mỏng, nằm sau interface.
- **Mã hoá chỉ dùng `javax.crypto` và Android Keystore**; số vòng PBKDF2 inject được để test dùng số nhỏ.
- **S-B2 là một composable dùng lại được** (nhận trạng thái và callback), để T9 mở nó từ màn kết quả cập nhật nhanh mà không đi qua S-B1.
- **Mỗi file code dưới 200 dòng.**

## Dependencies

| Wave | Task | Blocked by | Parallel with |
|------|------|------------|---------------|
| 0 | T1 `DatabaseSnapshotter` (chốt B1) | - | T2, T6 |
| 0 | T2 Định dạng `.aha` + `BackupCipher` | - | T1, T6 |
| 0 | T6 `DatabaseSwapper` (B6) + khởi động lại tiến trình | - | T1, T2 |
| 1 | T3 Xuất: `ExportBackupUseCase`, mật khẩu B2, `last_backup_at` | T1, T2, F-018 T2 | T5 |
| 1 | T5 Đọc và kiểm file (B3) | T1, T2 | T3 |
| 2 | T4 S-B1 + S-B2: màn, sheet xuất, route, hàng trong Cài đặt | T3, F-018 T5, F-018 T7 | T7, T10 |
| 2 | T7 Khôi phục (B4–B6), quay lại (B8), đi vòng B9 | T5, T6 | T4, T10 |
| 2 | T10 `BackupRetention`, `KeystorePasswordVault`, `AutoBackupSettings` | T3 | T4, T7 |
| 3 | T8 S-B3: luồng khôi phục + hàng ở S-B1 | T4, T7 | T9, T11 |
| 3 | T9 B10: "Sao lưu gần nhất" + "Sao lưu ngay" | T4 | T8, T11 |
| 3 | T11 WorkManager + `hilt-work`, `AutoBackupWorker`, manifest | T10 | T8, T9 |
| 4 | T12 S-B4: bật / tắt sao lưu tự động, ba dòng lỗi | T4, T11 | - |
| 5 | T13 Nghiệm thu và kiểm trên máy | all | - |

Critical path: T1 → T3 → T10 → T11 → T12 → T13

Chung file khi làm song song: T4, T8, T12 cùng sửa `BackupScreen.kt` (S-B1) và `SettingsNavigation.kt`; T8 và T9 khác file; T11 và F-018 chung `ManifestPermissionsTest.kt` (chỉ mở rộng danh sách).

## Task List

### Phase 1: Nền mật mã và thay DB

#### Task 1: `DatabaseSnapshotter` — chốt cách chụp DB (B1)

**Description:**
- `data/backup/DatabaseSnapshotter.kt` (mới): `snapshot(dbFile, target)` dùng `VACUUM INTO` qua `BundledSQLiteDriver().open(path)` trên file `aha.db` khi Room đang mở và có ghi dở trong WAL; `verify(file)` = `PRAGMA integrity_check` = `ok` và `PRAGMA foreign_key_check` rỗng.
- File tạm trong `cacheDir`, xoá trong `finally` kể cả khi lỗi.
- Nếu `VACUUM INTO` không chạy được cùng Room 3 (khoá chéo, lỗi trong transaction), lùi sang `wal_checkpoint(FULL)` + chép file trong một transaction đọc. **Ghi quyết định cùng bằng chứng vào mục "Quyết định B1" cuối plan này.**

**Acceptance criteria:**
- [x] Bản chụp của DB đang mở (Room ghi dở) có đủ số dòng từng bảng và `integrity_check` = `ok`.
- [x] Chụp lỗi (đường dẫn không ghi được) → ném lỗi có kiểu, file tạm không còn.
- [x] Quyết định B1 đã ghi vào plan.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "com.aha.wealth.data.backup.DatabaseSnapshotterTest"`
- [x] Cổng đầy đủ: `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Blocked by:** None — can start now.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/data/backup/DatabaseSnapshotter.kt` (mới)
- `app/src/test/java/com/aha/wealth/data/backup/DatabaseSnapshotterTest.kt` (mới)
- `docs/plans/f-017-backup-restore/plan.md` (ghi quyết định B1)

**Estimated scope:** S.

#### Task 2: Định dạng `.aha` và `BackupCipher`

**Description:**
- `domain/backup/BackupError.kt` (mới): `sealed` `NotAhaFile`, `NewerApp`, `WrongPassword`, `Corrupt`.
- `data/backup/BackupFileFormat.kt` (mới): đọc / ghi định dạng 1 theo bảng của spec (`AHAB`, version định dạng 1, version DB 2 byte big-endian, lúc tạo 8 byte, số vòng 4 byte, salt 16 byte, nonce + khối kiểm khoá 12 + 29 byte, nonce thân 12 byte, thân); `readHeader(source)` trả `null` nếu không phải file `.aha`; toàn bộ phần đầu là AAD của phần thân.
- `data/backup/BackupCipher.kt` (mới): PBKDF2WithHmacSHA256 (UTF-8) + AES-256-GCM, số vòng inject được (mặc định 600.000); khối kiểm khoá là chuỗi cố định `aha-key-check`.
- Không log mật khẩu, salt, khoá hay nội dung (B13).

**Acceptance criteria:**
- [x] Ghi rồi đọc lại ra đúng thân và đúng phần đầu.
- [x] Đổi 1 byte ở phần đầu hoặc phần thân → `Corrupt`; khối kiểm khoá lỗi → `WrongPassword`.
- [x] File 3 byte, file `.xlsx`, phiên bản định dạng lạ → `NotAhaFile`.
- [x] `readHeader` đọc được phiên bản cấu trúc và ngày tạo **không cần** mật khẩu.
- [x] Mật khẩu có ký tự Unicode (tiếng Việt có dấu) mã hoá và giải mã đúng.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "com.aha.wealth.data.backup.*" --tests "com.aha.wealth.domain.backup.*"`
- [x] Cổng đầy đủ.

**Blocked by:** None — can start now.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/backup/BackupError.kt` (mới)
- `app/src/main/java/com/aha/wealth/data/backup/BackupFileFormat.kt`, `BackupCipher.kt` (mới)
- `app/src/test/java/com/aha/wealth/data/backup/BackupFileFormatTest.kt`, `BackupCipherTest.kt` (mới)

**Estimated scope:** M.

#### Task 6: `DatabaseSwapper` và khởi động lại tiến trình (B6)

**Description:**
- `data/backup/DatabaseSwapper.kt` (mới):
  - `stage(restoreFile)` ghi `aha.db.restore` rồi cờ `restore_pending` (thứ tự này để mất điện giữa chừng không để lại cờ mà thiếu file);
  - `completePending(dbDir)`: thấy cờ → xoá `aha.db-wal`, `aha.db-shm`, đổi tên `aha.db.restore` thành `aha.db`, xoá cờ; thiếu file thì xoá cờ, không đụng `aha.db`.
- `AhaApplication.onCreate` gọi `completePending` **trước** `super.onCreate()` (trước khi Hilt dựng Room).
- `RestartApp` (Android): `startActivity(launch intent, NEW_TASK | CLEAR_TASK)` rồi thoát tiến trình. **Spike trên máy thật** (Android 13+): intent có sống sau khi thoát không; nếu không, dùng activity phụ ở tiến trình riêng. Ghi kết quả vào mục "Quyết định khởi động lại" cuối plan.

**Acceptance criteria:**
- [x] Mô phỏng dừng ở từng bước (sau khi ghi `aha.db.restore`, sau khi ghi cờ, sau khi xoá `-wal`, sau khi đổi tên): lần mở sau luôn ra DB mới hoàn chỉnh hoặc DB cũ nguyên vẹn, không nửa cũ nửa mới.
- [x] Gọi `completePending` khi không có cờ → không đổi gì.
- [x] Trên máy thật: bấm khôi phục (cầu nối tạm hoặc test thủ công) → app tự mở lại, không kẹt.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "com.aha.wealth.data.backup.DatabaseSwapperTest"`
- [x] Cổng đầy đủ; spike trên máy thật (bật `stay awake` khi test, tắt khi xong).

**Blocked by:** None — can start now.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/data/backup/DatabaseSwapper.kt` (mới)
- `app/src/main/java/com/aha/wealth/data/backup/RestartApp.kt` (mới)
- `app/src/main/java/com/aha/wealth/AhaApplication.kt`
- `app/src/test/java/com/aha/wealth/data/backup/DatabaseSwapperTest.kt` (mới)

**Estimated scope:** M.

### Checkpoint: Nền
- [x] Cổng xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh. — Đã qua: cổng xanh lúc merge (MVP release, 09/12/2026).
- [x] Quyết định B1 và cách khởi động lại đã ghi vào plan. — Đã qua: ghi ở "Quyết định B1" và "Quyết định khởi động lại tiến trình" cuối plan (MVP release, 09/12/2026).

### Phase 2: Xuất file

#### Task 3: Xuất — `ExportBackupUseCase`

**Description:**
- `domain/backup/PasswordRules.kt` (mới, B2): ít nhất 8 ký tự, nhập hai lần khớp, không giới hạn trên.
- `domain/backup/BackupStorage.kt` (interface luồng byte), `BackupCounts.kt` (số tài sản, nền tảng, mốc định giá, giao dịch, mục tiêu), `ExportBackupUseCase.kt`: chụp (T1) → mã hoá (T2) → ghi qua `BackupStorage` → xoá tạm trong `finally`. Chạy ngoài luồng giao diện (B14).
- `DeviceSettings` thêm `last_backup_at` (đọc / ghi qua `DeviceSettingsStore` của F-018 T2). Thành công → `last_backup_at = now` (`Clock`).
- `data/backup/RoomBackupCounter.kt` (mới): đếm dòng từng bảng cho S-B1 và hộp thoại B4.

**Acceptance criteria:**
- [x] B2 ở biên: 7 ký tự → lỗi "ít nhất 8"; 8 → hợp lệ; hai lần khác nhau → lỗi "không khớp".
- [x] Ghi thành công → `last_backup_at = now`; ghi lỗi → `last_backup_at` không đổi, file tạm xoá.
- [x] File ghi ra mở được bằng `BackupFileFormat` + mật khẩu đã dùng; không ghi mật khẩu ở bất kỳ đâu (kiểm store và log).
- [x] `BackupCounts` đếm đúng trên bộ mẫu đủ mọi bảng.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.backup.*" --tests "com.aha.wealth.data.backup.*"`
- [x] Cổng đầy đủ.

**Blocked by:** T1, T2, F-018 T2.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/backup/PasswordRules.kt`, `BackupStorage.kt`, `BackupCounts.kt`, `ExportBackupUseCase.kt` (mới)
- `app/src/main/java/com/aha/wealth/data/backup/RoomBackupCounter.kt`, `BackupDataModule.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/lock/DeviceSettings.kt`, `app/src/main/java/com/aha/wealth/core/security/DeviceSettingsStore.kt` (F-018, thêm khoá)
- `app/src/test/java/com/aha/wealth/domain/backup/*Test.kt`, `app/src/test/java/com/aha/wealth/data/backup/*Test.kt` (mới)

**Estimated scope:** M. (Quá 5 file mã: tách `PasswordRules` ra task riêng nếu mệt.)

#### Task 4: S-B1 và S-B2 — màn Sao lưu và sheet xuất file

**Description:**
- `presentation/settings/backup/BackupScreen.kt` (S-B1, route `settings/backup`): thanh trên "Sao lưu và khôi phục"; thẻ "Sao lưu gần nhất" (dd/MM/yyyy + "{N} ngày trước" / "Hôm nay" / "Chưa sao lưu lần nào"); dải cảnh báo (`warning`); dòng "Xuất file sao lưu" với dòng phụ "{a} tài sản · {b} nền tảng · {c} mốc định giá" (+ "· {d} giao dịch · {e} mục tiêu" khi có); chân trang. Dòng "Khôi phục từ file", "Quay lại…" và "Sao lưu tự động" do T8 và T12 thêm.
- `ExportBackupSheet.kt` (S-B2): `ModalBottomSheet` màu `surface`; tên file `aha-backup-yyyy-MM-dd.aha` (chỉ đọc); hai ô mật khẩu che ký tự + nút hiện / ẩn ("Hiện mật khẩu" / "Ẩn mật khẩu"), tắt gợi ý và tự điền; "Chọn nơi lưu" kiểm khi bấm, sau lần đầu lỗi cập nhật khi sửa ("Mật khẩu cần ít nhất 8 ký tự." / "Hai lần nhập không khớp."); trình chọn qua `ACTION_CREATE_DOCUMENT` (`application/octet-stream`) bao `ExternalFlowGuard` (F-018 L6); huỷ trình chọn → về sheet, giữ mật khẩu; ghi xong → "Đang tạo file sao lưu…" rồi snackbar "Đã lưu {tên file}"; lỗi ghi → "Không lưu được file. Thử chọn nơi khác."; đóng sheet xoá mật khẩu khỏi ViewModel.
- `data/backup/DocumentStorage.kt`: triển khai `BackupStorage` bằng SAF (`ContentResolver`).
- Route `settings/backup` trong `SettingsNavigation.kt`; hàng "Sao lưu và khôi phục" (dòng phụ "Lần gần nhất dd/MM/yyyy" / "Chưa sao lưu lần nào") trong nhóm "Dữ liệu" của `SettingsScreen.kt`.
- Sheet nhận trạng thái và callback, không biết nó đang ở màn nào (T9 dùng lại). Chuỗi mới vào `strings.xml`.

**Acceptance criteria:**
- [x] 7 ký tự → "Mật khẩu cần ít nhất 8 ký tự."; hai lần khác nhau → "Hai lần nhập không khớp."
- [x] Hợp lệ → trình chọn file (tên gợi ý `aha-backup-{hôm nay}.aha`) → xong: snackbar "Đã lưu …"; S-B1 hiện "Sao lưu gần nhất {hôm nay} · Hôm nay".
- [x] Huỷ trình chọn → về sheet, mật khẩu còn nguyên; app không bị khoá khi quay lại (L6).
- [x] Đóng sheet → trạng thái mật khẩu trong ViewModel rỗng.
- [x] Đang tạo file: sheet hiện tiến trình, không cho bấm lại (B14).
- [x] `SettingsScreenTest` cũ vẫn xanh; hàng mới dẫn tới S-B1.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.settings.backup.*" --tests "*SettingsScreenTest"`
- [x] Cổng đầy đủ.
- [x] Ghi vào báo cáo: S-B1, S-B2 chưa kiểm bằng mắt, cần kiểm trên máy (T13). — Đã kiểm bằng mắt: A3 của MVP release, ảnh sáng / tối (09/12/2026).

**Blocked by:** T3, F-018 T5, F-018 T7.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/settings/backup/BackupScreen.kt`, `BackupViewModel.kt`, `ExportBackupSheet.kt`, `ExportBackupViewModel.kt` (mới)
- `app/src/main/java/com/aha/wealth/data/backup/DocumentStorage.kt` (mới)
- `app/src/main/java/com/aha/wealth/core/navigation/SettingsNavigation.kt`, `app/src/main/java/com/aha/wealth/presentation/settings/SettingsScreen.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/test/java/com/aha/wealth/presentation/settings/backup/*Test.kt` (mới)

**Estimated scope:** L (8+ file mã). Tách thành T4a (S-B1 + route + hàng Cài đặt) và T4b (S-B2 + `DocumentStorage`) nếu một task vượt một phiên; T4b blocked by T4a.

### Checkpoint: Xuất được
- [x] Cổng xanh; xuất ra file thật từ app (kiểm tay nhanh trên máy hoặc giả lập, mở được file bằng test đọc lại). — Đã qua: cổng xanh lúc merge; xuất file thật trên bản release ở S8 / T9 của MVP release, khôi phục lại khớp số (09/12/2026).

### Phase 3: Khôi phục

#### Task 5: Đọc và kiểm file (B3)

**Description:**
- `domain/backup/InspectBackupUseCase.kt` (mới): B3.1–2 trước khi hỏi mật khẩu: `readHeader` null → `NotAhaFile`; phiên bản cấu trúc > version của app → `NewerApp`; ngược lại `NeedsPassword(header, upgrades = header.schemaVersion < current)`. Version hiện tại qua `SchemaVersionProvider` (bản thật đọc `AHA_DATABASE_VERSION`).
- `data/backup/BackupVerifier.kt` (mới): B3.3–5: giải mã (khối kiểm khoá lỗi → `WrongPassword`; thân lỗi → `Corrupt`) → ghi DB tạm → mở bằng Room + `withAhaSetup()` (migration lỗi → `Corrupt`) → `integrity_check` và `foreign_key_check` (`DatabaseSnapshotter.verify`) → `BackupCounts` → `VACUUM INTO aha.db.restore`-đích. Dừng ở lỗi đầu tiên; không bước nào đụng DB thật; file tạm xoá trong `finally`.
- **Spike Room 3:** cách ép Room chạy migration và đọc `PRAGMA` trên file tạm; lối lùi: Room chỉ để chạy migration, `PRAGMA` qua driver thô.

**Acceptance criteria:**
- [x] Đúng thứ tự lỗi: file `.xlsx` → `NotAhaFile`; `schemaVersion = current + 1` → `NewerApp` (không hỏi mật khẩu); sai mật khẩu → `WrongPassword` (nhập lại được, không giới hạn lần); thân bị cắt → `Corrupt`; DB tạm hỏng `integrity_check` → `Corrupt`.
- [x] **Backup từ schema v2 nâng lên v8:** fixture dựng bằng `MigrationTestHelper.createDatabase(2)` → xuất → kiểm → số dòng đúng sau migration.
- [x] `aha.db` thật không đổi (so băm file trước và sau).
- [x] File tạm không còn sau mọi đường (thành công và từng loại lỗi).

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "*InspectBackup*" --tests "*BackupVerifier*"`
- [x] Cổng đầy đủ.

**Blocked by:** T1, T2.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/backup/InspectBackupUseCase.kt`, `SchemaVersionProvider.kt` (mới)
- `app/src/main/java/com/aha/wealth/data/backup/BackupVerifier.kt` (mới)
- `app/src/test/java/com/aha/wealth/domain/backup/InspectBackupUseCaseTest.kt`, `app/src/test/java/com/aha/wealth/data/backup/BackupVerifierTest.kt` (mới)

**Estimated scope:** M.

#### Task 7: Khôi phục, quay lại, đi vòng B9

**Description:**
- `domain/backup/RestoreBackupUseCase.kt` (mới): B3 (qua `InspectBackupUseCase` + `BackupVerifier`) → trả số bản ghi của file và của máy cho hộp thoại B4 → khi xác nhận: B5 chụp DB hiện tại (T1) vào `filesDir/pre-restore.db` (thay bản cũ, ghi `pre_restore_snapshot_at`; chụp lỗi → **không** ghi đè, báo lỗi) → B6 `DatabaseSwapper.stage` → ghi `restore_notice` ("Đã khôi phục từ {tên file}") → yêu cầu khởi động lại.
- `domain/backup/UndoRestoreUseCase.kt` (mới, B8): chỉ khi có `pre-restore.db`; stage nó (không tạo bản tự lưu mới), ghi `restore_notice` "Đã quay lại dữ liệu trước lần khôi phục"; sau khi thay thành công (đầu lần khởi động sau) xoá `pre-restore.db` và `pre_restore_snapshot_at = 0`.
- `DeviceSettings` thêm `pre_restore_snapshot_at`, `restore_notice`.
- PIN, vân tay và mọi khoá `DeviceSettingsStore` giữ nguyên (B7); chỉ DB được thay.

**Acceptance criteria:**
- [x] **Đi vòng B9:** dữ liệu mẫu đủ mọi bảng → xuất → xoá DB → khôi phục → so từng dòng từng bảng bằng nhau.
- [x] Chụp tự lưu lỗi → `aha.db.restore` không được ghi, cờ không bật.
- [x] Undo không hiện / không chạy khi không có `pre-restore.db`; sau undo thì `pre-restore.db` bị xoá và `pre_restore_snapshot_at = 0`.
- [x] Sau khôi phục, PIN và `biometric_enabled` không đổi.
- [x] Không log số tiền, tên tài sản, mật khẩu (B13).

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "*RestoreBackup*" --tests "*UndoRestore*" --tests "*RoundTrip*"`
- [x] Cổng đầy đủ.

**Blocked by:** T5, T6.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/backup/RestoreBackupUseCase.kt`, `UndoRestoreUseCase.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/lock/DeviceSettings.kt`, `app/src/main/java/com/aha/wealth/core/security/DeviceSettingsStore.kt` (thêm khoá)
- `app/src/test/java/com/aha/wealth/domain/backup/RestoreBackupUseCaseTest.kt`, `UndoRestoreUseCaseTest.kt` (mới)
- `app/src/test/java/com/aha/wealth/data/backup/BackupRoundTripTest.kt` (mới)

**Estimated scope:** M.

#### Task 8: S-B3 — luồng khôi phục và hàng ở S-B1

**Description:**
- `RestoreFlow.kt` (S-B3): chọn file qua `ACTION_OPEN_DOCUMENT` (`*/*`) bao `ExternalFlowGuard`.
  - Lỗi `NotAhaFile` / `NewerApp` / `Corrupt` → hộp thoại "Không thể khôi phục" đúng chữ từng loại, dòng cuối "Dữ liệu hiện tại không bị thay đổi.", nút "Chọn file khác" (mở lại trình chọn) và "Đóng".
  - File đọc được → sheet tiêu đề là tên file: "Tạo lúc HH:mm dd/MM/yyyy"; file cũ hơn app thì thêm "Bản sao lưu dùng cấu trúc cũ (v{x}). Aha sẽ nâng cấp lên v{y} khi khôi phục."; ô "Mật khẩu file", "Tiếp tục"; sai → "Mật khẩu không đúng." dưới ô, xoá ô; "Đang kiểm tra file…".
  - Kiểm xong → hộp thoại "Ghi đè toàn bộ dữ liệu?" với số bản ghi của file và của máy, "Huỷ" / "Ghi đè" (màu `error`); "Ghi đè" → "Đang khôi phục…" → T7 → khởi động lại.
- S-B1 thêm "Khôi phục từ file" ("Ghi đè toàn bộ dữ liệu hiện tại") và "Quay lại dữ liệu trước lần khôi phục" ("Bản tự lưu lúc HH:mm dd/MM/yyyy", chỉ khi `pre_restore_snapshot_at > 0`; xác nhận rồi gọi `UndoRestoreUseCase`).
- Sau khởi động lại: `restore_notice` còn thì sau khi qua màn khoá và vào S0, hiện snackbar rồi xoá khoá.

**Acceptance criteria:**
- [x] Ba hộp thoại lỗi đúng chữ từng loại và đều có "Dữ liệu hiện tại không bị thay đổi."; "Chọn file khác" mở lại trình chọn.
- [x] Sai mật khẩu → lỗi dưới ô, ô xoá, nhập lại được.
- [x] Hộp thoại xác nhận ghi đủ hai bộ số.
- [x] Trong lúc kiểm / khôi phục, màn hiện tiến trình và không cho bấm lại (B14).
- [x] "Quay lại dữ liệu trước…" hiện / không hiện đúng theo `pre_restore_snapshot_at`.
- [x] Snackbar sau khởi động lại hiện đúng chữ rồi biến mất; không hiện lại ở lần mở kế. (ViewModel có test; chữ snackbar trong `AhaApp` kiểm trên máy ở T13.)

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.settings.backup.*"`
- [x] Cổng đầy đủ.

**Blocked by:** T4, T7.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/settings/backup/RestoreFlow.kt`, `RestoreViewModel.kt`, `RestoreDialogs.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/settings/backup/BackupScreen.kt`
- `app/src/main/java/com/aha/wealth/presentation/AhaApp.kt` hoặc `DashboardRoute.kt` (chỗ hiện snackbar `restore_notice`)
- `app/src/main/res/values/strings.xml`
- `app/src/test/java/com/aha/wealth/presentation/settings/backup/RestoreFlowTest.kt`, `RestoreViewModelTest.kt` (mới)

**Estimated scope:** L. Tách `RestoreFlow` và hộp thoại thành hai task nếu vượt 200 dòng / file.

#### Task 9: B10 — nhắc backup sau cập nhật nhanh

**Description:** `QuickUpdateSaved.kt`: giữa `BigSwingCard` và nút "Xong" thêm dòng "Sao lưu gần nhất: dd/MM/yyyy" (hoặc "Chưa sao lưu lần nào") và nút "Sao lưu ngay" mở `ExportBackupSheet` (T4) ngay trên màn hiện tại. `QuickUpdateViewModel` (hoặc `QuickUpdateUiState.Saved`) đọc `last_backup_at`. Không đếm số thay đổi chưa sao lưu.

**Acceptance criteria:**
- [x] Màn kết quả có dòng và nút ở cả hai trường hợp (đã / chưa từng sao lưu).
- [x] "Sao lưu ngay" mở sheet xuất; xuất xong thì dòng cập nhật "Hôm nay". (Chữ theo spec B10: "Sao lưu gần nhất: dd/MM/yyyy", nên dòng đổi sang ngày hôm nay chứ không hiện chữ "Hôm nay".)
- [x] `QuickUpdateScreenTest`, `QuickUpdateFlowTest`, `QuickUpdateHideAmountsTest` cũ vẫn xanh (chỗ tạo `QuickUpdateViewModel` / `Saved`: `grep -rn "QuickUpdateUiState.Saved\|SavedSummary(" app/src` để đếm trước khi sửa chữ ký).

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.quickupdate.*"`
- [x] Cổng đầy đủ.

**Blocked by:** T4.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/quickupdate/QuickUpdateSaved.kt`, `QuickUpdateUiState.kt`, `QuickUpdateViewModel.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/test/java/com/aha/wealth/presentation/quickupdate/QuickUpdateScreenTest.kt`

**Estimated scope:** S.

### Checkpoint: Khôi phục (mốc F-017 Must xong)
- [x] Cổng xanh; đi vòng xuất → khôi phục → quay lại chạy trên Robolectric.
- [x] Có thể cắt PR đầu tại đây (Open Question 4); F-023 sang PR sau.
- [x] Review với người dùng trước khi làm F-023.

### Phase 4: Sao lưu tự động (F-023)

#### Task 10: `BackupRetention`, `KeystorePasswordVault`, `AutoBackupSettings`

**Description:**
- `domain/backup/BackupRetention.kt` (mới, B11): trong danh sách file của thư mục, giữ 5 file `aha-auto-*.aha` mới nhất theo tên (`aha-auto-yyyy-MM-dd-HHmm`), trả danh sách cần xoá; không bao giờ chọn file khác tên.
- `domain/backup/AutoBackupSettings.kt` (mới) + khoá `auto_backup_tree_uri`, `auto_backup_period` (`OFF` / `WEEKLY` / `MONTHLY`), `auto_backup_password`, `auto_backup_last_at`, `auto_backup_last_error` trong `DeviceSettings` / `DeviceSettingsStore`.
- `data/backup/KeystorePasswordVault.kt` (mới, B12): AES-GCM bằng khoá `aha_auto_backup` trong Android Keystore (không xuất được); `encrypt` / `decrypt`; khoá hỏng hoặc mất → `KEY_INVALID`; `clear` xoá mật khẩu và khoá Keystore.
- Tắt sao lưu tự động (use case `DisableAutoBackupUseCase`): huỷ việc định kỳ (qua interface `AutoBackupScheduler`, bản thật ở T11), xoá `auto_backup_password`, xoá khoá Keystore, thả quyền thư mục; file đã ghi giữ nguyên.

**Acceptance criteria:**
- [x] `BackupRetention`: 7 file `aha-auto-*` → trả 2 cái cũ nhất; thư mục có file `ghi-chu.txt` và `aha-backup-2026-01-01.aha` → không bao giờ nằm trong danh sách xoá.
- [x] Vault: mã hoá rồi giải mã ra đúng mật khẩu; khoá bị xoá → `KEY_INVALID`.
- [x] Tắt: mật khẩu và khoá Keystore bị xoá; `auto_backup_period = OFF`.
- [x] Khoá Keystore tạo ở dạng không xuất được ra ngoài máy; không log gì. (Khoá nằm sau `VaultKey`: bản Android dùng `KeyGenParameterSpec`; JVM không có AndroidKeyStore nên test dùng khoá trong bộ nhớ, bản Android kiểm trên máy ở T13.)

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "*BackupRetention*" --tests "*KeystorePasswordVault*" --tests "*DisableAutoBackup*"`
- [x] Cổng đầy đủ.

**Blocked by:** T3.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/backup/BackupRetention.kt`, `AutoBackupSettings.kt`, `DisableAutoBackupUseCase.kt`, `AutoBackupScheduler.kt` (interface, mới)
- `app/src/main/java/com/aha/wealth/data/backup/KeystorePasswordVault.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/lock/DeviceSettings.kt`, `app/src/main/java/com/aha/wealth/core/security/DeviceSettingsStore.kt`
- `app/src/test/java/com/aha/wealth/domain/backup/BackupRetentionTest.kt`, `app/src/test/java/com/aha/wealth/data/backup/KeystorePasswordVaultTest.kt` (mới)

**Estimated scope:** M.

#### Task 11: WorkManager, `AutoBackupWorker`, manifest

**Description:**
- `libs.versions.toml` + `app/build.gradle.kts`: `androidx.work:work-runtime-ktx`, `androidx.hilt:hilt-work`, `androidx.hilt:hilt-compiler` (KSP), `androidx.work:work-testing` (test). Bản ổn định mới nhất lúc làm; ghi số phiên bản vào commit. Đã dùng `work` 2.12.0 và `androidx.hilt` 1.4.0.
- `AhaApplication` thành `Configuration.Provider` với `HiltWorkerFactory`; manifest gỡ initializer mặc định (`androidx.startup` → `WorkManagerInitializer` với `tools:node="remove"`).
- `data/backup/work/AutoBackupWorker.kt` (`@HiltWorker`, B11): giải mã mật khẩu bằng vault → xuất như B1 vào thư mục đã chọn bằng `DocumentsContract` (không thêm `androidx.documentfile`) tên `aha-auto-yyyy-MM-dd-HHmm.aha` → `BackupRetention` xoá file thừa → `last_backup_at` và `auto_backup_last_at = now`, `auto_backup_last_error` rỗng. Lỗi → ghi `NO_FOLDER_ACCESS` / `WRITE_FAILED` / `KEY_INVALID`, không thử lại liên tục (backoff mặc định, rồi chờ chu kỳ sau). Chạy được khi app đang khoá.
- `AutoBackupScheduler` thật: việc định kỳ 7 ngày (`WEEKLY`) / 30 ngày (`MONTHLY`), điều kiện pin không yếu và bộ nhớ không đầy; chạy ngay một lần khi bật.
- `ManifestPermissionsTest` mở rộng danh sách cho phép: `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE` (**đọc danh sách quyền đã gộp thật trước khi chốt**; quyền ngoài spec thì hỏi), vẫn không có `INTERNET`. Đã đọc manifest gộp: đúng bốn quyền này, không quyền nào khác.

**Acceptance criteria:**
- [x] `TestListenableWorkerBuilder`: chạy thành công → có file `aha-auto-….aha` trong thư mục giả, `last_backup_at` và `auto_backup_last_at` cập nhật, lỗi rỗng.
- [x] Mất quyền thư mục → `NO_FOLDER_ACCESS`; ghi lỗi → `WRITE_FAILED`; khoá hỏng → `KEY_INVALID`; không ghi file nào khi lỗi.
- [x] Chạy 7 lần → còn đúng 5 file `aha-auto-*`, file khác trong thư mục còn nguyên.
- [x] File tự sao lưu khôi phục được bằng mật khẩu đã đặt (đi qua `BackupVerifier`).
- [x] Manifest đã gộp khớp danh sách cho phép; không có `INTERNET`.
- [x] Worker chạy khi `AppLockManager` đang `Locked`. (Worker và `RunAutoBackupUseCase` không phụ thuộc khoá nào, nên chạy được khi đang khoá; kiểm trên máy ở T13 bằng `cmd jobscheduler run` lúc app khoá.)

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "*AutoBackup*" --tests "com.aha.wealth.ManifestPermissionsTest"`
- [x] Cổng đầy đủ; `adb shell cmd jobscheduler run` kiểm ở T13.

**Blocked by:** T10.

**Files likely touched:**
- `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/aha/wealth/AhaApplication.kt`
- `app/src/main/java/com/aha/wealth/data/backup/work/AutoBackupWorker.kt`, `WorkManagerAutoBackupScheduler.kt` (mới)
- `app/src/test/java/com/aha/wealth/data/backup/work/AutoBackupWorkerTest.kt` (mới), `app/src/test/java/com/aha/wealth/ManifestPermissionsTest.kt`

**Estimated scope:** M.

#### Task 12: S-B4 — màn Sao lưu tự động

**Description:** `AutoBackupScreen` (route `settings/backup/auto` trong `SettingsNavigation.kt`) + `AutoBackupViewModel`:
- Công tắc "Bật sao lưu tự động" / "Aha tự ghi file sao lưu vào thư mục bạn chọn, giữ 5 bản mới nhất."
- Bật (đang tắt) → trình chọn thư mục (`ACTION_OPEN_DOCUMENT_TREE` + `takePersistableUriPermission`, bao `ExternalFlowGuard`) → sheet "Mật khẩu sao lưu tự động" (hai ô như S-B2, dòng phụ về Keystore, nút "Lưu") → chu kỳ mặc định "Hằng tuần" → chạy ngay một lần. Huỷ ở bước nào thì công tắc về tắt.
- Khi bật: "Thư mục" (chọn lại), "Chu kỳ" (hộp thoại "Hằng tuần" / "Hằng tháng"), "Đổi mật khẩu", "Lần tự sao lưu gần nhất" ("HH:mm dd/MM/yyyy" / "Chưa chạy lần nào"), nút "Sao lưu ngay"; lỗi gần nhất → dòng `error` đúng chữ cho `NO_FOLDER_ACCESS`, `WRITE_FAILED`, `KEY_INVALID`.
- Tắt → "Tắt sao lưu tự động?" / "Các file đã sao lưu vẫn giữ nguyên trong thư mục." · "Huỷ" / "Tắt" (gọi `DisableAutoBackupUseCase`).
- S-B1 thêm dòng "Sao lưu tự động" (giá trị "Hằng tuần" / "Hằng tháng" / "Tắt"; dòng phụ `error` "Lần tự sao lưu gần nhất bị lỗi" khi có).

**Acceptance criteria:**
- [x] Huỷ ở trình chọn thư mục, ở sheet mật khẩu → công tắc về tắt, không lưu gì.
- [x] Mật khẩu theo B2 (8 ký tự, khớp); lưu → mã hoá bằng vault, không còn mật khẩu thô trong ViewModel sau khi đóng sheet.
- [x] Ba mã lỗi hiện đúng ba câu.
- [x] Tắt có xác nhận; sau tắt công tắc tắt, ba dòng chi tiết biến mất.
- [x] Dòng "Sao lưu tự động" ở S-B1 đúng giá trị theo chu kỳ.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.settings.backup.AutoBackup*"`
- [x] Cổng đầy đủ.

**Blocked by:** T4, T11.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/settings/backup/AutoBackupScreen.kt`, `AutoBackupViewModel.kt`, `AutoBackupPasswordSheet.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/settings/backup/BackupScreen.kt`
- `app/src/main/java/com/aha/wealth/core/navigation/SettingsNavigation.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/test/java/com/aha/wealth/presentation/settings/backup/AutoBackup*Test.kt` (mới)

**Estimated scope:** M (6 file mã; tách sheet mật khẩu nếu vượt 200 dòng).

### Checkpoint: F-023 xong
- [x] Cổng xanh; manifest không `INTERNET`, khớp danh sách cho phép.

### Phase 5: Nghiệm thu

#### Task 13: Luồng nghiệm thu và kiểm trên máy

**Description:**
- `BackupAcceptanceFlowTest` (Hilt + `MainActivity`, `BackupStorage` giả trong bộ nhớ):
  1. Xuất ở S-B1 với mật khẩu hợp lệ → "Đã lưu …"; "Sao lưu gần nhất" cập nhật.
  2. Khôi phục file đó (sau khi đổi dữ liệu) → dữ liệu của file hiện lại.
  3. "Quay lại dữ liệu trước lần khôi phục" → dữ liệu trước đó trở lại, dòng biến mất.
  4. Chọn file không hợp lệ → hộp thoại, dữ liệu không đổi.
- Kiểm trên máy thật, chế độ sáng và tối (bật `stay awake` khi test, tắt khi xong; **sao lưu DB trước khi thử, khôi phục sau**):
  - xuất lên Google Drive qua trình chọn; gỡ cài lại app rồi khôi phục: đủ dữ liệu, qua màn khoá với PIN mới của máy;
  - chọn file `.xlsx`, file bị cắt nửa, nhập sai mật khẩu;
  - tắt app ngay sau khi bấm "Ghi đè" → lần mở sau là bản mới hoàn chỉnh;
  - bật sao lưu tự động, `adb shell cmd jobscheduler run` để chạy ngay; chạy thêm 6 lần → còn đúng 5 file; thu hồi quyền thư mục → dòng lỗi `NO_FOLDER_ACCESS`;
  - S-B1…S-B4 và hộp thoại / sheet đúng màu theme ở hai chế độ (bản mẫu là HTML).

**Acceptance criteria:**
- [x] Luồng trên xanh; database vẫn version 8; manifest không `INTERNET`; không `Log.` mật khẩu, salt, khoá hay số liệu trong `app/src/main`. (`BackupAcceptanceFlowTest` nối tay trên file thật bằng `BackupHarness`, vì test Hilt đổi Room sang DB trong bộ nhớ. Test này bắt được một lỗi thật: snackbar "Đã lưu …" nằm trong `if (exporting)` nên không hiện; đã chuyển lên mức route.)
- [x] Mọi Success Criteria của spec đã có test hoặc đã kiểm trên máy (bảng đối chiếu dưới). Còn thiếu, xem "Kết quả kiểm trên máy". — Đã qua: phần kiểm trên máy còn thiếu là A3–A6 của MVP release, đã kiểm 09/12/2026; lỗi snackbar (A4) sửa ở T11.
- [x] Độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh. (Thực tế 97,3% dòng, 91,8% nhánh.)

**Kết quả kiểm trên máy** (máy thật, 08/12/2026; DB gốc đã được trả lại, PIN tạm, `pre-restore.db`, file `.aha` đã xoá, `stay awake` đã tắt):
- Đã kiểm: xuất qua trình chọn file hệ thống; file mã hoá; khôi phục qua trình chọn; nhập sai mật khẩu → thông báo đúng; hộp thoại xác nhận đủ số; khởi động lại → màn khoá → dữ liệu của file hiện lại; dòng "Quay lại dữ liệu trước lần khôi phục" và hoàn tác; `pre-restore.db` được tạo; file tạm được dọn.
- Đã kiểm thêm (sao lưu tự động, cùng máy, ngày 08/12/2026):
  - bật tự động: chọn thư mục qua trình chọn, cấp quyền, đặt mật khẩu → thư mục có ngay một file `aha-auto-…`, job chu kỳ "Hằng tuần" được xếp lịch;
  - "Sao lưu ngay" 6 lần (mỗi lần cách một phút, vì tên file theo phút) → còn đúng 5 file, file cũ nhất bị xoá; `notes.txt` và `my-own-backup.aha` đặt trong cùng thư mục vẫn nguyên;
  - file tự sao lưu khôi phục được bằng mật khẩu đã đặt (đến hộp thoại "Ghi đè toàn bộ dữ liệu?" đủ số, rồi Huỷ);
  - xoá thư mục rồi "Sao lưu ngay" → dòng lỗi `WRITE_FAILED` ở S-B4 và dòng đỏ "Lần tự sao lưu gần nhất bị lỗi" ở S-B1;
  - tắt tự động → job biến mất, mật khẩu và thư mục bị xoá khỏi máy;
  - S-B1 và S-B4 ở chế độ sáng và tối, hộp thoại chu kỳ và hộp thoại tắt: đúng màu theme.
- **Chưa kiểm trên máy** (còn test JVM và cổng xanh):
  - snackbar "Đã khôi phục từ …" trên màn hình;
  - `NO_FOLDER_ACCESS`: adb không thu hồi được quyền thư mục đã lưu;
  - `cmd jobscheduler run` với job chu kỳ: WorkManager bỏ qua vì chưa tới hạn ("executed before schedule"), nên chỉ kiểm được đường chạy qua nút "Sao lưu ngay" và lần chạy ngay khi bật;
  - worker khi app đang khoá;
  - file `.xlsx`, file bị cắt, tắt app ngay sau "Ghi đè";
  - nút ở T9;
  - gỡ cài rồi khôi phục;
  - S-B2/S-B3 và các màn khôi phục ở chế độ sáng / tối.
- Phát hiện và đã sửa: dòng "Lần tự sao lưu gần nhất" và dòng lỗi của S-B4 không tự cập nhật khi lần chạy xong lúc đang ở màn đó. Nay `AutoBackupSettings.lastRunChanges` báo mỗi lần job ghi `auto_backup_last_at` / `auto_backup_last_error`, và màn tự làm mới (test ViewModel và test `DeviceSettingsStore`; kiểm lại trên máy: lần chạy khi bật, "Sao lưu ngay" và dòng `WRITE_FAILED` đều hiện ngay). Dòng đỏ "Lần tự sao lưu gần nhất bị lỗi" ở S-B1 cũng tự cập nhật theo cùng cách (test ViewModel; kiểm trên máy: giữ job "Sao lưu ngay" chờ bằng pin giả yếu, về S-B1, trả pin → dòng lỗi hiện ngay). Các màn vẫn cần người xem bằng mắt trên máy (bản mẫu là HTML).
- Chữ giả định cần duyệt: T9 hiện ngày thay vì "Hôm nay"; snackbar "Đang sao lưu…" khi bấm "Sao lưu ngay"; `folderRefused` dùng lại câu của `NO_FOLDER_ACCESS`; S-B4 không có bản mẫu.

**Verification:** cổng đầy đủ + kiểm tay trên máy.

**Blocked by:** T1–T12.

**Files likely touched:**
- `app/src/test/java/com/aha/wealth/presentation/settings/backup/BackupAcceptanceFlowTest.kt` (mới)
- `docs/plans/f-017-backup-restore/plan.md` (ghi kết quả kiểm trên máy)

**Estimated scope:** S.

### Checkpoint: Xong
- [x] Mọi Success Criteria của spec đã có test hoặc đã kiểm trên máy. (Có test cho tất cả; phần kiểm trên máy còn thiếu nêu ở T13.) — Đã qua: như trên, A3–A6 của MVP release (09/12/2026).
- [x] Người dùng duyệt trước khi mở PR. — Đã qua: PR đã được duyệt và merge (MVP release, 09/12/2026).

## Đối chiếu Success Criteria của spec

| Tiêu chí | Task |
|---|---|
| 7 ký tự → "ít nhất 8"; hai lần khác nhau → "không khớp" | T3, T4 |
| Hợp lệ → trình chọn file `aha-backup-{hôm nay}.aha` → Drive → snackbar; S-B1 "Hôm nay" | T3, T4, T13 |
| Huỷ trình chọn → về sheet, mật khẩu còn, app không bị khoá | T4, F-018 T7 |
| File `.xlsx` → "Không phải file sao lưu của Aha … không bị thay đổi" | T2, T5, T8, T13 |
| Sai mật khẩu → "Mật khẩu không đúng." | T5, T8 |
| File bị cắt nửa → "File bị hỏng hoặc không đầy đủ" | T2, T5, T8 |
| File đúng → hộp thoại đủ số → "Ghi đè" → khởi động lại → màn khoá → S0 + snackbar | T6, T7, T8, T13 |
| "Quay lại dữ liệu trước lần khôi phục" dùng được, dòng biến mất | T7, T8, T13 |
| Đi vòng B9 mọi bảng; file schema v2 khôi phục lên version hiện tại | T5, T7 |
| Tắt app ngay sau "Ghi đè" → lần mở sau DB mới hoàn chỉnh | T6, T13 |
| Màn kết quả cập nhật nhanh có "Sao lưu gần nhất" + "Sao lưu ngay" | T9 |
| Bật tự động: thư mục có ngay một file; thêm 6 lần → còn 5; file khác nguyên | T10, T11, T12, T13 |
| File tự sao lưu khôi phục được bằng mật khẩu đã đặt | T11, T13 |
| Thu hồi quyền thư mục → dòng lỗi S-B4 | T11, T12, T13 |
| Cổng xanh; `domain` + `data` ≥ 90% / 80% | mọi task |
| Database không đổi version; manifest không `INTERNET`, khớp danh sách cho phép | T11, T13 |
| Không log mật khẩu hay số liệu | T2, T7, T13 |
| Kiểm trên máy thật sáng / tối | T13 |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Room 3 chưa cho đường mở file tạm + chạy migration + đọc `PRAGMA` mong muốn (API mới) | High | Spike ở T1 và T5 trước khi viết thêm; lối lùi: driver thô cho `PRAGMA`, Room chỉ để chạy migration |
| Khởi động lại tiến trình sau khôi phục không ổn (thoát ngay sau `startActivity` làm rơi intent) | High | Spike trên máy thật ở T6, không đợi tới T13; lối lùi: activity phụ ở tiến trình riêng |
| `VACUUM INTO` trên kết nối thứ hai bị khoá khi Room đang ghi | Medium | T1 kiểm với ghi dở; lối lùi `wal_checkpoint(FULL)` + chép file |
| Kover ≥ 90% ở `data/backup`: `DocumentStorage` (SAF) và `KeystorePasswordVault` khó phủ dưới Robolectric | Medium | Giữ hai lớp mỏng sau interface, thử Robolectric trước; không phủ được thì hỏi trước khi loại khỏi Kover |
| WorkManager gộp quyền ngoài danh sách của spec | Low | T11 đọc danh sách quyền đã gộp thật rồi mới chốt; quyền ngoài spec thì hỏi (Boundaries) |
| Mật khẩu tự sao lưu mất khi Keystore bị xoá (đổi khoá màn hình, khôi phục máy) | Medium | `KEY_INVALID` + dòng lỗi "Đặt lại mật khẩu sao lưu tự động" (T11, T12); không thử lại liên tục |
| Fixture v2 dựng lúc chạy test lệch với DB thật của người dùng v2 | Low | `MigrationTestHelper.createDatabase(2)` dùng đúng `2.json`; kiểm tay một file thật nếu có |

## Open Questions (đề xuất mặc định, đã duyệt cùng plan)

1. **Chỗ làm nốt việc thay DB:** `AhaApplication.onCreate` thay vì `DatabaseModule` (spec ghi `DatabaseModule`). Đề xuất: theo plan, vì test thay `DatabaseModule`.
2. **Cách khởi động lại tiến trình:** `startActivity` rồi thoát tiến trình; lùi sang activity phụ nếu máy thật rơi intent. Chốt ở spike T6.
3. **Khoá `restore_notice`** (nhớ lời nhắn qua lần khởi động) chưa có trong bảng khoá của spec F-017. Đề xuất: thêm vào `DeviceSettingsStore`, ghi bổ sung vào spec khi làm T7.
4. **Hai F cùng một PR hay tách?** Đề xuất: một nhánh `feat/f-017-backup-restore`; sau Checkpoint "Khôi phục" có thể cắt PR đầu (F-017 Must), F-023 (Could) theo sau.
5. **Kover cho lớp Android mỏng** (`DocumentStorage`, `KeystorePasswordVault`): chỉ hỏi nếu Robolectric không phủ được.
6. **T4 và T8 cỡ L:** tách nếu một task vượt một phiên làm việc (T4a / T4b; hộp thoại ra file riêng).

## Quyết định B1 (ghi ở T1)

**Chọn `VACUUM INTO`** qua kết nối thứ hai (`BundledSQLiteDriver().open(aha.db)`), không cần lối lùi `wal_checkpoint(FULL)` + chép file.

Bằng chứng (`DatabaseSnapshotterTest`, Robolectric, file thật): Room 3 đang mở, 25 dòng `platform` vừa ghi còn nằm trong `-wal` (test khẳng định `-wal` không rỗng) → bản chụp có đủ 25 dòng `platform` và 9 dòng `asset_category`, `integrity_check` = `ok`, không có `-wal` / `-shm` cạnh file chụp. Đích đã tồn tại thì bị thay; đường dẫn không ghi được hoặc nguồn không phải SQLite → `SnapshotFailedException` và không còn file đích.

## Quyết định khởi động lại tiến trình (ghi ở T6)

**Chọn `RestartApp`:** `startActivity(launch intent, NEW_TASK | CLEAR_TASK)` rồi `Process.killProcess(myPid())`. Không cần activity phụ ở tiến trình riêng.

Spike trên máy thật (model Z2461, Android 15, bản debug, 2026-12-08): từ một `MainActivity` mới mở, chụp DB bằng `DatabaseSnapshotter`, `DatabaseSwapper.stage`, `RestartApp.restart()` → tiến trình mới (pid 27435 → 27455) tự mở lại `MainActivity` và là activity đang hiện, không kẹt. Cờ đã được xử lý ở `AhaApplication.onCreate` (`aha.db.restore`, `aha.db.restore_pending` và `-wal` đều biến mất, `aha.db` 4 KB + WAL 455 KB thành một file 136 KB). Số dòng từng bảng trước và sau khớp nhau (platform 2, asset_category 9, app_setting 1, các bảng còn lại 0). Code spike là tạm và đã gỡ, không nằm trong commit. Chưa thử trên Android 13 / 14.
