# Implementation Plan: F-016 — Nhập tài sản từ CSV (kèm F-020 xuất dữ liệu ra CSV)

**Trạng thái:** Đã duyệt 2026-12-09; Open Question 1 chọn theo đề xuất (nhóm và nền tảng khớp theo `nameKey`, giữ dấu).

Spec: [`docs/specs/f-016-csv-import-export/spec.md`](../../specs/f-016-csv-import-export/spec.md) (rev 1, đã duyệt 2026-12-06) · Spec liên quan: [`f-001`](../../specs/f-001-platform-management/spec.md), [`f-002`](../../specs/f-002-asset-management/spec.md) (A1, A2, S4), [`f-004`](../../specs/f-004-custom-asset-groups/spec.md) (G8), [`f-013`](../../specs/f-013-transactions/spec.md), [`f-018`](../../specs/f-018-app-lock/spec.md) (L6), [`f-019`](../../specs/f-019-settings/spec.md) (S-S1) · Bản mẫu: không có màn CSV.

## Overview

- **Nhập:** màn "Nhập từ CSV" (I-S1) có ba bước: tải file mẫu, lưu CSV UTF-8 trong Excel, chọn file. Sau khi đọc file là phần xem trước (I-S2): dòng lỗi đứng đầu, kèm từng câu lỗi.
  - Chỉ nhập được khi không còn dòng lỗi nào.
  - Nhập trong **một transaction**: tạo nền tảng mới, rồi với mỗi dòng ghi một tài sản `TRACKED` và một mốc `CSV_IMPORT`.
  - Nhập xong thì về S4 và hiện snackbar.
- **Lối vào nhập:** nút ở trạng thái trống S4, mục menu trên thanh của tab Tài sản, dòng trong Cài đặt.
- **Xuất (F-020):** từ Cài đặt. Hộp thoại cảnh báo → chọn thư mục → ghi 2 hoặc 3 file CSV (tài sản, mốc định giá, giao dịch). Lỗi giữa chừng thì xoá các file đã ghi.
- **Không đổi database** (version 8), **không thêm thư viện**, **không thêm quyền** trong manifest.

Q-003 (cột của file Excel thật) vẫn hoãn như brief: file mẫu theo trường của F-002, kiểm lại khi nhập thật lần đầu. Không chặn việc làm.

## Hiện trạng (đọc lại repo 2026-12-09)

- **Kiểm tài sản:**
  - `AssetValidation.validate(NewAssetInput, category, today): Set<AssetError>` kiểm A1: tên 1–50, ghi chú ≤ 500, nhóm không biết hay đã lưu trữ, cách định giá, đơn vị, số lượng > 0 và ≤ 6 chữ số thập phân, giá / giá trị nguyên > 0, giá vốn nguyên ≥ 0, ngày không sau hôm nay.
  - Số trong `NewAssetInput` là **chuỗi**, đọc bằng `DecimalInput.parse`. Hàm này bỏ mọi dấu `.` rồi đọc `,` là dấu thập phân.
  - A2 (trùng tên trong cùng nền tảng) nằm ở `CreateAssetUseCase` qua `AssetRepository.findTrackedByName(platformId, nameKey)`, chỉ xét tài sản `TRACKED`.
- **Khoá tên (`nameKey`):** `NameNormalizer.key` = NFC + chữ thường, **giữ dấu**; `displayName` bỏ khoảng trắng thừa.
  - Nền tảng có `name_key` UNIQUE, tính cả nền tảng đã lưu trữ.
  - Nhóm tự tạo có `findByNameKey`. Nhóm mặc định chỉ có id; tên tiếng Việt của chúng chỉ nằm trong `strings.xml`.
- **Nền tảng:** `PlatformValidation.validate(name, note)`. `PlatformRepository.findByNameKey`, `insert`.
- **Tên tiếng Việt** của đơn vị, nhóm mặc định, loại nền tảng, loại giao dịch, nguồn mốc chỉ có trong `strings.xml` (`AssetLabels`, `CategoryLabel`, `PlatformTypeIcon`, `TransactionText`). **Domain chưa có.**
- **Ghi nhiều bảng:** không có `withTransaction`. Mỗi việc ghi nhiều bảng là một hàm `@Transaction` trong DAO (ví dụ `AssetDao.insertAssetWithValuation`). Chưa có hàm ghi nhiều tài sản một lúc.
- **SAF và L6:**
  - `BackupStorage` / `DocumentStorage` dành riêng cho backup.
  - ViewModel gọi `ExternalFlowGuard.begin()` rồi phát sự kiện. Composable có `rememberLauncherForActivityResult` (`CreateDocument`, `OpenDocument`, `OpenDocumentTree`) bắt sự kiện đó; xong việc thì gọi `end()`.
- **Điều hướng:**
  - Route nằm trong các object `*Routes`, gắn vào `AhaNavHost` / `settingsGraph`.
  - Chưa có mẫu "về tab Tài sản rồi hiện snackbar"; `AssetsTabScreen` (113 dòng) chưa có `SnackbarHost`.
  - Thanh trên của tab Tài sản (`AssetsTabTopBar`) chỉ có nút "Cập nhật nhanh", chưa có menu.
- **Cài đặt:** `SettingsScreen.kt` 315 dòng; nhóm "Dữ liệu" gồm các dòng `GroupedRow { NavRow / ValueRow }`.
- **Giao dịch:** `AssetTransaction`, `TransactionRepository.observeAll()`, `CashFlowClassifier.of(...)` (IN / OUT / NONE).
- **Đồng hồ:** `Clock.nowMillis()` cùng `ZoneId` được inject.
- **Test:** đã có bản giả `InMemoryAssetRepository`, `InMemoryPlatformRepository`, `InMemoryAssetCategoryRepository`, `InMemoryTransactionRepository`; dữ liệu mẫu trong `AssetTestData.kt`.
- **Kover** đo `domain` và `data` (≥ 90% dòng, ≥ 80% nhánh). `core` và `presentation` không đo.

