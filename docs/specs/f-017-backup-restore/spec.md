# Spec: F-017 — Backup / restore (kèm F-023 tự sao lưu định kỳ)

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-06 | Bản đầu, từ brief `docs/requirements/aha-wealth/brief.md` (rev 1, F-017, F-023, luồng §4.6, NFR Data / Security), PRD (FR-09, NFR-01, §9.2), bản mẫu `Settings.dc.html` (+ `SettingsBackup`, `SettingsExport`, `SettingsRestore`, `SettingsRestoreInvalid`) và vòng hỏi đáp đợt A (B1–B8, chủ sản phẩm chấp nhận cả 8 khuyến nghị). Chủ sản phẩm đã duyệt 2026-12-06, kèm các điểm tự điền |
| 2 | 2026-12-08 | Thêm khoá `restore_notice` vào bảng khoá của `DeviceSettingsStore` (plan Open Questions 3, chốt khi làm T7). Các khoá sao lưu nằm trong interface `BackupSettings`, cùng file `aha_device` với `DeviceSettings` |

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất của app (brief §3).

**Vì sao:** app chạy trên một máy, không có backend. Brief §6 Data: "mất dữ liệu là rủi ro lớn nhất". File backup là cách duy nhất để dữ liệu sống qua việc mất máy, đổi máy (luồng §4.6) hoặc quên PIN (F-018). Brief F-017 (Must): xuất file backup mã hoá bằng mật khẩu qua trình chọn file Android. Restore kiểm mật khẩu, phiên bản cấu trúc và tính toàn vẹn, báo lỗi rõ, xác nhận rồi ghi đè toàn bộ, tự lưu dữ liệu hiện tại trước khi ghi đè, khôi phục đủ 100% bản ghi. Nhắc backup sau mỗi lần cập nhật nhanh. F-023 (Could): tự ghi file backup vào một thư mục theo chu kỳ.

**User stories:**
- Là chủ sở hữu, sau mỗi lần cập nhật nhanh tôi chạm "Sao lưu ngay", đặt mật khẩu và lưu file lên Google Drive qua trình chọn file.
- Là chủ sở hữu, sang máy mới tôi cài Aha, đặt PIN, chọn "Khôi phục từ file", nhập mật khẩu, xác nhận ghi đè và thấy đủ dữ liệu cũ.
- Là chủ sở hữu, tôi chọn nhầm file hay nhập sai mật khẩu thì được báo rõ, dữ liệu hiện tại không bị đụng tới.
- Là chủ sở hữu, lỡ khôi phục nhầm file cũ, tôi quay lại được dữ liệu ngay trước lần khôi phục.
- Là chủ sở hữu, tôi bật sao lưu tự động hằng tuần vào một thư mục, để không phải nhớ.

**Ngoài phạm vi spec này:**

| Phần | Để ở / lý do |
|---|---|
| Hợp nhất dữ liệu khi khôi phục (bản mẫu có "Hợp nhất") | Brief §8: ngoài phạm vi |
| Xuất file `.json` không mã hoá (bản mẫu có công tắc) | Brief F-017: luôn mã hoá (B2) |
| Xuất CSV đọc được bằng Excel | F-020 |
| Nhập danh sách tài sản từ bảng tính | F-016 |
| Màn Cài đặt và lối vào | F-019 |
| Đồng bộ đám mây | Brief §8 |

## Dữ liệu

**Không đổi cấu trúc database.** File backup là bản chụp của chính file SQLite, nên mọi bảng hiện có và về sau (kể cả `app_setting` của F-019) tự nằm trong backup mà không phải sửa spec này.

**Thứ đi theo file backup:** toàn bộ database (tài sản, nền tảng, nhóm, mốc định giá, lượt cập nhật nhanh, giao dịch, mục tiêu, cài đặt trong `app_setting`).
**Thứ không đi theo** (riêng máy, trong `DeviceSettingsStore` của F-018): PIN, vân tay, tự khoá, khoá tạm, ngày sao lưu gần nhất, cấu hình sao lưu tự động, thông tin bản tự lưu trước khi khôi phục.

