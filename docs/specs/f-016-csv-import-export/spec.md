# Spec: F-016 — Nhập danh sách tài sản từ CSV (kèm F-020 xuất dữ liệu ra CSV)

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-06 | Bản đầu, từ brief `docs/requirements/aha-wealth/brief.md` (rev 1, F-016, F-020, luồng §4.1, Q-003), PRD (FR-09), spec F-001, F-002, F-004 (quy tắc tên, nhóm, cách định giá), và vòng hỏi đáp đợt D (X14–X18, chủ sản phẩm chấp nhận cả 5 khuyến nghị; vòng 1 Q6: thiết kế file mẫu theo trường của F-002). Bản mẫu không có màn CSV. Chủ sản phẩm đã duyệt 2026-12-06, kèm các điểm tự điền |

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất của app (brief §3).

**Vì sao:**
- Luồng "Bắt đầu dùng" của brief (§4.1) là: tải file CSV mẫu, điền danh sách tài sản đang có trong Excel, nhập vào app, app báo dòng lỗi trước khi lưu, rồi dashboard hiện tổng tài sản. Gõ tay 30 tài sản là cách chắc chắn nhất để chủ sở hữu bỏ app trước khi bỏ được Excel.
- Brief F-020 (Could): xuất tài sản, mốc định giá, giao dịch ra CSV mở được bằng Excel, để dữ liệu không bị khoá trong app.

**User stories:**
- Là chủ sở hữu, tôi tải file mẫu, chép danh sách từ Excel sang, lưu CSV rồi nhập. App chỉ ra dòng 7 thiếu giá, tôi sửa rồi nhập lại, cả 30 tài sản vào một lượt.
- Là chủ sở hữu, nền tảng chưa có trong app (ví dụ "VPS") được tạo luôn khi nhập.
- Là chủ sở hữu, tôi xuất toàn bộ dữ liệu ra ba file CSV và mở bằng Excel để tự phân tích.

**Ngoài phạm vi spec này:**

| Phần | Để ở / lý do |
|---|---|
| Nhập lịch sử các tháng cũ | Brief §8 và F-016: chỉ giá trị hiện tại |
| Nhập giao dịch, mục tiêu, phân bổ từ CSV | Brief chỉ nói danh sách tài sản |
| Nhập từ `.xlsx` | Không có thư viện đọc Excel; người dùng lưu thành CSV |
| Cập nhật tài sản đã có bằng CSV (ghi đè, gộp) | Không có trong brief |
| Xuất nhóm, nền tảng, mục tiêu riêng | F-020 chỉ nói tài sản, mốc định giá, giao dịch; tên nhóm và nền tảng có trong file tài sản |
| Backup toàn bộ | F-017 |

## Dữ liệu

**Không đổi database.** Nhập ghi vào `platform`, `asset`, `valuation` như F-001 / F-002. Mốc của tài sản nhập có `source = CSV_IMPORT` (đã có trong enum `ValuationSource`, F-002).

### File nhập

- **Mã hoá:** UTF-8, có hoặc không có BOM. Byte không hợp lệ UTF-8 → lỗi cả file "File không phải UTF-8. Trong Excel, chọn Lưu thành → CSV UTF-8."
- **Dấu phân cách:** đếm `;` và `,` ngoài ngoặc kép ở dòng tiêu đề, dấu nhiều hơn là dấu phân cách. Ô có dấu phân cách, ngoặc kép hoặc xuống dòng được bọc trong `"…"`, ngoặc kép bên trong viết `""` (RFC 4180).
- **Dòng tiêu đề** (bắt buộc, so theo `TextSearch.fold` nên không phân biệt hoa thường và dấu; thứ tự cột tuỳ ý; cột lạ bị bỏ qua):