## Architecture Decisions

| Quyết định | Lý do |
|---|---|
| Đọc / ghi CSV (RFC 4180, BOM, tự nhận `;` / `,`, UTF-8 chặt) là hàm thuần trên `InputStream` / `OutputStream` trong `data/csv` (`CsvReader`, `CsvWriter`). | Spec: không thêm thư viện; test JVM nhanh, không cần Android. |
| Domain nhận bảng đã đọc qua interface `CsvDocuments` (trong `domain/csvimport`): `read(ref): CsvReadResult` (`Table(rows)` / `NotUtf8` / `Unreadable`), `writeTemplate(ref, rows)`. Xuất dùng `CsvFolder.write(folderRef, files)`. `ref` là chuỗi URI. | Domain không import `android.*` (spec). |
| Tên tiếng Việt trong file CSV đặt trong domain: `CsvVocabulary`, gồm nhóm mặc định, đơn vị, loại nền tảng, cách định giá, loại giao dịch, nguồn, trạng thái. Test so từng tên với `strings.xml` để hai nơi không lệch nhau. | File CSV là định dạng dữ liệu, domain phải đọc được mà không cần `Context`. Lặp lại tên là cái giá chấp nhận được; test giữ chúng khớp. |
| Mỗi dòng được đổi sang `NewAssetInput` (số đã qua `CsvNumber` rồi viết lại dạng `DecimalInput` hiểu, ví dụ `1234567`, `1,5`), rồi gọi `AssetValidation.validate`. A2 dùng `findTrackedByName`. Tên nền tảng mới dùng `PlatformValidation`. Lỗi riêng của CSV (số sai dạng, ngày, loại nền tảng, cách định giá, đơn vị, trùng trong file) là `RowError`; `AssetError` được bọc trong `RowError.Asset`. | Spec Boundaries "Always": kiểm bằng đúng quy tắc A1 / A2 / G8 / F-001 của form, không viết lại. |
| Nhóm và nền tảng khớp theo `NameNormalizer.key` (C4, C5). Tên cột, loại nền tảng, cách định giá, đơn vị khớp theo `TextSearch.fold`. | C4 / C5 nói "theo `nameKey`"; tên cột theo `fold` (spec). Các giá trị cố định không có nguy cơ hai cái cùng ra một khoá khi bỏ dấu, nên nhận chữ không dấu cho dễ gõ. (Open Question 1) |
| C7: thêm `ImportDao` với một hàm `@Transaction insertAll(platforms, assets, valuations)` và `ImportRepository` (domain) / `RoomImportRepository`. `CommitImportUseCase` dựng sẵn mọi entity rồi gọi một lần. | Theo mẫu `@Transaction` trong DAO đang dùng. Không đổi schema, chỉ thêm DAO vào `AhaDatabase`. |
| Báo "Đã nhập {n} tài sản" trên S4: thêm `@Singleton ImportNotice` (`MutableStateFlow<Int?>`). Màn nhập đặt số tài sản rồi `navigateToTopLevel(ASSETS)`; `AssetsTabScreen` có `SnackbarHost`, đọc số đó, hiện một lần rồi xoá. | Có thể mở màn nhập từ Cài đặt; lúc đó back stack của tab Tài sản đang được lưu (`saveState`), không ghi vào `savedStateHandle` của nó được. Một holder dùng chung là cách đơn giản nhất và test được. |
| I-S1 và I-S2 là một route `import/csv` với một `ImportCsvViewModel`. Trạng thái `Guide` / `Reading` / `Preview(...)` / `FileError(...)`. | Spec: "cùng route". |
| Xuất: `ExportCsvUseCase` dựng 2 hoặc 3 `CsvFile(name, rows)` từ repository; `DocumentFolder` (data) tạo file bằng `DocumentsContract.createDocument` và xoá file đã ghi khi lỗi (C9). Hộp thoại E-S1 và ViewModel nằm trong file riêng; `SettingsScreen` chỉ thêm hai dòng. | `SettingsScreen.kt` đã 315 dòng; không làm nó dài thêm nhiều. |

## Dependencies

| Wave | Task | Blocked by | Song song với |
|---|---|---|---|
| 1 | T1 `CsvReader` / `CsvWriter` | — | T2 |
| 1 | T2 `CsvNumber`, `CsvDate`, `CsvVocabulary`, `ImportHeader` (C1, C3) | — | T1 |
| 2 | T3 kiểm từng dòng: `ImportValidator` (C2, C4, mặc định cách định giá / đơn vị / ngày) | T2 | T4 |
| 2 | T4 `ImportDao` + `RoomImportRepository` (C7) | — | T3 |
| 3 | T5 `PreviewImportUseCase` + `CommitImportUseCase` (C1, C5, C6, C7, C8) | T3, T4 | — |
| 4 | T6 `CsvDocuments` (SAF) + file mẫu | T1, T5 | T9 |
| 5 | T7 I-S1 + I-S2: ViewModel, màn hình, route | T6 | — |
| 6 | T8 nhập xong về S4 + ba lối vào | T7 | — |
| 4 | T9 `ExportCsvUseCase` (F-020, C10) | T1, T2 | T6 |
| 7 | T10 xuất: `DocumentFolder`, dòng Cài đặt, hộp thoại E-S1 (C9) | T8, T9 | — |
| 8 | T11 nghiệm thu và kiểm trên máy | T10 | — |

Critical path: T2 → T3 → T5 → T6 → T7 → T8 → T10 → T11. Làm lần lượt theo thứ tự T1 … T11 (một phiên).

## Task List

### Phase 1: Đọc / ghi CSV và quy tắc

#### Task 1: `CsvReader` và `CsvWriter`