Thêm vào `DeviceSettingsStore`:

| Khoá | Kiểu | Ý nghĩa |
|---|---|---|
| `last_backup_at` | Long (epoch ms) | Lần xuất file (tay hoặc tự động) thành công gần nhất |
| `pre_restore_snapshot_at` | Long (epoch ms) | Lúc tạo bản tự lưu trước khi khôi phục; 0 là không có |
| `restore_notice` | String | Lời nhắn hiện một lần sau lần khởi động kế tiếp (B7, B8): `restored:{tên file}` hoặc `undone`; xoá khi đã hiện |
| `auto_backup_tree_uri` | String | URI thư mục đã chọn (quyền đã `takePersistableUriPermission`) |
| `auto_backup_period` | String | `OFF` (mặc định) · `WEEKLY` · `MONTHLY` |
| `auto_backup_password` | String (Base64) | Mật khẩu sao lưu tự động, mã hoá AES-GCM bằng khoá `aha_auto_backup` trong Android Keystore (không xuất được khỏi máy) |
| `auto_backup_last_at` / `auto_backup_last_error` | Long / String | Lần chạy tự động gần nhất và mã lỗi (`NO_FOLDER_ACCESS`, `WRITE_FAILED`, `KEY_INVALID`), rỗng nếu thành công |

### Định dạng file `.aha` (định dạng 1)

| Phần | Độ dài | Nội dung |
|---|---|---|
| Mã nhận dạng | 4 byte | ASCII `AHAB` |
| Phiên bản định dạng | 1 byte | `1` |
| Phiên bản cấu trúc DB | 2 byte (big-endian) | `AhaDatabase` version lúc xuất |
| Lúc tạo | 8 byte | epoch ms |
| Số vòng PBKDF2 | 4 byte | `600000` |
| Salt | 16 byte | `SecureRandom` |
| Nonce kiểm tra khoá + khối kiểm tra khoá | 12 + 29 byte | AES-256-GCM của chuỗi cố định `aha-key-check` (13 byte + tag 16 byte) |
| Nonce phần thân | 12 byte | `SecureRandom` |
| Phần thân | còn lại | AES-256-GCM của bản chụp SQLite; **toàn bộ phần đầu ở trên là AAD** |

