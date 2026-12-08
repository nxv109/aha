# Spec: F-014 — Báo cáo dòng tiền và lãi/lỗ ước tính

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-06 | Bản đầu, từ brief `docs/requirements/aha-wealth/brief.md` (rev 1, F-014, D-1, glossary "Nạp / rút", "Giá vốn"), PRD (FR-07, NFR-03), bản mẫu `HistoryReports.dc.html` (`History.dc.html`, `view=reports`) và vòng hỏi đáp đợt D (X11, chủ sản phẩm chấp nhận khuyến nghị). Chủ sản phẩm đã duyệt 2026-12-06, kèm các điểm tự điền |
| 2 | 2026-12-08 | Màu rút: `accentText` cho cột, chấm chú thích và số "Rút ra" (theme Aha đặt `secondary` = `primary`, nên hai cột trùng màu khi kiểm trên máy; `tertiary` chưa đạt 3:1 trên nền sáng). Chủ sản phẩm chọn |

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất của app (brief §3).

**Vì sao:** brief F-014 (Should) có hai phần:
1. Liệt kê nạp / rút vào phần đầu tư theo tháng (không phải báo cáo thu chi), để biết tổng tài sản tăng vì bỏ thêm tiền hay vì tài sản lên giá.
2. So giá vốn với giá trị hiện tại cho tài sản có giá vốn.

Màn phải ghi rõ "số liệu quản lý, không phải báo cáo hiệu suất đầu tư", vì D-1 chỉ cho số liệu đúng khi nạp / rút được ghi đủ.

**User stories:**
- Là chủ sở hữu, tôi xem 6 tháng qua mình đã nạp bao nhiêu vào đầu tư, rút bao nhiêu, ròng bao nhiêu.
- Là chủ sở hữu, tôi xem nhóm Cổ phiếu đang lãi hay lỗ ước tính so với tiền tôi đã bỏ vào, và từng mã ra sao.

**Ngoài phạm vi spec này:**

| Phần | Lý do |
|---|---|
| Biểu đồ "Tài sản ròng theo tháng" và "Tổng tài sản theo nhóm / nền tảng / mục tiêu" của bản mẫu | S0 đã có (F-010, F-007, F-012); X11 bỏ |
| TWR, XIRR, CAGR, lãi/lỗ đã thực hiện | Brief §8: Phase 2 |
| Báo cáo thu chi | Brief F-014: không phải báo cáo thu chi |

## Dữ liệu

**Không đổi database.** Đọc `asset_transaction` (F-013), `asset`, `asset_category`, giá trị hiện tại (A8).

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| P1 | **Tháng** là tháng lịch theo múi giờ máy. Kỳ "6 tháng" = tháng hiện tại và 5 tháng trước; "12 tháng" = tháng hiện tại và 11 tháng trước. Mặc định "6 tháng". |
| P2 | **Dòng tiền của một tháng:** nạp = Σ số tiền các giao dịch `ACTIVE` mà T5 (F-013) xếp là nạp, có `transaction_date` trong tháng; rút tương tự; ròng = nạp − rút. Lãi, cổ tức, phí, khác không tính. Tổng của kỳ = Σ các tháng. |
| P3 | **"Có dữ liệu từ"**: tháng của giao dịch nạp / rút `ACTIVE` sớm nhất. Nếu tháng đó sau tháng đầu của kỳ thì hiện dòng "Có dữ liệu từ MM/yyyy, khi bắt đầu ghi giao dịch". |
| P4 | **Bảng giá vốn:** chỉ tài sản `TRACKED` có `costBasis` khác `null`. Lãi/lỗ = giá trị hiện tại − giá vốn; % = lãi/lỗ ÷ giá vốn, 1 chữ số thập phân, half-up; giá vốn bằng 0 thì không có %. Gom theo nhóm: tổng giá vốn, tổng giá trị, lãi/lỗ và % tính trên tổng của nhóm. Dòng "Tổng" tính trên mọi tài sản trong bảng. Nhóm xếp theo tổng giá trị giảm dần; tài sản trong nhóm theo giá trị giảm dần, bằng nhau theo tên. |
| P5 | Tính trong `domain`, ngoài luồng giao diện, là `Flow`: ghi / sửa / huỷ giao dịch, đổi giá trị hay giá vốn, ngừng / mở lại tài sản thì báo cáo tự cập nhật. |
| P6 | Màn này được dùng chữ "lãi/lỗ ước tính" (brief F-014). Mọi màn khác vẫn dùng chữ "thay đổi" (D-1). |

