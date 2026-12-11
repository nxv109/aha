# Spec: F-101 — Phạm vi danh mục và phân loại dòng tiền

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-11 | Bản đầu. Nguồn: brief `docs/requirements/aha-portfolio-analytics/brief.md` (rev 1; F-101, D-201, D-203, D-205, §7 "Existing systems and data"); PRD `Aha_Portfolio_Analytics_Phase_2.0_PRD_v1.0.md` (FR-01, FR-03, §7.1–§7.11, §10.5); code Phase 1 trên `main` (database v8); bản mẫu S-202, S-203, S-207 trên canvas (page "Phase 2.0"). Chủ sản phẩm đã duyệt 2026-12-11, kèm các điểm tự điền |

> Theo D-203, spec này thay cho file Technical Design mà PRD OQ-01 yêu cầu. Phần audit Phase 1, bảng ánh xạ giao dịch và migration đều nằm ở đây. Các spec Phase 2.0 khác (F-102 → F-110) dựa vào quy tắc PS của spec này và dùng chung **bộ dữ liệu mẫu A** ở cuối spec.

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất (brief §3).

**Vì sao:** mọi con số của Phase 2 ("kiếm được", XIRR, lãi/lỗ, tỷ trọng) cần cùng một cách trả lời ba câu hỏi:

1. Tài sản nào nằm trong danh mục?
2. Giá trị danh mục tại một ngày là bao nhiêu?
3. Khoản tiền nào đi vào danh mục (nạp), khoản nào đi ra (rút)?

Phase 1 mới trả lời được một phần, qua công tắc "Tính vào phần đầu tư" của nhóm và T5 của F-013. Còn hai chỗ hở:

- T5 tính mọi giao dịch nạp / rút, bất kể tài sản thuộc nhóm nào.
- Tài sản thêm mới hay ngừng theo dõi giữa kỳ không để lại giao dịch nào (D-205).

Spec này chốt một quy tắc duy nhất, dùng chung cho F-014 và mọi chức năng Phase 2. Nhờ vậy hai màn không bao giờ ra hai con số khác nhau cho cùng một thứ (brief §2).

**User stories:**
- Là chủ sở hữu, tôi thấy căn hộ đang ở không bị tính vào phần đầu tư. Nhà định giá mỗi năm một lần nên không làm nhảy số "kiếm được" của tháng.
- Là chủ sở hữu, khi sổ tiết kiệm đáo hạn và tôi mở sổ mới, số "kiếm được" không đổi vì sổ cũ và sổ mới triệt tiêu nhau. Tôi không phải ghi giao dịch nào.
- Là chủ sở hữu, tôi mua một mã mới bằng tiền chờ đầu tư và ghi lệnh mua không bật "Tiền mới từ ngoài vào". App không coi giá trị mã mới là tiền tôi bỏ thêm.
- Là chủ sở hữu, khi đổi "Tính vào phần đầu tư" của một nhóm, app báo trước rằng số liệu của mọi kỳ, kể cả quá khứ, sẽ được tính lại.

**Ngoài phạm vi:**

| Phần | Để ở đâu / lý do |
|---|---|
| Tính "kiếm được", chọn kỳ, màn phân tích | F-102 |
| Hỏi nạp / rút / mua / bán khi cập nhật nhanh | F-103 |
| Trạng thái dữ liệu, cảnh báo | F-105 |
| Lưu cờ "tính vào đầu tư" theo thời gian | Brief §8: đổi công tắc thì tính lại toàn bộ |
| Mô hình tài khoản / số dư tiền, giao dịch "số dư đầu", loại "Điều chỉnh" | D-201 giữ D-1 |
| Trường thuế riêng | Brief §8: thuế gộp vào ô phí |
| Hiện thu nhập (lãi, cổ tức) thành chỉ số riêng | Brief §8: phân tích thu nhập để Phase 2.1 |

## Audit Phase 1 (database v8)

Bảng dưới so giả định của PRD với dữ liệu Phase 1 thực tế, và ghi cách Phase 2 dùng từng phần.