| Cột | Bắt buộc | Nội dung |
|---|---|---|
| `Tên` | Có | Tên tài sản (A1: 1–50 ký tự) |
| `Nhóm` | Có | Tên nhóm mặc định ("Tiền mặt", "Tiền gửi", "Vàng", "Cổ phiếu", "ETF", "Quỹ mở", "Trái phiếu", "Bất động sản", "Tài sản khác") hoặc nhóm tự tạo đang hoạt động; khớp theo `nameKey` |
| `Nền tảng` | Có | Tên nền tảng; khớp theo `nameKey`; chưa có thì tạo (C5) |
| `Loại nền tảng` | Không | Chỉ dùng khi tạo nền tảng mới: "Ngân hàng", "Công ty chứng khoán", "Nền tảng quỹ", "Ví điện tử", "Tiền mặt/Két", "Nơi giữ vàng", "Khác". Trống → "Khác" |
| `Cách định giá` | Không | "Tổng giá trị" hoặc "Số lượng × giá" (chấp nhận "x" thay "×"). Trống → cách mặc định của nhóm |
| `Đơn vị` | Khi số lượng × giá | Một đơn vị cho phép của nhóm ("chỉ", "lượng", "gram", "cổ phiếu", "CCQ", "trái phiếu", "đơn vị"). Trống và nhóm chỉ có một đơn vị → đơn vị đó |
| `Số lượng` | Khi số lượng × giá | > 0, tối đa 6 chữ số thập phân |
| `Giá` | Khi số lượng × giá | Số nguyên > 0 |
| `Giá trị` | Khi tổng giá trị | Số nguyên > 0 (A1) |
| `Giá vốn` | Không | Số nguyên ≥ 0 |
| `Ghi chú` | Không | ≤ 500 ký tự |
| `Ngày định giá` | Không | `dd/MM/yyyy` hoặc `yyyy-MM-dd`, không sau hôm nay. Trống → hôm nay |

- **Số** (C3): chỉ chữ số, dấu `.` ngăn hàng nghìn (đúng nhóm 3 chữ số), dấu `,` thập phân. Ví dụ "1.234.567", "1234567", "1,5", "0,000125". Khoảng trắng và "₫" ở đầu / cuối được bỏ. "1000.5", "1,234,567", số âm → lỗi dòng, không đoán.
- **Tối đa 500 dòng dữ liệu** (không kể tiêu đề, bỏ dòng trống hoàn toàn).

### File mẫu `aha-mau-tai-san.csv`

UTF-8 có BOM, dấu `;`, đủ 12 cột theo thứ tự bảng trên, ba dòng ví dụ:

```
Tên;Nhóm;Nền tảng;Loại nền tảng;Cách định giá;Đơn vị;Số lượng;Giá;Giá trị;Giá vốn;Ghi chú;Ngày định giá
Sổ tiết kiệm 12 tháng;Tiền gửi;Vietcombank;Ngân hàng;Tổng giá trị;;;;200.000.000;;Đáo hạn 06/2027;
FPT;Cổ phiếu;TCBS;Công ty chứng khoán;Số lượng × giá;cổ phiếu;1.000;85.000;;80.000.000;;
Vàng nhẫn;Vàng;Két nhà;Tiền mặt/Két;Số lượng × giá;chỉ;2;7.500.000;;;;
```

### File xuất (F-020)

UTF-8 có BOM, dấu `;`, dòng tiêu đề tiếng Việt, số **không** có dấu ngăn hàng nghìn, thập phân `,` (ví dụ `1234567`, `0,5`), ngày `yyyy-MM-dd`, trạng thái bằng chữ tiếng Việt. Ba file, `{ngày}` là ngày xuất `yyyy-MM-dd`:

| File | Mỗi dòng | Cột |
|---|---|---|
| `aha-tai-san-{ngày}.csv` | Một tài sản, mọi trạng thái | Tên; Nhóm; Nền tảng; Cách định giá; Đơn vị; Số lượng; Giá; Giá trị hiện tại; Ngày định giá; Giá vốn; Trạng thái ("Đang theo dõi" / "Đã ngừng theo dõi"); Ngày ngừng; Ghi chú |
| `aha-moc-dinh-gia-{ngày}.csv` | Một mốc định giá | Tài sản; Nền tảng; Ngày định giá; Số lượng; Giá; Giá trị; Nguồn ("nhập tay" / "nhập file" / "API") |
| `aha-giao-dich-{ngày}.csv` | Một giao dịch (F-013), kể cả đã huỷ | Ngày; Loại; Tài sản; Nền tảng; Tài sản đích; Số lượng; Giá; Phí; Số tiền; Phân loại ("Nạp" / "Rút" / "Không tính"); Giá vốn thay đổi; Trạng thái ("Hiệu lực" / "Đã huỷ"); Ghi chú |

