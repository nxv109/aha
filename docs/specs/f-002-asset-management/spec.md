# Spec: F-002 — Quản lý tài sản (kèm F-003 nhóm mặc định và lõi của F-006)

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-05 | Bản đầu, từ brief `docs/requirements/aha-wealth/brief.md` (rev 1), bản mẫu `AddAsset` / `AssetList` / `AssetDetail` và vòng hỏi đáp F-002 (16 câu, chủ sản phẩm chấp nhận cả 16 khuyến nghị). Chủ sản phẩm đã duyệt 2026-12-06, kèm bốn điểm tự điền |
| 2 | 2026-12-10 | CR F-027: ô số tiền dùng bàn phím tính toán của F-027 thay cho bàn phím số |
| 3 | 2026-12-10 | CR (không có ticket, chủ sản phẩm duyệt 2026-12-10): người dùng hiểu nhầm "Giá 1 chỉ" là giá vốn. S6 khi thêm: nhãn "Giá hiện tại 1 {đơn vị}" kèm dòng phụ; ô Giá vốn ra khỏi "Thông tin thêm", có link "Dùng {giá trị} làm giá vốn"; Tiền mặt không có ô Giá vốn khi thêm. Form sửa giữ như cũ. Lệch bản mẫu `AddAsset.dc.html` |
| 4 | 2026-12-11 | CR (không có ticket, chủ sản phẩm duyệt 2026-12-11): luồng thêm tài sản và ghi giao dịch đi đủ các bước như bản mẫu. Thêm: S5 → S6 → bước "Phân bổ vào mục tiêu" (G-S7 của F-011) → S6c "Xem lại và lưu" → S6d "Đã thêm tài sản"; có dòng "Bước n/4" và thanh tiến độ; lưu tài sản cùng phân bổ trong một transaction. Sửa vẫn một màn |

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất của app (brief §3).

**Vì sao:** tài sản là thứ app đếm. Cập nhật nhanh (F-005), dashboard (F-007), mục tiêu (F-012) đều cần danh sách tài sản và giá trị hiện tại của từng khoản. Brief đặt mục tiêu tạo một tài sản trong ≤ 1 phút.

**Phạm vi spec này:**
- **F-002:** tạo, sửa, xem chi tiết, ngừng theo dõi, mở lại, xoá tài sản tạo nhầm; danh sách tài sản.
- **F-003:** 9 nhóm tài sản mặc định, có sẵn từ lúc cài.
- **Lõi của F-006:** bảng mốc định giá. Khi tạo tài sản, giá trị ban đầu được ghi thành mốc đầu tiên. Chi tiết tài sản hiện danh sách mốc (chỉ đọc).
- **Nối với F-001:** tổng giá trị và số tài sản thật trên dòng nền tảng, danh sách tài sản trong chi tiết nền tảng, quy tắc R4/R6 chạy trên dữ liệu thật.

**User stories:**
- Là chủ sở hữu, tôi thêm "Sổ tiết kiệm 12 tháng" ở Vietcombank, số dư gốc 200.000.000 ₫, để nó được tính vào tổng tài sản.
- Là chủ sở hữu, tôi thêm "FPT" ở công ty chứng khoán, 1.000 cổ phiếu × 85.000 ₫, giá vốn 72.000.000 ₫.
- Là chủ sở hữu, tôi sửa tên, ghi chú, giá vốn hoặc chuyển tài sản sang nền tảng khác.
- Là chủ sở hữu, tôi ngừng theo dõi khoản đã tất toán, lịch sử vẫn còn, và mở lại được nếu bấm nhầm.
- Là chủ sở hữu, tôi xoá một tài sản vừa tạo nhầm.

**Ngoài phạm vi spec này** (bản mẫu có, để chức năng khác):

| Phần | Để ở |
|---|---|
| Thêm / sửa / xoá mốc định giá, sheet "Cập nhật giá", biểu đồ lịch sử định giá | F-006 |
| Bước "Phân bổ vào mục tiêu" trong luồng thêm (G-S7), phần phân bổ ở chi tiết | F-011 / F-012 |
| Chọn tiền tệ VND / USD | Q-002 của brief |
| Dấu "Giá cũ N ngày" | F-008 |
| Lãi/lỗ (số tiền và %) trên dòng và ở chi tiết | F-014 |
| Tìm kiếm, chip nhóm, sheet "Lọc và sắp xếp" | F-015 |
| Mục "Giao dịch" ở chi tiết, nút "Ghi giao dịch" | F-013 |
| Nhóm tài sản tự tạo | F-004 |
| Ẩn số tiền | F-009 (mọi số tiền vẫn đi qua `MoneyText`) |

## Dữ liệu

Database lên **version 2**, có migration 1 → 2 (thêm 3 bảng, không đổi bảng `platforms`).

### `AssetCategory` (F-003)