**Description:**
- `data/csv/CsvReader.kt`: `read(input: InputStream): CsvReadResult`.
  - UTF-8 chặt (`CharsetDecoder` báo lỗi khi gặp byte sai), bỏ BOM.
  - Dấu phân cách: đếm `;` và `,` ngoài ngoặc kép ở dòng đầu, dấu nhiều hơn thắng.
  - RFC 4180: ô bọc `"…"`, `""` bên trong, xuống dòng trong ô, CRLF / LF; bỏ dòng trống hoàn toàn nhưng giữ **số dòng trong file** cho từng dòng.
- `data/csv/CsvWriter.kt`: `write(output, rows)` với BOM, `;`, CRLF; bọc ô có `;`, `"`, xuống dòng.
- `CsvReadResult` và `CsvRow(lineNumber, cells)` đặt ở `domain/csvimport/CsvTable.kt` để domain dùng.

**Acceptance criteria:**
- [x] BOM có / không, `;` và `,`, ô có ngoặc kép, `""`, xuống dòng trong ô, dòng trống, CRLF → đúng ô và đúng số dòng; byte sai UTF-8 → `NotUtf8`.
- [x] `CsvWriter` rồi `CsvReader` đọc lại ra đúng các ô (kể cả ô có `;`, `"` và xuống dòng); file bắt đầu bằng BOM, dòng kết thúc CRLF.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.data.csv.*"` + cổng.

**Blocked by:** None.

**Files likely touched:** `data/csv/CsvReader.kt` (mới), `data/csv/CsvWriter.kt` (mới), `domain/csvimport/CsvTable.kt` (mới), `test/.../data/csv/CsvReaderTest.kt`, `CsvWriterTest.kt` (mới).

**Estimated scope:** M.

#### Task 2: Số, ngày, tên tiếng Việt, dòng tiêu đề

**Description:**
- `domain/csvimport/CsvNumber.kt` (C3): theo mẫu trong spec; bỏ "₫" và khoảng trắng đầu / cuối; trả `BigDecimal?`.
- `domain/csvimport/CsvDate.kt`: `dd/MM/yyyy` hoặc `yyyy-MM-dd` (chặt, không nhận ngày không có thật).
- `domain/csvimport/CsvVocabulary.kt`:
  - tên nhóm mặc định theo id;
  - đơn vị, loại nền tảng, cách định giá ("Số lượng × giá", nhận cả "x");
  - loại giao dịch, nguồn mốc ("nhập tay" / "nhập file" / "API"), trạng thái;
  - hàm tìm theo `TextSearch.fold`.
- `domain/csvimport/ImportHeader.kt` (C1):
  - nhận dòng đầu, so tên cột theo `fold`, thứ tự tuỳ ý, bỏ cột lạ;
  - trả vị trí từng cột, hoặc `FileError.MissingColumns(list)`;
  - kiểm `Empty`, `TooManyRows` (> 500 dòng dữ liệu).

**Acceptance criteria:**
- [x] "1.234.567", "1234567", "1,5", "0,000125", " 200.000.000 ₫ " được; "1000.5", "1,234,567", "-5", "1.23", "" bị chặn.
- [x] "05/12/2026", "2026-12-05" được; "31/02/2026", "5/12/26" bị chặn.
- [x] Tên trong `CsvVocabulary` trùng với `strings.xml` (test Robolectric đọc `R.string`).
- [x] Tiêu đề "ten;NHOM;Nền tảng;…" (không dấu, hoa thường, thứ tự khác, cột lạ) được nhận; thiếu "Nền tảng" → `MissingColumns(["Nền tảng"])`; 500 dòng được, 501 → `TooManyRows`; chỉ có tiêu đề → `Empty`.

- Ghi chú: cột "Nguồn" của file xuất theo spec ("nhập tay" / "nhập file" / "API"), khác nhãn trong app ("Nhập tay" / "Nhập từ CSV" / "Cập nhật tự động"), nên không nằm trong test so với `strings.xml`; T9 thêm các tên còn lại của file xuất.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.csvimport.*"` + cổng.

**Blocked by:** None.

**Files likely touched:** `domain/csvimport/CsvNumber.kt`, `CsvDate.kt`, `CsvVocabulary.kt`, `ImportHeader.kt` (mới), test tương ứng (mới).

**Estimated scope:** M.

#### Task 3: Kiểm từng dòng

**Description:**
- `domain/csvimport/RowError.kt`: `sealed interface RowError`:
  - `Asset(AssetError)` để dùng lại A1 / G8;
  - `BadNumber(column, text)`, `BadDate(text)`, `UnknownCategory(name)`, `ArchivedCategory(name)`, `BadMethod(text)`, `BadUnit(text)`, `BadPlatformType(text)`, `PlatformMissing`, `PlatformArchived(name)`, `PlatformNameTooLong`, `NameTaken`, `DuplicateOf(line)`.
- `domain/csvimport/ImportValidator.kt`: `check(row, header, categories, today): RowCheck`.
  - Đọc ô; nhóm theo `nameKey` (nhóm mặc định qua `CsvVocabulary`, nhóm tự tạo `ACTIVE`; tự tạo `ARCHIVED` → `ArchivedCategory`).
  - Cách định giá trống → mặc định của nhóm; đơn vị trống và nhóm chỉ có một đơn vị → đơn vị đó; ngày trống → hôm nay.
  - Đổi số sang chuỗi `DecimalInput` hiểu, dựng `NewAssetInput` (với `platformId` tạm), gọi `AssetValidation.validate`, gom mọi lỗi.

**Acceptance criteria:**
- [x] Mỗi câu lỗi dòng trong spec (trừ nền tảng và trùng, để T5) có một test đưa ra đúng `RowError`; một dòng có nhiều lỗi thì báo đủ.
- [x] Nhóm mặc định, nhóm tự tạo, nhóm tự tạo đã lưu trữ, "Crypto" không có; "tiền gửi" (chữ thường) khớp "Tiền gửi".
- [x] Mặc định: "Vàng" thiếu cách định giá → số lượng × giá; "Cổ phiếu" thiếu đơn vị → cổ phiếu; "Vàng" thiếu đơn vị → lỗi đơn vị (nhóm có ba đơn vị); ngày trống → hôm nay (đồng hồ giả).

