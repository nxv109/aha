# Implementation Plan: F-110 — Biểu đồ giá trị danh mục và tiền đã bỏ vào

**Trạng thái:** Đã duyệt 2026-12-11; chủ sản phẩm chọn theo đề xuất ở mọi Open Question.

Spec: [`docs/specs/f-110-portfolio-vs-contributed-chart/spec.md`](../../specs/f-110-portfolio-vs-contributed-chart/spec.md) (rev 1, đã duyệt 2026-12-11) · Spec liên quan: [`f-101`](../../specs/f-101-portfolio-scope/spec.md) (PS3, PS8, PS10), [`f-102`](../../specs/f-102-gain-split/spec.md) (PD1, PD6, PD7, GS1, GS2, GS4, GS6), [`f-010`](../../specs/f-010-wealth-history-chart/spec.md) (cách vẽ), [`f-014`](../../specs/f-014-reports/spec.md) (màu `accentText`, "Xem từng tháng"), [`f-105`](../../specs/f-105-data-status/spec.md) (DS9) · Plan trước: [`f-102`](../f-102-gain-split/plan.md) · Thứ tự Phase 2.0: [`phase-2-0`](../phase-2-0/plan.md)

## Overview

Mức Could, làm sau khi phát hành F-101 → F-105. Thẻ S-214 "Danh mục và tiền đã bỏ vào" ở S-202 (vị trí 3), cùng kỳ với F-102:
- Hai đường: giá trị danh mục (liền, `primary`) và tiền đã bỏ vào (đứt, `accentText`), một chấm mỗi lần cập nhật nhanh.
- Chạm chấm hiện bong bóng; chú thích ba dòng của điểm cuối; "Xem từng lần cập nhật" mở danh sách tra số.
- Khoảng cách cuối kỳ luôn bằng "kiếm được" của F-102 (PC5).

Không đổi database, không thêm thư viện; vẽ bằng `Canvas`.

Thứ tự làm:
1. Các điểm (PC1–PC6, PC9) và bất biến PC5.
2. Mô hình toạ độ (PC8) và biểu đồ.
3. Thẻ: chú thích, bong bóng, danh sách.
4. Nghiệm thu và kiểm trên máy.

## Hiện trạng repo (đã kiểm 2026-12-11 trên `upstream/main` 35546cf, cộng phần F-101, F-102 plan sẽ thêm)

- **Từ F-101, F-102 (plan):** `PortfolioLedger.updateDays`, `PortfolioValue.on`, `PortfolioFlows.between`, `AnalysisPeriod`, `GainResult`, `ObserveGainUseCase`, `PortfolioFixtureA`; `ReportsSection` có `key` từng thẻ.
- **Biểu đồ có sẵn:**
  - `core/designsystem/LineChart.kt`: `LineChart(points: List<ChartPoint>, description, markEveryPoint, height)`, một đường màu `primary`, lưới `outlineVariant`. Không có nét đứt, không có chạm điểm.
  - `WealthHistoryChartModel` (F-010) đổi `BigDecimal` sang toạ độ 0..1 chỉ ở bước cuối (W9).
  - `CashFlowChart` / `CashFlowChartModel` (F-014) và `CashFlowMonthList` ("Xem từng tháng" ↔ "Ẩn từng tháng", `rememberSaveable`) là mẫu cho danh sách tra số.
- **`LineChart.kt` đang bị sửa ở working tree của checkout chính** (việc pill controls chưa commit). F-110 không sửa file này.
- **Theme:** `AhaTheme.extendedColors.accentText`, `gain` / `loss`; `AhaSize.touchTarget`, `AhaSize.chartHeight`.

## Architecture Decisions

- **`domain/analytics/contributed`** (tên theo spec): `ContributedPoint(day, portfolio, contributed)` với `gap`; `PortfolioVsContributed.of(ledger, period)` (PC2–PC4); `ObservePortfolioVsContributedUseCase(choice)` dựng từ cùng ledger và kỳ của `ObserveGainUseCase` (PC9: không đọc database lần nữa). `GainResult.Unavailable` → `Unavailable` (PC6).
- **PC5 là test bất biến**: với mọi kỳ của S-202 trên bộ A, `points.last().gap == gain` của F-102.
- **Biểu đồ riêng, không mở rộng `LineChart`:** `PortfolioVsContributedChartModel` (thuần, test được: toạ độ 0..1, thang chung min–max có lề, nhãn "MM/yyyy" ở đầu / giữa / cuối) và `PortfolioVsContributedChart` (`Canvas`: nét liền + nét đứt bằng `PathEffect.dashPathEffect`, chấm, ba đường lưới, vùng chạm `AhaSize.touchTarget` tìm điểm gần nhất). Lý do: `LineChart` chỉ có một đường, và đang có thay đổi chưa commit ở checkout chính.
- **Điểm đang chọn và trạng thái mở danh sách** giữ bằng `rememberSaveable` trong thẻ (như `CashFlowMonthList`), không đưa vào `ReportsViewModel`.
- **`AffectedMetric.CONTRIBUTED_CHART`** thêm vào DS2 (DS9 của F-105): "Biểu đồ danh mục".
- **Mỗi file code dưới 200 dòng.**

