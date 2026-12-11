# Spec: F-102 — Tách thay đổi: "bạn bỏ thêm" và "đầu tư kiếm được" (gồm F-104 chọn kỳ)

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-11 | Bản đầu. Nguồn: brief `docs/requirements/aha-portfolio-analytics/brief.md` (rev 1; F-102, F-104, D-202, D-204, D-205, luồng §4.1–§4.3, NFR Performance / Accuracy / Explainability); PRD Phase 2.0 (FR-02, FR-04); spec F-101; bản mẫu S-201, S-202, S-203, S-204 trên canvas. Chủ sản phẩm đã duyệt 2026-12-11, kèm các điểm tự điền |

## Objective

**Người dùng:** chủ sở hữu (brief §3).

**Vì sao:** đây là lý do chính của Phase 2.0 (brief §1). Mỗi tháng, sau lượt cập nhật nhanh, chủ sở hữu muốn biết ngay phần đầu tư kiếm được bao nhiêu tiền trong kỳ, sau khi đã trừ tiền tự bỏ thêm. Chạm vào con số thì thấy nó được tính từ những số nào. Khi dữ liệu không đủ, app nói "chưa tính được" thay vì hiện một con số trông chính xác.

**User stories:**
- Là chủ sở hữu, sau lượt cập nhật nhanh, tôi mở Tổng quan và thấy: "Phần đầu tư từ lần cập nhật 10/11 đến 10/12/2026: đầu tư kiếm được +5.500.000 ₫; thay đổi +18.500.000 ₫; bạn bỏ thêm +13.000.000 ₫".
- Là chủ sở hữu, tôi chạm vào số đó, rồi chạm "Xem cách tính". Tôi thấy giá trị đầu kỳ, giá trị cuối kỳ và từng khoản nạp, rút. Nhờ vậy tôi phát hiện mình quên ghi một khoản nạp.
- Là chủ sở hữu, tôi đổi kỳ sang "1 năm" và thấy app dùng đúng hai ngày cập nhật nào.

