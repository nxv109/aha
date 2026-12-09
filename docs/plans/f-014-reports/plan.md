# Implementation Plan: F-014 — Báo cáo dòng tiền và lãi/lỗ ước tính

**Trạng thái:** Đã duyệt 2026-12-07, chọn theo đề xuất ở cả 3 Open Questions.

Spec: [`docs/specs/f-014-reports/spec.md`](../../specs/f-014-reports/spec.md) (rev 2, đã duyệt 2026-12-06, màu rút sửa 2026-12-08) · Spec liên quan: [`f-013`](../../specs/f-013-transactions/spec.md) (T5, H-S1), [`f-002`](../../specs/f-002-asset-management/spec.md) (S7, giá trị hiện tại A8), [`f-009`](../../specs/f-009-hide-amounts/spec.md) (ẩn số tiền) · Plan trước: [`f-013`](../f-013-transactions/plan.md)

## Overview

Tab Lịch sử có thêm nút chuyển "Giao dịch" | "Báo cáo". Phần "Báo cáo" (H-S2) có ba khối:
1. Dòng lưu ý "số liệu quản lý…".
2. Thẻ "Dòng tiền nạp và rút": kỳ 6 / 12 tháng, ba số, biểu đồ cột hai chiều, "Xem từng tháng".
3. Thẻ "Giá vốn và giá trị hiện tại": theo nhóm, mở ra từng tài sản, dòng "Tổng".

Không đổi database. Mọi con số tính trong `domain`, là `Flow`, tự cập nhật khi giao dịch, giá trị, giá vốn hay trạng thái tài sản đổi (P5).

Thứ tự làm:
1. Hai phép tính trong `domain`, song song được.
2. Nút chuyển và dòng lưu ý.
3. Thẻ dòng tiền, rồi biểu đồ và danh sách từng tháng.
4. Thẻ giá vốn, rồi chạm tài sản mở S7.
5. Luồng nghiệm thu và kiểm trên máy.

## Hiện trạng repo (đã kiểm 2026-12-07 trên `main` d89925c)

**Domain**
- `CashFlowClassifier.of(tx, sourceInvests, targetInvests)` (T5) chỉ được gọi qua `TransactionRowLookup.row` (`internal`), cho ra `TransactionRow.cashFlow`.
- `ObserveTransactionsUseCase(query)` trả `Flow<TransactionHistory>`:
  - `months: List<TransactionMonth(month, deposits, withdrawals, rows)>`, tháng mới nhất trước.
  - `hasAny`.
  - Tính trên `@DefaultDispatcher`, đọc ngày hôm nay từ `Clock` + `ZoneId` ở mỗi lần phát.
  - `TransactionQuery(period = TransactionPeriod.ALL)` lấy mọi giao dịch, kể cả đã huỷ (`cashFlow = NONE`).
- `ObserveAssetsUseCase()` trả `AssetOverview`:
  - `trackedCount`.
  - `groups: List<AssetGroup(category, items, total, …)>`, chỉ tài sản `TRACKED`. Mỗi `AssetListItem` có `asset.costBasis` và `current.value`.
  - Tài sản trong nhóm theo giá trị giảm dần, rồi tên (Collator vi-VN).
- `SharePercent.of(part, whole)` = part × 100 ÷ whole, 1 chữ số, HALF_UP, `null` khi whole = 0. Đúng phép % của P4.

**Giao diện**
- `HistoryScreen.kt` 172 dòng:
  - Tiêu đề "Lịch sử" nằm trong màn; `HistoryScreenTest.kt:118` kiểm tiêu đề này.
  - Chưa có giao dịch thì `return` sớm sau `NoTransactions()`.
- `HistoryRoute.kt` 46 dòng. `HistoryViewModel` 125 dòng, chưa có `SavedStateHandle`; được tạo ở 1 chỗ trong test (`grep -rn "HistoryViewModel(" app/src` → `HistoryViewModelTest.kt:52`).
- `historyGraph` (`core/navigation/TransactionNavigation.kt:55`) chưa có lối sang S7. Các màn khác mở S7 bằng `navController.navigate(AssetRoutes.detail(id))`.
- Biểu đồ vẽ bằng `Canvas` có mẫu:
  - `GoalHistoryChart.kt` (95 dòng, `semantics { contentDescription }`).
  - `WealthHistoryChartModel` (toạ độ 0..1 tính từ `BigDecimal`, chỉ bước cuối thành `Float`).
- Có sẵn `categoryColor(categoryId)`, `AssetCategory.label()`, `MoneyText`, `rememberMoneyFormatter()`, `AhaTheme.extendedColors.gain` / `.loss`, `AssetFormat.percent`, dấu trừ `−` (`ChangeText.kt`).
- Nút chuyển kiểu `SingleChoiceSegmentedButtonRow` có mẫu ở `WealthHistoryCard.kt:177`.
- `strings.xml` 554 dòng.