- Ghi chú:
  - `RowError` là danh sách phẳng, mỗi lỗi ứng với một câu của I-S2, thay vì bọc `AssetError`. Lỗi vẫn do `AssetValidation` (quy tắc của form) phát hiện; `ImportValidator` chỉ đổi sang câu có tên nhóm, đơn vị… mà file ghi.
  - Thêm hai câu spec chưa có: "Thiếu nhóm." (ô nhóm trống) và "Thiếu đơn vị." (số lượng × giá, nhóm có nhiều đơn vị, ô đơn vị trống). Cùng kiểu với "Thiếu tên." / "Thiếu nền tảng.".
  - Lỗi trong một dòng xếp theo thứ tự cột.
  - Một ô đã báo lỗi (trống, số sai dạng) được thay bằng giá trị tạm trước khi gọi quy tắc của form, để không báo hai lần.

**Verification:** `./gradlew testDebugUnitTest --tests "*ImportValidatorTest"` + cổng.

**Blocked by:** T2.

**Files likely touched:** `domain/csvimport/RowError.kt`, `ImportValidator.kt` (mới), `test/.../domain/csvimport/ImportValidatorTest.kt` (mới), có thể một file dữ liệu mẫu cho test.

**Estimated scope:** M.

#### Task 4: Ghi cả lô trong một transaction

**Description:**
- `domain/csvimport/ImportRepository.kt`: `saveAll(platforms: List<Platform>, assets: List<Asset>, valuations: List<Valuation>)`.
- `data/csvimport/ImportDao.kt`: `@Transaction insertAll(...)` gọi `@Insert` cho ba bảng.
- `data/csvimport/RoomImportRepository.kt`: map entity bằng các hàm map đã có. Thêm `importDao()` vào `AhaDatabase`, bind trong module Hilt.

**Acceptance criteria:**
- [x] Room in-memory: ghi 2 nền tảng, 3 tài sản, 3 mốc → đọc lại đủ, mốc có `source = CSV_IMPORT`.
- [x] Lỗi ở dòng cuối (giả lập bằng mốc cuối trùng id) → ném lỗi và **không** có nền tảng, tài sản, mốc nào được ghi.

**Verification:** `./gradlew testDebugUnitTest --tests "*RoomImportRepositoryTest"` + cổng; `AhaDatabase` vẫn version 8, không có file schema mới.

**Blocked by:** None.

**Files likely touched:** `domain/csvimport/ImportRepository.kt`, `data/csvimport/ImportDao.kt`, `data/csvimport/RoomImportRepository.kt` (mới), `core/database/AhaDatabase.kt`, `data/csvimport/CsvImportDataModule.kt` (mới; cấp DAO như `AssetDataModule`), test (mới).

**Estimated scope:** M.

#### Task 5: Xem trước và nhập

**Description:**
- `domain/csvimport/PreviewImportUseCase.kt`: `invoke(table: CsvReadResult): ImportPreview`.
  - Lỗi cả file → `ImportPreview.FileError(kind)`.
  - Còn lại là `Rows(rows: List<PreviewRow>, newPlatforms: List<String>, total)`.
  - Mỗi `PreviewRow` có `line`, tên, tên nhóm, tên nền tảng, `isNewPlatform`, giá trị hoặc số lượng / đơn vị / giá, `errors`.
  - C5: nền tảng theo `nameKey`: `ACTIVE` dùng; `ARCHIVED` → lỗi; không có → mới (kiểm tên và loại; nhiều dòng cùng một nền tảng mới chỉ tính **một**).
  - C6: trùng tài sản `TRACKED` → `NameTaken`; trùng dòng trước trong file (tên + nền tảng theo `nameKey`) → `DuplicateOf(n)`.
  - Sắp xếp: dòng lỗi trước, rồi theo số dòng.
- `domain/csvimport/CommitImportUseCase.kt`: nhận `Rows` không lỗi, dựng `Platform`, `Asset` (`TRACKED`), `Valuation` (`CSV_IMPORT`, `VND`) với id và thời gian từ `Clock`, gọi `ImportRepository.saveAll` một lần. Trả số tài sản đã nhập. Còn lỗi thì từ chối (C7).

**Acceptance criteria:**
- [x] File mẫu (3 dòng) trên dữ liệu trống → 0 lỗi, 3 nền tảng mới, tổng 300.000.000.
- [x] Hai dòng cùng "VPS" mới → `newPlatforms = ["VPS"]`; nhập xong có đúng một nền tảng "VPS", loại theo cột, trống → "Khác".
- [x] Nền tảng đã lưu trữ → lỗi; loại nền tảng lạ → lỗi; nền tảng đã có → không tính là mới.
- [x] Trùng tài sản đang theo dõi → `NameTaken`; trùng tài sản đã ngừng → được; trùng dòng 2 ở dòng 5 → `DuplicateOf(2)`.
- [x] Nhập: dữ liệu cũ không bị sửa hay xoá (C8); còn lỗi → không ghi gì.

- Ghi chú:
  - Test dùng một nền tảng có sẵn (Vietcombank), nên file mẫu ra 2 nền tảng mới; trên dữ liệu trống là 3 (kiểm ở T11).
  - Dòng còn lỗi không hiện số tiền (không đọc chắc được); dòng hợp lệ hiện giá trị hoặc số lượng × giá.
  - Nhiều dòng cùng một nền tảng mới: loại lấy theo dòng đầu tiên có loại đọc được, trống thì "Khác".
  - Độ phủ gói `domain/csvimport`: 404/404 dòng, 174/192 nhánh.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.csvimport.*"` + cổng; độ phủ gói `domain/csvimport` ≥ 90% dòng.

