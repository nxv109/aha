# Spec: F-107 — Lợi nhuận bình quân năm (XIRR)

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-11 | Bản đầu. Nguồn: brief `docs/requirements/aha-portfolio-analytics/brief.md` (rev 1; F-107, D-205, luồng §4.3, NFR Accuracy, §10 giả định 6 tháng); PRD Phase 2.0 (FR-02, FR-05); spec F-101 (PS3, PS8), F-102 (PD, GS); bản mẫu S-210 trên canvas. Chủ sản phẩm đã duyệt 2026-12-11, kèm các điểm tự điền |

## Objective

**Người dùng:** chủ sở hữu (brief §3).

**Vì sao:** "kiếm được" (F-102) là một số tiền. Nó không trả lời được "đồng tiền của tôi sinh lời bao nhiêu % mỗi năm", nhất là khi tiền được bỏ vào nhiều lần, mỗi lần một thời điểm. XIRR quy kết quả của kỳ ra % mỗi năm, có tính thời điểm và số tiền của từng lần nạp, rút (PRD FR-05). Brief để chức năng này ở mức Should, và chỉ hiện cho kỳ đủ dài để con số có nghĩa.

**User stories:**
- Là chủ sở hữu, tôi chọn kỳ "1 năm" và thấy "Lợi nhuận bình quân năm (XIRR) +8,3% / năm". Kèm theo là lời giải thích rằng số này đã quy ra năm, nên không phải phần trăm tôi đã lãi trong kỳ.
- Là chủ sở hữu, tôi chọn kỳ "3 tháng" và thấy "Chưa hiện" kèm lý do. App không đưa một con số quy ra năm rất lớn, dễ hiểu sai.
- Là chủ sở hữu, khi dòng tiền của kỳ cho ra nhiều kết quả, app nói "Chưa tính được" thay vì chọn bừa một số.