**Test**
- Có sẵn:
  - `InMemoryTransactionRepository`, `testTransaction(...)`, `sampleFpt` / `sampleFund` / `sampleCash` (`domain/transaction/TransactionTestData.kt`).
  - `testToday = 2026-12-06`, `fixedAssetClock` (`AssetTestData.kt`).
  - `TransactionFlowSample` cho test luồng.
- Ngày mẫu của spec là 05/12/2026, cùng tháng với `testToday`, nên dùng `testToday`.
- Kover: `domain` + `data`, ≥ 90% dòng, ≥ 80% nhánh.

## Architecture Decisions

- **Dòng tiền dựng trên `ObserveTransactionsUseCase(TransactionQuery(period = ALL))`:** lấy `TransactionHistory.months` và `TransactionRow.cashFlow` có sẵn. Phân loại chỉ qua `CashFlowClassifier` (Boundaries), không viết lại phép join.
  - `CashFlowReport.of(months, period, today)` là hàm thuần: chọn các tháng của kỳ, tháng không có giao dịch ghi 0, và tính `dataSince` (P3) = tháng sớm nhất có dòng `cashFlow != NONE`.
  - Không lấy tháng đầu có số tiền khác 0, vì một lần bán `SELL` có "Rút tiền ra ngoài" có thể có số tiền 0.
- **Giá vốn dựng trên `ObserveAssetsUseCase()`:** lấy nhóm, tài sản `TRACKED` và giá trị hiện tại.
  - `CostValueReport.of(overview)` lọc tài sản có `costBasis`, gom lại theo nhóm, và xếp nhóm theo tổng giá trị **của các tài sản có giá vốn**, giảm dần (P4); bằng nhau thì theo `sortOrder`.
  - % dùng `SharePercent.of(lãi/lỗ, giá vốn)`.
- **Phần đang chọn ("Giao dịch" | "Báo cáo") ở `HistoryViewModel`, lưu bằng `SavedStateHandle`** (khoá `historySection`), mặc định "Giao dịch".
- **Báo cáo có ViewModel riêng** (`ReportsViewModel`, `presentation/history/report/`): giữ kỳ 6 / 12 tháng và gộp hai `Flow`. `HistoryViewModel` không phình thêm.
- **Tiêu đề và nút chuyển ra khỏi `HistoryScreen`:** file mới `HistoryTab.kt` gồm tiêu đề "Lịch sử", nút chuyển, rồi `HistoryScreen` (giao dịch) hoặc `ReportsSection`. Nút chuyển luôn hiện, kể cả khi chưa có giao dịch nào: tiêu chí "Cài mới → hai câu trạng thái trống" cần vào được "Báo cáo" lúc đó, và bảng giá vốn có thể có số dù chưa có giao dịch.
- **Biểu đồ:** `CashFlowChartModel` thuần (chiều cao cột 0..1 theo giá trị lớn nhất của kỳ), vẽ bằng `Canvas`, không thêm thư viện.
- **Mỗi file code dưới 200 dòng.**

## Dependencies

| Wave | Task | Blocked by | Parallel with |
|------|------|------------|---------------|
| 0 | T1 Dòng tiền theo tháng (domain) | - | T2, T3 |
| 0 | T2 Giá vốn và giá trị (domain) | - | T1, T3 |
| 0 | T3 Nút chuyển và dòng lưu ý | - | T1, T2 |
| 1 | T4 Thẻ dòng tiền | T1, T3 | - |
| 2 | T5 Biểu đồ cột | T4 | - |
| 2 | T6 Xem từng tháng | T4 | - (chung `CashFlowCard.kt` với T5) |
| 2 | T7 Thẻ giá vốn | T2, T4 | - (chung `ReportsViewModel.kt` với T4) |
| 3 | T8 Chạm tài sản → S7 | T7 | - |
| 4 | T9 Nghiệm thu và kiểm trên máy | all | - |

Critical path: T1 → T4 → T7 → T8 → T9

## Task List

### Phase 1: Domain

#### Task 1: Dòng tiền theo tháng

**Description:**
- `domain/report/ReportPeriod.kt`: `enum class ReportPeriod(val months: Int) { SIX_MONTHS(6), TWELVE_MONTHS(12) }` với `months(today): List<YearMonth>`, cũ nhất trước (P1).
- `domain/report/CashFlowReport.kt`:
  - `MonthlyCashFlow(month, deposits, withdrawals)` với `net`.
  - `CashFlowReport(period, months, dataSince: YearMonth?, hasAny)` với `deposits`, `withdrawals`, `net` của kỳ và `showsDataSince` (P3: `dataSince` sau tháng đầu của kỳ).
  - `CashFlowReport.of(history, period, today)` thuần (P2, P3). `hasAny` = từng có dòng `cashFlow != NONE`.