Chưa có F-013 thì không ghi file giao dịch. Sắp xếp: tài sản theo nhóm (`sortOrder`) rồi tên; mốc theo tài sản rồi ngày; giao dịch theo ngày rồi lúc tạo.

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| C1 | **Đọc file** (`ACTION_OPEN_DOCUMENT`, loại `text/*` và `*/*`): lỗi cả file (mã hoá, không có dòng tiêu đề, thiếu cột bắt buộc, quá 500 dòng, file trống) → báo một lỗi, không có xem trước. |
| C2 | **Kiểm từng dòng** theo A1 của F-002 (tên, nhóm, cách định giá hợp lệ với nhóm, số lượng, giá, giá trị), F-004 G8 (nhóm đã lưu trữ không dùng được), cột theo bảng ở trên. Một dòng có thể có nhiều lỗi; báo đủ. |
| C3 | Số theo quy tắc "Số" ở trên; số lượng dùng `DecimalInput.parse` sau khi đã kiểm định dạng. |
| C4 | **Nhóm** khớp theo `nameKey` với nhóm mặc định và nhóm tự tạo `ACTIVE`. Không khớp → lỗi "Không có nhóm «X»". Không tự tạo nhóm. |
| C5 | **Nền tảng** khớp theo `nameKey` (F-001). Khớp nền tảng `ACTIVE` → dùng. Khớp nền tảng `ARCHIVED` → lỗi "Nền tảng «X» đang được lưu trữ. Khôi phục nó trước khi nhập." Không khớp → tạo mới (tên đã chuẩn hoá, loại theo cột "Loại nền tảng", loại không đọc được → lỗi "Loại nền tảng «X» không hợp lệ"). Nhiều dòng cùng một nền tảng mới → tạo **một** lần. Tên nền tảng mới phải hợp lệ theo F-001 (1–50 ký tự). |
| C6 | **Trùng:** tên + nền tảng (theo `nameKey`) trùng một tài sản `TRACKED` đã có → lỗi "Nền tảng này đã có tài sản tên này" (A2). Trùng một dòng **trước đó** trong file → lỗi "Trùng với dòng {n}". |
| C7 | **Cả file hoặc không gì:** còn ít nhất một dòng lỗi thì không nhập được. Hết lỗi thì trong **một transaction**: tạo các nền tảng mới, rồi mỗi dòng một `Asset` (`TRACKED`) và một `Valuation` (ngày định giá, `source = CSV_IMPORT`, `currency = "VND"`). Lỗi giữa chừng → không ghi gì. |
| C8 | Nhập không bao giờ sửa hay xoá dữ liệu đã có. |
| C9 | **Xuất (F-020):** chọn thư mục (`ACTION_OPEN_DOCUMENT_TREE`, quyền chỉ dùng cho lần này, không giữ lâu dài); ghi hai hoặc ba file bằng `DocumentsContract`. Trùng tên file trong thư mục → hệ thống tự thêm hậu tố. Lỗi khi ghi một file → xoá các file đã ghi trong lần này, báo lỗi. |
| C10 | **Xuất là dữ liệu thật**, không theo ẩn số tiền (F-009), không mã hoá. Luôn hỏi xác nhận kèm cảnh báo trước khi chọn thư mục. |
| C11 | Đọc, kiểm, ghi file chạy ngoài luồng giao diện; màn có tiến trình. Không log nội dung file, tên tài sản, số tiền. Mở trình chọn file / thư mục có bật cờ L6 của F-018. |

## Màn hình

Không có bản mẫu: dựng bằng thành phần đã có (danh sách, thẻ, sheet). Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Mọi số tiền chỉ để đọc trong xem trước qua `MoneyText` (bị che khi ẩn số tiền, F-009).

**Lối vào nhập:**
- Trạng thái trống của S4 (F-002): thêm nút viền "Nhập từ file CSV" dưới "Thêm tài sản đầu tiên".
- Menu thanh trên của tab Tài sản: mục "Nhập từ CSV".
- Cài đặt (S-S1 của F-019), nhóm "Dữ liệu": dòng "Nhập tài sản từ CSV" và dòng "Xuất dữ liệu ra CSV".

**I-S1 — Nhập từ CSV** (route `import/csv`, màn toàn trang).
- Thanh trên: quay lại, tiêu đề "Nhập từ CSV".
- Thẻ hướng dẫn:
  1. "Tải file mẫu, điền danh sách tài sản đang có (mỗi dòng một tài sản)." → nút "Tải file mẫu" (trình chọn nơi lưu, tên `aha-mau-tai-san.csv`; xong snackbar "Đã lưu file mẫu").
  2. "Trong Excel, lưu thành CSV UTF-8." 
  3. "Chọn file để xem trước. Aha báo dòng lỗi trước khi lưu." → nút chính "Chọn file CSV".