| Trường | Kiểu | Quy tắc |
|---|---|---|
| `id` | String | Nhóm mặc định dùng id cố định (bảng dưới). Nhóm tự tạo (F-004) sẽ dùng UUID |
| `isDefault` | Boolean | `true` cho 9 nhóm có sẵn |
| `name` | String? | `null` với nhóm mặc định: tên lấy từ `strings.xml` theo `id`. Nhóm tự tạo lưu tên ở đây |
| `defaultMethod` | Enum `ValuationMethod` | Cách định giá mặc định khi tạo tài sản |
| `sortOrder` | Int | Thứ tự cố định, cũng là thứ tự màu biểu đồ (`docs/design/aha-design-tokens.md` §3) |

9 nhóm được migration 1 → 2 chèn sẵn (và có mặt khi tạo DB mới):

| # | `id` | Tên | Gợi ý (bước chọn nhóm) | Cách định giá mặc định | Đổi cách được không | Đơn vị | Màu |
|---|---|---|---|---|---|---|---|
| 1 | `cash` | Tiền mặt | Ví, tiền mặt cá nhân | Tổng giá trị | Không | — | `chart.cash` |
| 2 | `deposit` | Tiền gửi | Tiết kiệm có kỳ hạn | Tổng giá trị | Không | — | `chart.deposit` |
| 3 | `gold` | Vàng | Theo chỉ, lượng hoặc gram | Số lượng × giá | Có | chỉ (mặc định), lượng, gram | `chart.gold` |
| 4 | `stock` | Cổ phiếu | Mã cổ phiếu và số lượng | Số lượng × giá | Có | cổ phiếu | `chart.stock` |
| 5 | `etf` | ETF | Chứng chỉ quỹ ETF | Số lượng × giá | Có | CCQ | `chart.etf` |
| 6 | `fund` | Quỹ mở | Số chứng chỉ quỹ và NAV | Tổng giá trị | Có | CCQ | `chart.fund` |
| 7 | `bond` | Trái phiếu | Số lượng và giá | Số lượng × giá | Có | trái phiếu | `chart.bond` |
| 8 | `real_estate` | Bất động sản | Giá trị ước tính | Tổng giá trị | Không | — | `chart.realEstate` |
| 9 | `other` | Tài sản khác | Giá trị do bạn cập nhật | Tổng giá trị | Có | đơn vị | `chart.other` |

"Đổi cách được không": chỉ nhóm có đơn vị mới đổi được sang "Số lượng × giá", vì cách này cần đơn vị (xem Open Questions). Danh sách đơn vị là enum `AssetUnit` trong domain (`CHI`, `LUONG`, `GRAM`, `SHARE`, `FUND_CERT`, `BOND`, `UNIT`), nhãn lấy từ `strings.xml`.

### `Asset`

| Trường | Kiểu | Quy tắc |
|---|---|---|
| `id` | String (UUID) | Sinh khi tạo |
| `name` | String | Bắt buộc, chuẩn hoá bằng `NameNormalizer.displayName`, 1–50 ký tự |
| `nameKey` | String | `NameNormalizer.key(name)`. Index thường (không unique) trên `(platformId, nameKey)`; chặn trùng nằm ở domain (A2) |
| `categoryId` | String | FK → `AssetCategory` |
| `platformId` | String | FK → `Platform`, `ON DELETE RESTRICT` |
| `valuationMethod` | Enum | `TOTAL_VALUE` · `QUANTITY_PRICE`. Không đổi sau khi tạo |
| `unit` | `AssetUnit`? | Bắt buộc khi `QUANTITY_PRICE`, `null` khi `TOTAL_VALUE` |
| `currency` | String | Luôn `"VND"` ở spec này |
| `costBasis` | BigDecimal? | Tuỳ chọn, tổng tiền đã bỏ ra, số nguyên đồng ≥ 0 |
| `note` | String? | Tối đa 500 ký tự; rỗng sau khi cắt khoảng trắng lưu `null` |
| `status` | Enum | `TRACKED` · `STOPPED` |
| `stoppedAt` | Long? | Thời điểm ngừng theo dõi; `null` khi `TRACKED` |
| `createdAt`, `updatedAt` | Long | Epoch millis UTC |

### `Valuation` (mốc định giá)

| Trường | Kiểu | Quy tắc |
|---|---|---|
| `id` | String (UUID) | |
| `assetId` | String | FK → `Asset`, `ON DELETE CASCADE` (chỉ có tác dụng khi A7 cho xoá) |
| `valuationDate` | Long | Ngày theo lịch địa phương, lưu dạng epoch day (`LocalDate.toEpochDay()`) |
| `quantity` | BigDecimal? | Có khi tài sản `QUANTITY_PRICE`; > 0, tối đa 6 chữ số thập phân |
| `unitPrice` | BigDecimal? | Có khi `QUANTITY_PRICE`; số nguyên đồng > 0 |
| `value` | BigDecimal | `TOTAL_VALUE`: số nhập. `QUANTITY_PRICE`: `quantity × unitPrice` làm tròn half-up đến đồng |
| `currency` | String | `"VND"` |
| `source` | Enum `ValuationSource` | `MANUAL` (nhập tay) · `CSV_IMPORT` (F-016) · `API` (sau này). Spec này chỉ ghi `MANUAL` |
| `createdAt` | Long | Epoch millis UTC |