**Blocked by:** T3, T4.

**Files likely touched:** `domain/csvimport/PreviewImportUseCase.kt`, `ImportPreview.kt`, `CommitImportUseCase.kt` (mới), test (mới).

**Estimated scope:** M.

### Checkpoint: Domain và data
- [x] Cổng xanh; mọi quy tắc C1–C8 có test; database vẫn version 8.

### Phase 2: Nhập trên giao diện

#### Task 6: Đọc file người dùng chọn và ghi file mẫu

**Description:**
- `domain/csvimport/CsvDocuments.kt`: `read(ref: String): CsvReadResult`, `writeTemplate(ref: String)`.
- `domain/csvimport/TemplateRows.kt`: 12 cột và ba dòng ví dụ của spec.
- `data/csv/SafCsvDocuments.kt`:
  - mở bằng `ContentResolver.openInputStream` rồi đọc bằng `CsvReader`;
  - ghi mẫu bằng `openOutputStream` + `CsvWriter`;
  - chạy trên `@DefaultDispatcher` (như `BackupVerifier`; repo không có dispatcher IO riêng).
- Bind Hilt.

**Acceptance criteria:**
- [x] Robolectric: ghi mẫu vào một URI `file://` rồi đọc lại bằng `read` → bảng 12 cột, 4 dòng; đưa qua `PreviewImportUseCase` → 3 dòng hợp lệ.
- [x] URI không mở được → `Unreadable` (không ném lỗi ra ngoài); không log nội dung file (C11).

**Verification:** `./gradlew testDebugUnitTest --tests "*SafCsvDocumentsTest"` + cổng.

**Blocked by:** T1, T5.

**Files likely touched:** `domain/csvimport/CsvDocuments.kt`, `domain/csvimport/TemplateRows.kt`, `data/csv/SafCsvDocuments.kt`, `data/csv/CsvDataModule.kt` (mới, `@Binds`), test (mới).

**Estimated scope:** M.

#### Task 7: Màn "Nhập từ CSV" (I-S1, I-S2)

**Description:**
- `presentation/csvimport/ImportCsvViewModel.kt`:
  - trạng thái `Guide` / `Reading` / `Preview(fileName, preview)` / `FileError(kind)`;
  - sự kiện mở trình chọn file (`OpenDocument`, `text/*` và `*/*`) và trình chọn nơi lưu (`CreateDocument("text/csv")`, tên `aha-mau-tai-san.csv`); trước khi mở thì gọi `ExternalFlowGuard.begin()`, xong thì `end()` (L6);
  - `importAll()` gọi `CommitImportUseCase`.
- `presentation/csvimport/ImportCsvScreen.kt` (I-S1):
  - thanh trên;
  - thẻ ba bước với nút "Tải file mẫu" (snackbar "Đã lưu file mẫu") và nút chính "Chọn file CSV";
  - dòng phụ;
  - hộp thoại lỗi cả file với bốn câu, nút "Chọn file khác" / "Đóng";
  - tiến trình khi đang đọc.
- `presentation/csvimport/ImportPreview.kt` (I-S2):
  - đầu trang "{n} dòng · {e} dòng lỗi · {p} nền tảng mới";
  - dải lỗi (`error`) với nút "Chọn lại file", hoặc dải sẵn sàng (tổng qua `MoneyText`) với nút "Nhập {n} tài sản";
  - danh sách dòng: nhãn "Mới", viền `error`, từng câu lỗi.
- `presentation/csvimport/RowErrorText.kt`: đổi `RowError` / `AssetError` thành câu chữ của spec.
- Route `ImportRoutes.CSV = "import/csv"` gắn vào `AhaNavHost`.

**Acceptance criteria:**
- [x] I-S1 có đủ ba bước và dòng phụ; bấm "Chọn file CSV" → phát sự kiện mở trình chọn, `ExternalFlowGuard` đang bật.
- [x] Lỗi cả file → hộp thoại đúng câu ("File thiếu cột: Nền tảng." …), không có xem trước.
- [x] I-S2 còn lỗi: dòng lỗi đứng trước, có đủ câu lỗi, dải lỗi, có "Chọn lại file", không có nút nhập. Hết lỗi: "Sẵn sàng nhập 3 tài sản, tổng 300.000.000 ₫.", nút "Nhập 3 tài sản"; nền tảng mới có nhãn "Mới".
- [x] Đang ẩn số tiền → số ở I-S2 bị che.

- Ghi chú:
  - Trạng thái gọn hơn mô tả: `step` = `Guide` / `Preview`, cộng `fileError` (hộp thoại nằm trên bước đang có) và `isBusy` (thanh tiến trình, khoá nút).
  - Trình chọn file dùng `*/*` như khôi phục bản sao lưu (file CSV từ Drive / Zalo hay có MIME lạ).
  - UI I-S2 đặt ở `ImportPreviewContent.kt` (tránh trùng tên với `domain/csvimport/ImportPreview`), thẻ một dòng ở `ImportRowItem.kt`, ba bước I-S1 ở `ImportGuide.kt`.
  - `CsvDocuments` thêm `displayName(ref)` (giống `DocumentStorage.displayName`) để I-S2 hiện tên file.
  - Câu tự thêm (spec không có): "Tên nền tảng tối đa 50 ký tự.", "Không mở được file. Thử chọn lại." (C1, file không mở được), "Không lưu được file mẫu. Thử chọn nơi khác.", "Không nhập được. Chưa có tài sản nào được lưu." (lỗi khi ghi, C7).
  - Nút quay lại ở I-S2 thoát màn (không về I-S1); "Chọn lại file" mở lại trình chọn.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.csvimport.*"` + cổng.

**Blocked by:** T6.