- `ObserveCashFlowReportUseCase(period): Flow<CashFlowReport>`: dựa trên `ObserveTransactionsUseCase(TransactionQuery(period = ALL))`; ngày hôm nay đọc ở mỗi lần phát; `flowOn(@DefaultDispatcher)`.

**Acceptance criteria:**
- [x] P1: kỳ qua năm (12/2026 lùi 11 tháng = 01/2026…12/2026; 6 tháng = 07/2026…12/2026).
- [x] P2 trên bộ mẫu của spec: chỉ tính nạp / rút theo T5, bỏ giao dịch đã huỷ, lãi, cổ tức, phí. Giao dịch ngày cuối tháng và ngày đầu tháng vào đúng tháng. Kỳ 6 tháng: nạp 59.013.500, rút 5.000.000, ròng 54.013.500.
- [x] P3: `dataSince = 10/2026`, có dòng khi kỳ bắt đầu trước 10/2026, không có dòng khi dữ liệu có từ tháng đầu kỳ. Chưa từng có nạp / rút: `hasAny = false`.
- [x] P5: huỷ giao dịch mua FPT trong repository → `Flow` phát lại, nạp của kỳ còn 50.000.000.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.report.*"`; cổng đầy đủ.

**Blocked by:** None.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/report/ReportPeriod.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/report/CashFlowReport.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/report/ObserveCashFlowReportUseCase.kt` (mới)
- `app/src/test/java/com/aha/wealth/domain/report/CashFlowReportTest.kt` (mới)
- `app/src/test/java/com/aha/wealth/domain/report/ObserveCashFlowReportUseCaseTest.kt` (mới)

**Estimated scope:** M.

**Ghi chú khi làm (2026-12-07):**
- `ReportPeriod.monthCount` (không đặt tên `months` để khỏi trùng hàm `months(today)`). `CashFlowReport.hasAny` suy từ `dataSince`, không lưu riêng.
- Bộ mẫu của spec ở `domain/report/ReportSampleTransactions.kt` (test), dùng lại cho các task sau.
- Cổng xanh: 1136 test, line 98,8%, branch 92,2%, lint 7.

#### Task 2: Giá vốn và giá trị hiện tại

**Description:**
- `domain/report/CostValueReport.kt`:
  - `CostValueLine(cost, value)` với `gain = value − cost` và `percent = SharePercent.of(gain, cost)`.
  - `CostValueAsset(assetId, name, line)` và `CostValueGroup(category, line, assets)`.
  - `CostValueReport(groups, total: CostValueLine?, withCost: Int, tracked: Int)`.
  - `CostValueReport.of(overview: AssetOverview)` thuần (P4).
- `ObserveCostValueReportUseCase(): Flow<CostValueReport>` = `ObserveAssetsUseCase()` rồi `map`, `flowOn(@DefaultDispatcher)`.

**Acceptance criteria:**
- [x] P4 trên bộ mẫu:
  - Cổ phiếu +5.000.000 / 6,3%; Quỹ mở +5.000.000 / 11,1%; Tổng +10.000.000 / 8,0%.
  - Tài khoản Vietcombank (không giá vốn) không vào bảng; `withCost = 2`, `tracked = 3`.
- [x] Biên:
  - Giá vốn 0 → không có %. Lỗ → % âm làm tròn HALF_UP.
  - Nhóm xếp theo tổng giá trị trong bảng; tài sản trong nhóm theo giá trị, bằng nhau theo tên.
  - Không tài sản nào có giá vốn → `groups` rỗng, `total = null`.
- [x] P5: ngừng theo dõi FPT → FPT ra khỏi bảng, tổng tính lại; đổi giá trị Quỹ mở B → lãi/lỗ đổi.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.report.*"`; cổng đầy đủ.