Mọi số tiền và số lượng là `BigDecimal` trong domain, lưu dạng chuỗi thập phân trong DB (như Phần 0 của spec F-001).

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| A1 | Kiểm khi lưu: tên 1–50 ký tự; có nhóm; có nền tảng đang hoạt động; cách định giá hợp lệ với nhóm. `QUANTITY_PRICE`: số lượng > 0 và ≤ 6 chữ số thập phân, giá là số nguyên > 0, có đơn vị thuộc danh sách của nhóm. `TOTAL_VALUE`: số tiền là số nguyên > 0. Giá vốn trống hoặc số nguyên ≥ 0. Ghi chú ≤ 500. Ngày định giá không sau hôm nay. |
| A2 | Tên trùng (theo `nameKey`) với một tài sản **đang theo dõi trên cùng nền tảng** → không lưu, báo "Nền tảng này đã có tài sản tên này". Khác nền tảng thì được trùng. Trùng với tài sản đã ngừng theo dõi thì được lưu. |
| A3 | Tạo tài sản ghi `Asset` và mốc định giá đầu tiên (`source = MANUAL`) trong **một transaction**. |
| A4 | Sửa được: tên, nhóm, nền tảng, giá vốn, ghi chú. Đổi nhóm chỉ sang nhóm cho phép cùng cách định giá của tài sản; tài sản `QUANTITY_PRICE` đổi nhóm thì đơn vị phải thuộc nhóm mới. Đổi đơn vị chỉ được khi tài sản mới có đúng một mốc. Nền tảng mới phải đang hoạt động. Số lượng, giá, giá trị không sửa ở đây (đổi qua mốc định giá, F-006). A2 áp dụng khi sửa, trừ trùng với chính nó. |
| A5 | Ngừng theo dõi: `TRACKED` → `STOPPED`, `stoppedAt = now`. Ngày ngừng là hôm nay, không chọn được. Từ lúc đó tài sản không tính vào tổng tài sản, tổng của nền tảng, số tài sản đang theo dõi. Mốc định giá giữ nguyên. |
| A6 | Mở lại theo dõi: `STOPPED` → `TRACKED`, `stoppedAt = null`. Bị chặn khi nền tảng của nó đang lưu trữ ("Nền tảng «X» đang được lưu trữ. Hãy khôi phục nền tảng trước.") hoặc khi A2 trùng ("Nền tảng này đã có tài sản đang theo dõi tên này"). |
| A7 | Xoá hẳn chỉ được khi tài sản có **đúng một mốc định giá** (và chưa có giao dịch, khi F-013 có bảng giao dịch). Xoá asset cùng mốc đó. Luôn hỏi xác nhận. Có từ hai mốc trở lên thì không hiện lựa chọn Xoá; chỉ ngừng theo dõi được. Đây là cách sửa khi nhập sai giá trị ban đầu, vì F-002 chưa sửa được mốc. |
| A8 | Giá trị hiện tại của một tài sản = `value` của mốc có `valuationDate` lớn nhất; cùng ngày thì mốc có `createdAt` lớn nhất. |
| A9 | Tổng tài sản (dùng để tính % ở spec này) = tổng giá trị hiện tại của mọi tài sản `TRACKED`. Tổng = 0 thì không hiện %. |
| A10 | `PlatformUsageReader` có bản cài đặt thật thay `NoAssetsPlatformUsageReader`: `observeHoldings()` = tổng giá trị hiện tại và số tài sản `TRACKED` theo nền tảng; `activeAssetCount` = số tài sản `TRACKED`; `hasAnyAsset` = có tài sản ở bất kỳ trạng thái nào. R4 và R6 của F-001 giữ nguyên câu chữ. |

## Màn hình

Câu chữ lấy từ bản mẫu, đổi "Tài khoản" thành **"Nền tảng"** (chốt ở F-001). Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Thẻ và ô nhập truyền `AhaRadius.card` / `AhaRadius.input`.