- Khoá 256 bit = PBKDF2WithHmacSHA256(mật khẩu UTF-8, salt, số vòng). Dùng `javax.crypto` có sẵn từ API 26, không thêm thư viện.
- Phần đầu để rõ (không mã hoá), nên app đọc được phiên bản cấu trúc và ngày tạo **trước khi** hỏi mật khẩu.
- Khối kiểm tra khoá giải mã lỗi → sai mật khẩu. Khối đó đúng mà phần thân lỗi (tag GCM sai) → file hỏng. Phần đầu bị sửa thì tag phần thân sai → file hỏng.
- Tên file gợi ý `aha-backup-yyyy-MM-dd.aha` (tự động: `aha-auto-yyyy-MM-dd-HHmm.aha`), MIME `application/octet-stream`.

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| B1 | **Xuất:** tạo bản chụp nhất quán của DB đang mở (`VACUUM INTO` một file tạm trong `cacheDir`; nếu Room 3 / driver không cho, dùng `PRAGMA wal_checkpoint(FULL)` rồi chép file trong một transaction đọc — chốt ở plan), mã hoá theo định dạng 1, ghi vào URI người dùng chọn qua `ACTION_CREATE_DOCUMENT`, xoá file tạm (kể cả khi lỗi). Thành công → `last_backup_at = now`. |
| B2 | **Mật khẩu file:** ít nhất 8 ký tự, nhập hai lần khớp. Không giới hạn trên, không bắt buộc loại ký tự. Mật khẩu xuất tay không được lưu ở đâu. |
| B3 | **Đọc file khi khôi phục**, theo thứ tự, dừng ở lỗi đầu tiên: (1) ít hơn độ dài phần đầu hoặc mã nhận dạng khác `AHAB` hoặc phiên bản định dạng lạ → `NotAhaFile`; (2) phiên bản cấu trúc > version của app → `NewerApp`; (3) hỏi mật khẩu; khối kiểm tra khoá lỗi → `WrongPassword` (cho nhập lại, không giới hạn số lần); (4) phần thân lỗi → `Corrupt`; (5) ghi phần thân ra DB tạm, mở bằng Room với **cùng bộ migration** của app (backup cũ được nâng cấp), rồi `PRAGMA integrity_check` = `ok` và `PRAGMA foreign_key_check` rỗng; migration lỗi hoặc kiểm tra lỗi → `Corrupt`. Không bước nào đụng tới DB thật. |
| B4 | **Chỉ ghi đè toàn bộ.** Trước khi ghi đè luôn hỏi xác nhận, kèm số bản ghi của file và của dữ liệu hiện tại. |
| B5 | **Tự lưu trước khi ghi đè:** chụp DB hiện tại (như B1) vào `filesDir/pre-restore.db` (không mã hoá, nằm trong vùng riêng của app như chính DB), thay bản cũ nếu có, ghi `pre_restore_snapshot_at`. Chụp lỗi → không ghi đè, báo lỗi. |
| B6 | **Thay DB an toàn trước sự cố:** ghi DB đã kiểm (B3.5) thành `aha.db.restore`, ghi cờ `restore_pending`, khởi động lại tiến trình. Lúc khởi động, **trước khi mở Room**: thấy cờ → xoá `aha.db-wal`, `aha.db-shm`, đổi tên `aha.db.restore` thành `aha.db`, xoá cờ. Tắt máy giữa chừng thì lần mở sau làm nốt; không bao giờ còn nửa cũ nửa mới. |
| B7 | **Sau khi khôi phục:** tiến trình khởi động lại, qua màn khoá (F-018, PIN của máy này), rồi vào S0 với snackbar "Đã khôi phục từ {tên file}". PIN, vân tay và mọi khoá trong `DeviceSettingsStore` giữ nguyên. |
| B8 | **Quay lại trước lần khôi phục:** chỉ khi có `pre-restore.db`. Hỏi xác nhận → thay DB bằng bản đó theo B6 (không tạo bản tự lưu mới) → khởi động lại → snackbar "Đã quay lại dữ liệu trước lần khôi phục". Xong thì xoá `pre-restore.db`, `pre_restore_snapshot_at = 0`. |
| B9 | **100% bản ghi:** sau khi khôi phục, mỗi bảng có đúng số dòng và đúng nội dung như DB lúc xuất (sau migration nếu file cũ). Có test đi vòng xuất → xoá → khôi phục so từng dòng. |
| B10 | **Nhắc backup sau cập nhật nhanh:** màn kết quả của F-005 có dòng "Sao lưu gần nhất: dd/MM/yyyy" (hoặc "Chưa sao lưu lần nào") và nút "Sao lưu ngay" mở sheet xuất (S-B2). Không đếm số thay đổi chưa sao lưu. |
| B11 | **Sao lưu tự động (F-023):** WorkManager chạy định kỳ 7 ngày (`WEEKLY`) hoặc 30 ngày (`MONTHLY`), điều kiện pin không yếu và bộ nhớ không đầy. Mỗi lần: giải mã mật khẩu bằng khoá Keystore → xuất như B1 vào thư mục đã chọn với tên `aha-auto-…` → chỉ giữ 5 file `aha-auto-*.aha` mới nhất trong thư mục đó (không đụng file khác) → `last_backup_at` và `auto_backup_last_at = now`. Lỗi → ghi `auto_backup_last_error`, không thử lại liên tục (WorkManager backoff mặc định, rồi chờ chu kỳ sau). Chạy được khi app đang khoá. Truy cập thư mục bằng `DocumentsContract` (không thêm `androidx.documentfile`). |
| B12 | **Bật sao lưu tự động** cần đủ: thư mục (`ACTION_OPEN_DOCUMENT_TREE`, giữ quyền lâu dài), mật khẩu (như B2), chu kỳ. Bật xong chạy ngay một lần. Tắt → huỷ việc định kỳ, xoá `auto_backup_password`, xoá khoá Keystore, thả quyền thư mục. File đã ghi giữ nguyên. |
| B13 | Không ghi số tiền, tên tài sản, mật khẩu, salt hay khoá vào log. Thông báo lỗi chỉ ghi loại lỗi. |
| B14 | Mọi thao tác mã hoá, chụp, kiểm, ghi file chạy ngoài luồng giao diện. Khi đang chạy, màn hiện tiến trình và không cho bấm lại. |