**Blocked by:** None.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/report/CostValueReport.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/report/ObserveCostValueReportUseCase.kt` (mới)
- `app/src/test/java/com/aha/wealth/domain/report/CostValueReportTest.kt` (mới)
- `app/src/test/java/com/aha/wealth/domain/report/ObserveCostValueReportUseCaseTest.kt` (mới)

**Estimated scope:** M.

**Ghi chú khi làm (2026-12-07):**
- `CostValueReport.of` lấy thứ tự tài sản trong nhóm từ `ObserveAssetsUseCase` (giá trị, rồi tên); nhóm xếp lại theo giá trị của riêng các tài sản có giá vốn, bằng nhau theo `sortOrder`.
- Cổng xanh: 1144 test, line 98,8%, branch 92,3%, lint 7.

### Checkpoint: Domain
- [x] Cổng xanh; độ phủ `domain` ≥ 90% dòng, ≥ 80% nhánh.

### Phase 2: Nút chuyển và thẻ dòng tiền

#### Task 3: Nút chuyển "Giao dịch" | "Báo cáo" và dòng lưu ý

**Description:**
- `HistoryViewModel` nhận `SavedStateHandle`, có `section: StateFlow<HistorySection>` (`TRANSACTIONS`, `REPORTS`) và `onSectionChange`. Sửa chỗ tạo duy nhất trong `HistoryViewModelTest.kt:52`.
- `HistoryTab.kt` (mới): tiêu đề "Lịch sử" (chuyển từ `HistoryScreen`), nút chuyển luôn hiện, rồi `HistoryScreen` hoặc `ReportsSection`.
- `ReportsSection.kt` (mới): lúc này chỉ có dòng lưu ý (biểu tượng `Icons.Outlined.Info`, `onSurfaceVariant`).
- `HistoryRoute` dựng `HistoryTab`.

**Acceptance criteria:**
- [x] Nút chuyển hiện cả khi chưa có giao dịch; mặc định "Giao dịch"; phần đang chọn giữ qua `SavedStateHandle` (test ViewModel tạo lại với cùng handle).
- [x] "Báo cáo" có dòng lưu ý: "Đây là số liệu quản lý để bạn tự theo dõi, không phải báo cáo hiệu suất đầu tư. Số liệu chỉ đúng khi bạn ghi đủ các lần nạp và rút."
- [x] Test H-S1 cũ vẫn xanh; tiêu đề "Lịch sử" kiểm ở `HistoryTab`.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.history.*"`; cổng đầy đủ.

**Blocked by:** None.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/history/HistoryViewModel.kt`
- `app/src/main/java/com/aha/wealth/presentation/history/HistoryScreen.kt`
- `app/src/main/java/com/aha/wealth/presentation/history/HistoryTab.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/history/HistoryRoute.kt`
- `app/src/main/java/com/aha/wealth/presentation/history/report/ReportsSection.kt` (mới)
- `app/src/main/res/values/strings.xml`
- Test: `HistoryViewModelTest.kt`, `HistoryScreenTest.kt`, `HistoryTabTest.kt` (mới)

**Estimated scope:** M.

**Ghi chú khi làm (2026-12-07):**
- `HistorySection` khai báo trong `HistoryTab.kt`. `HistoryTab` nhận hai slot (`transactions`, `reports`) nên test được không cần ViewModel.
- Nút chuyển không có mô tả nhóm cho trình đọc màn hình (spec không có câu chữ); hai nút có nhãn và trạng thái chọn riêng.
- Cổng xanh: 1149 test, line 98,8%, branch 92,3%, lint 7.

#### Task 4: Thẻ "Dòng tiền nạp và rút"

**Description:**
- `ReportsViewModel` (mới, `presentation/history/report/`): `period` (mặc định `SIX_MONTHS`), `onPeriodChange`, `uiState` gộp `ObserveCashFlowReportUseCase(period)`.
- `CashFlowCard.kt` (mới):
  - Tiêu đề "Dòng tiền nạp và rút" và nút chọn kỳ "6 tháng" | "12 tháng".
  - Dòng P3 "Có dữ liệu từ MM/yyyy, khi bắt đầu ghi giao dịch".
  - Ba số "Nạp vào +{x}" · "Rút ra −{y}" · "Ròng {±z}", qua `MoneyText`.
  - Chưa từng có nạp / rút: câu trạng thái trống của spec thay biểu đồ và ba số.
- `ReportsSection` thêm thẻ này dưới dòng lưu ý. Thẻ truyền `AhaRadius.card`.

**Acceptance criteria:**
- [x] ViewModel: đổi kỳ → số đổi; huỷ một giao dịch → số đổi (Turbine).
- [x] UI trên bộ mẫu: "Nạp vào +59.013.500 ₫", "Rút ra −5.000.000 ₫", "Ròng +54.013.500 ₫", "Có dữ liệu từ 10/2026, khi bắt đầu ghi giao dịch"; trạng thái chưa có nạp / rút.
- [x] Ẩn số tiền: "Nạp vào +•••••• ₫", `assertNoAmountShown()`.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.history.report.*"`; cổng đầy đủ.