**S4 — Danh sách tài sản** (tab Tài sản → mục "Tài sản", thay "Sắp có"). Bản mẫu: `AssetList.dc.html`, `AssetListEmpty`.
- Dòng tóm tắt: "{N} tài sản" và tổng giá trị (`MoneyText`) của các tài sản đang theo dõi.
- Tài sản đang theo dõi gom thành thẻ theo nhóm. Đầu thẻ: chấm màu nhóm, "{Tên nhóm} · {số tài sản}", tổng của nhóm và "{x,x}%" trên tổng tài sản (A9). Các thẻ xếp theo tổng giảm dần, bằng nhau thì theo `sortOrder`.
- Mỗi dòng: tên; dòng phụ "{tên nền tảng} · {số lượng} {đơn vị}" (tài sản `TOTAL_VALUE` chỉ có tên nền tảng); giá trị bên phải. Trong thẻ xếp theo giá trị giảm dần, bằng nhau thì theo tên (`Collator` tiếng Việt). Chạm → S7.
- Nhóm "Đã ngừng theo dõi (n)" ở cuối, mặc định thu gọn, chỉ hiện khi n > 0. Dòng phụ thêm "Đã ngừng dd/MM/yyyy".
- Nút nổi "Thêm tài sản" → S5. Nút nổi chỉ hiện ở mục "Tài sản", không hiện ở mục "Nền tảng".
- Trống (chưa có tài sản nào, kể cả đã ngừng): "Chưa có tài sản nào" / "Thêm tài sản đầu tiên, như sổ tiết kiệm, vàng hay cổ phiếu, để thấy bức tranh tài chính của bạn." + nút "Thêm tài sản đầu tiên" → S5.

**Luồng thêm** (bản mẫu `AddAsset.dc.html`, rev 4): S5 (bước 1) → S6 (bước 2) → G-S7 của F-011 (bước 3) → S6c (bước 4) → S6d.
- Thanh trên của bước 1–4: dòng nhỏ "Bước {n}/4" (`onSurfaceVariant`) trên tiêu đề bước; bước 1 có nút đóng, bước 2–4 có nút quay lại. Dưới thanh trên là thanh tiến độ 4 đoạn: đoạn đã qua và đoạn hiện tại màu `primary`, còn lại `outlineVariant`.
- Nút của mỗi bước nằm ở thanh dưới cố định (nền `background`, đường kẻ trên `outlineVariant`), không cuộn theo nội dung.
- Quay lại giữa các bước giữ nguyên dữ liệu đã nhập. Rời luồng (đóng ở bước 1, quay lại từ bước 2) khi đã nhập → "Bỏ thay đổi?" (Bỏ / Tiếp tục sửa).
- Không có mục tiêu `ACTIVE` nào → bỏ qua bước 3: "Tiếp tục" ở S6 đi thẳng S6c; thanh tiến độ vẫn 4 đoạn.

**S5 — Chọn nhóm** (bước 1 của luồng thêm). Bản mẫu: `AddAsset.dc.html` bước 1.
- Thanh trên: nút đóng, tiêu đề "Chọn loại tài sản". Câu dẫn "Bạn đang thêm loại tài sản nào?".
- 9 thẻ nhóm, lưới 2 cột: chấm màu, tên, gợi ý (bảng `AssetCategory`). Chạm thẻ → S6 với nhóm đó; không có nút "Tiếp tục". Thanh dưới: "Chọn một loại để tiếp tục" (`onSurfaceVariant`).

**S6 — Thêm / sửa tài sản** (màn toàn trang). Bản mẫu: `AddAsset.dc.html` bước 2. Khi thêm: bước 2/4, tiêu đề "Thông tin tài sản". Khi sửa: tiêu đề "Sửa tài sản", không có dòng bước và thanh tiến độ.
- Dòng "Loại: {nhóm}" có chấm màu. Khi sửa: chọn nhóm bằng danh sách, chỉ gồm các nhóm A4 cho phép.
- Trường, theo thứ tự:
  1. **Tên tài sản**, bộ đếm `x/50`, gợi ý theo nhóm như bản mẫu ("Ví dụ: Ví chi tiêu", "Mã cổ phiếu", "Tên quỹ", "Ví dụ: Căn hộ"...).
  2. **Nền tảng**: chọn một trong các nền tảng đang hoạt động. Mặc định khi thêm: nền tảng của tài sản cùng nhóm được tạo gần nhất; chưa có thì trống. Nút "+ Nền tảng mới" mở S2 (form nền tảng của F-001); lưu xong quay về S6 với nền tảng vừa tạo được chọn sẵn, dữ liệu đã nhập giữ nguyên.
  3. **Cách định giá** (chỉ khi thêm, chỉ với nhóm đổi được): "Tổng giá trị" | "Số lượng × giá", mặc định theo nhóm. Khi sửa: hiện dạng chữ, không đổi được.
  4. `QUANTITY_PRICE`: **Số lượng** (phân cách thập phân ","), **Đơn vị** (chọn từ danh sách của nhóm; một đơn vị thì chỉ hiện chữ), **Giá hiện tại 1 {đơn vị}** (quỹ mở: "NAV / CCQ hiện tại"), dòng phụ "Giá thị trường hôm nay, không phải giá lúc mua." Các màn khác (cập nhật giá, cập nhật nhanh, giao dịch) giữ nhãn "Giá 1 {đơn vị}".
     `TOTAL_VALUE`: một ô số tiền, nhãn theo nhóm: Tiền mặt "Số dư", Tiền gửi "Số dư gốc", Bất động sản "Giá trị ước tính", các nhóm khác "Giá trị hiện tại".
  5. Ô **Giá trị hiện tại** (chỉ đọc, khi thêm): `QUANTITY_PRICE` hiện "{số lượng} {đơn vị} × {giá}" và kết quả; thiếu số thì "Nhập số lượng và giá để tính".
  6. **Giá vốn** (khi thêm, chỉ nhóm `counts_as_investment`; Tiền mặt không có ô này): tổng số tiền đã bỏ ra, gợi ý "Để trống nếu không nhớ". Khi đã có giá trị hiện tại (mục 4–5) lớn hơn 0 và ô Giá vốn khác giá trị đó (kể cả để trống), dưới ô hiện "Bạn mua với đúng giá hiện tại?" và nút dạng link "Dùng {giá trị} làm giá vốn". Chạm → ô Giá vốn thành giá trị đó, câu hỏi và link ẩn. Đổi số lượng, giá hay số tiền sau đó thì ô Giá vốn giữ số cũ; hai số lệch nhau nên link hiện lại với số mới. Link luôn hiện số thật, kể cả khi đang ẩn số tiền (F-009 H6).
  7. **Ngày định giá** (khi thêm): mặc định hôm nay, chọn được ngày trước đó. Dòng phụ "Nguồn định giá: nhập tay".
  8. **Thông tin thêm (tuỳ chọn)**, mặc định thu gọn khi thêm, mở sẵn khi sửa: **Ghi chú** (bộ đếm `x/500`); khi sửa có thêm **Giá vốn** (như mục 6 nhưng không có link) trước Ghi chú.
  Khi sửa, mục 4–7 không hiện (A4); riêng **Đơn vị** hiện khi A4 cho đổi.