## Màn hình

Câu chữ lấy từ bản mẫu `Settings.dc.html` khi có, đổi theo các quyết định ở Open Questions. Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Sheet dùng `ModalBottomSheet` màu `surface`; ô nhập truyền `AhaRadius.input`; thẻ truyền `AhaRadius.card`.

**S-B1 — Sao lưu và khôi phục** (route `settings/backup`, mở từ Cài đặt và từ nút "Sao lưu ngay" thì mở thẳng S-B2 trên màn hiện tại). Bản mẫu: `SettingsBackup.dc.html`.
- Thanh trên: quay lại, tiêu đề "Sao lưu và khôi phục".
- Thẻ "Sao lưu gần nhất": ngày `last_backup_at` (dd/MM/yyyy) và dòng phụ "{N} ngày trước" / "Hôm nay"; chưa có → "Chưa sao lưu lần nào".
- Dải cảnh báo (`warning`): "File sao lưu chứa toàn bộ tài sản, mốc định giá và giao dịch của bạn. Cất file ở nơi chỉ bạn truy cập được, và nhớ mật khẩu: quên mật khẩu thì không mở được file."
- Dòng "Xuất file sao lưu", dòng phụ "{a} tài sản · {b} nền tảng · {c} mốc định giá" (thêm "· {d} giao dịch · {e} mục tiêu" khi các bảng đó có) → S-B2.
- Dòng "Khôi phục từ file", dòng phụ "Ghi đè toàn bộ dữ liệu hiện tại" → trình chọn file → S-B3.
- Dòng "Quay lại dữ liệu trước lần khôi phục", dòng phụ "Bản tự lưu lúc HH:mm dd/MM/yyyy", chỉ khi có (B8).
- Dòng "Sao lưu tự động", giá trị "Hằng tuần" / "Hằng tháng" / "Tắt"; có lỗi gần nhất thì dòng phụ màu `error` "Lần tự sao lưu gần nhất bị lỗi" → S-B4.
- Chân trang: "File .aha được mã hoá bằng mật khẩu bạn đặt. Aha kiểm tra phiên bản và tính toàn vẹn trước khi khôi phục."

**S-B2 — Sheet "Xuất file sao lưu".** Bản mẫu: `SettingsExport.dc.html`.
- Dòng "Tên file": `aha-backup-yyyy-MM-dd.aha` (chỉ đọc; trình chọn file cho đổi tên).
- "Mật khẩu file (ít nhất 8 ký tự)", "Nhập lại mật khẩu": ô mật khẩu che ký tự, có nút hiện / ẩn (mô tả "Hiện mật khẩu" / "Ẩn mật khẩu"), bàn phím mật khẩu, tắt gợi ý và tự điền.
- Dòng phụ: "Quên mật khẩu thì không mở được file."
- Nút "Chọn nơi lưu". Kiểm khi bấm, sau lần đầu lỗi cập nhật khi sửa: "Mật khẩu cần ít nhất 8 ký tự." · "Hai lần nhập không khớp."
- Hợp lệ → trình chọn file (`ACTION_CREATE_DOCUMENT`, F-018 L6) → huỷ thì về sheet, giữ mật khẩu đã gõ → chọn xong: nút thành vòng tiến trình "Đang tạo file sao lưu…" → xong: sheet đóng, snackbar "Đã lưu {tên file}". Lỗi ghi: sheet giữ nguyên, lỗi "Không lưu được file. Thử chọn nơi khác."
- Đóng sheet là xoá mật khẩu khỏi bộ nhớ của ViewModel.

