# Spec: F-110 — Biểu đồ giá trị danh mục và tiền đã bỏ vào

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-11 | Bản đầu. Nguồn: brief `docs/requirements/aha-portfolio-analytics/brief.md` (rev 1; F-110 Could, D-202, D-204); PRD Phase 2.0 (FR-06); spec F-101, F-102, F-010 (W8, W9, cách vẽ), F-014 (biểu đồ `Canvas`, "Xem từng tháng"); bản mẫu S-214 trên canvas. Chủ sản phẩm đã duyệt 2026-12-11, kèm các điểm tự điền |

## Objective

**Người dùng:** chủ sở hữu (brief §3).

**Vì sao:** số "kiếm được" của F-102 là một con số cho cả kỳ. Biểu đồ này cho thấy nó hình thành ra sao qua từng lần cập nhật nhanh. Có hai đường:
- giá trị danh mục;
- tiền đã bỏ vào, tức giá trị đầu kỳ cộng nạp ròng luỹ kế.

Khoảng cách giữa hai đường tại một lần cập nhật là phần đầu tư kiếm được tính tới lúc đó. Tại cuối kỳ, khoảng cách này đúng bằng số "kiếm được" của F-102.

**User stories:**
- Là chủ sở hữu, tôi chọn kỳ "Toàn bộ" và thấy đường giá trị danh mục nằm trên đường tiền đã bỏ vào, cách nhau 8.900.000 ₫ ở lần cập nhật mới nhất.
- Là chủ sở hữu, tôi chạm một chấm và thấy ngày cùng hai con số của lần cập nhật đó.