- Ô số tiền hiện dấu chấm phân cách hàng nghìn ngay khi gõ, bàn phím tính toán (F-027).
- Nút "Lưu": kiểm tra khi bấm; sau lần bấm đầu, lỗi cập nhật ngay khi sửa. Lỗi dưới trường tương ứng:
  - Tên trống → "Nhập tên để dễ nhận ra tài sản này."
  - Tên > 50 → "Tên tối đa 50 ký tự"
  - A2 → "Nền tảng này đã có tài sản tên này"
  - Chưa chọn nền tảng → "Chọn nơi đang giữ tài sản này."
  - Số lượng trống hoặc ≤ 0 → "Số lượng phải lớn hơn 0." · quá 6 chữ số thập phân → "Số lượng tối đa 6 chữ số thập phân"
  - Giá trống hoặc ≤ 0 → "Nhập giá để tính giá trị hiện tại."
  - Số tiền trống hoặc ≤ 0 → "Số tiền phải lớn hơn 0."
  - Ngày sau hôm nay → "Ngày định giá không được sau hôm nay"
  - Ghi chú > 500 → "Ghi chú tối đa 500 ký tự"
- Khi thêm, nút là "Tiếp tục": kiểm tra như nút "Lưu" rồi sang bước 3 (hoặc S6c, xem "Luồng thêm"). Khi sửa, nút "Lưu": lưu thành công → quay lại S7.

**S6c — Xem lại và lưu** (bước 4/4). Bản mẫu: `AddAsset.dc.html` bước 4.
- Thẻ tóm tắt (`surface`, `AhaRadius.card`, các dòng cách nhau bằng đường kẻ `outlineVariant`), nhãn bên trái, giá trị bên phải: "Loại tài sản" · "Tên" · "Nền tảng" · (`QUANTITY_PRICE`) "Số lượng" "{q} {đơn vị}" và "Giá hiện tại 1 {đơn vị}" (quỹ mở: "NAV / CCQ hiện tại") · "Giá trị hiện tại" · "Ngày định giá" "dd/MM/yyyy · nhập tay" · "Giá vốn" (chỉ khi có) · "Mục tiêu": mỗi mục tiêu một dòng "{tên} {p}%", không có thì "Chưa phân bổ".
- Thẻ "Tác động sau khi lưu": nhãn "Tổng tài sản", "{tổng hiện tại} → {tổng hiện tại + giá trị}", dòng "▲ +{giá trị}" màu `gain`. Tổng hiện tại là tổng của S0 (D1 của F-007). Mọi số tiền qua `MoneyText` (F-009).
- Nút "Lưu tài sản": lưu tài sản, mốc định giá đầu tiên và các phân bổ của bước 3 trong **một transaction**; lỗi thì không lưu gì. Lưu xong → S6d; S5 → S6c rời khỏi back stack.

**S6d — Đã thêm tài sản.** Bản mẫu: `AddAsset.dc.html` bước 5.
- Không có thanh trên và thanh tiến độ. Giữa màn: dấu tích trong vòng tròn `primaryContainer`, tiêu đề "Đã thêm tài sản", dòng "{tên} · {giá trị}".
- Thẻ: "Tổng tài sản mới" và số tổng mới; dòng "Đã phân bổ {Σp}% vào {n} mục tiêu" hoặc "Chưa phân bổ vào mục tiêu nào" (`onSurfaceVariant`).
- Thanh dưới: nút "Về Tổng quan" (`primary`) → S0; nút viền "Thêm tài sản khác" → S5 mới. Quay lại (nút hệ thống) → màn đã mở luồng thêm (S0 hoặc S4).
- Bấm quay lại khi có thay đổi chưa lưu → hỏi "Bỏ thay đổi?" (Bỏ / Tiếp tục sửa), như S2.