**S-B3 — Khôi phục** (sau khi chọn file qua `ACTION_OPEN_DOCUMENT`, loại `*/*`). Bản mẫu: `SettingsRestore.dc.html`, `SettingsRestoreInvalid.dc.html`.
- Lỗi B3.1 / B3.2 / B3.4 / B3.5 → hộp thoại "Không thể khôi phục", nội dung theo lỗi, dòng cuối "Dữ liệu hiện tại không bị thay đổi.", nút "Chọn file khác" (mở lại trình chọn) và "Đóng":
  - `NotAhaFile`: "Không phải file sao lưu của Aha" / "Chỉ nhận file .aha do Aha xuất ra."
  - `NewerApp`: "File được tạo bởi phiên bản Aha mới hơn" / "Cập nhật Aha rồi thử lại."
  - `Corrupt`: "File bị hỏng hoặc không đầy đủ" / "Kiểm tra toàn vẹn thất bại. File có thể bị cắt khi tải hoặc chép."
- File đọc được → sheet, tiêu đề là tên file:
  - "Tạo lúc HH:mm dd/MM/yyyy".
  - File cũ hơn app: "Bản sao lưu dùng cấu trúc cũ (v{x}). Aha sẽ nâng cấp lên v{y} khi khôi phục."
  - Ô "Mật khẩu file" (như S-B2, một ô). Nút "Tiếp tục". Sai → lỗi dưới ô "Mật khẩu không đúng.", xoá ô.
  - Đang giải mã và kiểm: "Đang kiểm tra file…".
- Kiểm xong → hộp thoại "Ghi đè toàn bộ dữ liệu?":
  "File có {a} tài sản, {b} nền tảng, {c} mốc định giá. Dữ liệu hiện tại ({a'} tài sản, {b'} nền tảng, {c'} mốc định giá) sẽ bị thay thế. Aha tự lưu một bản dữ liệu hiện tại trước khi ghi đè." · "Huỷ" / "Ghi đè" (màu `error`).
- "Ghi đè" → "Đang khôi phục…" → B5, B6 → app khởi động lại (B7).

**S-B4 — Sao lưu tự động** (route `settings/backup/auto`).
- Thanh trên: quay lại, tiêu đề "Sao lưu tự động".
- Công tắc "Bật sao lưu tự động", dòng phụ "Aha tự ghi file sao lưu vào thư mục bạn chọn, giữ 5 bản mới nhất."
- Bật (đang tắt) → trình chọn thư mục → sheet "Mật khẩu sao lưu tự động" (hai ô như S-B2, dòng phụ "Aha lưu mật khẩu này trên máy, khoá bằng Android Keystore, để tự sao lưu khi bạn không mở app. Quên mật khẩu thì không mở được các file tự sao lưu.", nút "Lưu") → chu kỳ mặc định "Hằng tuần" → chạy ngay một lần. Huỷ ở bước nào thì công tắc về tắt.
- Khi bật, thêm các dòng: "Thư mục" (tên hiển thị của thư mục) → chọn lại · "Chu kỳ" → hộp thoại "Hằng tuần" / "Hằng tháng" · "Đổi mật khẩu" → sheet trên · "Lần tự sao lưu gần nhất": "HH:mm dd/MM/yyyy" hoặc "Chưa chạy lần nào" · nút "Sao lưu ngay".
- Lỗi gần nhất → dòng màu `error` dưới "Lần tự sao lưu gần nhất":
  - `NO_FOLDER_ACCESS`: "Aha không còn quyền ghi vào thư mục. Chọn lại thư mục."
  - `WRITE_FAILED`: "Không ghi được file vào thư mục. Kiểm tra dung lượng hoặc chọn thư mục khác."
  - `KEY_INVALID`: "Không đọc được mật khẩu đã lưu. Đặt lại mật khẩu sao lưu tự động."