## Màn hình

Câu chữ lấy từ bản mẫu `HistoryReports.dc.html` khi có, đổi theo X11. Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Thẻ truyền `AhaRadius.card`. Mọi số tiền qua `MoneyText` / `rememberMoneyFormatter()`; khi ẩn số tiền (F-009), % vẫn hiện.

**H-S2 — Lịch sử, phần "Báo cáo"** (nút chuyển "Giao dịch" | "Báo cáo" ở đầu H-S1 của F-013; phần đang chọn lưu trong `SavedStateHandle`, mặc định "Giao dịch").

1. **Dòng lưu ý** (`onSurfaceVariant`, có biểu tượng thông tin): "Đây là số liệu quản lý để bạn tự theo dõi, không phải báo cáo hiệu suất đầu tư. Số liệu chỉ đúng khi bạn ghi đủ các lần nạp và rút."

2. **Thẻ "Dòng tiền nạp và rút"**
   - Nút chọn kỳ "6 tháng" | "12 tháng".
   - Dòng P3 nếu có.
   - Ba số: "Nạp vào +{x}" · "Rút ra −{y}" · "Ròng {±z}".
   - Biểu đồ cột hai chiều, mỗi tháng một cột: nạp phía trên trục màu `colorScheme.primary`, rút phía dưới trục màu `AhaTheme.extendedColors.accentText` (vàng nâu; theme Aha đặt `secondary` = `primary`). Thang theo giá trị lớn nhất của kỳ, nhãn "MM" dưới trục (tháng 1 ghi thêm năm "01/27"). Chú thích "Nạp vào (trên trục)" / "Rút ra (dưới trục)". Không bấm được. Mô tả cho trình đọc màn hình: "Dòng tiền {6 / 12} tháng: nạp {x}, rút {y}, ròng {z}" (ẩn số tiền thì chỉ "Dòng tiền {6 / 12} tháng").
   - Nút chữ "Xem từng tháng" mở danh sách (mới nhất trước): "MM/yyyy · Nạp +{x} · Rút −{y} · Ròng {±z}"; tháng không có nạp / rút ghi "Không có nạp / rút". Để mọi con số trên biểu đồ tra lại được (brief §6 Accuracy).
   - Chưa từng có nạp / rút: thay biểu đồ và ba số bằng "Chưa có nạp / rút nào. Ghi giao dịch Nạp tiền, Rút tiền, chuyển nội bộ giữa tiền mặt và đầu tư, hoặc bật "Tiền mới từ ngoài vào" khi mua để thấy dòng tiền."

3. **Thẻ "Giá vốn và giá trị hiện tại"**
   - Dòng phụ: "Chỉ gồm tài sản đang theo dõi có giá vốn. Lãi/lỗ là ước tính, theo mốc định giá gần nhất." và "{n} / {m} tài sản đang theo dõi có giá vốn".
   - Mỗi nhóm một dòng: chấm màu nhóm, tên nhóm; dòng phụ "Vốn {giá vốn} · Giá trị {giá trị}"; bên phải lãi/lỗ "{±x}" và "{±x,x}%", màu `gain` / `loss` (0 thì `onSurfaceVariant`), có dấu nên không chỉ dựa vào màu. Chạm → mở / thu các tài sản của nhóm (cùng bố cục, thụt vào); chạm tài sản → S7.
   - Dòng "Tổng" cuối thẻ, chữ đậm.
   - Không có tài sản nào có giá vốn: "Chưa có tài sản nào có giá vốn. Thêm giá vốn khi sửa tài sản để thấy lãi/lỗ ước tính."