## Dependencies

Phụ thuộc ngoài: F-102 T2 (`GainResult`, kỳ) cho T1; F-102 T3 (`ReportsSection`) cho T3.

| Wave | Task | Blocked by | Parallel with |
|------|------|------------|---------------|
| 0 | T1 Các điểm và bất biến PC5 | - | T2 |
| 0 | T2 Mô hình toạ độ và biểu đồ | - | T1 |
| 1 | T3 Thẻ S-214 | T1, T2 | - |
| 2 | T4 Nghiệm thu và kiểm trên máy | all | - |

Critical path: T1 → T3 → T4

## Task List

### Phase 1: Domain và biểu đồ

#### Task 1: Các điểm và bất biến PC5

**Description:**
- `domain/analytics/contributed/ContributedPoint.kt`, `PortfolioVsContributed.kt`, `ObservePortfolioVsContributedUseCase.kt` (mới).
- `AffectedMetric.CONTRIBUTED_CHART` vào DS2.

**Acceptance criteria:**
- [ ] Bộ A "Toàn bộ": 10/10 385,6 / 385,6 / 0; 10/11 389 / 385,6 / +3,4; 10/12 407,5 / 398,6 / +8,9 (triệu). "Lần trước": 10/11 389 / 389 / 0; 10/12 407,5 / 402 / +5,5.
- [ ] PC5 đúng với mọi kỳ của S-202 trên bộ A. Huỷ nạp 15/11 của Quỹ C → điểm 10/12 "Toàn bộ" 393,6 / +13,9, bằng kiếm được mới.
- [ ] PC2: hai lượt cùng ngày là một điểm; PC6: một lần cập nhật / danh mục trống → `Unavailable`.
- [ ] Độ phủ `domain/analytics/contributed` ≥ 90% / 80%.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.analytics.*"`; Kover; cổng đầy đủ.

**Blocked by:** None trong plan này (cần F-102 T2).

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/analytics/contributed/ContributedPoint.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/analytics/contributed/PortfolioVsContributed.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/analytics/contributed/ObservePortfolioVsContributedUseCase.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/analytics/DataStatusRules.kt`
- Test: `PortfolioVsContributedTest.kt` (mới), `DataStatusRulesTest.kt`

**Estimated scope:** M.

#### Task 2: Mô hình toạ độ và biểu đồ

**Description:**
- `presentation/history/report/PortfolioVsContributedChartModel.kt` (mới): toạ độ hai đường, thang chung có lề, nhãn trục ngang (PC8), tìm điểm gần nhất theo x.
- `presentation/history/report/PortfolioVsContributedChart.kt` (mới): vẽ theo Architecture Decisions; `onSelect(index?)`; mô tả cho trình đọc màn hình truyền vào từ thẻ.

**Acceptance criteria:**
- [ ] Model: hai đường cùng thang; điểm đầu hai đường trùng nhau; nhãn "10/2026", "11/2026", "12/2026" cho kỳ "Toàn bộ"; hai điểm thì chỉ nhãn đầu và cuối; mọi giá trị bằng nhau không chia cho 0.
- [ ] UI: chạm gần chấm 10/11 gọi `onSelect(1)`; chạm chỗ khác gọi `onSelect(null)`.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.history.report.*"`; cổng đầy đủ; xem trên máy ở T4.