- Tắt → hộp thoại "Tắt sao lưu tự động?" / "Các file đã sao lưu vẫn giữ nguyên trong thư mục." · "Huỷ" / "Tắt".

**Thêm vào màn kết quả cập nhật nhanh (F-005):** dòng và nút của B10, dưới tổng mới.

**Điều hướng:** `settings/backup`, `settings/backup/auto` nằm trong đồ thị Cài đặt của F-019. Trình chọn file và trình chọn thư mục dùng Activity Result API, có bật cờ L6 của F-018.

## Tech Stack

Như spec F-001. **Thêm** (đã duyệt ở B8): `androidx.work:work-runtime-ktx` và `androidx.hilt:hilt-work` (+ `androidx.hilt:hilt-compiler`) để Worker nhận phụ thuộc qua Hilt; dùng chung với F-021. Mã hoá dùng `javax.crypto` và Android Keystore có sẵn, không thêm thư viện mã hoá.

WorkManager gộp vào manifest `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE` (không có `INTERNET`). Danh sách cho phép trong test manifest (F-018) thêm bốn quyền này.

## Commands

```
Build debug:       ./gradlew assembleDebug
Install debug:     ./gradlew installDebug
Format fix:        ./gradlew spotlessApply
Cổng trước commit: ./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug
```

## Project Structure

```
app/src/main/java/com/aha/wealth/
  domain/backup/                 → BackupHeader, BackupError (NotAhaFile, NewerApp, WrongPassword, Corrupt),
                                   BackupCounts, ExportBackupUseCase, InspectBackupUseCase, RestoreBackupUseCase,
                                   UndoRestoreUseCase, AutoBackupSettings, BackupRetention (giữ 5 bản)
  data/backup/                   → BackupFileFormat (đọc / ghi định dạng 1), BackupCipher (PBKDF2 + AES-GCM),
                                   DatabaseSnapshotter (VACUUM INTO, kiểm integrity / foreign_key), DatabaseSwapper (B6),
                                   DocumentStorage (SAF, DocumentsContract), KeystorePasswordVault, RoomBackupCounter
  data/backup/work/              → AutoBackupWorker (HiltWorker), AutoBackupScheduler
  core/database/                 → DatabaseModule: làm nốt việc thay DB đang chờ trước khi build Room (B6)
  presentation/settings/backup/  → BackupScreen (S-B1), ExportBackupSheet (S-B2), RestoreFlow (S-B3), AutoBackupScreen (S-B4), ViewModel
  presentation/quickupdate/      → dòng "Sao lưu gần nhất" và nút "Sao lưu ngay" trên màn kết quả (B10)
```

Domain không import `android.*`: đọc / ghi file qua interface `BackupStorage` (luồng byte), đồng hồ qua `Clock`. Mỗi file code dưới 200 dòng.

## Code Style

Như spec F-001: quy tắc trong `domain`, lỗi là kiểu `sealed`, ViewModel phát một `StateFlow<UiState>`.