**Blocked by:** T1, T3.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/history/report/ReportsViewModel.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/history/report/CashFlowCard.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/history/report/ReportsSection.kt`
- `app/src/main/res/values/strings.xml`
- Test: `ReportsViewModelTest.kt`, `CashFlowCardTest.kt` (mới)

**Estimated scope:** M.

**Ghi chú khi làm (2026-12-07):**
- Ba số xếp ba cột như bản mẫu: nhãn `bodySmall` ở trên, số `titleSmall` đậm ở dưới. Màu số nạp `primary`, rút `accentText` (theo tự điền 5 của spec, sửa 2026-12-08), ròng `onSurface`.
- Dấu theo `rememberSignedMoney()` (`SignedMoney.kt`): "+x", "−x", bằng 0 thì "0 ₫". Khi ẩn số tiền chỉ còn "•••••• ₫", **không dấu**, đúng tiêu chí "Nạp vào •••••• ₫" của spec (plan ghi nhầm "+•••••• ₫").
- Kỳ nằm trong `CashFlowReport.period`; nút chọn kỳ đổi khi báo cáo mới tới. `ReportsRoute` đặt trong `ReportsSection.kt`.
- Cổng xanh: 1159 test, line 98,8%, branch 92,3%, lint 7.

#### Task 5: Biểu đồ cột hai chiều

**Description:**
- `CashFlowChartModel` thuần: mỗi tháng một cột, phần nạp lên trên và phần rút xuống dưới trục, tỉ lệ 0..1 theo giá trị lớn nhất (nạp hoặc rút) của kỳ. Kỳ toàn 0 thì mọi cột bằng 0.
- `CashFlowChart.kt`:
  - `Canvas`; nạp màu `colorScheme.primary`, rút màu `AhaTheme.extendedColors.accentText` (sửa 2026-12-08).
  - Nhãn "MM" dưới trục, tháng 1 ghi "01/27".
  - Chú thích "Nạp vào (trên trục)" / "Rút ra (dưới trục)". Không bấm được.
  - Mô tả cho trình đọc màn hình: "Dòng tiền {6 / 12} tháng: nạp {x}, rút {y}, ròng {z}"; ẩn số tiền thì chỉ "Dòng tiền {6 / 12} tháng".

**Acceptance criteria:**
- [x] Model: chiều cao đúng tỉ lệ, kỳ toàn 0, nhãn tháng 1 có năm.
- [x] UI: mô tả trình đọc màn hình ở cả hai trạng thái ẩn / hiện số tiền; có chú thích.

**Verification:** test model + UI; cổng đầy đủ; xem trên máy ở T9.

**Blocked by:** T4.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/history/report/CashFlowChartModel.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/history/report/CashFlowChart.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/history/report/CashFlowCard.kt`
- `app/src/main/res/values/strings.xml`
- Test: `CashFlowChartModelTest.kt`, `CashFlowChartTest.kt` (mới)

**Estimated scope:** M.

**Ghi chú khi làm (2026-12-07):**
- Nửa trên của `Canvas` là nạp, nửa dưới là rút, trục ở giữa; cột bằng 0 không vẽ. Ô màu chú thích dùng `AhaSize.iconSm / 2`, bo `AhaRadius.xs`.
- Hàng nhãn tháng ẩn khỏi trình đọc màn hình (`clearAndSetSemantics`), như `aria-hidden` của bản mẫu: mô tả của biểu đồ đã đủ số.
- Mô tả: nạp và rút không dấu, ròng có dấu ("ròng +54.013.500 ₫").
- Cổng xanh: 1165 test, line 98,8%, branch 92,3%, lint 7.

#### Task 6: "Xem từng tháng"

**Description:**
- Nút chữ "Xem từng tháng" dưới biểu đồ, mở danh sách các tháng của kỳ, mới nhất trước:
  - "MM/yyyy · Nạp +{x} · Rút −{y} · Ròng {±z}".
  - Tháng không có nạp / rút: "MM/yyyy · Không có nạp / rút".
- Cách mở theo Open Question 1.

**Acceptance criteria:**
- [x] Bộ mẫu: "12/2026 · Không có nạp / rút", "11/2026 · Nạp +29.013.500 ₫ · Rút −5.000.000 ₫ · Ròng +24.013.500 ₫", "10/2026 · Nạp +30.000.000 ₫ · …".
- [x] Ẩn số tiền: danh sách không lộ số tiền.

**Verification:** test UI; cổng đầy đủ.