- Dòng phụ: "Chỉ nhập giá trị hiện tại, không nhập lịch sử. Nền tảng chưa có sẽ được tạo mới."
- Lỗi cả file (C1): hộp thoại "Không đọc được file", nội dung theo lỗi ("File không phải UTF-8. Trong Excel, chọn Lưu thành → CSV UTF-8." · "File thiếu cột: {các cột}." · "File có hơn 500 dòng. Chia thành nhiều file." · "File không có dữ liệu."), nút "Chọn file khác" / "Đóng".

**I-S2 — Xem trước** (cùng route, sau khi đọc file).
- Đầu trang: tên file; "{n} dòng · {e} dòng lỗi · {p} nền tảng mới".
- Còn lỗi: dải màu `error` "Sửa các dòng lỗi trong file rồi chọn lại. Aha chỉ nhập khi mọi dòng đều đúng." Nút chính "Chọn lại file", nút "Lưu" không có.
- Hết lỗi: dải "Sẵn sàng nhập {n} tài sản, tổng {tổng giá trị}." và nút chính "Nhập {n} tài sản".
- Danh sách: dòng lỗi đứng trước (theo số dòng), rồi dòng hợp lệ. Mỗi dòng: "Dòng {số dòng trong file}" · tên · "{nhóm} · {nền tảng}" (nền tảng mới có nhãn "Mới") · giá trị hoặc "{số lượng} {đơn vị} × {giá}". Dòng lỗi viền `error`, dưới là từng lỗi màu `error`.
- Câu chữ lỗi dòng: "Thiếu tên." · "Tên tối đa 50 ký tự." · "Không có nhóm «X»." · "Nhóm «X» đang được lưu trữ." · "Thiếu nền tảng." · "Nền tảng «X» đang được lưu trữ. Khôi phục nó trước khi nhập." · "Loại nền tảng «X» không hợp lệ." · "Cách định giá «X» không hợp lệ." · "Nhóm «X» không dùng cách định giá này." · "Đơn vị «X» không dùng được cho nhóm này." · "Thiếu số lượng." / "Số lượng phải lớn hơn 0." / "Số lượng tối đa 6 chữ số thập phân." · "Thiếu giá." / "Giá phải là số nguyên lớn hơn 0." · "Thiếu giá trị." / "Giá trị phải là số nguyên lớn hơn 0." · "Giá vốn phải là số nguyên từ 0 trở lên." · "Ghi chú tối đa 500 ký tự." · "Ngày định giá «X» không đúng dạng dd/MM/yyyy." · "Ngày định giá không được sau hôm nay." · "Số «X» không đúng dạng (ví dụ 1.234.567 hoặc 1,5)." · "Nền tảng này đã có tài sản tên này." · "Trùng với dòng {n}."
- Nhập xong: về tab Tài sản (S4), snackbar "Đã nhập {n} tài sản".

**E-S1 — Xuất dữ liệu ra CSV** (từ Cài đặt).
- Hộp thoại "Xuất dữ liệu ra CSV?" / "Aha ghi {2 / 3} file (tài sản, mốc định giá{, giao dịch}) vào thư mục bạn chọn. File CSV không mã hoá: ai có file đều đọc được số liệu." · "Huỷ" / "Chọn thư mục".
- Chọn thư mục → tiến trình "Đang xuất…" → snackbar "Đã xuất {2 / 3} file CSV". Lỗi → "Không ghi được file. Thử chọn thư mục khác."

## Tech Stack