**S7 — Chi tiết tài sản.** Bản mẫu: `AssetDetail.dc.html`.
- Thanh trên: quay lại, menu "Thêm lựa chọn".
- Tài sản đã ngừng: dải "**Đã ngừng theo dõi.** Không tính vào tổng tài sản, lịch sử vẫn được giữ." kèm nút "Mở lại".
- Đầu trang: "{nhóm} · {nền tảng}", tên, giá trị hiện tại (`MoneyText`, cỡ lớn). Dòng định giá: `QUANTITY_PRICE` "Định giá {giá} / {đơn vị} · dd/MM/yyyy · nhập tay"; `TOTAL_VALUE` "Định giá dd/MM/yyyy · nhập tay".
- Thống kê (chỉ ô có số liệu): Số lượng (`QUANTITY_PRICE`), Tổng giá vốn (khi có giá vốn), Giá vốn trung bình = giá vốn ÷ số lượng hiện tại, làm tròn đến đồng (`QUANTITY_PRICE` có giá vốn).
- **Lịch sử định giá**: mọi mốc, mới nhất trước. Mỗi dòng: ngày, nguồn, giá trị; `QUANTITY_PRICE` thêm "{số lượng} × {giá}".
- **Thông tin**: Nhóm, Nền tảng (chạm → S3), Cách định giá, Đơn vị (nếu có), Tiền tệ "VND", Ngày tạo, Ghi chú (hoặc "—").
- Menu: **Sửa** → S6 · **Ngừng theo dõi** (khi `TRACKED`) hoặc **Mở lại theo dõi** (khi `STOPPED`) · **Xoá** (chỉ khi A7 cho phép).
- Ngừng theo dõi: hỏi "Ngừng theo dõi «X»?" / "Tài sản sẽ không còn tính vào tổng tài sản. Lịch sử định giá vẫn được giữ, có thể mở lại bất cứ lúc nào." Tài sản `QUANTITY_PRICE` thêm dòng "Bạn vẫn đang có {số lượng} {đơn vị}." (không chặn). Nút "Huỷ" / "Ngừng theo dõi".
- Mở lại: không hỏi; A6 chặn thì báo lỗi bằng hộp thoại có nút "Đã hiểu".
- Xoá: hỏi "Xoá vĩnh viễn «X»?" → xoá → quay về màn trước.

**Thay đổi ở màn của F-001**
- **S1 (danh sách nền tảng):** dòng phụ thành "{N} tài sản · {các nhóm}" (tối đa 2 tên nhóm theo giá trị giảm dần, còn nữa thì thêm "…"); bên phải thêm "{x,x}%" trên tổng tài sản dưới tổng giá trị.
- **S3 (chi tiết nền tảng):** tổng giá trị thật; danh sách tài sản đang theo dõi (dòng như S4, chạm → S7) thay "Chưa có tài sản"; tài sản đã ngừng trong nhóm "Đã ngừng theo dõi (n)" thu gọn.

**Điều hướng:** `asset/new` (S5) → `asset/new/{categoryId}` (S6) → `asset/{id}` (S7); `asset/{id}/edit` (S6 sửa), cùng kiểu với `platform/new` của F-001. "+ Nền tảng mới" mở form nền tảng ở chế độ chọn (`platform/new?pick=true`): lưu xong trả id nền tảng vừa tạo qua `SavedStateHandle` của màn trước rồi quay lại, thay vì mở S3.

## Tech Stack

Như spec F-001. Thêm **`androidx.room3:room3-testing`** (cùng phiên bản Room 3.0.3) để kiểm migration 1 → 2 — đã duyệt 2026-12-06.

## Commands

```
Build debug:       ./gradlew assembleDebug
Install debug:     ./gradlew installDebug
Format fix:        ./gradlew spotlessApply
Cổng trước commit: ./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug
```

Đọc độ phủ sau khi chạy `koverXmlReportDebug` (`koverVerifyDebug` không sinh lại file XML).

## Project Structure

Thêm vào cấu trúc của spec F-001:

```
app/src/main/java/com/aha/wealth/
  core/database/                   → AhaDatabase version 2, Migration1To2 (tạo 3 bảng, chèn 9 nhóm)
  domain/asset/                    → Asset, AssetCategory, AssetUnit, ValuationMethod, Valuation, ValuationSource,
                                     AssetRepository, AssetValidation, AssetResult/AssetError,
                                     các use case (Create/Update/Stop/Reopen/Delete/ObserveAssets/ObserveAssetDetail)
  data/asset/                      → AssetEntity, ValuationEntity, AssetCategoryEntity, AssetDao,
                                     RoomAssetRepository, RoomPlatformUsageReader, AssetDataModule
  presentation/asset/
    list/                          → AssetListScreen, AssetListViewModel
    category/                      → CategoryPickerScreen
    form/                          → AssetFormScreen, AssetFormViewModel
    detail/                        → AssetDetailScreen, AssetDetailViewModel
  core/navigation/AssetRoutes.kt   → Route của S5–S7
app/schemas/.../2.json             → Schema version 2 (commit)
```