```kotlin
class InspectBackupUseCase @Inject constructor(
    private val format: BackupFileFormat,
    private val schema: SchemaVersionProvider,
) {
    /** B3 steps 1–2: everything that can be told before asking for the password. */
    suspend operator fun invoke(source: BackupSource): InspectResult {
        val header = format.readHeader(source) ?: return InspectResult.Failed(BackupError.NotAhaFile)
        if (header.schemaVersion > schema.current) return InspectResult.Failed(BackupError.NewerApp)
        return InspectResult.NeedsPassword(header, upgrades = header.schemaVersion < schema.current)
    }
}
```

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, coroutines-test, storage giả | B2 ở biên (7/8 ký tự, không khớp); B3 đúng thứ tự lỗi; B4 số bản ghi; B5 chụp lỗi thì không ghi đè; B8 chỉ khi có bản tự lưu; `BackupRetention` giữ đúng 5 file `aha-auto-*` mới nhất và không xoá file khác; B12 tắt thì xoá mật khẩu |
| Unit (data) | JUnit4 trên Robolectric | `BackupFileFormat` đọc lại đúng thứ đã ghi; đổi 1 byte phần đầu / phần thân → `Corrupt`; sai mật khẩu → `WrongPassword`; file 3 byte, file `.xlsx` → `NotAhaFile`; version lớn hơn → `NewerApp`. Dùng số vòng PBKDF2 nhỏ trong test (inject được) |
| DB | Room trên Robolectric, file thật trong thư mục tạm | **Đi vòng B9:** tạo dữ liệu mẫu đủ mọi bảng → xuất → xoá DB → khôi phục → so từng dòng từng bảng. **Backup cũ:** file chụp từ schema v2 (fixture trong `app/src/test/resources`) khôi phục lên version hiện tại qua migration, số dòng đúng. `DatabaseSwapper`: dừng giữa chừng (có `aha.db.restore` và cờ) → lần mở sau làm nốt |
| Worker | `work-testing` (`TestListenableWorkerBuilder`) | Chạy thành công ghi file, cập nhật `last_backup_at`; mất quyền thư mục → `NO_FOLDER_ACCESS`; khoá Keystore hỏng → `KEY_INVALID` |
| ViewModel | coroutines-test, Turbine | S-B2 lỗi mật khẩu sau lần bấm đầu, đóng sheet xoá mật khẩu; S-B3 đi qua từng lỗi; xác nhận ghi đè hiện đủ số |
| UI | Compose UI Test trên Robolectric | S-B1 có / không có "Quay lại dữ liệu…"; S-B2; mỗi hộp thoại lỗi của S-B3 có "Dữ liệu hiện tại không bị thay đổi."; S-B4 bật / tắt và ba dòng lỗi |
| Thủ công trên máy | Hai máy hoặc gỡ cài lại | Xuất lên Google Drive qua trình chọn → cài lại app → khôi phục đủ; bật sao lưu tự động, `adb shell cmd jobscheduler run` để chạy ngay |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain` và `data`: ≥ 90% dòng, ≥ 80% nhánh.

## Boundaries

- **Always:** như F-001 · mọi bước kiểm (B3) chạy trên DB tạm, không đụng DB thật · tự lưu trước khi ghi đè · xoá file tạm trong `finally` · mỗi lần đổi version DB thêm một fixture backup của version cũ vào test đi vòng.
- **Ask first:** đổi định dạng file (lên định dạng 2) · đổi số vòng PBKDF2 · thêm thư viện ngoài WorkManager / hilt-work · thêm quyền ngoài danh sách cho phép.
- **Never:** như F-001 · xuất file không mã hoá · lưu mật khẩu xuất tay · cho khôi phục kiểu hợp nhất · log mật khẩu, salt, khoá hay nội dung DB · để khoá Keystore xuất được ra ngoài · đưa PIN hoặc dữ liệu của `DeviceSettingsStore` vào file backup.

## Success Criteria

**Xuất**
- [ ] Ở S-B1 chạm "Xuất file sao lưu", gõ mật khẩu 7 ký tự → "Mật khẩu cần ít nhất 8 ký tự."; hai lần khác nhau → "Hai lần nhập không khớp."
- [ ] Mật khẩu hợp lệ → trình chọn file với tên `aha-backup-{hôm nay}.aha` → lưu vào Google Drive → snackbar "Đã lưu …"; S-B1 hiện "Sao lưu gần nhất {hôm nay} · Hôm nay".
- [ ] Huỷ trình chọn → về sheet, mật khẩu còn nguyên; app không bị khoá khi quay lại.

**Khôi phục**
- [ ] Chọn một file `.xlsx` → "Không phải file sao lưu của Aha … Dữ liệu hiện tại không bị thay đổi."
- [ ] Sai mật khẩu → "Mật khẩu không đúng." dưới ô, nhập lại được.
- [ ] File bị cắt nửa → "File bị hỏng hoặc không đầy đủ".
- [ ] File đúng → hộp thoại ghi đủ số bản ghi của file và của máy → "Ghi đè" → app khởi động lại, qua màn khoá với PIN của máy này, S0 hiện dữ liệu của file và snackbar "Đã khôi phục từ …".
- [ ] Sau khôi phục, S-B1 có "Quay lại dữ liệu trước lần khôi phục"; dùng nó → dữ liệu trước đó trở lại, dòng biến mất.
- [ ] Test đi vòng B9 xanh cho mọi bảng; file từ schema v2 khôi phục được lên version hiện tại.
- [ ] Tắt app ngay sau khi bấm "Ghi đè" (test giả lập) → lần mở sau DB là bản mới hoàn chỉnh.

**Nhắc và tự động**
- [ ] Màn kết quả cập nhật nhanh có "Sao lưu gần nhất: …" và "Sao lưu ngay" mở S-B2.
- [ ] Bật sao lưu tự động: chọn thư mục, đặt mật khẩu → thư mục có ngay một file `aha-auto-….aha`; chạy thêm 6 lần → còn đúng 5 file `aha-auto-*`, file khác trong thư mục còn nguyên.
- [ ] File tự sao lưu khôi phục được bằng mật khẩu đã đặt.
- [ ] Thu hồi quyền thư mục → lần chạy sau S-B4 hiện "Aha không còn quyền ghi vào thư mục. Chọn lại thư mục."

**Chung**
- [ ] Cổng (spotless, test, Kover, lint, build) xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.
- [ ] Database không đổi version; manifest không có `INTERNET`, test manifest khớp danh sách cho phép.
- [ ] Không log mật khẩu hay số liệu.
- [ ] Đã kiểm trên máy thật ở chế độ sáng và tối (bản mẫu là HTML).

## Open Questions

**Đã chốt trong vòng hỏi đáp (2026-12-06), lệch bản mẫu:**
1. File là bản chụp SQLite mã hoá AES-256-GCM, khoá PBKDF2 600.000 vòng; bản mẫu nói ".aha hoặc .json".
2. Luôn mã hoá; bỏ công tắc "Mã hóa bằng mật khẩu" và cảnh báo file không mã hoá.
3. Chỉ ghi đè; bỏ "Hợp nhất".
4. Lưu qua trình chọn file Android; bản mẫu lưu thẳng vào "Tải xuống".
5. Có bản tự lưu trước khi ghi đè và mục "Quay lại dữ liệu trước lần khôi phục" (bản mẫu không có).
6. PIN và cài đặt riêng máy không đi theo file backup.
7. Nhắc backup: chỉ ngày sao lưu gần nhất, không đếm "N thay đổi chưa sao lưu".
8. Sao lưu tự động: thư mục chọn qua trình chọn, hằng tuần / hằng tháng, mật khẩu khoá bằng Keystore, giữ 5 bản, thêm WorkManager.

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-06:**
1. Câu chữ không có trong bản mẫu: lỗi `NewerApp`, các dòng của S-B4 và ba lỗi sao lưu tự động, hộp thoại xác nhận ghi đè (viết lại từ bản mẫu, bỏ "Nên xuất một bản sao lưu trước" vì app tự lưu), "Đang kiểm tra file…", "Đang khôi phục…", "Không lưu được file. Thử chọn nơi khác."
2. Thêm `androidx.hilt:hilt-work` để Worker dùng Hilt.
3. Không giới hạn số lần nhập sai mật khẩu file (file nằm ngoài app, giới hạn trong app không bảo vệ được gì).
4. Bản tự lưu trước khi ghi đè không mã hoá, nằm trong vùng riêng của app như chính database (brief §6: không mã hoá DB trên máy).
5. Cách chụp DB (`VACUUM INTO` hay checkpoint + chép) chốt ở plan sau khi thử với Room 3 và `BundledSQLiteDriver`.

**Phụ thuộc:**
- B10 cần màn kết quả của F-005 (nhánh `feat/f-005-quick-update`).
- Lối vào S-B1 cần màn Cài đặt (F-019); trước khi F-019 có, có thể tạm mở từ nút "Sao lưu ngay" của B10.