Như spec F-001. **Không thêm thư viện CSV:** đọc / ghi CSV theo RFC 4180 bằng một lớp nhỏ trong `data/csv`, có test riêng.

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
  domain/csvimport/              → ImportRow, RowError (sealed), CsvNumber (C3), ImportHeader, ImportValidator (C2, C4–C6),
                                   PreviewImportUseCase, CommitImportUseCase (C7), TemplateRows
  domain/csvexport/              → ExportTables (dòng của ba file), ExportCsvUseCase (C9, C10)
  data/csv/                      → CsvReader (mã hoá, BOM, dấu phân cách, ngoặc kép), CsvWriter, CsvDocumentStorage (SAF)
  data/asset/, data/platform/    → ghi nhiều nền tảng / tài sản / mốc trong một transaction (C7)
  presentation/csvimport/        → ImportCsvScreen (I-S1, I-S2), ImportRowItem, ViewModel
  presentation/settings/         → dòng "Nhập tài sản từ CSV", "Xuất dữ liệu ra CSV", hộp thoại E-S1
  presentation/asset/list/       → nút "Nhập từ file CSV" ở trạng thái trống, mục menu
```

Domain không import `android.*`: đọc / ghi file qua interface luồng ký tự. Mỗi file code dưới 200 dòng.

## Code Style

Như spec F-001 và F-002: quy tắc trong `domain`, lỗi là kiểu `sealed`, tiền là `BigDecimal`.

```kotlin
object CsvNumber {
    private val grouped = Regex("""\d{1,3}(\.\d{3})+(,\d+)?""")
    private val plain = Regex("""\d+(,\d+)?""")

    /** C3: Vietnamese numbers only; anything ambiguous is an error, never a guess. */
    fun parse(cell: String): BigDecimal? {
        val text = cell.trim().removeSuffix("₫").trim()
        if (!grouped.matches(text) && !plain.matches(text)) return null
        return BigDecimal(text.replace(".", "").replace(',', '.'))
    }
}
```

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (data) | JUnit4 | `CsvReader`: BOM có / không, `;` và `,`, ô có ngoặc kép, `""`, xuống dòng trong ô, dòng trống, CRLF; byte sai UTF-8 → lỗi. `CsvWriter`: bọc ô có `;` hoặc xuống dòng, BOM, CRLF |
| Unit (domain) | JUnit4, repository giả, đồng hồ giả | C1 thiếu cột, 500 / 501 dòng; C3 "1.234.567", "1234567", "1,5" được, "1000.5", "1,234,567", "-5", "1.23" bị chặn; C2 mỗi lỗi dòng; C4 nhóm mặc định, nhóm tự tạo, nhóm lưu trữ, khớp không dấu; C5 nền tảng có / lưu trữ / mới, nhiều dòng một nền tảng mới tạo một lần, loại trống → "Khác"; C6 trùng tài sản đang theo dõi, trùng trong file, trùng tài sản đã ngừng thì được; mặc định cách định giá và đơn vị theo nhóm; ngày trống → hôm nay |
| DAO | Room in-memory trên Robolectric | C7 một transaction: lỗi ở dòng cuối (giả lập) → không có nền tảng, tài sản, mốc nào được ghi; mốc có `source = CSV_IMPORT` |
| Xuất | JUnit4 trên Robolectric | Ba file đúng cột, số không dấu nghìn, thập phân `,`, ngày ISO; có tài sản đã ngừng, giao dịch đã huỷ; file mẫu đọc lại bằng `CsvReader` + validator ra 3 dòng hợp lệ |
| ViewModel | coroutines-test, Turbine | I-S1 → I-S2; còn lỗi thì không có nút nhập; nhập xong phát sự kiện về S4 |
| UI | Compose UI Test trên Robolectric | I-S1 đủ ba bước; I-S2 dòng lỗi trước, nhãn "Mới", hai dải; hộp thoại lỗi cả file; hộp thoại E-S1 có câu cảnh báo |
| Luồng (Hilt) | `@HiltAndroidTest` + `createAndroidComposeRule<MainActivity>` | Nhập file mẫu trên DB trống → S4 có 3 tài sản, S0 tổng 300.000.000 ₫, có 3 nền tảng mới |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain` và `data`: ≥ 90% dòng, ≥ 80% nhánh.

## Boundaries

- **Always:** như F-001, F-002 · nhập trong một transaction, cả file hoặc không gì · kiểm bằng đúng quy tắc A1 / A2 / G8 / F-001 đang dùng ở form, không viết lại quy tắc riêng · cảnh báo trước khi xuất.
- **Ask first:** nhập một phần · tự tạo nhóm khi nhập · nhập lịch sử hay giao dịch · đọc `.xlsx` · thêm thư viện CSV / Excel.
- **Never:** như F-001, F-002 · đoán số mơ hồ ("1000.5") · sửa hay xoá dữ liệu đã có khi nhập · log nội dung file · che số khi xuất.