**Files likely touched:** `presentation/csvimport/ImportCsvViewModel.kt`, `ImportCsvScreen.kt`, `ImportPreview.kt`, `RowErrorText.kt` (mới), `core/navigation/` (route), `res/values/strings.xml`, test (mới). Có thể hơn 5 file vì màn và câu chữ đi cùng nhau; mỗi file dưới 200 dòng.

**Estimated scope:** L (màn mới không tách được mà vẫn chạy).

#### Task 8: Nhập xong về S4, và ba lối vào

**Description:**
- `core/common/ImportNotice.kt` (`@Singleton`, `MutableStateFlow<Int?>`). Nhập xong: đặt số → `navigateToTopLevel(ASSETS)`.
- `AssetsTabScreen` có `SnackbarHost`, hiện "Đã nhập {n} tài sản" một lần rồi xoá số.
- Lối vào:
  - `EmptyAssets` thêm nút viền "Nhập từ file CSV";
  - `AssetsTabTopBar` thêm nút "Thêm lựa chọn" với menu "Nhập từ CSV";
  - `SettingsScreen` nhóm "Dữ liệu" thêm dòng "Nhập tài sản từ CSV".

**Acceptance criteria:**
- [x] Ba lối vào đều mở `import/csv`.
- [x] Nhập xong → tab Tài sản (mục "Tài sản") hiện "Đã nhập 3 tài sản" một lần; quay lại tab đó lần nữa không hiện lại.

- Ghi chú:
  - Không cần `ImportNotice` singleton: số tài sản vừa nhập giữ trong `AhaNavHost` bằng `rememberSaveable` (cùng cách `openGoalForm`, `historyAssetId`); tab Tài sản hiện snackbar rồi xoá số ngay (cùng cách "Đã đổi mã PIN" ở S-S1).
  - Nhập xong: bỏ màn nhập khỏi back stack rồi mới `navigateToTopLevel(ASSETS)`, để tab Tài sản không khôi phục lại màn nhập; mục đang chọn chuyển về "Tài sản".
  - Snackbar của tab Tài sản nằm trên nút "+" để không che nút.
  - Nút chính của I-S2 ("Nhập {n} tài sản" / "Chọn lại file") chuyển vào `bottomBar` của Scaffold: snackbar "Đã lưu file mẫu" trước đó từng che nút.
  - Dòng "Nhập tài sản từ CSV" ở Cài đặt nằm sau "Sao lưu tự động" (không có bản mẫu).
  - Test luồng Hilt `ImportCsvFlowTest`: ba lối vào; tải mẫu → chọn chính file đó → "3 dòng · 0 dòng lỗi · 3 nền tảng mới" → "Nhập 3 tài sản" → S4 có "Đã nhập 3 tài sản", sang tab khác rồi quay lại không hiện lại.

**Verification:** test UI của S4, Cài đặt, tab Tài sản + cổng.

**Blocked by:** T7.

**Files likely touched:** `core/common/ImportNotice.kt` (mới), `presentation/assets/AssetsTabScreen.kt`, `presentation/asset/list/AssetListScreen.kt`, `presentation/settings/SettingsScreen.kt`, `core/navigation/AhaNavHost.kt`, `strings.xml`, test.

**Estimated scope:** M.

### Phase 3: Xuất (F-020)

#### Task 9: Dữ liệu của ba file xuất

**Description:**
- `domain/csvexport/ExportTables.kt`: dựng ba bảng đúng cột của spec.
  - Số không dấu nghìn, thập phân `,`; ngày `yyyy-MM-dd`; tên tiếng Việt qua `CsvVocabulary`; nhóm tự tạo dùng tên của nó.
  - Phân loại giao dịch "Nạp" / "Rút" / "Không tính" theo `CashFlowClassifier`.
  - Sắp xếp: tài sản theo `sortOrder` của nhóm rồi tên; mốc theo tài sản rồi ngày; giao dịch theo ngày rồi lúc tạo.
- `domain/csvexport/ExportCsvUseCase.kt`:
  - tên file theo ngày hôm nay;
  - không có giao dịch nào (`TransactionRepository.observeAll().first()` rỗng) → không ghi file giao dịch;
  - ghi qua `CsvFolder.write(folderRef, files)`;
  - không đọc trạng thái ẩn số tiền (C10).

**Acceptance criteria:**
- [x] Có tài sản đã ngừng (trạng thái và ngày ngừng), giao dịch đã huỷ ("Đã huỷ"), số lẻ `0,5`, giá trị `1234567`, ngày ISO; đúng thứ tự cột và dòng.
- [x] Không có giao dịch → 2 file; có → 3 file với tên `aha-tai-san-2026-12-09.csv`, `aha-moc-dinh-gia-…`, `aha-giao-dich-…`.

- Ghi chú:
  - `ExportCsvUseCase.fileCount()` cho E-S1 biết 2 hay 3 file trước khi chọn thư mục.
  - Mốc định giá đọc theo từng tài sản (`observeValuations`), vì repo không có truy vấn lấy mọi mốc; vài trăm tài sản vẫn nhẹ.
  - Tên "Nguồn", trạng thái giao dịch và phân loại dòng tiền nằm trong `CsvVocabulary` (từ riêng của file, khác nhãn app nên không so với `strings.xml`).
  - Phân loại "Nạp" / "Rút" theo `countsAsInvestment` **hiện tại** của nhóm, như báo cáo dòng tiền.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.csvexport.*"` + cổng.

**Blocked by:** T1, T2.

**Files likely touched:** `domain/csvexport/ExportTables.kt`, `ExportCsvUseCase.kt`, `CsvFolder.kt` (mới), test (mới).

**Estimated scope:** M.

#### Task 10: Ghi vào thư mục, dòng trong Cài đặt, hộp thoại E-S1