**Blocked by:** T4 (chung `CashFlowCard.kt` với T5, làm sau T5).

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/history/report/CashFlowMonthList.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/history/report/CashFlowCard.kt`
- `app/src/main/res/values/strings.xml`
- Test: `CashFlowMonthListTest.kt` (mới)

**Estimated scope:** S.

**Ghi chú khi làm (2026-12-07):**
- Theo Open Question 1 (đã duyệt): danh sách mở ngay dưới biểu đồ, nút `TextButton` đổi "Xem từng tháng" ↔ "Ẩn từng tháng"; trạng thái mở giữ bằng `rememberSaveable`.
- Tháng có nạp mà không có rút ghi "Rút 0 ₫" (cùng quy tắc dấu với ba số). Ẩn số tiền: "Nạp •••••• ₫ · Rút •••••• ₫ · Ròng •••••• ₫".
- Cổng xanh: 1167 test, line 98,8%, branch 92,3%, lint 7.

### Checkpoint: Dòng tiền
- [x] Cổng xanh; thẻ dòng tiền đủ ba số, biểu đồ, danh sách từng tháng, trạng thái trống.

### Phase 3: Giá vốn

#### Task 7: Thẻ "Giá vốn và giá trị hiện tại"

**Description:**
- `ReportsViewModel` gộp thêm `ObserveCostValueReportUseCase()`.
- `CostValueCard.kt` (mới):
  - Hai dòng phụ: "Chỉ gồm tài sản đang theo dõi có giá vốn. Lãi/lỗ là ước tính, theo mốc định giá gần nhất." và "{n} / {m} tài sản đang theo dõi có giá vốn".
  - Mỗi nhóm một dòng:
    - Chấm `categoryColor` và `label()`.
    - Dòng phụ "Vốn {giá vốn} · Giá trị {giá trị}".
    - Bên phải "{±x}" và "{±x,x}%", màu `gain` / `loss`; bằng 0 thì `onSurfaceVariant`.
  - Chạm dòng nhóm thì mở / thu các tài sản của nhóm (cùng bố cục, thụt vào). Trạng thái mở / thu giữ bằng `rememberSaveable`.
  - Dòng "Tổng" cuối thẻ, chữ đậm.
  - Không tài sản nào có giá vốn: câu trạng thái trống của spec.
- `ReportsSection` thêm thẻ này.

**Acceptance criteria:**
- [x] ViewModel: đổi giá trị tài sản → lãi/lỗ đổi.
- [x] UI trên bộ mẫu:
  - Cổ phiếu "+5.000.000 ₫" "+6,3%", Quỹ mở "+5.000.000 ₫" "+11,1%", Tổng "+10.000.000 ₫" "+8,0%".
  - Mở / thu nhóm; dòng lỗ dùng màu `loss` và dấu "−"; "2 / 3 tài sản đang theo dõi có giá vốn"; trạng thái trống.
- [x] Ẩn số tiền: "+6,3%" vẫn hiện, `assertNoAmountShown()`.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.history.report.*"`; cổng đầy đủ.

**Blocked by:** T2, T4.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/history/report/CostValueCard.kt` (mới; tách `CostValueRows.kt` nếu quá 200 dòng)
- `app/src/main/java/com/aha/wealth/presentation/history/report/ReportsViewModel.kt`
- `app/src/main/java/com/aha/wealth/presentation/history/report/ReportsSection.kt`
- `app/src/main/res/values/strings.xml`
- Test: `CostValueCardTest.kt` (mới), `ReportsViewModelTest.kt`

**Estimated scope:** M.

**Ghi chú khi làm (2026-12-07):**
- `CostValueRows.kt` giữ `CostValueRow` (dòng hai tầng) và `GainTone` (`gain` / `loss` / `onSurfaceVariant`), để `CostValueCard.kt` dưới 200 dòng. % luôn có dấu ("+6,3%", "−0,6%"); lãi/lỗ bằng 0 là "0 ₫" và "0,0%" không dấu (Open Question 2).
- Chưa tài sản nào có giá vốn thì chỉ có câu trạng thái trống, không có hai dòng phụ (lúc cài mới "0 / 0 tài sản…" không giúp gì).
- Nhóm đang mở giữ bằng `rememberSaveable` (danh sách id nhóm).
- Lint 8: thêm một `PluralsCandidate` cho "{n} / {m} tài sản đang theo dõi có giá vốn", cùng loại 4 cảnh báo đã có; tiếng Việt không chia số nhiều nên giữ `string`.
- Cổng xanh: 1175 test, line 98,8%, branch 92,3%.

#### Task 8: Chạm tài sản trong bảng mở S7

**Description:** `ReportsSection` → `HistoryTab` → `HistoryRoute` nhận `onOpenAsset`; `historyGraph` truyền `navController.navigate(AssetRoutes.detail(it))`, như `PlatformRoutes.kt:45`.

**Acceptance criteria:**
- [x] Test UI: chạm dòng FPT gọi `onOpenAsset("fpt")`.
- [x] Từ S7 bấm quay lại về đúng "Báo cáo" (phần đang chọn giữ nguyên); test luồng ở T9.

**Verification:** test UI; cổng đầy đủ.

**Blocked by:** T7.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/history/report/ReportsSection.kt`
- `app/src/main/java/com/aha/wealth/presentation/history/HistoryTab.kt`
- `app/src/main/java/com/aha/wealth/presentation/history/HistoryRoute.kt`
- `app/src/main/java/com/aha/wealth/core/navigation/TransactionNavigation.kt`

**Estimated scope:** S.