## Success Criteria

- [ ] I-S1 "Tải file mẫu" → lưu `aha-mau-tai-san.csv`; mở bằng Excel tiếng Việt: đúng 12 cột, chữ tiếng Việt có dấu đúng.
- [ ] Nhập lại chính file mẫu trên app trống → I-S2 "3 dòng · 0 dòng lỗi · 3 nền tảng mới", "Sẵn sàng nhập 3 tài sản, tổng 300.000.000 ₫." → "Nhập 3 tài sản" → S4 có Sổ tiết kiệm 12 tháng (200.000.000 ₫), FPT (85.000.000 ₫, giá vốn 80.000.000 ₫), Vàng nhẫn (15.000.000 ₫); mốc ghi nguồn "nhập file".
- [ ] File có dòng thiếu giá, dòng nhóm "Crypto" không tồn tại, dòng "1000.5" → I-S2 báo đúng ba dòng với đúng câu lỗi, không có nút nhập; sửa file rồi "Chọn lại file" → nhập được.
- [ ] File lưu bằng Excel với dấu `,` (không phải `;`) vẫn đọc đúng.
- [ ] Nhập lại cùng file lần nữa → mọi dòng lỗi "Nền tảng này đã có tài sản tên này.", không có gì bị ghi.
- [ ] Hai dòng cùng nền tảng mới "VPS" → chỉ một nền tảng "VPS" được tạo.
- [ ] File 501 dòng → "File có hơn 500 dòng. Chia thành nhiều file."
- [ ] Cài đặt → "Xuất dữ liệu ra CSV" → hộp thoại có câu "File CSV không mã hoá…" → chọn thư mục → có `aha-tai-san-{hôm nay}.csv`, `aha-moc-dinh-gia-…`, (`aha-giao-dich-…` khi có F-013); mở bằng Excel tiếng Việt, cột "Giá trị hiện tại" là số cộng được.
- [ ] Đang ẩn số tiền: I-S2 che số; file xuất vẫn có số thật.
- [ ] Cổng (spotless, test, Kover, lint, build) xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.
- [ ] Database không đổi version; manifest không thêm quyền.
- [ ] Đã kiểm trên máy thật ở chế độ sáng và tối (không có bản mẫu), và mở file xuất bằng Excel thật.

## Open Questions

**Đã chốt trong vòng hỏi đáp (2026-12-06):**
1. File mẫu theo trường của F-002 (Q-003 chưa có câu trả lời); dòng tiêu đề tiếng Việt, 12 cột.
2. UTF-8, tự nhận `;` hoặc `,`, số kiểu Việt Nam, số mơ hồ là lỗi.
3. Nhóm không khớp là lỗi, không tự tạo; nền tảng mới tự tạo; nền tảng lưu trữ là lỗi; trùng là lỗi; tối đa 500 dòng.
4. Cả file hoặc không gì.
5. Lối vào nhập: trạng thái trống S4, menu tab Tài sản, Cài đặt.
6. Xuất ba file vào một thư mục, `;`, BOM, số không dấu nghìn, thập phân `,`, ngày ISO, có cảnh báo không mã hoá.

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-06:**
1. Cột lạ bị bỏ qua; tên cột so không phân biệt hoa thường và dấu; thứ tự cột tuỳ ý.
2. "Ngày định giá" nhận cả `dd/MM/yyyy` và `yyyy-MM-dd`; "Cách định giá" nhận "x" thay "×"; bỏ "₫" và khoảng trắng quanh số.
3. Trùng một tài sản **đã ngừng theo dõi** thì được (như A2).
4. Quyền thư mục khi xuất chỉ dùng một lần, không giữ lâu dài; lỗi giữa chừng thì xoá các file đã ghi.
5. Toàn bộ câu chữ của I-S1, I-S2, E-S1 (không có bản mẫu).

**Từ brief, cần kiểm khi dùng thật:** Q-003 (cột của file Excel hiện tại): lần nhập đầu tiên sẽ cho biết file mẫu có cần thêm cột hay đổi cách định giá mặc định của nhóm nào không. Q-004 (quy mô) đếm được ngay khi nhập.

**Phụ thuộc:** nhóm tự tạo (F-004); `TextSearch.fold` (F-015 / F-013); file giao dịch cần F-013; dòng trong Cài đặt cần F-019.