**Description:**
- `data/csv/DocumentFolder.kt`:
  - `CsvFolder` qua `DocumentsContract.createDocument` trên URI thư mục, ghi bằng `CsvWriter`;
  - lỗi ở một file → `deleteDocument` các file đã ghi trong lần này, rồi báo lỗi (C9);
  - không gọi `takePersistableUriPermission`.
- `presentation/settings/ExportCsvViewModel.kt` + `ExportCsvDialog.kt`:
  - hộp thoại "Xuất dữ liệu ra CSV?" với câu cảnh báo theo 2 hoặc 3 file, nút "Huỷ" / "Chọn thư mục";
  - `OpenDocumentTree` có L6;
  - tiến trình "Đang xuất…";
  - snackbar "Đã xuất {2 / 3} file CSV" hoặc "Không ghi được file. Thử chọn thư mục khác.".
- `SettingsScreen` thêm dòng "Xuất dữ liệu ra CSV".

**Acceptance criteria:**
- [x] Robolectric: thư mục giả ghi được hai file rồi hỏng ở file thứ ba → hai file đầu bị xoá, kết quả là lỗi.
- [x] Hộp thoại có câu "File CSV không mã hoá: ai có file đều đọc được số liệu."; "Huỷ" không mở trình chọn; "Chọn thư mục" mở trình chọn với `ExternalFlowGuard` đang bật.
- [x] Đang ẩn số tiền → file xuất vẫn có số thật.

- Ghi chú:
  - Lớp ghi đặt tên `data/csv/DocumentCsvFolder.kt` (tránh trùng tên lớp `data/backup/DocumentFolder`); MIME `text/csv`; không giữ quyền thư mục.
  - ViewModel và hộp thoại ở `presentation/settings/csvexport/`; `SettingsRoute` giữ snackbar chung cho S-S1 và E-S1, dòng "Xuất dữ liệu ra CSV" gọi thẳng `ExportCsvViewModel.start`.
  - Tiến trình "Đang xuất…" là hộp thoại không đóng được bằng nút back hay chạm ngoài.
  - `FolderProvider` (test sao lưu) thêm `failOn` để hỏng đúng ở một tên file.
  - Test luồng Hilt `ExportCsvFlowTest`: bật "Ẩn số tiền" → xuất → "Đã xuất 2 file CSV", file tài sản có `200000000`.
  - `SettingsScreenTest`: thứ tự dòng đo bằng `positionInRoot` (không bị khung cuộn cắt) vì nhóm "Dữ liệu" thêm hai dòng đẩy "Cấu trúc dữ liệu" xuống dưới màn hình.

**Verification:** test `DocumentFolder`, ViewModel, hộp thoại + cổng.

**Blocked by:** T8, T9.

**Files likely touched:** `data/csv/DocumentFolder.kt` (mới), `presentation/settings/ExportCsvViewModel.kt`, `ExportCsvDialog.kt` (mới), `SettingsScreen.kt`, `strings.xml`, test.

**Estimated scope:** M.

### Phase 4: Nghiệm thu

#### Task 11: Luồng nghiệm thu và kiểm trên máy

**Description:**
- Flow test (Hilt, `MainActivity`), DB trống: trạng thái trống S4 → "Nhập từ file CSV" → chọn file mẫu (trả URI qua `Instrumentation` / launcher giả của test) → "3 dòng · 0 dòng lỗi · 3 nền tảng mới" → "Nhập 3 tài sản" → S4 có ba tài sản, snackbar; S0 tổng 300.000.000 ₫.
- Kiểm trên máy (bật stay awake khi test, tắt khi xong; sao lưu dữ liệu app trước, trả lại sau):
  - tải file mẫu;
  - nhập file mẫu;
  - file có lỗi (thiếu giá, "Crypto", "1000.5");
  - file dấu `,`;
  - nhập lại lần hai;
  - 501 dòng;
  - xuất ba file; ẩn số tiền;
  - sáng và tối.
- **Cần anh:** mở file mẫu và file xuất bằng Excel tiếng Việt thật (tôi không có Excel). Tôi sẽ kiểm byte (BOM, `;`, CRLF) và nội dung các file kéo về.

**Acceptance criteria:**
- [x] Mọi Success Criteria của spec có test hoặc đã kiểm trên máy (bảng dưới), trừ việc mở bằng Excel thật (để anh kiểm).
- [x] Database vẫn version 8; manifest không thêm quyền; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.