**Màn hình** (canvas: <https://claude.ai/artifact/6ZQA7qLJ3UfUSeh2BEPgC1#page-phase-2>):

| Mã | Màn | Bản mẫu | Từ đâu → đi đâu |
|---|---|---|---|
| S-210 | Lịch sử › Báo cáo, thẻ "Lợi nhuận bình quân năm (XIRR)" (vị trí 2 theo F-102, ngay dưới "Đầu tư kiếm được") | `S210Xirr.dc.html` | Không bấm được. Số đầu vào xem ở S-203 |

**Ngoài phạm vi:**

| Phần | Để ở đâu / lý do |
|---|---|
| TWR, so với chỉ số tham chiếu | Brief §8: Phase 2.1 |
| XIRR theo từng tài sản hay từng nhóm | Brief chỉ yêu cầu cho danh mục |
| % lợi nhuận của kỳ (không quy ra năm) | PRD FR-04: "kiếm được" là số tiền |

## Dữ liệu

Không đổi database. Spec này đọc kết quả của F-102 (GS3): kỳ (s, e], giá trị đầu và cuối kỳ, các dòng PS8.

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| XR1 | **Khi nào tính:** dùng cùng kỳ đang chọn ở S-202 (PD7). Thẻ ẩn khi F-102 chưa tính được (GS2). Khi `s.plusMonths(6)` > e thì thẻ hiện trạng thái **"Chưa hiện"** và không tính. s và e là ngày thật của mốc (sau khi cắt, PD2), không phải ngày đã chọn. |
| XR2 | **Dòng tiền theo quy ước nhà đầu tư** (PRD FR-05). Ngày s: −giá trị đầu kỳ. Mỗi dòng PS8: nạp là −số tiền, rút là +số tiền, đặt vào ngày của nó. Ngày e: +giá trị cuối kỳ. Các dòng cùng ngày được cộng lại thành một (kể cả dòng ở ngày s và ngày e). Ngày nào có tổng bằng 0 thì bỏ. Chuyển nội bộ và mua / bán bên trong danh mục không có trong PS8, nên không vào đây. |
| XR3 | **Phương trình** theo cách của hàm `XIRR` trong Excel và Google Sheets: tìm r sao cho Σ CFᵢ ÷ (1 + r)^((dᵢ − d₀) ÷ 365) = 0. Ở đây d₀ = s và dᵢ − d₀ tính bằng số ngày lịch. |
| XR4 | **Cách giải** (cho cùng một kết quả mọi lần): đặt u = ln(1 + r), chia đều u trên [ln 0,01; ln 11] (r từ −99% đến +1.000% một năm) thành 4.000 khoảng · tính NPV tại 4.001 điểm, đếm số khoảng NPV đổi dấu; điểm có NPV đúng bằng 0 tính là một nghiệm · có đúng một nghiệm thì chia đôi khoảng đó trên r tới khi độ rộng < 1e-10 (tối đa 200 vòng) · không có hoặc có nhiều nghiệm thì theo XR5. Phép tính dùng `Double`; đầu vào đổi từ `BigDecimal` ngay trước khi giải. |
| XR5 | **Chưa tính được**, kèm lý do: (a) mọi dòng tiền cùng dấu (ví dụ giá trị đầu kỳ bằng 0 và không có khoản nạp), nên không có nghiệm · (b) có đổi dấu nhưng không có nghiệm trong khoảng −99% đến +1.000% một năm · (c) có từ hai nghiệm trở lên. Chia đôi không hội tụ không xảy ra được, vì khoảng ban đầu đã đổi dấu. |
| XR6 | **Hiển thị:** r × 100, làm tròn 1 chữ số thập phân half-up, viết "{+x,x}% / năm" hoặc "{−x,x}% / năm" (0 thì "0,0% / năm"). Màu `gain` / `loss`, bằng 0 thì `onSurfaceVariant`. Ẩn số tiền (F-009) không ẩn số này, vì đây là %. |
| XR7 | **Độ chính xác** (brief NFR Accuracy): kết quả lệch với `XIRR` của Excel / Google Sheets trên cùng dòng tiền ≤ 0,01 điểm %. Ví dụ đối chiếu nằm trong test cùng bảng dòng tiền. |
| XR8 | Kết quả mang kèm kỳ, phương pháp ("XIRR, năm 365 ngày"), số khoản nạp / rút sau khi gộp và lý do khi chưa tính được (brief NFR Maintainability). Là `Flow` đi theo kết quả của F-102 (GS5), tính trên dispatcher nền. |

## Màn hình

Câu chữ lấy từ bản mẫu. Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Thẻ truyền `AhaRadius.card`.

**S-210 — Thẻ "Lợi nhuận bình quân năm (XIRR)"** (S-202, dưới thẻ "Đầu tư kiếm được", cùng kỳ).
- Tiêu đề "Lợi nhuận bình quân năm (XIRR)".
- **Có số:**
  - "{±x,x}% / năm", kiểu `AmountLarge`.
  - Dòng giải thích: "Đã quy ra một năm, có tính thời điểm và số tiền bạn nạp, rút. Không phải số % bạn đã lãi trong kỳ."
  - Dòng phụ (`onSurfaceVariant`): "Tính từ: giá trị đầu kỳ, {n} khoản nạp / rút theo ngày, giá trị cuối kỳ. Cùng số liệu với "Xem cách tính"." Trong đó n là số dòng XR2 trừ hai dòng đầu và cuối kỳ. Khi n = 0 viết "Tính từ: giá trị đầu kỳ và giá trị cuối kỳ…".
- **Chưa hiện** (XR1): chữ "Chưa hiện" / "Kỳ ngắn hơn 6 tháng. Quy ra năm từ kỳ ngắn cho con số rất lớn, dễ hiểu sai. Chọn kỳ 6 tháng trở lên."
- **Chưa tính được** (XR5): chữ "Chưa tính được", kèm:
  - (a) "Dòng tiền của kỳ này chỉ có một chiều nên không quy ra được % mỗi năm. Số "Đầu tư kiếm được" vẫn dùng được."
  - (b) "Kết quả nằm ngoài khoảng −99% đến +1.000% mỗi năm nên Aha không hiện. Số "Đầu tư kiếm được" vẫn dùng được."
  - (c) "Dòng tiền của kỳ này cho ra nhiều kết quả khác nhau, nên Aha không chọn bừa một số. Số "Đầu tư kiếm được" vẫn dùng được."
- Mô tả cho trình đọc màn hình: "Lợi nhuận bình quân năm {x,x} phần trăm mỗi năm, đã quy ra năm".

## Tech Stack

Như F-101. Không thêm thư viện. Bộ giải viết tay theo XR4.

## Commands

```
Test một package:  ./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.analytics.xirr.*"
Cổng trước PR:     ./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug :app:minifyReleaseWithR8
```

## Project Structure

```
app/src/main/java/com/aha/wealth/
  domain/analytics/xirr/         → XirrCashFlows (XR2), XirrSolver (XR3, XR4), XirrResult (XR5, XR8), ObserveXirrUseCase
  presentation/history/report/   → XirrCard (S-210)
app/src/test/java/com/aha/wealth/domain/analytics/xirr/ → ví dụ đối chiếu với Excel (XR7)
```

Mỗi file code dưới 200 dòng.

## Code Style

Như F-101.

```kotlin
/** XR4: count sign changes on a fixed grid of ln(1 + r), then bisect the single bracket. */
fun solve(flows: List<DatedFlow>): XirrResult {
    val grid = (0..STEPS).map { i -> exp(LOW + (HIGH - LOW) * i / STEPS) - 1 }
    val brackets = grid.zipWithNext().filter { (a, b) -> npv(flows, a) * npv(flows, b) <= 0.0 }
    return when (brackets.size) {
        0 -> XirrResult.Unavailable(if (flows.allSameSign()) XirrGap.OneDirection else XirrGap.OutOfRange)
        1 -> XirrResult.Rate(bisect(flows, brackets.single()))
        else -> XirrResult.Unavailable(XirrGap.ManyRoots)
    }
}
```

(Một nghiệm rơi đúng lên một điểm lưới làm hai khoảng liền nhau đều thoả điều kiện `<= 0`. Code thật đếm điểm có NPV = 0 một lần, theo XR4.)

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, dữ liệu dựng tay | XR1 biên 6 tháng (31/08 + 6 tháng = 28/02, năm nhuận 29/02), kỳ bị cắt dùng ngày thật · XR2 dấu, gộp cùng ngày, gộp vào ngày s và e, bỏ ngày có tổng 0 · XR3, XR7 ví dụ 1 khớp Excel ≤ 0,01 điểm %, cùng vài dòng tiền khác lấy từ Google Sheets ghi trong test · XR4 nghiệm âm, nghiệm đúng điểm lưới · XR5 a, b, c (ví dụ 2 có hai nghiệm) · XR6 làm tròn và dấu |
| ViewModel | coroutines-test, Turbine | Đổi kỳ 3 tháng ↔ 1 năm → "Chưa hiện" ↔ có số; huỷ một khoản nạp → số đổi |
| UI | Compose UI Test trên Robolectric | S-210 có số, "Chưa hiện", ba lý do chưa tính được; dòng phụ n = 0; thẻ ẩn khi F-102 chưa tính được; ẩn số tiền vẫn hiện % |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain/analytics/xirr`: ≥ 90% dòng, ≥ 80% nhánh.

## Boundaries

- **Always:** dùng đúng kỳ và dòng tiền của F-102 · ghi rõ "đã quy ra năm" · có ví dụ đối chiếu với Excel trong test.
- **Ask first:** đổi ngưỡng 6 tháng, khoảng tìm nghiệm hay cỡ lưới; thêm thư viện toán.
- **Never:** chọn bừa một nghiệm khi có nhiều nghiệm · hiện XIRR cho kỳ dưới 6 tháng · gọi XIRR là "lãi của kỳ".

## Success Criteria

**Ví dụ 1** (một nghiệm, kỳ 10/01/2026 → 10/12/2026, 11 tháng):

| Ngày | Dòng tiền (XR2) | Từ |
|---|---|---|
| 10/01/2026 | −300.000.000 | Giá trị đầu kỳ |
| 10/03/2026 | −20.000.000 | Nạp |
| 10/06/2026 | −30.000.000 | Nạp |
| 10/09/2026 | +15.000.000 | Rút |
| 10/12/2026 | +360.000.000 | Giá trị cuối kỳ |

Tính bằng phương trình XR3: r = 8,3443%, tức 8,34%. "Kiếm được" của kỳ là 360 − 300 − (50 − 15) = +25.000.000 ₫. Khi làm, nhập cùng bảng này vào Google Sheets `=XIRR(...)` và ghi kết quả vào test.

- [ ] S-210 hiện "+8,3% / năm". Dòng phụ ghi "… 3 khoản nạp / rút theo ngày …".

**Ví dụ 2** (hai nghiệm, kỳ 01/01/2025 → 01/01/2027; hai bước cách nhau đúng 365 ngày):

| Ngày | Dòng tiền | Từ |
|---|---|---|
| 01/01/2025 | −100.000.000 | Giá trị đầu kỳ |
| 01/01/2026 | +230.000.000 | Rút |
| 01/01/2027 | −132.000.000 | Nạp 140.000.000 và giá trị cuối kỳ 8.000.000, gộp cùng ngày |

Đặt x = 1 ÷ (1 + r), phương trình thành −132x² + 230x − 100 = 0. Nghiệm là x = 10/11 và x = 5/6, tức r = 10% và r = 20%. Lưới XR4 thấy cả hai.

- [ ] S-210 hiện "Chưa tính được" kèm lý do (c). "Đầu tư kiếm được" của cùng kỳ vẫn hiện −2.000.000 ₫ (8 − 100 − (140 − 230)).

**Các trường hợp khác:**
- [ ] Bộ dữ liệu mẫu A (F-101): mọi kỳ đều ngắn hơn 6 tháng ("Toàn bộ" là 10/10 → 10/12/2026), nên S-210 hiện "Chưa hiện" cho mọi kỳ.
- [ ] Kỳ "1 năm" bị cắt về Q0 với s.plusMonths(6) > e → "Chưa hiện". XR1 dùng ngày thật, không dùng ngày đã chọn.
- [ ] Kỳ có giá trị đầu kỳ 0, không có khoản nạp và chỉ có giá trị cuối kỳ → "Chưa tính được" kèm lý do (a).
- [ ] Cổng xanh. Độ phủ đạt ngưỡng.
- [ ] Đã kiểm S-210 trên máy thật, chế độ sáng và tối (bản mẫu là HTML).

## Open Questions

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-11:**
1. **Ngưỡng 6 tháng** (brief §10 ghi Assumed). Ngưỡng tính trên ngày thật của mốc, bằng `plusMonths(6)`.
2. **Khoảng tìm nghiệm** là −99% đến +1.000% mỗi năm, lưới 4.000 khoảng trên ln(1 + r). Nghiệm nằm ngoài khoảng này được coi là chưa tính được (lý do b). Hai nghiệm sát nhau hơn một bước lưới, hoặc nghiệm kép (NPV chạm 0 mà không đổi dấu), có thể bị bỏ sót. Với dòng tiền thật của một danh mục cá nhân thì chấp nhận được.
3. **Thẻ ẩn hẳn khi F-102 chưa tính được.** Lý do đã hiện ở thẻ "Đầu tư kiếm được" ngay phía trên.
4. **Câu chữ thêm, bản mẫu chưa có:** lý do (a), lý do (b), và dòng phụ khi n = 0.
5. **Hàng nghìn của số % dùng dấu chấm** ("+1.000%"), theo cách viết số của app.

**Phụ thuộc:** F-101 (PS8), F-102 (PD1–PD7, GS2, GS3, S-202, S-203).