**Blocked by:** None.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/history/report/PortfolioVsContributedChartModel.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/history/report/PortfolioVsContributedChart.kt` (mới)
- Test: `PortfolioVsContributedChartModelTest.kt`, `PortfolioVsContributedChartTest.kt` (mới)

**Estimated scope:** M.

### Checkpoint: Domain và biểu đồ
- [ ] Cổng xanh; PC5 xanh với mọi kỳ.

### Phase 2: Thẻ

#### Task 3: Thẻ S-214

**Description:**
- `PortfolioVsContributedCard.kt` (mới; tách `ContributedPointList.kt` nếu quá 200 dòng): tiêu đề, dòng phụ "dd/MM/yyyy → dd/MM/yyyy · {n} lần cập nhật"; biểu đồ; bong bóng "dd/MM/yyyy", "Giá trị danh mục {v}", "Tiền đã bỏ vào {c}", "Khoảng cách {±g}"; chú thích ba dòng của điểm cuối (khoảng cách theo GS4); câu "Mỗi chấm là một lần cập nhật nhanh…"; "Xem từng lần cập nhật" mở / thu danh sách, mới nhất trước; PC6 "Cần ít nhất 2 lần cập nhật nhanh trong kỳ để vẽ biểu đồ…" không có trục; ẩn số tiền: vẫn vẽ, số thành "•••"; mô tả cho trình đọc màn hình.
- `ReportsViewModel` gộp `ObservePortfolioVsContributedUseCase` cùng kỳ; `ReportsSection` đặt thẻ ở vị trí 3.

**Acceptance criteria:**
- [ ] "Toàn bộ": "10/10/2026 → 10/12/2026 · 3 lần cập nhật"; chú thích "407.500.000 ₫", "398.600.000 ₫", "+8.900.000 ₫"; "Lần trước": khoảng cách "+5.500.000 ₫".
- [ ] Chạm chấm 10/11 → bong bóng "10/11/2026 · Giá trị danh mục 389.000.000 ₫ · Tiền đã bỏ vào 385.600.000 ₫ · Khoảng cách +3.400.000 ₫".
- [ ] "Xem từng lần cập nhật" ba dòng, mới nhất trước. Một lần cập nhật → câu PC6. Ẩn số tiền: `assertNoAmountShown()`, biểu đồ vẫn có.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.history.report.*"`; cổng đầy đủ.

**Blocked by:** T1, T2.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/history/report/PortfolioVsContributedCard.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/history/report/ContributedPointList.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/history/report/ReportsViewModel.kt`, `ReportsSection.kt`
- `app/src/main/res/values/strings.xml`
- Test: `PortfolioVsContributedCardTest.kt` (mới)

**Estimated scope:** M.

### Phase 3: Nghiệm thu

#### Task 4: Nghiệm thu và kiểm trên máy

**Description:**
- Test luồng (Hilt): bộ A, S-202 chọn "Toàn bộ" → thẻ S-214 đúng chú thích; huỷ nạp 15/11 ở H-S1 → chú thích "+13.900.000 ₫", bằng thẻ "Đầu tư kiếm được".
- Kiểm trên máy thật, sáng và tối: hai đường phân biệt được (nét đứt), chấm, bong bóng, nhãn trục, danh sách, ẩn số tiền, cỡ chữ lớn. Bật `stay awake` khi test, tắt khi xong; sao lưu DB trước, khôi phục sau.

**Acceptance criteria:**
- [ ] Luồng xanh; không thêm `Log.`.
- [ ] Mọi Success Criteria có test hoặc đã kiểm trên máy.

**Verification:** cổng đầy đủ; kiểm tay trên máy.

**Blocked by:** T1–T3.

**Files likely touched:**
- `app/src/test/java/com/aha/wealth/presentation/PortfolioVsContributedAcceptanceFlowTest.kt` (mới)
- `docs/plans/f-110-portfolio-vs-contributed-chart/plan.md`

**Estimated scope:** S.

### Checkpoint: Xong
- [ ] Mọi Success Criteria của spec đã có test hoặc đã kiểm trên máy.
- [ ] Người dùng duyệt trước khi mở PR.

## Đối chiếu Success Criteria của spec

| Tiêu chí | Task |
|---|---|
| "Toàn bộ": dòng phụ, 3 chấm, số như bảng | T1, T3 |
| Chú thích "Toàn bộ", bằng kiếm được F-102 | T1, T3, T4 |
| "Lần trước": 2 chấm, +5.500.000 | T1, T3 |
| Bong bóng chấm 10/11 | T2, T3 |
| "Xem từng lần cập nhật" ba dòng | T3 |
| Huỷ nạp 15/11 → 393.600.000 / +13.900.000 | T1, T4 |
| Một lần cập nhật → câu PC6, không trục | T1, T3 |
| Ẩn số tiền | T3 |
| Cổng xanh, không log | mọi task |
| Kiểm S-214 trên máy, sáng / tối | T4 |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Ở chế độ tối `primary` và `accentText` gần cùng độ sáng (đã thấy ở F-014) | Trung bình | Nét đứt phân biệt hai đường không cần màu; kiểm trên máy ở T4. |
| Chạm trúng chấm khó khi hai điểm sát nhau (kỳ dài) | Thấp | Chọn điểm gần nhất theo x trong vùng chạm; danh sách "Xem từng lần cập nhật" là lối thay thế. |
| Nhãn trục chồng nhau ở cỡ chữ lớn | Thấp | Chỉ ba nhãn; kiểm ở cỡ chữ 0,85 và 1,0 như F-014. |

## Open Questions

Không có. Các điểm tự điền đã được duyệt cùng spec.
</content>
</invoke>