- Ghi chú (2026-12-09):
  - Test luồng `ImportCsvFlowTest` (làm ở T8, mở rộng ở T11): app trống → "Nhập từ file CSV" → "Tải file mẫu" (trả URI file qua `receiveResult` của Robolectric) → chọn chính file đó → "3 dòng · 0 dòng lỗi · 3 nền tảng mới" → "Nhập 3 tài sản" → S4 có "Đã nhập 3 tài sản" → S0 tổng 300.000.000 ₫.
  - Database version 8, `AndroidManifest.xml` không đổi so với `upstream/main`; độ phủ `domain` + `data` 97,7% dòng, 91,0% nhánh.
  - Kiểm trên máy (Z2461, 2026-12-09; sao lưu dữ liệu app trước, trả lại sau và so khớp hash `aha.db`; stay awake tắt lại):
    - S4 trống có "Nhập từ file CSV"; I-S1 đủ ba bước. "Tải file mẫu" → `aha-mau-tai-san.csv` có BOM, `;`, CRLF, 12 cột; snackbar "Đã lưu file mẫu".
    - Nhập file mẫu: "3 dòng · 0 dòng lỗi · 3 nền tảng mới", "tổng 300.000.000 ₫" → S4 "Đã nhập 3 tài sản"; FPT giá vốn 80.000.000 ₫, nguồn "Nhập từ CSV"; S0 tổng 300.000.000 ₫. Lối vào từ menu ⋮ và Cài đặt mở đúng màn.
    - File lỗi (thiếu giá, "Crypto", "1000.5"): đúng ba câu lỗi, dòng lỗi đứng trước, không có nút nhập; sửa file rồi "Chọn lại file" → nhập được.
    - File dấu `,` đọc đúng "1,5". Nhập lại file mẫu → mọi dòng "Nền tảng này đã có tài sản tên này.". 501 dòng → hộp thoại "Không đọc được file" đúng câu.
    - Xuất: cảnh báo đúng câu, chọn thư mục, 2 file (máy không có giao dịch; trường hợp 3 file chỉ có unit test); đang ẩn số tiền vẫn ghi số thật; quyền thư mục không bị giữ lại. I-S2 che số khi ẩn số tiền.
    - Sáng và tối đều ổn. Nút ghim đáy I-S2 nằm trên thanh điều hướng vì `Scaffold` ngoài cùng đã cộng inset `systemBars`; máy này ẩn thanh cử chỉ nên inset bằng 0.
  - Còn lại: mở file mẫu và file xuất bằng Excel tiếng Việt thật (anh kiểm).
  - Sửa sau review (2026-12-09), mỗi việc có test viết trước:
    - File chọn trên 2 MB không đọc vào bộ nhớ, báo "File quá lớn. Chọn file CSV dưới 2 MB." (câu anh chọn). Trước đó, chọn nhầm một video lớn có thể làm app văng vì hết bộ nhớ.
    - Nhập xong, màn giữ trạng thái bận tới khi đóng, nên chạm lần hai không ghi file thêm lần nữa.
    - C11: kiểm dòng khi nhập và dựng file khi xuất chạy trên `@DefaultDispatcher`, không chạy trên luồng giao diện.
    - I-S2: dòng lỗi vẫn hiện giá trị hoặc "{số lượng} {đơn vị} × {giá}" khi các ô số đọc được.
    - Kiểm lại trên máy: dòng lỗi "Crypto" hiện 5.000.000 ₫, dòng có "1000.5" không hiện số; file CSV 3 MB và một video 156 MB đều báo "File quá lớn", app không văng.

**Verification:** cổng đầy đủ + kiểm trên máy.

**Blocked by:** T10.

**Files likely touched:** `test/.../presentation/csvimport/ImportCsvFlowTest.kt` (mới), plan.

**Estimated scope:** S.

### Checkpoint: Xong
- [x] Mọi Success Criteria của spec đã có test hoặc đã kiểm trên máy.
- [x] Người dùng duyệt trước khi mở PR. — Đã qua: PR đã được duyệt và merge (MVP release, 09/12/2026).

## Đối chiếu Success Criteria của spec

| Tiêu chí | Task |
|---|---|
| "Tải file mẫu" → `aha-mau-tai-san.csv`, 12 cột, mở bằng Excel | T6, T7, T11 (Excel: anh kiểm) |
| Nhập file mẫu → "3 dòng · 0 dòng lỗi · 3 nền tảng mới", tổng 300.000.000 ₫, S4 ba tài sản, mốc "nhập file" | T5, T7, T8, T11 |
| Thiếu giá, "Crypto", "1000.5" → đúng ba dòng lỗi, không có nút nhập; sửa rồi chọn lại | T2, T3, T7, T11 |
| File dấu `,` đọc đúng | T1, T11 |
| Nhập lại cùng file → mọi dòng "Nền tảng này đã có tài sản tên này.", không ghi gì | T5, T11 |
| Hai dòng "VPS" mới → một nền tảng | T5 |
| 501 dòng → "File có hơn 500 dòng. Chia thành nhiều file." | T2, T7 |
| Xuất: cảnh báo, chọn thư mục, 2 / 3 file, "Giá trị hiện tại" cộng được trong Excel | T9, T10, T11 (Excel: anh kiểm) |
| Ẩn số tiền: I-S2 che, file xuất số thật | T7, T10 |
| Cổng xanh, độ phủ | mọi task |
| Database không đổi version, manifest không thêm quyền | T4, T11 |
| Kiểm trên máy sáng / tối | T11 |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Tên tiếng Việt trong `CsvVocabulary` lệch với `strings.xml` | Med | Test T2 so từng tên với `R.string` |
| `DecimalInput.parse` bỏ mọi dấu `.` nên "1.5" thành 15 | High | `CsvNumber` chặn trước (C3); chỉ chuỗi đã chuẩn hoá mới vào `NewAssetInput` |
| `name_key` của nền tảng là UNIQUE, gồm cả nền tảng đã lưu trữ | Med | C5 báo lỗi nền tảng lưu trữ trước khi ghi; nhiều dòng cùng nền tảng mới chỉ tạo một lần |
| Excel trên máy người dùng lưu CSV bằng mã hoá khác UTF-8 | Med | Lỗi cả file với hướng dẫn "CSV UTF-8" (C1) |
| Flow test không chạy được trình chọn file thật | Low | Launcher của trình chọn trả URI file test qua `ActivityResultRegistry` giả; trình chọn thật kiểm trên máy |
| Mở trình chọn làm app tự khoá | Med | Mọi trình chọn đều qua `ExternalFlowGuard` (L6); có test |

## Open Questions

1. **Đã chốt 2026-12-09: giữ dấu (theo đề xuất).** Khớp nhóm có bỏ dấu không? C4 viết "khớp theo `nameKey`", mà `nameKey` (`NameNormalizer.key`) **giữ dấu**, nhưng Testing Strategy lại ghi "khớp không dấu".
   - **Đề xuất:** khớp nhóm và nền tảng theo `nameKey` (không phân biệt hoa thường, giữ dấu), đúng C4 / C5 và F-001; chữ không dấu chỉ dùng cho tên cột, loại nền tảng, cách định giá, đơn vị.
   - Lý do: bỏ dấu có thể làm hai nhóm hay hai nền tảng khác nhau trùng khoá (ví dụ nhóm tự tạo "Vang" và "Vàng"). File mẫu đã có sẵn tên có dấu.
   - Người trả lời: chủ sản phẩm.