| PRD giả định | Phase 1 thực tế | Phase 2 dùng thế nào |
|---|---|---|
| Account (tài khoản) | Không có. Nơi giữ tài sản là **nền tảng** (`platform`, F-001) | Mức độ tập trung "theo tài khoản" (FR-08) tính theo nền tảng (F-109) |
| Asset class | Nhóm tài sản (`asset_category`): 9 nhóm có sẵn và nhóm tự tạo (F-004) | Phân bổ và tỷ trọng mục tiêu tính theo nhóm |
| Portfolio boundary | Cột `asset_category.counts_as_investment` (F-013): `cash` = 0, các nhóm khác = 1 | PS1; migration v9 tắt `real_estate` |
| Portfolio value tính từ holdings và số dư tiền | Giá trị = mốc định giá (`valuation`) gần nhất (D-1). Tiền mặt là một tài sản thuộc nhóm `cash` | PS3 |
| Giao dịch quyết định số lượng và số dư | Giao dịch (`asset_transaction`) là nhật ký gồm 9 loại, không đổi giá trị (T1 của F-013). Giao dịch bị huỷ chứ không xoá (T9) | PS4, PS5 |
| Ngày định giá | Bảng `quick_update` (F-005), mỗi lượt có một `valuation_date`. Mốc ghi trong lượt mang `quick_update_id`. Mốc thêm lẻ (F-006) có `quick_update_id = null` | Mốc đầu / cuối kỳ (F-102 GS1) |
| Opening balance | Không có loại giao dịch này. Mỗi tài sản luôn có ít nhất một mốc từ lúc tạo (`CreateAssetUseCase`; A7 chỉ xoá được khi còn đúng một mốc) | PS6 |
| Giá vốn | Trường `asset.cost_basis`, cộng thêm `cost_delta` trên mỗi giao dịch; bán theo giá vốn bình quân (T6) | F-106 |
| Vòng đời tài sản | `asset.status` là `TRACKED` / `STOPPED`, kèm `stopped_at` (epoch ms). Mở lại (A6) đặt `stopped_at = null` | PS2, giới hạn L1 |
| Nguồn định giá | `MANUAL`, `CSV_IMPORT`, `API` (chưa dùng) | F-105, F-106 hiện nguồn |
| Độ tươi theo loại tài sản | `asset_category.stale_after_days` (F-008): mặc định 35 ngày; `real_estate` và `bond` 365 ngày | F-105 |
| Thuế | Không có trường riêng, gộp vào `fee` | Không đổi |
| Nợ phải trả | Không theo dõi (Phase 1 F-025 Won't) | Không đổi |

**Giới hạn đã biết của dữ liệu Phase 1.** Phase 2.0 không sửa các giới hạn này, và F-105 không cảnh báo về chúng.

- **L1.** Mở lại một tài sản đã ngừng (A6) sẽ xoá `stopped_at`, nên app không còn biết tài sản đã bị ngừng trong khoảng nào. Tài sản đó được tính như đang theo dõi liên tục từ mốc đầu tiên, giống W3/W4 của F-010 hiện nay.
- **L2.** Nhóm của tài sản và công tắc đầu tư của nhóm luôn lấy giá trị **hiện tại**, rồi áp cho mọi kỳ trong quá khứ (brief §8). Đổi nhóm của một tài sản (F-002) cũng theo cách này.
- **L3.** Mốc định giá và giao dịch chỉ lưu ngày, không lưu giờ. Mọi phép so sánh đều theo ngày (epoch day, múi giờ của máy).

## Dữ liệu

**Migration v8 → v9** (`Migration8To9`, chạy một lần):

- Lệnh duy nhất: `UPDATE asset_category SET counts_as_investment = 0 WHERE id = 'real_estate'`.
- Không thêm bảng hay cột. Không xoá hay sửa bản ghi nào khác.
- Thêm file schema `9.json`, giống `8.json` trừ số version.
- Test migration chạy trên schema v8 thật: số bản ghi của mọi bảng không đổi; chỉ cờ của `real_estate` đổi.

**Database tạo mới:** `DefaultCategorySeed` ghi sẵn `real_estate` = 0.

**Backup cũ:** file backup làm từ v1.0.0 (schema v8) vẫn restore được. F-017 cho restore file có schema cũ hơn, và Room chạy migration v8 → v9 khi mở database.

**Không thêm bảng lưu số đã tính** (D-204).

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| PS1 | **Danh mục** gồm các tài sản thuộc nhóm có `counts_as_investment = 1`. Lấy theo giá trị hiện tại của cờ (L2). Áp cho cả nhóm có sẵn, nhóm tự tạo và nhóm đã lưu trữ. Tài sản nằm ngoài danh mục không tham gia bất kỳ chỉ số Phase 2 nào. |
| PS2 | **Tài sản được tính tại ngày d** (giống W3, W4 của F-010) khi thoả cả hai điều kiện: có mốc với ngày ≤ d, và không ở trạng thái (`STOPPED` với ngày của `stopped_at` ≤ d). Ngày **bắt đầu theo dõi** là ngày của mốc sớm nhất. Ngày **ngừng** là ngày của `stopped_at` theo múi giờ máy. |
| PS3 | **Giá trị danh mục tại ngày d** là tổng giá trị của mốc gần nhất có ngày ≤ d, lấy trên các tài sản thuộc danh mục (PS1) và được tính tại d (PS2). Giá trị tính đến **hết** ngày d. Mỗi tài sản có tối đa một mốc mỗi ngày (V2 của F-006). Tiền là `BigDecimal`, không làm tròn trong lúc tính. |
| PS4 | **Dòng tiền từ giao dịch.** T5 của F-013 được sửa như sau. `DEPOSIT` là nạp, `WITHDRAW` là rút, `BUY` có `external_money` là nạp, `SELL` có `external_money` là rút, nhưng **chỉ khi tài sản thuộc danh mục**. Thiếu điều kiện này thì không tính. `TRANSFER` giữ nguyên như T5: nguồn ngoài, đích trong là nạp; nguồn trong, đích ngoài là rút; hai đầu cùng một phía thì không tính. Mọi loại khác và mọi giao dịch `CANCELED` đều không tính. Số tiền lấy từ `amount`, ngày lấy từ `transaction_date`. Đây là thay đổi duy nhất của T5. `CashFlowClassifier` đổi theo, nên lịch sử giao dịch, sheet chi tiết giao dịch và F-014 cũng đổi theo. |
| PS5 | **Ánh xạ 9 loại giao dịch Phase 1 sang ý nghĩa tài chính của PRD**: xem bảng ngay dưới. |
| PS6 | **Nạp ngầm của tài sản mới (D-205).** Áp cho tài sản thuộc danh mục bắt đầu theo dõi vào ngày f, với f nằm sau lượt cập nhật nhanh đầu tiên và tài sản được tính tại f. Tài sản đó có một khoản nạp ngày f bằng max(0, giá trị mốc đầu tiên − A). A là tổng `amount` của các giao dịch `ACTIVE` **đưa tiền vào chính tài sản đó** có ngày ≤ f, gồm: `BUY` (dù có bật `external_money` hay không), `DEPOSIT`, và `TRANSFER` mà tài sản là `counter_asset_id`. Các giao dịch này vẫn được phân loại theo PS4 như thường. Mua bằng tiền có sẵn trong danh mục thì không tính; mua bằng tiền mới từ ngoài vào thì tính là nạp. Khoản nạp ngầm bằng 0 thì không có dòng. |
| PS7 | **Rút ngầm của tài sản ngừng theo dõi (D-205).** Áp cho tài sản thuộc danh mục ngừng vào ngày t, với t nằm sau lượt cập nhật nhanh đầu tiên và tài sản bắt đầu theo dõi trước t. Tài sản đó có một khoản rút ngày t bằng max(0, V − D). V là giá trị mốc gần nhất có ngày ≤ t. D là tổng `amount` của các giao dịch `ACTIVE` **đưa tiền ra khỏi chính tài sản đó**, có ngày từ ngày của mốc V đến t, gồm: `SELL` (dù có bật `external_money` hay không), `WITHDRAW`, và `TRANSFER` mà tài sản là `asset_id`. Khoản rút ngầm bằng 0 thì không có dòng. |
| PS8 | **Dòng tiền của khoảng (s, e]** gồm dòng PS4 có ngày nằm trong (s, e], cộng dòng PS6 và PS7 có ngày nằm trong (s, e]. Giao dịch ngày s thuộc kỳ trước, vì giá trị đầu kỳ đã gồm nó. Giao dịch ngày e thuộc kỳ này. Mỗi dòng mang: ngày, số tiền, hướng (nạp / rút), tài sản, nguồn (giao dịch với id của nó, tài sản mới, hoặc tài sản ngừng theo dõi). |
| PS9 | **Quy ước "Tiền chờ đầu tư"** (brief §10). Tiền chưa đầu tư nằm ở công ty chứng khoán hay nền tảng quỹ được ghi thành một tài sản `TOTAL_VALUE` trong một nhóm tính đầu tư. Nên dùng nhóm "Tài sản khác" và đặt tên "Tiền chờ đầu tư – {nền tảng}". Như vậy mua bằng tiền đó là "tiền có sẵn trong danh mục" (PS5, dòng 4). Đây là quy ước nhập liệu: app không kiểm và không tự tạo tài sản này. |
| PS10 | **Tính toán** là Kotlin thuần trong `domain/portfolio`, không phụ thuộc Android, Compose hay Room. Đầu vào là một `PortfolioLedger` gồm nhóm, tài sản, mọi mốc, mọi giao dịch và mọi lượt cập nhật nhanh. Ledger được đọc **một lần mỗi khi dữ liệu đổi** (`Flow`) và tính trong bộ nhớ, không truy vấn database theo từng ngày. Không lưu kết quả (D-204). Tính trên dispatcher nền inject được. |
| PS11 | Không log số tiền, số lượng, giá hay tên tài sản (như T11 của F-013). |

### Bảng ánh xạ (PS5)

| Ý nghĩa theo PRD (FR-03) | Dữ liệu Phase 1 | Dòng tiền danh mục | Giá vốn (T6, giữ nguyên) |
|---|---|---|---|
| 1. Nạp từ ngoài (external contribution) | `DEPOSIT` vào tài sản trong danh mục · `BUY` có "Tiền mới từ ngoài vào" · `TRANSFER` từ ngoài vào trong danh mục · mốc đầu tiên của tài sản mới (PS6) | Nạp | `DEPOSIT`, `BUY`: cộng `amount` · `TRANSFER`: không đổi |
| 2. Rút ra ngoài (external withdrawal) | `WITHDRAW` khỏi tài sản trong danh mục · `SELL` có "Rút tiền ra ngoài" · `TRANSFER` từ trong ra ngoài danh mục · tài sản ngừng theo dõi (PS7) | Rút | `WITHDRAW`: trừ theo tỉ lệ · `SELL`: trừ theo bình quân · `TRANSFER`: không đổi |
| 3. Chuyển nội bộ (internal transfer) | `TRANSFER` có hai đầu cùng trong danh mục | Không tính | Không đổi bên nào. F-106 gắn nhãn cho tài sản bị ảnh hưởng |
| 4. Mua / bán bên trong danh mục (investment activity) | `BUY` / `SELL` không bật công tắc tiền ngoài; tiền lấy từ hoặc về "Tiền chờ đầu tư" (PS9) | Không tính | `BUY`: cộng `amount` · `SELL`: trừ theo bình quân |
| 5. Thu nhập (investment income) | `INTEREST`, `DIVIDEND` | Không tính. Tiền ở lại trong danh mục đã nằm trong giá trị: sổ tiết kiệm tự cộng lãi, cổ tức về Tiền chờ đầu tư | Không đổi |
| 6. Chi phí (portfolio expenses) | `FEE` · phí và thuế trong `BUY` / `SELL` | Không tính. Phí đã làm giảm giá trị | `FEE`: không đổi · phí mua: vào giá vốn · phí bán: trừ vào tiền bán |
| 7. Số dư đầu (opening balance) | Không có loại giao dịch. Tài sản có mốc tại hoặc trước lượt cập nhật nhanh đầu tiên thì nằm trong giá trị đầu kỳ. Tài sản bắt đầu sau lượt đó → PS6 | Xem cột trái | `cost_basis` nhập khi tạo tài sản |
| 8. Điều chỉnh, sửa sai (adjustment) | Không có loại giao dịch (X1 của F-013). Sửa sai bằng cách thêm hoặc sửa mốc (F-006), hay sửa / huỷ giao dịch (T8, T9) | Không tính. Mọi chỉ số tính lại từ dữ liệu gốc (D-204) | Theo T8, T9 |
| Khác | `OTHER` | Không tính | Không đổi |
| Corporate action (§7.11) | Không có giao dịch. Chia tách hoặc cổ phiếu thưởng: chọn "Không phải mua" ở F-103 | Không tính | Giữ nguyên, nên giá vốn bình quân / đơn vị tự giảm |

## Màn hình

Câu chữ lấy từ bản mẫu khi có. Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Hộp thoại dùng `AlertDialog` của Material 3.

**S8 của F-004 — Nhóm tài sản (sửa).** Thêm phần **"Nhóm có sẵn"** phía trên danh sách nhóm tự tạo.
- Phần này liệt kê 9 nhóm có sẵn theo `sortOrder`.
- Mỗi dòng gồm: chấm màu, tên nhóm, và dòng phụ "{N} tài sản · Tính vào phần đầu tư" hoặc "{N} tài sản · Không tính vào phần đầu tư".
- Chạm vào một dòng mở S9 ở chế độ nhóm có sẵn.
- Danh sách nhóm tự tạo giữ nguyên, và dòng phụ của nó thêm cùng vế "· Tính vào phần đầu tư" hoặc "· Không tính vào phần đầu tư".

**S9 của F-004 — Sửa nhóm có sẵn (mới).** Bản mẫu: S-207.
- Tên nhóm và cách định giá mặc định chỉ đọc (G4 của F-004 giữ nguyên).
- Chỉ sửa được công tắc "Tính vào phần đầu tư". Dòng phụ giữ như F-004.
- Không có menu Lưu trữ / Xoá.
- Nút "Lưu".

**S-207 — Hộp thoại đổi "Tính vào phần đầu tư"** (khi bấm "Lưu" ở S9, cho cả nhóm có sẵn lẫn nhóm tự tạo).
- Hộp thoại chỉ hiện khi cả hai điều kiện đúng:
  - Công tắc khác giá trị đã lưu.
  - Nhóm có ít nhất một tài sản, kể cả tài sản đã ngừng theo dõi.
- Nếu không, lưu như cũ.
- Tiêu đề: "Tính lại số liệu đầu tư?"
- Thân:
  - Câu đầu (chỉ khi nhóm có tài sản đang theo dõi): "Nhóm "{tên}" có {n} tài sản đang theo dõi ({tổng giá trị})."
  - Câu sau, khi bật: "Bật công tắc thì nhóm này được tính vào phần đầu tư cho **mọi kỳ, kể cả quá khứ**: số "Đầu tư kiếm được", nạp / rút của các kỳ trước đều đổi theo."
  - Câu sau, khi tắt: "Tắt công tắc thì nhóm này không còn được tính vào phần đầu tư cho **mọi kỳ, kể cả quá khứ**: số "Đầu tư kiếm được", nạp / rút của các kỳ trước đều đổi theo."
- Nút: "Huỷ" (quay lại form, công tắc giữ như đang gạt) và "Bật và tính lại" / "Tắt và tính lại" (lưu nhóm).
- Tổng giá trị đi qua `MoneyText`; khi đang ẩn số tiền (F-009) thì hiện "•••".

**F-014 — Báo cáo (H-S2).** Thẻ "Dòng tiền nạp và rút" thay đổi như sau:
- Quy tắc P2 đổi thành: dòng tiền của tháng m là các dòng PS8 có ngày trong tháng m.
- Như vậy thẻ gồm cả giá trị tài sản mới (nạp) và tài sản ngừng theo dõi (rút) phát sinh sau lượt cập nhật nhanh đầu tiên.
- Thêm một dòng phụ dưới nút chọn kỳ: "Chỉ tính tài sản trong danh mục. Tài sản mới thêm tính là nạp, tài sản ngừng theo dõi tính là rút."
- Bảng giá vốn (P4) giữ nguyên cho tới khi F-106 thay nó.

## Tech Stack

Như spec F-001: Kotlin, Compose, Room, Hilt, Coroutines/Flow. Không thêm thư viện.

## Commands

```
Build debug:          ./gradlew assembleDebug
Format fix:           ./gradlew spotlessApply
Test một package:     ./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.portfolio.*"
Cổng trước PR:        ./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug :app:minifyReleaseWithR8
```

## Project Structure

```
app/src/main/java/com/aha/wealth/
  core/database/                 → Migration8To9, AhaDatabase (version 9), DefaultCategorySeed (real_estate = 0)
  domain/portfolio/              → PortfolioLedger (đầu vào PS10), PortfolioScope (PS1, PS2), PortfolioValue (PS3),
                                   PortfolioFlow, PortfolioFlows (PS4, PS6–PS8), ObservePortfolioLedgerUseCase
  domain/transaction/            → CashFlowClassifier (PS4)
  domain/report/                 → CashFlowReport lấy dòng từ PortfolioFlows (F-014 P2)
  data/asset/, data/transaction/ → truy vấn đọc mọi mốc, mọi giao dịch trong một lần (Flow)
  presentation/asset/category/   → S8 phần "Nhóm có sẵn", S9 nhóm có sẵn, hộp thoại S-207
app/schemas/com.aha.wealth.core.database.AhaDatabase/9.json
app/src/test/java/com/aha/wealth/domain/portfolio/ → test PS và bộ dữ liệu mẫu A (PortfolioFixtureA)
```

`PortfolioFixtureA` là dữ liệu test dùng chung với F-102, F-105, F-107 và F-110. Mỗi file code dưới 200 dòng.

## Code Style

Như spec F-013: quy tắc nằm trong `domain`, tiền là `BigDecimal`, ngày là `LocalDate`, mỗi hàm thuần ứng với một quy tắc PS.

```kotlin
/** PS6: an asset that starts inside (start, end] brings its first value in, less what recorded transactions explain. */
fun newAssetDeposit(asset: LedgerAsset, start: LocalDate, end: LocalDate): PortfolioFlow? {
    val first = asset.valuations.first()
    if (!first.date.isAfter(start) || first.date.isAfter(end) || !asset.countsOn(first.date)) return null
    val explained = asset.transactions
        .filter { it.isActive && !it.date.isAfter(first.date) && it.bringsMoneyInto(asset.id) }
        .sumOf { it.amount }
    val amount = (first.value - explained).max(BigDecimal.ZERO)
    return if (amount.signum() == 0) null else PortfolioFlow(first.date, amount, CashFlow.IN, FlowSource.NewAsset(asset.id))
}
```

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, dữ liệu dựng tay, `PortfolioFixtureA` | PS1 nhóm bật / tắt, nhóm đã lưu trữ · PS2 mốc đầu tiên đúng ngày d, ngừng đúng ngày d và ngày d+1, tài sản đã mở lại (L1) · PS3 mốc cùng ngày, mốc sau ngày d bị bỏ · PS4 bảng loại × trong / ngoài danh mục × `external_money` × đã huỷ, `TRANSFER` bốn tổ hợp · PS6 không có giao dịch, có `DEPOSIT` / `BUY` / `TRANSFER` nhận cùng ngày và trước ngày mốc đầu, giao dịch lớn hơn giá trị (chặn 0), tài sản bắt đầu tại hoặc trước lượt đầu tiên · PS7 có `SELL` trong và ngoài cửa sổ, `SELL` lớn hơn V, tạo và ngừng cùng ngày · PS8 giao dịch ngày s và ngày e |
| Migration | `MigrationTestHelper` trên Robolectric, schema `8.json` thật | v8 → v9: `real_estate` = 0, `cash` = 0, các nhóm khác giữ nguyên; số bản ghi mọi bảng không đổi. Database mới có `real_estate` = 0. Backup fixture schema v2 vẫn restore lên v9 (test của F-017) |
| ViewModel | coroutines-test, Turbine | S9 nhóm có sẵn: chỉ đổi công tắc; Lưu khi công tắc đổi và nhóm có tài sản thì phát sự kiện mở hộp thoại; "Huỷ" không lưu |
| UI | Compose UI Test trên Robolectric | S8 có phần "Nhóm có sẵn" với dòng phụ đúng; S9 nhóm có sẵn chỉ đọc tên; hộp thoại S-207 đủ câu cho chiều bật, chiều tắt, nhóm chỉ còn tài sản đã ngừng; ẩn số tiền thì không lộ tổng |
| F-014 | Test hiện có của `CashFlowReport` sửa theo P2 mới | Theo Success Criteria dưới |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain/portfolio`: ≥ 90% dòng, ≥ 80% nhánh.

## Boundaries

- **Always:** mọi chức năng Phase 2 lấy phạm vi, giá trị và dòng tiền **chỉ** qua `domain/portfolio` (PS10); `CashFlowClassifier` là nơi duy nhất phân loại giao dịch; ví dụ đối chiếu nằm trong test cùng cách tính tay.
- **Ask first:** thêm bảng hay cột; đổi PS6 / PS7; lưu kết quả tính sẵn hay cache (D-204); thêm thư viện.
- **Never:** sửa hay xoá dữ liệu Phase 1 ngoài cờ `real_estate`; tự tạo giao dịch, mốc hay tài sản; nội suy giá trị giữa hai mốc; log số tiền.

## Success Criteria

### Bộ dữ liệu mẫu A

Có ba lượt cập nhật nhanh: **Q1 10/10/2026** (lượt đầu tiên), **Q2 10/11/2026**, **Q3 10/12/2026**. Database đã ở v9, nên nhóm Bất động sản không tính vào đầu tư.

| Tài sản | Nhóm (đầu tư?) | Cách định giá | Mốc | Giá vốn hiện tại | Ghi chú |
|---|---|---|---|---|---|
| Tài khoản Vietcombank | Tiền mặt (không) | `TOTAL_VALUE` | 10/10: 30.000.000 · 10/11: 35.000.000 · 10/12: 40.000.000 | — | |
| Căn hộ | Bất động sản (không) | `TOTAL_VALUE` | 10/10: 2.500.000.000 | — | |
| Sổ tiết kiệm A | Tiền gửi (có) | `TOTAL_VALUE` | 10/10: 199.000.000 · 10/11: 200.000.000 · 10/12: 210.000.000 | 208.000.000 (200.000.000 + nạp 8.000.000 theo T6) | |
| Sổ tiết kiệm B | Tiền gửi (có) | `TOTAL_VALUE` | 10/10: 49.800.000 · 10/11: 50.000.000 | 48.000.000 | Ngừng theo dõi 01/12/2026 |
| Sổ tiết kiệm D | Tiền gửi (có) | `TOTAL_VALUE` | 01/12: 50.000.000 | — | Tạo 01/12/2026 |
| Quỹ mở C | Quỹ mở (có) | `TOTAL_VALUE` | 10/10: 48.000.000 · 10/11: 50.000.000 · 10/12: 58.000.000 | 50.000.000 (45.000.000 + nạp 5.000.000) | |
| Cổ phiếu ABC | Cổ phiếu (có) | `QUANTITY_PRICE` | 10/10: 100 × 88.000 · 10/11: 100 × 90.000 · 10/12: 150 × 95.000 | 12.750.000 (8.000.000 + mua 4.750.000), bình quân 85.000 / cp | |
| Vàng miếng | Vàng (có) | `QUANTITY_PRICE` | 02/10: 0,5 lượng × 120.000.000 = 60.000.000 | — | Không cập nhật lại |
| Tiền chờ đầu tư – Công ty CK B | Tài sản khác (có) | `TOTAL_VALUE` | 10/10: 20.000.000 · 10/11: 20.000.000 · 10/12: 15.250.000 | — | PS9 |

| Ngày | Giao dịch (`ACTIVE`) | PS4 |
|---|---|---|
| 20/10/2026 | Nạp tiền 100.000.000 ₫ vào Căn hộ (ghi khi database còn v8) | Không tính, vì ngoài danh mục |
| 15/11/2026 | Nạp tiền 5.000.000 ₫ vào Quỹ mở C | Nạp |
| 10/12/2026 | Nạp tiền 8.000.000 ₫ vào Sổ tiết kiệm A, ghi chú "Từ cập nhật nhanh" | Nạp |
| 10/12/2026 | Mua 50 Cổ phiếu ABC × 95.000, phí 0 = 4.750.000 ₫, không bật "Tiền mới từ ngoài vào", ghi chú "Từ cập nhật nhanh" | Không tính |

### Tiêu chí

- [ ] Giá trị danh mục (PS3):
  - 10/10/2026 = 385.600.000 ₫
  - 10/11/2026 = 389.000.000 ₫
  - 10/12/2026 = 407.500.000 ₫
  - Tài khoản Vietcombank và Căn hộ không có trong cả ba số. Sổ B có trong số ngày 10/11 nhưng không có trong số ngày 10/12.
- [ ] Dòng tiền khoảng (10/11, 10/12] (PS8):
  - Nạp:
    - Quỹ mở C, 15/11, 5.000.000 (giao dịch)
    - Sổ tiết kiệm D, 01/12, 50.000.000 (tài sản mới)
    - Sổ tiết kiệm A, 10/12, 8.000.000 (giao dịch)
  - Rút: Sổ tiết kiệm B, 01/12, 50.000.000 (ngừng theo dõi)
  - Tổng: nạp 63.000.000, rút 50.000.000.
- [ ] Dòng tiền khoảng (10/10, 10/11]: không có dòng nào. Khoản nạp vào Căn hộ không tính.
- [ ] Ghi thêm "Nạp tiền 50.000.000 ₫ vào Sổ tiết kiệm D ngày 01/12/2026":
  - Nạp ngầm của D về 0.
  - Tổng nạp của khoảng (10/11, 10/12] vẫn là 63.000.000.
- [ ] Biến thể của bộ A: bỏ mốc 10/12 và lệnh mua 10/12 của Cổ phiếu ABC.
  - Ghi "Bán 100 Cổ phiếu ABC ngày 05/12/2026, 100 × 92.000 = 9.200.000 ₫", không bật "Rút tiền ra ngoài".
  - Ngừng theo dõi ABC ngày 08/12/2026.
  - Kết quả: rút ngầm của ABC = max(0, 9.000.000 − 9.200.000) = 0.
- [ ] F-014, kỳ "6 tháng" xem ngày 10/12/2026:
  - 10/2026: "Không có nạp / rút". Trước v9 tháng này hiện nạp 100.000.000.
  - 11/2026: nạp +5.000.000.
  - 12/2026: nạp +58.000.000, rút −50.000.000.
- [ ] Migration v8 → v9 trên database thật: chỉ cờ `real_estate` đổi; số bản ghi mọi bảng giữ nguyên; backup v1.0.0 restore được.
- [ ] Bật lại "Tính vào phần đầu tư" cho Bất động sản:
  - Hộp thoại: "Nhóm "Bất động sản" có 1 tài sản đang theo dõi (2.500.000.000 ₫)…" với nút "Bật và tính lại".
  - Sau khi bật, khoảng (10/10, 10/11] có nạp 100.000.000.
  - Tắt lại thì không còn khoản nạp đó.
- [ ] Cổng (spotless, test, Kover, lint, build, R8) xanh. Không log số tiền.
- [ ] Đã kiểm S8, S9 và hộp thoại trên máy thật, chế độ sáng và tối (bản mẫu là HTML).

## Open Questions

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-11:**

1. **PS6 / PS7 trừ phần giao dịch đã ghi.** Brief D-205 nói phần này "cần quy tắc chính xác trong spec F-101".
   - Quy tắc chọn ở đây làm cho ba trường hợp đều đúng mà không cần cảnh báo:
     - Ghi thêm nạp cho tài sản mới.
     - Mua mã mới bằng tiền chờ đầu tư.
     - Bán hết rồi ngừng theo dõi.
   - Vì vậy dòng F-105 "tài sản mới có giao dịch nạp/mua cùng ngày với mốc đầu tiên (có thể bị tính hai lần)" được bỏ (xem spec F-105).
2. **Nạp / rút ngầm chỉ tính sau lượt cập nhật nhanh đầu tiên.**
   - Tài sản có trước lượt đó là số dư đầu, đúng PRD §7.9.
   - F-014 cũng cộng nạp / rút ngầm, nên tổng nạp của một kỳ ở F-102 luôn bằng tổng các tháng tương ứng ở F-014.
3. **Kỳ là khoảng (s, e].** Giao dịch ngày đầu kỳ thuộc kỳ trước. Giao dịch ngày cuối kỳ thuộc kỳ này, kể cả giao dịch do F-103 ghi.
4. **Nhóm có sẵn đổi được công tắc đầu tư.** Đây là thay đổi so với G4 của F-004, vì brief cho phép "bật lại cờ nếu sai".
   - S8 thêm phần "Nhóm có sẵn".
   - S9 của nhóm có sẵn chỉ có công tắc.
   - Bản mẫu S-207 cho sửa tên "Bất động sản". Spec không theo bản mẫu ở điểm này, vì G4 không cho đổi tên nhóm có sẵn.
5. **Thời điểm hiện hộp thoại S-207.** Hộp thoại hiện khi bấm "Lưu", không phải khi gạt công tắc. Nó hiện cho cả hai chiều bật và tắt, và chỉ khi nhóm từng có tài sản.
6. **Thu nhập về tài khoản ngoài danh mục.**
   - Giả định: lãi và cổ tức ở lại trong danh mục (sổ tiết kiệm, Tiền chờ đầu tư).
   - Cổ tức trả thẳng về Tiền mặt thì không bao giờ vào giá trị danh mục. Số "kiếm được" khi đó thiếu khoản cổ tức này.
   - Phase 2.0 không xử lý trường hợp này (PRD §7.7).

**Phụ thuộc:** F-004 (S8, S9), F-010 (W3, W4), F-013 (T5, T6, `CashFlowClassifier`), F-014 (P2), F-017 (restore schema cũ).