**Ghi chú khi làm:**
- `onOpenAsset` đi qua `CostValueCard` → `ReportsActions` → `ReportsRoute` → `HistoryRoute`; `HistoryTab` không đổi vì chỉ nhận slot. `historyGraph` truyền `navController.navigate(AssetRoutes.detail(it))`.
- Chỉ dòng tài sản (đã mở nhóm) bấm được để mở S7; dòng nhóm vẫn chỉ mở / đóng.
- Test `tappingAnAssetOpensIt` chạm "Quỹ mở B" (mở nhóm "Quỹ mở") và nhận `fund-b`; cùng đường mã với dòng FPT.
- Tiêu chí "quay lại về đúng Báo cáo" kiểm ở T9 (`anAssetOpenedFromTheTableReturnsToTheReports`).

### Checkpoint: Giá vốn
- [x] Cổng xanh; bảng giá vốn đúng bộ mẫu, chạm tài sản mở S7.

### Phase 4: Nghiệm thu

#### Task 9: Luồng nghiệm thu và kiểm trên máy

**Description:**
- `ReportsAcceptanceFlowTest` (Hilt + `MainActivity`), bộ mẫu dựng từ `TransactionFlowSample` cộng các giao dịch của spec, dời theo ngày hiện tại:
  1. Ghi một Nạp ở TX-S1 → "Báo cáo" hiện đúng tháng.
  2. Huỷ giao dịch mua FPT ở H-S1 → nạp của kỳ còn 50.000.000 ₫.
  3. Ngừng theo dõi FPT → FPT ra khỏi bảng, tổng tính lại.
  4. Chạm Quỹ mở B trong bảng → S7; quay lại vẫn ở "Báo cáo".
- Kiểm trên máy thật ở chế độ sáng và tối:
  - nút chuyển, dòng lưu ý;
  - thẻ dòng tiền (6 / 12 tháng, biểu đồ, từng tháng, trống);
  - thẻ giá vốn (mở / thu, lãi và lỗ, trống);
  - ẩn số tiền.
  - Bật `stay awake` khi test, tắt khi xong; sao lưu DB trước khi nhập mẫu, khôi phục sau.

**Acceptance criteria:**
- [x] Luồng trên xanh; database vẫn version 8; không thêm `Log.` nào trong `app/src/main`.
- [x] Mọi Success Criteria của spec đã có test hoặc đã kiểm trên máy (bảng đối chiếu dưới).
- [x] Trên máy: đúng màu theme ở hai chế độ.

**Verification:** cổng đầy đủ; kiểm tay trên máy.

**Blocked by:** T1–T8.

**Files likely touched:**
- `app/src/test/java/com/aha/wealth/presentation/history/report/ReportsAcceptanceFlowTest.kt` (mới)
- `app/src/test/java/com/aha/wealth/presentation/history/report/ReportsFlowSample.kt` (mới)
- `docs/plans/f-014-reports/plan.md`

**Estimated scope:** S.

**Ghi chú khi làm:**
- `ReportsFlowSample` chèn thẳng các giao dịch qua `TransactionRepository.record` với giá vốn hiện có, nên giá vốn giữ đúng 80.000.000 ₫ / 45.000.000 ₫ của spec; ngày dời theo hôm nay (nạp 2 tháng trước, chuyển / mua / rút tháng trước, cổ tức tháng này).
- `ReportsAcceptanceFlowTest` có 5 luồng: tổng của spec ("+59.013.500 ₫", "−5.000.000 ₫", "+54.013.500 ₫", "Có dữ liệu từ …", bảng "+6,3%", "+11,1%", "+10.000.000 ₫ · +8,0%"); ghi Nạp ở TX-S1 hiện dưới tháng này; huỷ mua FPT còn "+50.000.000 ₫"; ngừng theo dõi FPT còn "1 / 2" và Tổng bằng Quỹ mở; chạm Quỹ mở B mở S7, quay lại vẫn chọn "Báo cáo".
- Database vẫn version 8 (`AHA_DATABASE_VERSION`); `git diff main -- app/src/main` không thêm `Log.` nào.
- Cổng: 1181 test, line 98,8%, branch 92,3%, lint 8.
- Kiểm trên máy (2026-12-08, sáng và tối, bộ mẫu của spec cộng một tài sản vàng lỗ): nút chuyển, dòng lưu ý, hai trạng thái trống, "6 tháng" / "12 tháng", từng tháng, mở / thu nhóm, chạm FPT → S7 rồi quay lại vẫn ở "Báo cáo", lãi xanh / lỗ đỏ, ẩn số tiền đều đúng. Máy đã khôi phục APK và dữ liệu cũ, hash khớp; `stay_on_while_plugged_in` về 0.
- Sửa trên máy: ở "12 tháng", nhãn "01/26" xuống hai dòng; nhãn giờ không xuống dòng, căn giữa dưới cột (`wrapContentWidth(unbounded = true)`). Kiểm lại ở cỡ chữ 0,85 và 1,0. Chưa có test tự động vì nhãn bị `clearAndSetSemantics`.
- Cột nạp và cột rút cùng một màu, vì theme đặt `secondary` = `primary` (`aha-design-tokens.md`). Chủ sản phẩm chọn (2026-12-08): rút dùng `tertiary` (vàng đồng) cho cột và chấm chú thích, số "Rút ra" dùng `accentText` (token cấm vàng đồng làm chữ trên nền sáng). Spec sửa theo. Cột vàng đồng trên nền thẻ sáng đạt ~2,4:1, nền tối ~5,6:1; số liệu vẫn có ở chữ và mô tả cho trình đọc màn hình. Kiểm lại trên máy ở hai chế độ: cột rút vàng đồng, khác hẳn cột nạp; máy khôi phục lại, hash khớp.
- Đổi tiếp (2026-12-08): chủ sản phẩm chọn `accentText` cho cả cột rút và chấm chú thích, vì `tertiary` chỉ 2,4:1 trên thẻ sáng (dưới 3:1 của WCAG 1.4.11). `accentText` đạt 5,6:1 (sáng) và 6,8:1 (tối). Ở chế độ tối, cột rút và cột nạp sáng gần bằng nhau (1,01:1), phân biệt bằng sắc màu (vàng nâu / xanh xám) và vị trí trên / dưới trục.