## Tech Stack

Như spec F-001. Không thêm thư viện: biểu đồ cột vẽ bằng `Canvas`.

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
  domain/report/                 → ReportPeriod (P1), MonthlyCashFlow, CashFlowReport (P2, P3), CostValueRow, CostValueReport (P4),
                                   ObserveCashFlowReportUseCase, ObserveCostValueReportUseCase
  presentation/history/report/   → ReportsSection (H-S2), CashFlowCard, CashFlowChart, CashFlowMonthList, CostValueCard, ViewModel
  presentation/history/          → nút chuyển "Giao dịch" | "Báo cáo" trong HistoryScreen
```

Dùng lại `CashFlowClassifier` (T5) của F-013, không viết lại phân loại. Mỗi file code dưới 200 dòng.

## Code Style

Như spec F-001 và F-013: tổng hợp trong use case, tiền là `BigDecimal`, đổi sang `Float` chỉ khi tính toạ độ vẽ.

```kotlin
object CashFlowReport {
    /** P2: deposits and withdrawals per calendar month of [months], oldest first. */
    fun of(transactions: List<ClassifiedTransaction>, months: List<YearMonth>): List<MonthlyCashFlow> {
        val byMonth = transactions.filter { it.flow != CashFlow.NONE }.groupBy { YearMonth.from(it.date) }
        return months.map { month ->
            val rows = byMonth[month].orEmpty()
            MonthlyCashFlow(
                month = month,
                deposits = rows.filter { it.flow == CashFlow.IN }.sumOf { it.amount },
                withdrawals = rows.filter { it.flow == CashFlow.OUT }.sumOf { it.amount },
            )
        }
    }
}
```

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, đồng hồ giả | P1 kỳ qua năm (12/2026 lùi 11 tháng); P2 chỉ giao dịch nạp / rút theo T5, bỏ đã huỷ, bỏ lãi / cổ tức / phí, giao dịch ngày cuối tháng và đầu tháng; P3 có / không có dòng; P4 chỉ `TRACKED` có giá vốn, % half-up, giá vốn 0, thứ tự, dòng tổng |
| ViewModel | coroutines-test, Turbine | Đổi kỳ; huỷ một giao dịch → số đổi; đổi giá trị tài sản → lãi/lỗ đổi; phần đang chọn giữ qua `SavedStateHandle` |
| UI | Compose UI Test trên Robolectric | Dòng lưu ý; ba số và "Xem từng tháng"; trạng thái chưa có nạp / rút; bảng giá vốn mở / thu nhóm, dấu và màu, dòng tổng; trạng thái chưa có giá vốn; khi ẩn số tiền vẫn có % |
| Luồng (Hilt) | `@HiltAndroidTest` + `createAndroidComposeRule<MainActivity>` | Ghi một Nạp ở TX-S1 → "Báo cáo" hiện đúng tháng; chạm tài sản trong bảng → S7 |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain`: ≥ 90% dòng, ≥ 80% nhánh.

## Boundaries

- **Always:** như F-001 và F-013 · dòng lưu ý luôn ở đầu · mọi con số trên biểu đồ tra lại được trong "Xem từng tháng" · phân loại nạp / rút chỉ qua `CashFlowClassifier`.
- **Ask first:** thêm chỉ số hiệu suất (TWR, XIRR…) · thêm kỳ khác · đưa lại biểu đồ tổng tài sản hay phân bổ vào đây · thêm thư viện.
- **Never:** như F-001 · gọi đây là "hiệu suất đầu tư" · tính lương, chi tiêu (giao dịch không phải nạp / rút) vào dòng tiền · tính tài sản đã ngừng theo dõi vào bảng giá vốn.

## Success Criteria

Dữ liệu mẫu (hôm nay 05/12/2026), các giao dịch F-013:

| Ngày | Giao dịch | T5 |
|---|---|---|
| 10/10/2026 | Nạp tiền 30.000.000 ₫ vào Quỹ mở B | nạp |
| 15/11/2026 | Chuyển nội bộ 20.000.000 ₫ Vietcombank (Tiền mặt) → Quỹ mở B | nạp |
| 20/11/2026 | Mua FPT 9.013.500 ₫, "Tiền mới từ ngoài vào" bật | nạp |
| 25/11/2026 | Rút tiền 5.000.000 ₫ từ Quỹ mở B | rút |
| 01/12/2026 | Nhận cổ tức FPT 1.000.000 ₫ | không tính |
| 02/12/2026 | Nạp tiền 7.000.000 ₫ (đã huỷ) | không tính |

- [ ] "6 tháng": "Nạp vào +59.013.500 ₫ · Rút ra −5.000.000 ₫ · Ròng +54.013.500 ₫"; dòng "Có dữ liệu từ 10/2026, khi bắt đầu ghi giao dịch".
- [ ] "Xem từng tháng": "12/2026 · Không có nạp / rút", "11/2026 · Nạp +29.013.500 ₫ · Rút −5.000.000 ₫ · Ròng +24.013.500 ₫", "10/2026 · Nạp +30.000.000 ₫ · …".
- [ ] Huỷ giao dịch mua FPT → nạp của kỳ còn 50.000.000 ₫.
- [ ] Bảng giá vốn với FPT (giá vốn 80.000.000, giá trị 85.000.000) và Quỹ mở B (giá vốn 45.000.000, giá trị 50.000.000): Cổ phiếu "+5.000.000 ₫ · +6,3%", Quỹ mở "+5.000.000 ₫ · +11,1%", Tổng "+10.000.000 ₫ · +8,0%".
- [ ] Ngừng theo dõi FPT → FPT biến mất khỏi bảng, tổng tính lại.
- [ ] Cài mới (không giao dịch, không giá vốn) → hai câu trạng thái trống.
- [ ] Đang ẩn số tiền → "Nạp vào •••••• ₫", "+6,3%" vẫn hiện.
- [ ] Cổng (spotless, test, Kover, lint, build) xanh; độ phủ `domain` ≥ 90% dòng, ≥ 80% nhánh.
- [ ] Database không đổi version; không log số tiền.
- [ ] Đã kiểm trên máy thật ở chế độ sáng và tối (bản mẫu là HTML).

## Open Questions

**Đã chốt trong vòng hỏi đáp (2026-12-06), lệch bản mẫu:**
1. Báo cáo chỉ gồm dòng lưu ý, dòng tiền nạp / rút và giá vốn với giá trị; bỏ biểu đồ tổng tài sản và phân bổ.
2. Lãi, cổ tức không tính là nạp.
3. Lương và chi tiêu không vào dòng tiền (bản mẫu có tính).

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-06:**
1. Thêm vế "Số liệu chỉ đúng khi bạn ghi đủ các lần nạp và rút." vào dòng lưu ý.
2. Kỳ mặc định "6 tháng".
3. Danh sách "Xem từng tháng" để tra số trên biểu đồ (bản mẫu không có).
4. Bảng giá vốn trên điện thoại dùng dòng hai tầng ("Vốn … · Giá trị …" và lãi/lỗ bên phải) thay bảng bốn cột "Đơn vị: triệu ₫" của bản mẫu; số tiền đầy đủ đến đồng.
5. Màu nạp `primary`, rút `accentText` (vàng nâu) cho cột, chấm chú thích và số "Rút ra": đạt 5,6:1 trên thẻ sáng và 6,8:1 trên thẻ tối, còn vàng đồng `tertiary` chỉ 2,4:1 trên thẻ sáng, dưới mức 3:1 của WCAG 1.4.11. Không dùng `gain` / `loss`, vì nạp / rút không phải lãi / lỗ. Chủ sản phẩm chọn 2026-12-08, sau khi kiểm trên máy thấy `secondary` trùng `primary`.
6. Câu chữ không có trong bản mẫu: hai trạng thái trống, "{n} / {m} tài sản đang theo dõi có giá vốn", "Không có nạp / rút".

**Phụ thuộc:** F-013 (bảng giao dịch, `CashFlowClassifier`, H-S1).