**Màn hình** (canvas: <https://claude.ai/artifact/6ZQA7qLJ3UfUSeh2BEPgC1#page-phase-2>):

| Mã | Màn | Bản mẫu | Từ đâu → đi đâu |
|---|---|---|---|
| S-214 | Lịch sử › Báo cáo, thẻ "Danh mục và tiền đã bỏ vào" | `S214PortfolioVsContributed.dc.html` | Thẻ không dẫn tới màn khác. "Xem từng lần cập nhật" mở danh sách ngay trong thẻ |

**Ngoài phạm vi:**

| Phần | Để ở đâu / lý do |
|---|---|
| Biểu đồ tổng tài sản theo tháng | F-010 ở S0 |
| Đường giá trị giữa hai lần cập nhật, giá trị theo ngày | D-202: không nội suy |
| Đường theo từng tài sản, so với chỉ số tham chiếu | Brief §8: Phase 2.1 |
| Phóng to, kéo biểu đồ | Không cần với tối đa ~120 điểm |

## Dữ liệu

Không đổi database. Đọc `PortfolioLedger` của F-101 (PS10) và kỳ của F-102.

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| PC1 | **Kỳ:** dùng đúng (s, e] của kỳ đang chọn ở S-202 (PD7 của F-102). |
| PC2 | **Các điểm:** mỗi ngày cập nhật q (PD1 của F-102) với s ≤ q ≤ e là một điểm, xếp theo ngày tăng dần. Điểm đầu là s, điểm cuối là e. Không có điểm nào ở ngày khác. |
| PC3 | **Giá trị danh mục** tại q = PS3(q) của F-101. |
| PC4 | **Tiền đã bỏ vào** tại q = PS3(s) + (nạp − rút) của các dòng PS8(s, q]. Tại s, hai đường bằng nhau. |
| PC5 | **Bất biến:** tại q = e, giá trị danh mục − tiền đã bỏ vào = "kiếm được" của F-102 (GS1) cho cùng kỳ. Có test kiểm hai số luôn bằng nhau với mọi kỳ của bộ A. |
| PC6 | **Chưa vẽ được** khi F-102 chưa tính được (GS2). Khi đó luôn có ít hơn 2 điểm hoặc danh mục trống. Thẻ hiện lý do ngắn, không vẽ trục. |
| PC7 | **Cách vẽ:** mỗi điểm vẽ một chấm trên mỗi đường. Hai chấm liên tiếp nối bằng một đoạn thẳng, như biểu đồ F-010. Đoạn nối chỉ để mắt dễ theo thứ tự thời gian; nó không phải dữ liệu, không chạm được và không có số. Câu chú thích ở thẻ nói rõ điều này. |
| PC8 | Thang dọc chung cho hai đường, từ min đến max của mọi số ở PC3, PC4 trong kỳ, có lề trên và dưới. Nhãn trục ngang là "MM/yyyy" ở điểm đầu, điểm giữa và điểm cuối (ít hơn 3 điểm thì chỉ đầu và cuối). Không có nhãn số trên trục dọc, giống F-010. |
| PC9 | Tính trong `domain`, Kotlin thuần, trên dispatcher nền, là `Flow`, dùng chung ledger với F-102 (không đọc database lần nữa). Tiền là `BigDecimal` tới hết phép tính; chỉ đổi sang `Float` khi tính toạ độ vẽ (W9 của F-010). Hiệu năng nằm trong GS6 của F-102. |

## Màn hình

Câu chữ lấy từ bản mẫu. Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Thẻ truyền `AhaRadius.card`. Số tiền qua `MoneyText`. Vẽ bằng Compose `Canvas`.

**S-214 — Thẻ "Danh mục và tiền đã bỏ vào"** (vị trí 3 trong thứ tự thẻ của S-202, F-102: dưới thẻ Lợi nhuận bình quân năm, trên Độ tin cậy của số liệu).
- Đầu thẻ: tiêu đề "Danh mục và tiền đã bỏ vào"; dòng phụ "dd/MM/yyyy → dd/MM/yyyy · {n} lần cập nhật" (PD6).
- **Biểu đồ:**
  - Đường "Giá trị danh mục": nét liền, màu `colorScheme.primary`.
  - Đường "Tiền đã bỏ vào": nét đứt, màu `AhaTheme.extendedColors.accentText` (như màu rút của F-014). Nét đứt giúp phân biệt hai đường mà không cần dựa vào màu.
  - Chấm tròn tại mọi điểm (PC2, PC7). Ba đường lưới ngang mờ (`outlineVariant`). Nhãn trục ngang theo PC8.
- **Chạm một chấm** (vùng chạm tối thiểu `AhaSize.touchTarget`): hiện bong bóng trên điểm đó với "dd/MM/yyyy", "Giá trị danh mục {v}", "Tiền đã bỏ vào {c}", "Khoảng cách {±g}". Chạm chỗ khác thì ẩn bong bóng.
- **Chú thích** dưới biểu đồ, ba dòng nhãn – số của điểm cuối:
  - Chấm `primary` "Giá trị danh mục" — {v(e)}
  - Gạch đứt `accentText` "Tiền đã bỏ vào (giá trị đầu kỳ + nạp ròng)" — {c(e)}
  - "Khoảng cách = đầu tư kiếm được" — {±g(e)}, màu `gain` / `loss` và dấu như GS4 của F-102.
- Dòng `onSurfaceVariant`: "Mỗi chấm là một lần cập nhật nhanh. Đường nối chỉ để dễ nhìn, không phải giá trị giữa hai lần cập nhật. Chạm chấm để xem ngày và hai số."
- Nút chữ **"Xem từng lần cập nhật"** mở hoặc thu một danh sách ngay trong thẻ, mới nhất trước. Mỗi dòng: "dd/MM/yyyy · Danh mục {v} · Đã bỏ vào {c} · Khoảng cách {±g}". Danh sách này giúp tra lại mọi số trên biểu đồ (brief NFR Accuracy), cùng cách với "Xem từng tháng" của F-014.
- **Chưa vẽ được (PC6):** "Cần ít nhất 2 lần cập nhật nhanh trong kỳ để vẽ biểu đồ. Chọn kỳ dài hơn, hoặc chờ lần cập nhật tới."
- **Ẩn số tiền (F-009):** biểu đồ vẫn vẽ, nhưng bong bóng, chú thích và danh sách hiện "•••" thay số tiền.
- Mô tả cho trình đọc màn hình của biểu đồ: "Biểu đồ danh mục và tiền đã bỏ vào, {n} lần cập nhật từ dd/MM/yyyy đến dd/MM/yyyy. Cuối kỳ: danh mục {v}, đã bỏ vào {c}, khoảng cách {g}." Khi ẩn số tiền thì bỏ câu thứ hai. Danh sách "Xem từng lần cập nhật" là lối đọc từng điểm cho trình đọc màn hình.

## Tech Stack

Như F-101. Không thêm thư viện: biểu đồ vẽ bằng `Canvas` như F-010 và F-014.

## Commands

```
Test một package:  ./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.analytics.contributed.*"
Cổng trước PR:     ./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug :app:minifyReleaseWithR8
```

## Project Structure

```
app/src/main/java/com/aha/wealth/
  domain/analytics/contributed/ → ContributedPoint, PortfolioVsContributed (PC2–PC6), ObservePortfolioVsContributedUseCase (PC9)
  presentation/history/report/  → PortfolioVsContributedCard, PortfolioVsContributedChart (S-214)
```

## Code Style

Như F-101 và F-014.

```kotlin
/** PC2–PC4: one point per update day in [start, end]; contributed money starts at the start value. */
fun pointsOf(ledger: PortfolioLedger, period: AnalysisPeriod): List<ContributedPoint> {
    val startValue = PortfolioValue.on(ledger, period.start).total
    return ledger.updateDays.filter { it in period.start..period.end }.map { day ->
        val flows = PortfolioFlows.between(ledger, period.start, day)
        ContributedPoint(day, PortfolioValue.on(ledger, day).total, startValue + flows.deposits - flows.withdrawals)
    }
}
```

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, `PortfolioFixtureA` | PC2 chỉ ngày cập nhật trong [s, e], hai lượt cùng ngày là một điểm · PC3, PC4 theo bộ A · PC5 bất biến với mọi kỳ của S-202 trên bộ A · PC6 một lần cập nhật, danh mục trống · huỷ giao dịch → đường tiền đã bỏ vào đổi |
| ViewModel | coroutines-test, Turbine | Đổi kỳ ở S-202 → điểm đổi theo; chọn / bỏ chọn chấm; mở / thu danh sách |
| UI | Compose UI Test trên Robolectric | Dòng phụ ngày và số lần cập nhật; chú thích ba dòng; bong bóng khi chạm chấm; danh sách "Xem từng lần cập nhật"; trạng thái chưa vẽ được; ẩn số tiền; mô tả cho trình đọc màn hình |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain/analytics/contributed`: ≥ 90% dòng, ≥ 80% nhánh.

## Boundaries

- **Always:** số lấy qua `domain/portfolio` (F-101) · khoảng cách cuối kỳ bằng "kiếm được" của F-102 · mọi số trên biểu đồ tra lại được ở "Xem từng lần cập nhật".
- **Ask first:** vẽ thêm điểm ở ngày không có lần cập nhật · tô vùng giữa hai đường · thêm thư viện biểu đồ.
- **Never:** nội suy hay hiện số ở ngày không có lần cập nhật · dùng thang dọc riêng cho từng đường.

## Success Criteria

Dùng bộ dữ liệu mẫu A của F-101. Hôm nay là 15/12/2026.

| Kỳ | Ngày | Giá trị danh mục | Tiền đã bỏ vào | Khoảng cách |
|---|---|---|---|---|
| Toàn bộ | 10/10/2026 | 385.600.000 | 385.600.000 | 0 |
| | 10/11/2026 | 389.000.000 | 385.600.000 (không có nạp / rút trong (10/10, 10/11]) | +3.400.000 |
| | 10/12/2026 | 407.500.000 | 398.600.000 (385.600.000 + 63.000.000 − 50.000.000) | +8.900.000 |
| Lần trước | 10/11/2026 | 389.000.000 | 389.000.000 | 0 |
| | 10/12/2026 | 407.500.000 | 402.000.000 (389.000.000 + 13.000.000) | +5.500.000 |

- [ ] Kỳ "Toàn bộ": dòng phụ "10/10/2026 → 10/12/2026 · 3 lần cập nhật". Biểu đồ có 3 chấm trên mỗi đường, số đúng như bảng.
- [ ] Chú thích kỳ "Toàn bộ": "Giá trị danh mục 407.500.000 ₫", "Tiền đã bỏ vào … 398.600.000 ₫", "Khoảng cách = đầu tư kiếm được +8.900.000 ₫". Số cuối bằng "kiếm được" của kỳ "Toàn bộ" ở F-102.
- [ ] Kỳ "Lần trước": 2 chấm, khoảng cách cuối kỳ +5.500.000 ₫, bằng F-102.
- [ ] Chạm chấm 10/11/2026 ở kỳ "Toàn bộ" → bong bóng "10/11/2026 · Giá trị danh mục 389.000.000 ₫ · Tiền đã bỏ vào 385.600.000 ₫ · Khoảng cách +3.400.000 ₫".
- [ ] "Xem từng lần cập nhật" ở kỳ "Toàn bộ" liệt kê ba dòng, mới nhất trước, đúng số như bảng.
- [ ] Huỷ giao dịch nạp 15/11 của Quỹ mở C → kỳ "Toàn bộ", điểm 10/12: tiền đã bỏ vào 393.600.000 ₫, khoảng cách +13.900.000 ₫, bằng "kiếm được" mới của F-102.
- [ ] Cài mới, mới có một lần cập nhật nhanh → "Cần ít nhất 2 lần cập nhật nhanh trong kỳ để vẽ biểu đồ…", không có trục.
- [ ] Đang ẩn số tiền: biểu đồ vẫn vẽ, chú thích, bong bóng và danh sách hiện "•••".
- [ ] Cổng xanh; không log số tiền.
- [ ] Đã kiểm S-214 trên máy thật, chế độ sáng và tối (bản mẫu là HTML).

## Open Questions

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-11:**
1. **Hai đường theo kỳ đang chọn,** bắt đầu từ giá trị đầu kỳ, không phải từ lượt cập nhật đầu tiên như brief F-110 viết. Lý do: bản mẫu đặt thẻ theo kỳ, và nhờ vậy khoảng cách cuối kỳ luôn bằng "kiếm được" của cùng kỳ. Với kỳ "Toàn bộ", hai cách cho cùng kết quả.
2. **Nối chấm bằng đoạn thẳng** như F-010, kèm câu "Đường nối chỉ để dễ nhìn, không phải giá trị giữa hai lần cập nhật". Bản mẫu ghi "Không vẽ giữa hai lần cập nhật" nhưng vẫn vẽ đường. Cách khác là chỉ vẽ chấm, hoặc vẽ bậc thang cho đường tiền đã bỏ vào.
3. **Màu và kiểu nét:** giá trị danh mục `primary` nét liền; tiền đã bỏ vào `accentText` nét đứt. Không tô vùng giữa hai đường.
4. **Thêm "Xem từng lần cập nhật" và bong bóng có dòng "Khoảng cách"** để tra số; bản mẫu chỉ có chú thích.
5. **Nhãn trục ngang "MM/yyyy"** ở điểm đầu, giữa và cuối, như bản mẫu ("12/2025 06/2026 12/2026").

**Phụ thuộc:** F-101 (PS3, PS8, PS10), F-102 (PD1, PD6, PD7, GS1, GS2, GS4, GS6, S-202), F-010 (cách vẽ `Canvas`), F-014 (màu `accentText`, kiểu danh sách tra số), F-009 (ẩn số tiền).