### Checkpoint: Xong
- [x] Mọi Success Criteria của spec đã có test hoặc đã kiểm trên máy.
- [x] Người dùng duyệt trước khi mở PR. — Đã qua: PR đã được duyệt và merge (MVP release, 09/12/2026).

## Đối chiếu Success Criteria của spec

| Tiêu chí | Task |
|---|---|
| "6 tháng": nạp +59.013.500, rút −5.000.000, ròng +54.013.500; "Có dữ liệu từ 10/2026…" | T1, T4, T9 |
| "Xem từng tháng": 12/2026 không có, 11/2026, 10/2026 | T1, T6 |
| Huỷ mua FPT → nạp còn 50.000.000 ₫ | T1, T4, T9 |
| Bảng giá vốn: Cổ phiếu +6,3%, Quỹ mở +11,1%, Tổng +8,0% | T2, T7 |
| Ngừng theo dõi FPT → biến mất, tổng tính lại | T2, T9 |
| Cài mới → hai câu trạng thái trống | T3, T4, T7 |
| Ẩn số tiền → "Nạp vào •••••• ₫", "+6,3%" vẫn hiện | T4, T7 |
| Cổng xanh; `domain` ≥ 90% / 80% | mọi task |
| Database không đổi version; không log số tiền | T9 |
| Kiểm trên máy sáng / tối | T9 |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| `ObserveTransactionsUseCase(ALL)` dựng mọi dòng (tên, nền tảng) chỉ để lấy `cashFlow` | Thấp | Vài trăm giao dịch, chạy ngoài luồng giao diện. Nếu chậm thì tách phần phân loại ra một hàm dùng chung, không đổi kết quả. |
| Đưa tiêu đề ra `HistoryTab` làm vỡ test H-S1 | Thấp | Chỉ `HistoryScreenTest.kt:118` kiểm tiêu đề; chuyển assertion sang `HistoryTabTest`. |
| Biểu đồ khó kiểm bằng test | Trung bình | Toạ độ nằm trong `CashFlowChartModel` (test thuần); phần vẽ xem trên máy ở T9. |
| Nhãn tháng chồng nhau ở kỳ 12 tháng trên máy chữ to | Trung bình | Xem trên máy ở T9 (cỡ chữ 0,85 và mặc định); nếu chồng thì chỉ ghi nhãn tháng lẻ, hỏi trước khi đổi. |

## Open Questions

1. **"Xem từng tháng" mở ra thế nào?** Spec chỉ ghi "mở danh sách".
   - Đề xuất: mở ngay trong thẻ, dưới biểu đồ; nút đổi thành "Ẩn từng tháng" để thu lại. Thêm một chuỗi không có trong spec.
   - Cách khác: sheet dưới đáy, tiêu đề "Dòng tiền từng tháng".
2. **Lãi/lỗ bằng 0 hiện thế nào?**
   - Đề xuất: "0 ₫" và "0,0%" không dấu, màu `onSurfaceVariant` (spec chỉ nói màu).
3. **Câu "Có dữ liệu từ…":** bản mẫu ghi "T07/2026", spec ghi "MM/yyyy" (tiêu chí "Có dữ liệu từ 10/2026"). Plan theo spec. Dòng lưu ý cũng theo spec (bản mẫu có thêm chữ "chuẩn hóa").