**Màn hình** (canvas: <https://claude.ai/artifact/6ZQA7qLJ3UfUSeh2BEPgC1#page-phase-2>):

| Mã | Màn | Bản mẫu | Từ đâu → đi đâu |
|---|---|---|---|
| S-201 | Tổng quan, thẻ "Phần đầu tư" (thêm vào S0 của F-007) | `S201Dashboard.dc.html` | Chạm thẻ → S-202 với kỳ "Lần trước" |
| S-202 | Lịch sử › Báo cáo (nâng H-S2 của F-014) | `S202Analytics.dc.html` | "Tuỳ chọn" → S-204 · "Xem cách tính" → S-203 |
| S-203 | Cách tính | `S203CalcDetail.dc.html` | Chạm một khoản giao dịch → sheet chi tiết giao dịch (H-S1) · chạm khoản tài sản mới / ngừng → S7 |
| S-204 | Chọn kỳ tuỳ chọn (bottom sheet) | `S204CustomPeriod.dc.html` | "Áp dụng" → S-202 với kỳ mới |

**Ngoài phạm vi:**

| Phần | Để ở đâu / lý do |
|---|---|
| Phạm vi danh mục, giá trị tại ngày, nạp / rút | F-101 (PS1–PS8) |
| Khối "Độ tin cậy của số liệu", dòng số liệu cũ, mục "Số liệu cũ" và "Không tính vào danh mục" của S-203 | F-105 |
| XIRR, biểu đồ hai đường | F-107, F-110 |
| % lợi nhuận của kỳ | PRD FR-04: "kiếm được" là số tiền, không phải %. % mỗi năm thuộc F-107 |
| Đóng góp của từng tài sản vào kết quả kỳ | Brief §8: Phase 2.1 |

## Dữ liệu

Không đổi database. Spec này đọc `PortfolioLedger` của F-101 (PS10).

## Quy tắc nghiệp vụ

### Kỳ (F-104)

| ID | Quy tắc |
|---|---|
| PD1 | **Ngày cập nhật** là các giá trị `quick_update.valuation_date` khác nhau, xếp tăng dần. Nhiều lượt cùng ngày tính là một ngày. Gọi ngày mới nhất là L, ngày sớm nhất là Q0. |
| PD2 | **Mốc của một ngày chọn x** là ngày cập nhật gần nhất ≤ x. Nếu x < Q0 thì mốc là Q0 (**kỳ bị cắt**). Không nội suy (D-202). |
| PD3 | **Các kỳ.** Mọi kỳ đều có cuối kỳ e. Kỳ cố định lấy e = L; kỳ "Tuỳ chọn" lấy e = mốc của "Đến ngày". Đầu kỳ s tính theo từng kỳ: |
| | • **"Lần trước"** (mặc định): s là ngày cập nhật ngay trước L. |
| | • **"3 tháng"**, **"6 tháng"**, **"1 năm"**: s là mốc của L lùi 3, 6, 12 tháng lịch (`LocalDate.minusMonths`). |
| | • **"Từ đầu năm"**: s là mốc của ngày 01/01 thuộc năm của L. |
| | • **"Toàn bộ"**: s = Q0. |
| | • **"Tuỳ chọn"**: s là mốc của "Từ ngày" (PD5). |
| PD4 | **Kỳ không tính được** khi chưa có ngày cập nhật nào, hoặc khi s = e (ví dụ mới có một ngày cập nhật). |
| PD5 | **Tuỳ chọn:** điều kiện "Từ ngày" ≤ "Đến ngày" ≤ hôm nay. "Đến ngày" < Q0 → lỗi PD-E1; s = e → lỗi PD-E2. Hai lỗi này tắt nút "Áp dụng". |
| PD6 | **Số lần cập nhật của kỳ** là số ngày cập nhật nằm trong [s, e]. |
| PD7 | Mọi chỉ số theo kỳ (F-102, F-105, F-107, F-110) dùng **cùng** (s, e] của kỳ đang chọn. Kỳ đang chọn lưu trong `SavedStateHandle` của S-202. Mỗi lần mở S-202 từ S-201, kỳ đặt về "Lần trước". S-201 luôn dùng "Lần trước". |

### Kiếm được (F-102)

| ID | Quy tắc |
|---|---|
| GS1 | Với kỳ (s, e]: giá trị đầu kỳ = PS3(s); giá trị cuối kỳ = PS3(e); nạp = tổng các dòng nạp của PS8(s, e]; rút = tổng các dòng rút; **nạp ròng** ("bạn bỏ thêm") = nạp − rút; **thay đổi** = cuối kỳ − đầu kỳ; **kiếm được** = cuối kỳ − đầu kỳ − nạp ròng. Tất cả là `BigDecimal`, không làm tròn khi tính. |
| GS2 | **Chưa tính được** khi rơi vào một trong các trường hợp sau, mỗi trường hợp có một lý do riêng (câu chữ ở phần Màn hình): (a) PD4, chưa có ngày cập nhật; (b) PD4, s = e; (c) danh mục không có tài sản nào được tính tại s và cũng không có tài sản nào được tính tại e. Khi chưa tính được thì không hiện số nào: không hiện đầu kỳ, cuối kỳ, nạp, rút hay kiếm được. |
| GS3 | **Kết quả** là một đối tượng bất biến gồm: kỳ (s, e, loại kỳ, bị cắt hay không, số lần cập nhật); các số ở GS1; danh sách dòng PS8 kèm nguồn của từng dòng; danh sách tài sản tạo nên giá trị đầu kỳ và cuối kỳ (mỗi tài sản kèm mốc dùng); trạng thái dữ liệu (F-105). Mọi màn hình chỉ đọc từ đối tượng này (brief NFR Maintainability). |
| GS4 | **Hiển thị:** tiền làm tròn đến đồng, qua `MoneyText`. Số "kiếm được", "thay đổi" và "bạn bỏ thêm" luôn có dấu "+" hoặc "−", riêng 0 hiện "0 ₫". Số "kiếm được" thêm ▲ / ▼ và màu `gain` / `loss`; bằng 0 thì màu `onSurfaceVariant`. Không bao giờ gọi số này là "lãi" hay "%". |
| GS5 | **Cập nhật tự động:** kết quả là `Flow` lấy từ `ObservePortfolioLedgerUseCase`. Ghi, sửa hay huỷ giao dịch; thêm, sửa hay xoá mốc; lưu cập nhật nhanh; ngừng hay mở lại tài sản; đổi công tắc nhóm: các trường hợp này đều làm S-201, S-202, S-203 tự tính lại. Phép tính chạy trên dispatcher nền. |
| GS6 | **Hiệu năng** (brief NFR): với 100 tài sản, 120 ngày cập nhật và 5.000 giao dịch, S-201 và S-202 kỳ "Toàn bộ" hiện đủ trong ≤ 2 s trên máy thật. Không cache (D-204), trừ khi đo thấy không đạt. |

## Màn hình

Câu chữ lấy từ bản mẫu. Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Thẻ truyền `AhaRadius.card`. Mọi số tiền đi qua `MoneyText` / `rememberMoneyFormatter()`. Khi đang ẩn số tiền (F-009), số tiền hiện "•••", còn ngày và câu chữ vẫn hiện.

**S-201 — Tổng quan, thẻ "Phần đầu tư"** (nằm giữa thẻ "Tổng tài sản" và thẻ "Phân bổ tài sản" của F-007).
- Thẻ chỉ hiện khi có ít nhất một tài sản `TRACKED` thuộc danh mục.
- Toàn thẻ là một vùng chạm: chạm mở tab Lịch sử, phần "Báo cáo", kỳ "Lần trước".
- Đầu thẻ: chữ "Phần đầu tư", dòng phụ "Từ lần cập nhật dd/MM đến dd/MM/yyyy", và một mũi tên.
- Khi có số:
  - Nhãn "Đầu tư kiếm được", rồi số tiền theo GS4, kiểu `AmountLarge`.
  - Hai dòng nhãn – số: "Thay đổi phần đầu tư {±x}" và "Bạn bỏ thêm {±y}".
  - Dòng số liệu cũ của F-105 (chỉ khi có).
- Khi chưa tính được (GS2 a, b): "Chưa tính được" / "Cần ít nhất 2 lần cập nhật nhanh. Sau lần cập nhật tới, bạn sẽ thấy phần đầu tư kiếm được bao nhiêu." Dòng phụ ở đầu thẻ ẩn. Trường hợp GS2 c không xảy ra ở đây, vì thẻ đã ẩn khi không có tài sản.
- Mô tả cho trình đọc màn hình: "Phần đầu tư, từ dd/MM đến dd/MM/yyyy: đầu tư kiếm được {x}, thay đổi {y}, bạn bỏ thêm {z}". Khi ẩn số tiền: "Phần đầu tư, từ dd/MM đến dd/MM/yyyy".

**S-202 — Lịch sử › Báo cáo** (H-S2 của F-014, phần "Báo cáo").
- **Khối "Kỳ"** ở đầu màn:
  - Các chip chọn một: "Lần trước" · "3 tháng" · "6 tháng" · "Từ đầu năm" · "1 năm" · "Toàn bộ". Chip cuộn ngang được.
  - Sau các chip là nút chữ "Tuỳ chọn" có biểu tượng lịch, mở S-204. Khi kỳ "Tuỳ chọn" đang áp dụng, nút này hiện ở trạng thái chọn và không chip nào được chọn.
  - Dòng ngày: "Từ lần cập nhật dd/MM/yyyy đến dd/MM/yyyy · {n} lần cập nhật" (PD6).
  - Kỳ bị cắt (PD2) thì thêm dòng `onSurfaceVariant`: "Dữ liệu chỉ có từ dd/MM/yyyy (lần cập nhật nhanh đầu tiên)."
- **Thẻ "Đầu tư kiếm được"** khi có số:
  - Số "kiếm được" theo GS4, kiểu `AmountHero`.
  - Dòng phụ: "Đã trừ tiền bạn tự bỏ thêm. Không phải %."
  - Bảng phép tính, mỗi dòng gồm nhãn bên trái và số bên phải:
    - "Giá trị cuối kỳ (dd/MM/yyyy)"
    - "− Giá trị đầu kỳ (dd/MM/yyyy)"
    - "− Bạn bỏ thêm (nạp ròng)", với dòng con "Nạp vào {x} · Rút ra {y}"
    - "= Kiếm được" (chữ đậm)
  - Nút chữ "Xem cách tính" kèm mũi tên, mở S-203.
- **Thẻ "Đầu tư kiếm được" khi chưa tính được:** chữ "Chưa tính được", kèm lý do:
  - GS2 a: "Chưa có lần cập nhật nhanh nào. Làm cập nhật nhanh ở tab Tài sản; từ lần thứ hai, bạn sẽ thấy phần đầu tư kiếm được bao nhiêu."
  - GS2 b: "Kỳ này chỉ có 1 lần cập nhật nhanh (dd/MM/yyyy). Cần một lần cập nhật ở đầu kỳ và một lần ở cuối kỳ. Chọn kỳ dài hơn, hoặc chờ lần cập nhật tới."
  - GS2 c: "Danh mục chưa có tài sản nào trong kỳ này. Kiểm tra công tắc "Tính vào phần đầu tư" ở Cài đặt › Nhóm tài sản."
- **Thứ tự các thẻ dưới khối Kỳ.** Thẻ của chức năng chưa có thì không hiện.
  1. Đầu tư kiếm được (F-102)
  2. Lợi nhuận bình quân năm (F-107)
  3. Danh mục và tiền đã bỏ vào (F-110)
  4. Độ tin cậy của số liệu (F-105)
  5. Lãi / lỗ theo tài sản (F-106; trước khi có F-106, dùng thẻ giá vốn của F-014)
  6. Tỷ trọng mục tiêu (F-108)
  7. Mức độ tập trung (F-109)
  8. Dòng tiền nạp và rút (F-014, có bộ kỳ "6 tháng | 12 tháng" riêng)

**S-203 — Cách tính** (màn toàn trang, route `analytics/calculation`, nhận s và e).
- Thanh trên: nút quay lại, tiêu đề "Cách tính".
- Dòng kỳ: "Kỳ từ lần cập nhật dd/MM/yyyy đến dd/MM/yyyy".
- **Thẻ công thức:**
  - Tiêu đề: "Kiếm được = cuối kỳ − đầu kỳ − bỏ thêm".
  - Phép tính với số thật: "{cuối kỳ} − {đầu kỳ} − {nạp ròng} = {kiếm được}". Kết quả viết đậm, có dấu. Nếu nạp ròng âm, viết "− (−{|x|})".
- **Thẻ "Giá trị danh mục":** hai dòng.
  - "Đầu kỳ · dd/MM/yyyy", dòng phụ "{n} tài sản · mốc định giá gần nhất tính đến ngày này", bên phải là giá trị.
  - "Cuối kỳ · dd/MM/yyyy", dòng phụ "{n} tài sản", thêm "· {m} tài sản là số liệu cũ (xem dưới)" khi F-105 có số liệu cũ, bên phải là giá trị.
  - Chạm một dòng → mở / thu danh sách tài sản tạo nên số đó. Mỗi tài sản gồm tên, dòng phụ "Mốc dd/MM/yyyy", giá trị. Xếp theo giá trị giảm dần, bằng nhau thì theo tên.
- **Thẻ "Nạp vào":** tổng ở đầu thẻ, rồi từng khoản (ngày tăng dần, cùng ngày thì theo tên tài sản). Mỗi khoản gồm:
  - Dòng chính "{tài sản} · {nhãn}". Nhãn là một trong: "Nạp" · "Mua bằng tiền mới" · "Chuyển từ {nguồn}" · "Tài sản mới".
  - Dòng phụ: "dd/MM/yyyy · giao dịch", hoặc với tài sản mới "dd/MM/yyyy · giá trị ban đầu, tính là nạp". Nếu PS6 đã trừ phần giao dịch đã ghi thì dòng phụ là "dd/MM/yyyy · giá trị ban đầu {v}, trừ {a} đã ghi".
  - Bên phải: "+{số tiền}".
  - Chạm: khoản giao dịch mở sheet chi tiết giao dịch của H-S1; khoản tài sản mới mở S7 của tài sản đó.
  - Không có khoản nào: "Không có khoản nạp nào trong kỳ."
- **Thẻ "Rút ra":** cùng cách trình bày, số tiền "−{x}".
  - Nhãn: "Rút" · "Bán, rút tiền ra ngoài" · "Chuyển sang {đích}" · "Ngừng theo dõi".
  - Dòng phụ của tài sản ngừng: "dd/MM/yyyy · giá trị lúc ngừng, tính là rút".
  - Không có khoản nào: "Không có khoản rút nào trong kỳ."
  - Kỳ có cả khoản "Tài sản mới" lẫn "Ngừng theo dõi" thì thêm dòng `onSurfaceVariant`: "Tiền chuyển từ tài sản ngừng theo dõi sang tài sản mới (ví dụ sổ đáo hạn sang sổ mới) tự triệt tiêu, không làm đổi Kiếm được."
- **Hai thẻ cuối** là "Số liệu cũ ở cuối kỳ" và "Không tính vào danh mục", theo F-105.
- Khi chưa tính được (GS2), màn chỉ hiện lý do như S-202.

**S-204 — Chọn kỳ** (bottom sheet, mở từ "Tuỳ chọn" ở S-202).
- Tiêu đề "Chọn kỳ".
- Hai ô "Từ ngày" và "Đến ngày". Khi mở, hai ô mang s và e của kỳ đang chọn.
- Chạm một ô mở `DatePickerDialog`: "Đến ngày" không được sau hôm nay; "Từ ngày" không được sau "Đến ngày".
- Khối xem trước, khi hợp lệ:
  - "Sẽ tính theo lần cập nhật nhanh"
  - "dd/MM/yyyy → dd/MM/yyyy · {n} lần cập nhật"
  - "Mỗi đầu mút lấy lần cập nhật gần nhất tại hoặc trước ngày bạn chọn. App không đoán giá trị giữa hai lần cập nhật."
  - Kỳ bị cắt thì thêm "Dữ liệu chỉ có từ dd/MM/yyyy."
- Lỗi (biểu tượng cảnh báo, `role=alert`), cả hai đều tắt nút "Áp dụng":
  - PD-E1: "Chưa có lần cập nhật nhanh nào tại hoặc trước dd/MM/yyyy."
  - PD-E2: "Hai ngày này rơi vào cùng một lần cập nhật (dd/MM/yyyy). Chọn khoảng rộng hơn để có đầu kỳ và cuối kỳ khác nhau."
- Nút "Huỷ" (đóng sheet) và "Áp dụng" (đặt kỳ "Tuỳ chọn" rồi đóng).

**Điều hướng:**
- Tab Lịch sử nhận tham số chọn phần "Báo cáo" và kỳ "Lần trước", để S-201 mở thẳng tới đó.
- Route `analytics/calculation` là màn toàn trang, ẩn thanh điều hướng dưới.

## Tech Stack

Như F-101. Không thêm thư viện.

## Commands

```
Test một package:  ./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.analytics.*"
Cổng trước PR:     ./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug :app:minifyReleaseWithR8
```

## Project Structure

```
app/src/main/java/com/aha/wealth/
  domain/analytics/                  → AnalysisPeriod, PeriodChoice, PeriodResolver (PD1–PD6), GainBreakdown (GS1–GS3),
                                       ObserveGainUseCase (GS5)
  presentation/dashboard/            → InvestmentCard (S-201)
  presentation/history/report/       → PeriodSelector, GainCard (S-202), CustomPeriodSheet (S-204), ReportsViewModel
  presentation/analytics/calculation/→ CalculationScreen, CalculationViewModel (S-203)
  core/navigation/                   → route analytics/calculation, tham số mở phần "Báo cáo"
```

Tên `AnalysisPeriod` được chọn để khác `ReportPeriod` (6 / 12 tháng) của F-014.

## Code Style

Như F-101.

```kotlin
/** GS1: the period's split of the change into money put in and money the investments made. */
fun gainOf(ledger: PortfolioLedger, period: AnalysisPeriod): GainResult {
    val start = PortfolioValue.on(ledger, period.start)
    val end = PortfolioValue.on(ledger, period.end)
    if (start.assets.isEmpty() && end.assets.isEmpty()) return GainResult.Unavailable(GainGap.EmptyPortfolio)
    val flows = PortfolioFlows.between(ledger, period.start, period.end)
    val net = flows.deposits - flows.withdrawals
    return GainResult.Available(period, start, end, flows, gain = end.total - start.total - net)
}
```

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, đồng hồ giả, `PortfolioFixtureA` | PD1 hai lượt cùng ngày · PD2 mốc đúng ngày, giữa hai ngày, trước Q0 (cắt) · PD3 từng kỳ, gồm "1 năm" qua năm nhuận và 31/03 lùi 1 tháng · PD4 · PD5 lỗi E1, E2 · PD6 · GS1 theo bộ A (tính tay ghi trong test) · GS2 a, b, c · tính lại sau khi huỷ giao dịch hoặc đổi công tắc nhóm · test bảo vệ hiệu năng: ledger theo quy mô GS6, kỳ "Toàn bộ" tính xong < 500 ms trên JVM |
| ViewModel | coroutines-test, Turbine | Đổi kỳ; kỳ giữ qua `SavedStateHandle`; mở từ S-201 đặt về "Lần trước"; S-204 bật / tắt "Áp dụng" |
| UI | Compose UI Test trên Robolectric | S-201 có số, chưa tính được, ẩn khi không có tài sản danh mục, ẩn số tiền · S-202 chip, dòng ngày, dòng kỳ bị cắt, bảng phép tính, ba lý do chưa tính được, thứ tự thẻ · S-203 thẻ công thức, mở / thu danh sách tài sản, nhãn từng loại khoản, dòng triệt tiêu, danh sách trống · S-204 xem trước, hai lỗi |
| Luồng (Hilt) | `@HiltAndroidTest` + `createAndroidComposeRule<MainActivity>` | Chạm thẻ S-201 → S-202 kỳ "Lần trước" → "Xem cách tính" → chạm khoản "Quỹ mở C · Nạp" → sheet chi tiết giao dịch |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain/analytics`: ≥ 90% dòng, ≥ 80% nhánh.

## Boundaries

- **Always:** lấy số chỉ qua `domain/portfolio` (F-101) · mọi số trên màn tra lại được ở S-203 · ghi ngày thật của mốc đầu và cuối kỳ.
- **Ask first:** thêm kỳ khác; thêm cache (D-204); hiện % cho "kiếm được".
- **Never:** nội suy giá trị giữa hai ngày cập nhật · hiện số khi GS2 · gọi "kiếm được" là "lãi" hay "hiệu suất".

## Success Criteria

Dùng bộ dữ liệu mẫu A của F-101. Hôm nay là 15/12/2026.

| Kỳ | s → e | Đầu kỳ | Cuối kỳ | Nạp | Rút | Bỏ thêm | Thay đổi | Kiếm được |
|---|---|---|---|---|---|---|---|---|
| Lần trước | 10/11 → 10/12/2026 | 389.000.000 | 407.500.000 | 63.000.000 | 50.000.000 | +13.000.000 | +18.500.000 | +5.500.000 |
| Toàn bộ | 10/10 → 10/12/2026 | 385.600.000 | 407.500.000 | 63.000.000 | 50.000.000 | +13.000.000 | +21.900.000 | +8.900.000 |
| Tuỳ chọn 01/10 → 30/11 | 10/10 → 10/11/2026 | 385.600.000 | 389.000.000 | 0 | 0 | 0 | +3.400.000 | +3.400.000 |

Đối chiếu tính tay cho kỳ "Lần trước":
- Lãi Sổ A: 210 − 200 − 8 (đã nạp) = 2 triệu.
- Quỹ C: 58 − 50 − 5 (đã nạp) = 3 triệu.
- ABC: 100 cp × (95.000 − 90.000) = 0,5 triệu. Lệnh mua 50 cp bằng tiền chờ đầu tư bù đúng phần Tiền chờ giảm 4,75 triệu.
- Sổ B và Sổ D triệt tiêu nhau. Vàng miếng không đổi.
- Tổng: 2 + 3 + 0,5 = **5,5 triệu**.

- [ ] S-201 hiện:
  - "Phần đầu tư" · "Từ lần cập nhật 10/11 đến 10/12/2026"
  - "Đầu tư kiếm được ▲ +5.500.000 ₫"
  - "Thay đổi phần đầu tư +18.500.000 ₫"
  - "Bạn bỏ thêm +13.000.000 ₫"
- [ ] Chạm S-201 → S-202 có chip "Lần trước" được chọn, dòng "Từ lần cập nhật 10/11/2026 đến 10/12/2026 · 2 lần cập nhật", và bảng phép tính:
  - "Giá trị cuối kỳ (10/12/2026) 407.500.000 ₫"
  - "− Giá trị đầu kỳ (10/11/2026) 389.000.000 ₫"
  - "− Bạn bỏ thêm (nạp ròng) +13.000.000 ₫" · "Nạp vào 63.000.000 ₫ · Rút ra 50.000.000 ₫"
  - "= Kiếm được +5.500.000 ₫"
- [ ] Các kỳ còn lại ở S-202:
  - "Toàn bộ": dòng ngày "Từ lần cập nhật 10/10/2026 đến 10/12/2026 · 3 lần cập nhật", kiếm được +8.900.000 ₫.
  - "3 tháng", "Từ đầu năm", "1 năm": cùng s = 10/10/2026, kèm dòng "Dữ liệu chỉ có từ 10/10/2026 (lần cập nhật nhanh đầu tiên)."
- [ ] S-203 kỳ "Lần trước":
  - Công thức: "407.500.000 − 389.000.000 − 13.000.000 = +5.500.000 ₫".
  - Đầu kỳ "6 tài sản", cuối kỳ "6 tài sản".
  - "Nạp vào +63.000.000 ₫" gồm ba khoản: "Quỹ mở C · Nạp" (15/11), "Sổ tiết kiệm D · Tài sản mới" (01/12), "Sổ tiết kiệm A · Nạp" (10/12).
  - "Rút ra −50.000.000 ₫" gồm khoản "Sổ tiết kiệm B · Ngừng theo dõi" (01/12), kèm dòng triệt tiêu.
- [ ] Huỷ giao dịch nạp 15/11 của Quỹ mở C → S-201 và S-202 đổi ngay thành "Bạn bỏ thêm +8.000.000 ₫", "Đầu tư kiếm được ▲ +10.500.000 ₫".
- [ ] S-204 với "Từ ngày" 15/11/2026 và "Đến ngày" 05/12/2026 → lỗi "Hai ngày này rơi vào cùng một lần cập nhật (10/11/2026)…", nút "Áp dụng" tắt. Đổi "Từ ngày" thành 01/10/2026 → xem trước "10/10/2026 → 10/11/2026 · 2 lần cập nhật".
- [ ] Cài mới, mới làm một lượt cập nhật nhanh:
  - S-201: "Chưa tính được" kèm câu "Cần ít nhất 2 lần cập nhật nhanh…".
  - S-202: lý do GS2 b, không hiện con số nào.
- [ ] Đang ẩn số tiền: S-201 hiện "Đầu tư kiếm được •••" và vẫn hiện ngày.
- [ ] Với dữ liệu ở quy mô GS6 trên máy thật, S-201 và S-202 kỳ "Toàn bộ" hiện đủ trong ≤ 2 s.
- [ ] Cổng xanh. Độ phủ `domain/analytics` đạt ngưỡng. Không log số tiền.
- [ ] Đã kiểm S-201 → S-204 trên máy thật, chế độ sáng và tối (bản mẫu là HTML).

## Open Questions

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-11:**
1. **Kỳ bị cắt (PD2).** Kỳ dài hơn dữ liệu đang có thì bắt đầu từ lần cập nhật nhanh đầu tiên và ghi rõ điều đó, thay vì báo "chưa tính được". PRD FR-02 yêu cầu "xử lý kỳ thiếu dữ liệu lịch sử".
2. **"Từ đầu năm"** lấy mốc của ngày 01/01. Một lượt cập nhật vào 05/01 không phải mốc đầu kỳ; mốc đầu kỳ là lượt tháng 12 năm trước.
3. **Kỳ cố định luôn kết thúc ở lượt cập nhật mới nhất,** không phải ở hôm nay.
4. **S-203 có thêm** danh sách tài sản tạo nên giá trị đầu kỳ và cuối kỳ (bản mẫu chỉ có số tài sản), câu cho nạp ròng âm, và câu chữ cho danh sách trống.
5. **Dòng triệt tiêu** chỉ hiện khi kỳ có cả khoản tài sản mới lẫn khoản ngừng theo dõi. Câu chữ được viết chung, không ghép tên sổ như bản mẫu.
6. **Thẻ S-201 ẩn** khi danh mục không có tài sản đang theo dõi nào.

**Phụ thuộc:** F-101 (PS1–PS10), F-105 (trạng thái dữ liệu trên S-201, S-202, S-203), F-007 (S0), F-013 (sheet chi tiết giao dịch), F-014 (H-S2).