`NoAssetsPlatformUsageReader` và test của nó bị xoá khi `RoomPlatformUsageReader` thay chỗ. Mỗi file code dưới 200 dòng.

## Code Style

Như spec F-001: quy tắc nghiệp vụ trong `domain`, lỗi là kiểu `sealed`, ViewModel phát một `StateFlow<UiState>`, màn hình không giữ trạng thái. Thêm cho tiền:

```kotlin
object ValuationMath {
    fun value(quantity: BigDecimal, unitPrice: BigDecimal): BigDecimal =
        quantity.multiply(unitPrice).setScale(0, RoundingMode.HALF_UP)
}
```

- Chuỗi người dùng gõ được đổi sang `BigDecimal` bằng một hàm parse duy nhất (bỏ dấu chấm nghìn, "," là phân cách thập phân); không dùng `Double` ở bất kỳ bước nào.
- Ngày định giá là `LocalDate` trong domain, lấy "hôm nay" qua `Clock` và múi giờ máy.

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, coroutines-test, repository giả | A1 ở các biên (tên 50/51, ghi chú 500/501, số lượng 6/7 chữ số thập phân, giá 0/1, ngày hôm nay/ngày mai); A2 cùng / khác nền tảng, trùng tài sản đã ngừng; A3 ghi asset + mốc; A4 đổi nhóm sai cách định giá bị chặn, đổi đơn vị khi có 2 mốc bị chặn, nền tảng đã lưu trữ bị chặn; A5–A7; A8 cùng ngày lấy mốc tạo sau; `ValuationMath` làm tròn half-up (ví dụ 1,5 × 3 = 4,5 → 5); hàm parse số |
| DAO | Room in-memory trên Robolectric | Transaction A3 không để lại asset thiếu mốc; truy vấn giá trị hiện tại; `observeHoldings` theo nền tảng chỉ đếm `TRACKED`; xoá asset kéo theo mốc |
| Migration | `room3-testing` | DB version 1 có nền tảng → migrate lên 2: nền tảng còn nguyên, có đủ 9 nhóm, 3 bảng mới đúng schema `2.json` |
| ViewModel | coroutines-test, Turbine | Form: đổi cách định giá đổi trường; lỗi hiện đúng trường; nhận nền tảng vừa tạo. Chi tiết: ngừng / mở lại / xoá, A6 báo lỗi |
| UI | Compose UI Test trên Robolectric | S4 trống; thêm từ S5 → S6 → S7; thẻ nhóm và %; nhóm "Đã ngừng theo dõi"; menu theo trạng thái; hỏi "Bỏ thay đổi?" |
| Luồng (Hilt) | `@HiltAndroidTest` + `createAndroidComposeRule<MainActivity>` | Thêm tài sản → thấy ở S4 và trên dòng nền tảng ở S1; "+ Nền tảng mới" quay về form với nền tảng đã chọn; ngừng theo dõi → tổng giảm |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain` và `data`: ≥ 90% dòng, ≥ 80% nhánh.
- Mock chỉ ở ranh giới (`Clock`, `IdGenerator`).

## Boundaries

- **Always:** như F-001 · mọi phép tính tiền và số lượng có unit test · tạo tài sản và mốc đầu tiên trong một transaction.
- **Ask first:** đổi cấu trúc database ngoài 3 bảng của spec này · thêm thư viện ngoài Tech Stack · thêm quyền Android.
- **Never:** như F-001 · dùng `Double`/`Float` cho tiền hoặc số lượng · xoá tài sản có từ hai mốc định giá trở lên · ghi tên tài sản, ghi chú, số lượng, giá hay số tiền vào log.

## Success Criteria

**Dữ liệu**
- [x] DB version 2 có đủ 9 nhóm mặc định đúng thứ tự; `app/schemas/.../2.json` được commit.
- [x] Test migration 1 → 2 xanh: nền tảng có sẵn còn nguyên sau khi nâng cấp.

**Thêm tài sản**
- [x] Từ S4 trống, chạm "Thêm tài sản đầu tiên" → chọn Tiền gửi → nhập "Sổ tiết kiệm 12 tháng", chọn Vietcombank, số dư gốc 200.000.000 → Tiếp tục → (Bỏ qua nếu có bước mục tiêu) → S6c có "Tổng tài sản" "{tổng} → {tổng + 200.000.000 ₫}" → "Lưu tài sản" → S6d "Sổ tiết kiệm 12 tháng · 200.000.000 ₫" → "Về Tổng quan"; S7 của tài sản có giá trị "200.000.000 ₫" và một mốc trong "Lịch sử định giá".
- [x] Thêm "FPT" nhóm Cổ phiếu: 1.000 × 85.000 → Giá trị hiện tại hiện "85.000.000 ₫" trước khi lưu; S7 hiện "Định giá 85.000 ₫ / cổ phiếu · ...".
- [x] Số lượng 1,5 × giá 3 lưu giá trị 5 ₫ (làm tròn half-up). Số lượng 7 chữ số thập phân bị chặn.
- [x] Quỹ mở mặc định "Tổng giá trị", đổi được sang "Số lượng × giá" (đơn vị CCQ); Tiền gửi không có lựa chọn đổi.
- [x] Thêm "fpt" cùng nền tảng với "FPT" đang theo dõi → "Nền tảng này đã có tài sản tên này"; khác nền tảng thì lưu được.
- [x] Ngày định giá ngày mai bị chặn; ngày hôm qua lưu được và hiện đúng ở S7.
- [x] "+ Nền tảng mới" → tạo "TCBS" → quay về form, "TCBS" được chọn, tên và số đã nhập còn nguyên.
- [x] Lưu xong, bấm quay lại từ S7 về S4 (không qua S5, S6).
- [ ] Thêm vàng: nhãn "Giá hiện tại 1 chỉ" và dòng phụ "Giá thị trường hôm nay, không phải giá lúc mua."; ô Giá vốn hiện ngay, không nằm trong "Thông tin thêm".
- [ ] 5 chỉ × 8.500.000 → dưới ô Giá vốn hiện "Bạn mua với đúng giá hiện tại?" và "Dùng 42.500.000 ₫ làm giá vốn"; chạm → ô Giá vốn thành 42.500.000, link ẩn. Đổi số lượng thành 6 → Giá vốn vẫn 42.500.000, link hiện "Dùng 51.000.000 ₫ làm giá vốn".
- [ ] Chưa có giá trị (thiếu số lượng hay giá, hoặc số tiền trống) → không có câu hỏi và link. Thêm Tiền mặt → không có ô Giá vốn.

**Danh sách và nền tảng**
- [x] S4 gom theo nhóm, đầu thẻ đúng số tài sản, tổng và %; thẻ xếp theo tổng giảm dần.
- [x] S1 hiện "Vietcombank · 200.000.000 ₫ · 1 tài sản · Tiền gửi" và % trên tổng tài sản.
- [x] S3 của Vietcombank liệt kê "Sổ tiết kiệm 12 tháng"; chạm mở S7.
- [x] Lưu trữ Vietcombank khi còn tài sản đang theo dõi → bị chặn với "Còn 1 tài sản đang theo dõi..."; nền tảng từng có tài sản không còn lựa chọn Xoá.

**Sửa, ngừng, mở lại, xoá**
- [x] Sửa tên, nền tảng, giá vốn, ghi chú → S7 hiện giá trị mới; số tiền không đổi.
- [x] Ngừng theo dõi → dải "Đã ngừng theo dõi" ở S7; tài sản chuyển xuống "Đã ngừng theo dõi (1)" ở S4; tổng ở S4 và S1 giảm đúng giá trị của nó.
- [x] Mở lại → trở lại nhóm của nó, tổng tăng lại. Mở lại khi nền tảng đang lưu trữ → bị chặn với thông báo đúng.
- [x] Tài sản một mốc có "Xoá"; xoá xong biến mất khỏi S4 và S1. Tài sản hai mốc (dựng trong test) không có "Xoá".
- [x] Bấm quay lại ở S6 khi có thay đổi chưa lưu → hỏi "Bỏ thay đổi?".

**Chung**
- [x] Cổng (spotless, test, Kover, lint, build) xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.
- [x] Không log tên, ghi chú, số tiền; manifest vẫn không có `INTERNET`.
- [x] Đã kiểm trên máy thật ở chế độ sáng và tối (bản mẫu là HTML, không phải ảnh).

## Open Questions

**Tự điền, chủ sản phẩm đã duyệt 2026-12-06:**
1. Chỉ nhóm có đơn vị mới đổi được sang "Số lượng × giá" (Tiền mặt, Tiền gửi, Bất động sản luôn là tổng giá trị; Tài sản khác dùng đơn vị chung "đơn vị").
2. Đổi đơn vị chỉ được khi tài sản mới có một mốc, vì đổi "chỉ" sang "lượng" không quy đổi số lượng ở các mốc cũ.
3. Mở lại theo dõi bị chặn khi nền tảng đang lưu trữ hoặc khi trùng tên với tài sản đang theo dõi cùng nền tảng (A6).
4. Thêm thư viện `androidx.room3:room3-testing` để test migration.

**Từ brief, chưa chặn spec này:**
- Q-002 (ngoại tệ): spec chỉ VND, mọi số tiền lưu kèm `currency = "VND"`, nên thêm USD sau không phải đổi dữ liệu cũ.
- Q-003 (cấu trúc Excel): có thể làm đổi cách định giá mặc định của từng nhóm; đổi bảng `AssetCategory` là đủ.
