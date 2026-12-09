# Implementation Plan: F-010 — Biểu đồ lịch sử tổng tài sản

**Trạng thái:** Đã duyệt 2026-12-06, chọn theo đề xuất ở cả 3 Open Questions. Đã làm xong T1–T6; chờ người dùng duyệt trước khi mở PR.

Spec: [`docs/specs/f-010-wealth-history-chart/spec.md`](../../specs/f-010-wealth-history-chart/spec.md) (rev 1, đã duyệt 2026-12-06) · Spec liên quan: [`f-007`](../../specs/f-007-dashboard/spec.md) (S0, D1, D7), [`f-006`](../../specs/f-006-valuations/spec.md) (biểu đồ S7), [`f-009`](../../specs/f-009-hide-amounts/spec.md) (ẩn số tiền) · Plan trước: [`f-009`](../f-009-hide-amounts/plan.md)

## Overview

S0 có thêm thẻ "Biến động tổng tài sản", nằm giữa thẻ Tổng tài sản (cùng dải số liệu cũ của F-008) và thẻ Phân bổ.
- Mỗi tháng lịch là một điểm. Giá trị của điểm là tổng mốc định giá gần nhất của các tài sản đang được tính vào lúc đó (W1–W4).
- Ba kỳ: "6 tháng", "1 năm" (mặc định), "Tất cả".
- Dòng phụ cho biết thay đổi trong kỳ. Dưới biểu đồ có "Thấp nhất · Cao nhất".
- Có ít hơn 2 điểm thì hiện câu nhắc thay cho biểu đồ.

**Không đổi database.** Chỉ thêm một truy vấn đọc.

Thứ tự làm:
1. Phép tính thuần trong `domain`.
2. Truy vấn và use case.
3. Tách `LineChart` dùng chung (prefactor, làm song song được).
4. Thẻ trên S0.
5. Nối vào `DashboardViewModel`.
6. Luồng nghiệm thu.

## Hiện trạng repo (đã kiểm 2026-12-06 trên `upstream/main` 064e701)

**Dữ liệu**
- `AHA_DATABASE_VERSION = 6`. `valuation` có index `(asset_id, valuation_date)`. Mỗi tài sản được tạo cùng mốc đầu tiên (`insertAssetWithValuation`), nên tài sản nào cũng có ít nhất một mốc.
- `AssetDao` đã có `VALUES_ON_DAY`: mốc gần nhất ≤ một ngày, kèm `status` và `stopped_at`. D7 của F-007 dùng truy vấn này, qua `AssetRepository.observeValuesOn(day)`.
- `ObserveChangeBaselineUseCase` đã cài W3 và W4 cho **một** ngày. Hàm `countsOn` đổi `stopped_at` sang ngày theo `ZoneId`, rồi loại tài sản `STOPPED` có ngày ngừng ≤ ngày đang tính.
- Ngày mốc không thể ở tương lai: `ValuationRules` và `AssetValidation` báo `DateInFuture`. Vì vậy, tại hôm nay, tổng theo W3–W4 đúng bằng D1 (W5).
- `AssetDaoPerformanceTest` đã dựng bộ 100 tài sản × 120 mốc. `InMemoryAssetRepository` (test) cài `AssetRepository`.

**Domain**
- `ObserveDashboardUseCase` chạy trên `@DefaultDispatcher` (`core/common/DefaultDispatcher.kt`), là mẫu cho W9.
- "Hôm nay" được đọc lại ở mỗi lần phát, qua `Clock` và `ZoneId` (`ObserveAssetsUseCase`, mẫu của F-008).
- `SharePercent.of(part, whole)`: 1 chữ số thập phân, half-up, trả `null` khi mẫu bằng 0. Đúng W7.

**Giao diện**
- `DashboardScreen.kt` có **187 dòng**. `DashboardContent` xếp lần lượt `TotalCard`, `StaleSummaryBanner`, `AllocationCard`.
- `DashboardViewModel` giữ tab phân bổ trong `SavedStateHandle` (`allocationTab`), là mẫu cho kỳ đang chọn. `DashboardUiState.Content(dashboard, tab)`.
- Nút chọn tab của `AllocationCard` dùng `SingleChoiceSegmentedButtonRow`.
- `TotalCard.changeAmountText(change: TotalChange, money)` đã tạo đúng chuỗi "▲ +12.000.000 ₫ (+4,0%)". Khi `money = null` (đang ẩn) thì còn "▲ +4,0%", không có % thì còn "▲". Hàm chỉ có 1 chỗ gọi (`TotalCard.kt:95`), không test nào gọi trực tiếp (`grep -rn changeAmountText app/src`). Hàm chưa có nhánh "Không đổi": thay đổi bằng 0 sẽ ra "▼".
- Biểu đồ S7:
  - `ValuationChart.kt` (75 dòng) vẽ bằng `Canvas`: 3 đường lưới `outlineVariant`, đường `primary`, chấm có viền `surface` ở **mọi** điểm, ngày đầu và ngày cuối ở dưới.
  - `ValuationChartModel.kt` (76 dòng) tính điểm 0..1, `x` theo ngày.
  - Chỉ có 1 chỗ gọi `ValuationChart(` (`ValuationHistory.kt:52`). Test: `AssetDetailChartTest`, `ValuationChartModelTest`.
- Token: `AhaSize.chartHeight = 100dp`, ghi trong `aha-design-tokens.md` là "biểu đồ đường lịch sử định giá". Spec F-010 cần "khoảng 140 dp", nhưng chưa có token nào bằng 140dp. `AhaTypeShapeDimenTokenParityTest` so `Dimens.kt` với `docs/design/aha-design-tokens.json`.
- F-009: `MoneyText` và `rememberMoneyFormatter()` che theo `LocalAmountVisibility`. `assertNoAmountShown()` và `AmountsVisible { }` có sẵn cho test.

**Bản mẫu (`Main.dc.html`, thẻ "Biến động tài sản ròng")**
- Thứ tự từ trên xuống: tiêu đề → dòng phụ → biểu đồ → hàng `{start} {range} {end}` → nhóm nút kỳ ở dưới cùng (4 cột).
- Biểu đồ có thêm phần tô dưới đường (`fill primary`, độ mờ 0.08), spec không nhắc tới phần này. Xem Open Questions.

## Architecture Decisions

| Quyết định | Lý do |
|---|---|
| `AssetTimeline(assetId, status, stoppedAt: Long?, valuations: List<DatedValue>)`, với `DatedValue(date, value)` đã sắp theo `date, created_at`. Đặt ở `domain/asset`, cạnh `AssetValueOn`. `AssetRepository.observeValuationTimeline(): Flow<List<AssetTimeline>>` | Spec: "AssetRepository thêm observeValuationTimeline()". Mốc cùng ngày thì mốc `created_at` lớn hơn đứng sau, nên tìm nhị phân "mốc cuối có ngày ≤ t" là đúng A8 |
| **Một** truy vấn JOIN `asset` × `valuation` trả `(asset_id, status, stopped_at, valuation_date, value)` sắp theo `asset_id, valuation_date, created_at`. Repository gom nhóm theo `asset_id` | Một `Flow` của Room theo dõi cả hai bảng, nên ngừng / xoá tài sản hay sửa mốc chỉ phát một lần. Tài sản nào cũng có mốc, nên JOIN không làm mất tài sản |
| `domain/history`: `MonthlyPoint(month: YearMonth, value)`, `WealthHistory.monthly(assets, today, zone)` (W1–W4), `HistoryPeriod { SIX_MONTHS, ONE_YEAR, ALL }` với `slice(points)` (W6), `PeriodChange.of(points)` (W7) | Đúng Project Structure của spec. Đều là hàm thuần, test không cần coroutine |
| `ObserveWealthHistoryUseCase(): Flow<List<MonthlyPoint>>`: đọc `observeValuationTimeline()`, ở mỗi lần phát thì đọc lại "hôm nay" qua `Clock` + `ZoneId`, rồi `flowOn(@DefaultDispatcher)` | W9; cùng mẫu với F-007 và F-008 |
| Không sửa `ObserveChangeBaselineUseCase` dù hàm `countsOn` của nó trùng ý W4 | Thay đổi đúng chỗ. Test W4 của F-010 và test D7 của F-007 cùng giữ quy tắc |
| Kỳ và thay đổi trong kỳ tính ở `domain` (`HistoryPeriod.slice`, `PeriodChange`). Toạ độ 0..1 tính ở `presentation/dashboard/WealthHistoryChartModel`: `x` chia đều theo chỉ số tháng, `y` theo min–max của kỳ, bằng nhau thì ở giữa. Chỉ bước cuối mới đổi sang `Float` | W9: `BigDecimal` tới hết phép tính. Cùng cách với `ValuationChartModel` |
| Prefactor `LineChart(points: List<ChartPoint>, description, markEveryPoint: Boolean, height: Dp, modifier)` ở `core/designsystem`, chỉ gồm phần `Canvas` (lưới, đường, chấm). `ChartPoint(x, y)` thay cho `ValuationChartModel.Point`. `ValuationChart` giữ hàng ngày ở dưới và gọi `LineChart(markEveryPoint = true)`. S0 gọi với `false`, chỉ chấm điểm cuối | Spec: "đưa phần vẽ đường vào một `LineChart` trong `core/designsystem`". Nhãn dưới biểu đồ khác nhau (ngày / MM/yyyy) nên mỗi màn tự vẽ |
| Đổi `changeAmountText(change: TotalChange, money)` thành `changeAmountText(amount, percent, money)`, rồi chuyển sang `presentation/dashboard/ChangeText.kt`. Thẻ mới tự xử lý "Không đổi" trước khi gọi hàm | Dòng phụ dùng đúng định dạng D7, kể cả khi ẩn ("▲ +36,7%"). Hàm chỉ có 1 chỗ gọi, nên đổi chữ ký không ảnh hưởng chỗ khác |
| `DashboardUiState.Content` thêm `history: List<MonthlyPoint>` và `period: HistoryPeriod`. `DashboardViewModel` `combine` thêm `ObserveWealthHistoryUseCase` và `savedStateHandle.getStateFlow("historyPeriod", ONE_YEAR)`. `selectPeriod(period)` | Spec: kỳ lưu trong `SavedStateHandle`; mở lại app thì về "1 năm". Trạng thái S0 trống không có thẻ, vì `Empty` không mang `history` |
| Thẻ ở file mới `presentation/dashboard/WealthHistoryCard.kt`, truyền `AhaRadius.card`. "Thấp nhất / Cao nhất" dùng `MoneyText`. Mô tả biểu đồ có số tiền thì dùng `rememberMoneyFormatter()`; khi ẩn thì dùng chuỗi riêng, không có số | F-009 H7 và Boundaries của spec F-009. `MoneyFormattingArchitectureTest` giữ quy tắc |
| Nhãn kỳ: "6 tháng qua" / "12 tháng qua" theo **kỳ đang chọn**, kể cả khi có ít điểm hơn kỳ. "Tất cả" thì là "Từ MM/yyyy" (tháng của điểm đầu) | Success Criteria: kỳ "1 năm" mà chỉ có 4 điểm vẫn ghi "12 tháng qua" |

## Dependency Graph

```
T1 domain/history (W1–W4, W6, W7) ── T2 Truy vấn + ObserveWealthHistoryUseCase (W5, W9) ──┐
                                 └─────────────────────────────────┐                     │
T3 Prefactor LineChart + token      ──────────────── T4 WealthHistoryCard ── T5 Nối vào S0 ── T6 Luồng nghiệm thu
```

- T1 và T3 làm song song được, vì không sửa chung file.
- T2 và T4 cũng song song được sau T1 (T4 cần thêm T3).
- Lần build này vẫn làm tuần tự theo số task.

## Task List

### Phase 1: Phép tính và dữ liệu

#### Task 1: `domain/history`: điểm theo tháng, kỳ và thay đổi trong kỳ

**Description:**
- `DatedValue`, `AssetTimeline` (có `countedAt(t, zone)` và `valueAt(t)`). `valueAt` tìm nhị phân trên danh sách mốc đã sắp.
- `MonthlyPoint`, `WealthHistory.monthly(assets, today, zone)`.
- `HistoryPeriod` với `slice(points)`.
- `PeriodChange(amount, percent?)` với `of(points)`: dùng `SharePercent.of`, trả `null` khi có ít hơn 2 điểm.

**Acceptance criteria:**
- [x] W1–W3:
  - Không có mốc thì rỗng. Tháng đầu là tháng của mốc sớm nhất.
  - Tháng đã qua tính đến ngày cuối tháng; có ca tháng 2 năm nhuận và tháng 31 ngày. Tháng hiện tại tính đến hôm nay.
  - Lấy mốc gần nhất ≤ t; mốc sau t không tính. Hai mốc cùng ngày thì lấy mốc tạo sau.
- [x] W4:
  - Tài sản tạo giữa chừng chỉ được tính từ tháng có mốc đầu.
  - Tài sản ngừng ngày 15/11 vẫn được tính ở 10/2026, không được tính từ 11/2026.
  - Mốc ghi lùi trước ngày tạo tài sản vẫn được tính.
  - Bộ dữ liệu mẫu của spec cho đúng 215 / 295 / 284 / 294 triệu.
- [x] W6 và W7:
  - Kỳ cắt đúng 6 / 12 / mọi điểm; có ít điểm hơn kỳ thì trả hết các điểm đang có.
  - Thay đổi +79.000.000 ₫ (+36,7%). Điểm đầu bằng 0 thì không có %. Không đổi thì `amount = 0`.

**Verification:** `./gradlew testDebugUnitTest --tests 'com.aha.wealth.domain.history.*'`, sau đó chạy cổng đầy đủ.

**Blocked by:** None.

**Files likely touched:** `domain/asset/AssetTimeline.kt` (mới), `domain/history/MonthlyPoint.kt`, `WealthHistory.kt`, `HistoryPeriod.kt`, `PeriodChange.kt` (mới). Test: `WealthHistoryTest`, `HistoryPeriodTest`, `PeriodChangeTest` (mới), `domain/history/WealthHistorySample.kt` (mới, dữ liệu mẫu của spec).

**Estimated scope:** M (file mới nhỏ, hàm thuần).

**Kết quả (2026-12-06):** Xong. Cổng xanh: 754 test; độ phủ `domain` + `data` 98,9% dòng, 93,6% nhánh.
- `AssetTimeline` có `valueAt` (tìm nhị phân) và `countedAt`; `WealthHistory.monthly` chỉ lọc rồi cộng.
- Test thêm ca ngày ngừng theo múi giờ máy (20:00 UTC ngày 30/11 đã là 01/12 ở Hồ Chí Minh) và ca tài sản mở lại.

#### Task 2: Truy vấn dòng thời gian và `ObserveWealthHistoryUseCase`

**Description:**
- `AssetDao.observeValuationTimeline()`: JOIN `asset` × `valuation`, sắp theo `asset_id, valuation_date, created_at`.
- `RoomAssetRepository` gom các dòng thành `AssetTimeline`. `InMemoryAssetRepository` cài cùng hàm.
- `ObserveWealthHistoryUseCase` đọc "hôm nay" ở mỗi lần phát và chạy trên `@DefaultDispatcher`.

**Acceptance criteria:**
- [x] DAO / repository:
  - Trả đủ mốc của mọi tài sản, kể cả tài sản đã ngừng, đúng thứ tự.
  - Hai mốc cùng ngày được sắp theo `created_at`.
  - Xoá tài sản thì mất cả các mốc của nó.
- [x] Bộ 100 × 120 trong `AssetDaoPerformanceTest`: chạy được, và cho cùng kết quả với `WealthHistory.monthly` trên dữ liệu dựng thẳng.
- [x] Use case:
  - Thêm, sửa, xoá mốc, hay ngừng tài sản thì `Flow` phát danh sách mới.
  - W5: điểm cuối bằng `ObserveDashboardUseCase().total` trên cùng repository, ở bộ mẫu của spec và sau khi sửa mốc 20/11 (11/2026 thành 280 triệu).

**Verification:** cổng đầy đủ (`./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`). Độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.

**Blocked by:** T1.

**Files likely touched:** `data/asset/AssetDao.kt`, `data/asset/AssetTimelineRow.kt` (mới), `data/asset/RoomAssetRepository.kt`, `domain/asset/AssetRepository.kt`, `domain/history/ObserveWealthHistoryUseCase.kt` (mới). Test: `AssetDaoTest`, `AssetDaoPerformanceTest`, `RoomAssetRepositoryTest`, `domain/asset/InMemoryAssetRepository.kt`, `ObserveWealthHistoryUseCaseTest` (mới).

**Estimated scope:** M.

**Kết quả (2026-12-06):** Xong. Cổng xanh: 761 test; độ phủ 98,9% dòng, 93,8% nhánh; lint 7 cảnh báo có sẵn.
- `AssetTimelineRow` đặt cạnh `AssetValueOnRow` trong `AssetWithCurrentValuation.kt`, không tạo file riêng. Hàm gom nhóm `toTimelines()` ở `AssetEntityMapping.kt`.
- Bộ 100 × 120 cho cùng điểm với dữ liệu dựng thẳng, điểm cuối 5.061.970 (bằng tổng mốc hiện tại).
- `ObserveWealthHistoryUseCaseTest` kiểm W5 với `ObserveDashboardUseCase` trên cùng repository, cả sau khi sửa mốc 20/11.

#### Task 3: Prefactor: `LineChart` trong `core/designsystem`

**Description:**
- Chuyển phần `Canvas` của `ValuationChart` sang `core/designsystem/LineChart.kt`, kèm `ChartPoint`. Tham số `markEveryPoint` chọn giữa chấm mọi điểm và chỉ chấm điểm cuối; tham số `height` nhận chiều cao.
- `ValuationChart` gọi `LineChart(markEveryPoint = true, height = AhaSize.chartHeight)`. `ValuationChartModel` dùng `ChartPoint`.
- Thêm token `size.trendChartHeight = 140dp` (OQ1) ở `aha-design-tokens.md`, `.json` và `Dimens.kt`.

S7 không đổi hành vi.

**Acceptance criteria:**
- [x] `AssetDetailChartTest`, `ValuationChartModelTest` và các test S7 khác vẫn xanh, không đổi assertion nào, trừ chỗ đổi kiểu `Point` thành `ChartPoint`.
- [x] Test `LineChart`: có `contentDescription` đúng như được truyền vào, và cao đúng `height`.
- [x] Token mới: `AhaTypeShapeDimenTokenParityTest` xanh.

**Verification:** cổng đầy đủ.

**Blocked by:** None.

**Files likely touched:** `core/designsystem/LineChart.kt` (mới), `presentation/asset/detail/ValuationChart.kt`, `ValuationChartModel.kt`. Nếu thêm token: `core/designsystem/Dimens.kt`, `docs/design/aha-design-tokens.md`, `.json`. Test: `LineChartTest` (mới), `ValuationChartModelTest`.

**Estimated scope:** S (M nếu thêm token).

**Kết quả (2026-12-06):** Xong. Cổng xanh: 762 test. Không test S7 nào phải sửa (`ValuationChartModelTest` chỉ đọc `x`, `y`).
- Token `size.trendChartHeight = 140dp` đã thêm ở `aha-design-tokens.md`, `.json` và `Dimens.kt`; `AhaTypeShapeDimenTokenParityTest` đỏ trước khi thêm vào `Dimens.kt`.

### Checkpoint: Nền
- [x] Cổng xanh, chưa có thay đổi nào người dùng thấy. S7 vẫn như cũ.

### Phase 2: Thẻ trên S0

#### Task 4: `WealthHistoryCard`

**Description:**
- Thẻ nhận `points: List<MonthlyPoint>`, `period` và `onSelectPeriod`. Gồm:
  - tiêu đề "Biến động tổng tài sản";
  - dòng phụ "{nhãn kỳ} · {thay đổi}", màu `gain` / `loss` / `onSurfaceVariant`;
  - nút chọn kỳ (`SingleChoiceSegmentedButtonRow`, nhóm "Chọn kỳ");
  - `LineChart`;
  - tháng đầu và tháng cuối (MM/yyyy);
  - "Thấp nhất {min} · Cao nhất {max}" (`MoneyText`);
  - mô tả cho trình đọc màn hình, có dạng riêng khi ẩn.
- Có ít hơn 2 điểm thì chỉ còn tiêu đề và "Cần ít nhất 2 tháng dữ liệu để vẽ biểu đồ.".
- `WealthHistoryChartModel` tính toạ độ cho thẻ.
- Đổi `changeAmountText` sang chữ ký mới, chuyển vào `ChangeText.kt`.

Thứ tự trong thẻ (OQ2): tiêu đề → dòng phụ → biểu đồ → nhãn tháng → "Thấp nhất · Cao nhất" → nút kỳ. Không tô dưới đường (OQ3).

**Acceptance criteria:**
- [x] Bộ mẫu, kỳ "1 năm":
  - dòng phụ "12 tháng qua · ▲ +79.000.000 ₫ (+36,7%)", màu `gain`;
  - "Thấp nhất 215.000.000 ₫ · Cao nhất 295.000.000 ₫";
  - "09/2026" ở trái, "12/2026" ở phải.
- [x] Kỳ "Tất cả" có dòng phụ "Từ 09/2026 · ▲ …". Thay đổi âm ra "▼ −…" màu `loss`. Thay đổi bằng 0 ra "Không đổi" màu `onSurfaceVariant`. Ba nút kỳ, nút đang chọn ở trạng thái đã chọn.
- [x] Đang ẩn:
  - dòng phụ "12 tháng qua · ▲ +36,7%";
  - "Thấp nhất •••••• ₫ · Cao nhất •••••• ₫";
  - mô tả "Biểu đồ tổng tài sản 12 tháng qua";
  - `assertNoAmountShown()` xanh.
  
  Đang hiện: mô tả "Biểu đồ tổng tài sản 12 tháng qua, từ 215.000.000 ₫ đến 294.000.000 ₫".
- [x] Có 1 điểm: có câu "Cần ít nhất 2 tháng dữ liệu để vẽ biểu đồ.", không có nút kỳ, không có biểu đồ. Test `WealthHistoryChartModel`: các giá trị bằng nhau thì `y = 0.5`; `x` chia đều.

**Verification:** cổng đầy đủ.

**Blocked by:** T1, T3.

**Files likely touched:** `presentation/dashboard/WealthHistoryCard.kt`, `WealthHistoryChartModel.kt`, `ChangeText.kt` (mới), `presentation/dashboard/TotalCard.kt`, `res/values/strings.xml`. Test: `WealthHistoryCardTest`, `WealthHistoryChartModelTest` (mới).

**Estimated scope:** M.

**Kết quả (2026-12-06):** Xong. Cổng xanh: 772 test; lint không thêm cảnh báo. `WealthHistoryCard.kt` 198 dòng.
- `changeAmountText` chuyển sang `ChangeText.kt` với chữ ký `(amount, percent, money)`; `TotalCard` gọi theo chữ ký mới, test D7 không đổi.
- Dòng "Thấp nhất · Cao nhất" là một `Text` dùng `rememberMoneyFormatter()` (theo spec F-009: "Thấp nhất / Cao nhất" dùng formatter này), không phải hai `MoneyText`, để xuống dòng như một câu. Khi ẩn hiện "Thấp nhất •••••• ₫ · Cao nhất •••••• ₫" đúng tiêu chí của spec.
- Nhãn tháng dưới biểu đồ dùng `labelSmall` ("Nhãn trục biểu đồ" trong token).

#### Task 5: Nối thẻ vào S0 và giữ kỳ trong `SavedStateHandle`

**Description:**
- `DashboardViewModel` `combine` thêm lịch sử và kỳ, và có `selectPeriod`.
- `DashboardUiState.Content` có thêm `history` và `period`.
- `DashboardContent` đặt `WealthHistoryCard` sau `StaleSummaryBanner`, trước `AllocationCard`.
- `DashboardScreen.kt` đang 187 dòng. Nếu vượt 200 thì tách `DashboardContent` ra `DashboardContent.kt`.

**Acceptance criteria:**
- [x] ViewModel:
  - Mặc định là `ONE_YEAR`. `selectPeriod(ALL)` đổi `period` trong state.
  - Dựng ViewModel mới với cùng `SavedStateHandle` thì vẫn giữ `ALL`.
  - Thêm mốc thì `history` phát điểm cuối mới.
- [x] S0:
  - Thẻ nằm giữa thẻ Tổng tài sản và thẻ Phân bổ.
  - S0 trống (`Empty`) không có thẻ.
  - Test S0 cũ (`DashboardScreenTest`, `DashboardHideAmountsTest`, `DashboardViewModelTest`) vẫn xanh.
- [x] Mỗi file dưới 200 dòng.

**Verification:** cổng đầy đủ.

**Blocked by:** T2, T4.

**Files likely touched:** `presentation/dashboard/DashboardViewModel.kt`, `DashboardScreen.kt`, có thể thêm `DashboardContent.kt` (mới). Test: `DashboardViewModelTest`, `DashboardScreenTest`.

**Estimated scope:** M.

**Kết quả (2026-12-06):** Xong. Cổng xanh: 776 test; lint 7 cảnh báo có sẵn. `DashboardScreen.kt` 193 dòng, không phải tách.
- `DashboardViewModel` có thêm `ObserveWealthHistoryUseCase`; các test luồng chạy `MainActivity` vẫn xanh, không phải sửa.
- Đã thử bỏ dòng ghi `SavedStateHandle` trong `selectPeriod`: test kỳ đỏ, rồi trả lại.

### Checkpoint: Thẻ trên S0
- [x] Cổng xanh. Người dùng xem thẻ trên S0 (hiện / ẩn, đủ / thiếu dữ liệu) trước khi sang T6.

### Phase 3: Nghiệm thu

#### Task 6: Luồng nghiệm thu và kiểm trên máy

**Description:**
- Test Hilt trên `MainActivity`, dữ liệu mẫu của spec (đồng hồ giả 05/12/2026):
  1. S0 có thẻ và dòng phụ đúng; điểm cuối bằng "Tổng tài sản" ở thẻ trên.
  2. Chọn "Tất cả" thì dòng phụ thành "Từ 09/2026 · …".
  3. Mở S7 của sổ tiết kiệm, sửa mốc 20/11 thành 200.000.000, quay lại S0: "Cao nhất" và dòng phụ đổi theo.
- Cài mới và thêm một tài sản hôm nay thì có câu nhắc.
- Kiểm trên máy thật ở chế độ sáng và tối, đo thời gian mở S0 với bộ 100 × 120.

**Acceptance criteria:**
- [x] Luồng trên xanh.
- [x] Database vẫn version 6; không log số tiền (`grep -rn "Log\." app/src/main` không thêm chỗ nào).
- [x] Trên máy: thẻ đúng màu theme ở hai chế độ; TalkBack đọc đúng mô tả biểu đồ, kể cả khi ẩn; S0 mở ≤ 2 s với 100 × 120. Không đạt 2 s thì hỏi trước khi thêm cache (Ask first).

**Verification:** cổng đầy đủ; kiểm tay trên máy (bật `stay awake` khi test, tắt khi xong).

**Blocked by:** T5.

**Files likely touched:** `app/src/test/.../presentation/dashboard/WealthHistoryFlowTest.kt` (mới), `docs/plans/f-010-wealth-history-chart/plan.md`.

**Estimated scope:** S.

**Kết quả (2026-12-06):** Xong. Cổng xanh: 780 test; độ phủ 98,9% dòng, 93,8% nhánh; lint 7 cảnh báo có sẵn.
- `WealthHistoryFlowTest`: 4 test.
  - Không thay `Clock` qua Hilt (phải khai lại cả `CoreModule`). Thay vào đó, dữ liệu mẫu của spec được dời theo tháng hiện tại nên vẫn ra 215 / 295 / 284 / 294 triệu.
  - Sửa mốc tháng trước từ 204 xuống 200 triệu thì dòng phụ thành "▲ +75.000.000 ₫ (+34,9%)" và điểm cuối 290 triệu bằng "Tổng tài sản". "Cao nhất" vẫn 295 triệu vì tháng cao nhất (10/2026) không đổi. Bước 3 của phần mô tả nói "Cao nhất đổi theo" là sai so với số của spec.
  - Đã thử cho use case chỉ phát một lần: test sửa mốc đỏ, rồi trả lại.
- `AHA_DATABASE_VERSION` vẫn 6, không đổi schema; `app/src/main` không có `Log.`.
- Trên máy 324651792483: đã sao lưu DB, nhập mẫu của spec, kiểm xong thì khôi phục, hash cả 3 tệp khớp.
  - Chế độ sáng và tối: thẻ đúng màu theme.
  - Cây trợ năng: mô tả biểu đồ đúng cả khi hiện và khi ẩn.
  - Bộ 100 × 120 (12.005 mốc): mở lạnh 3 lần, ảnh chụp ở mốc 2 s đều đã có thẻ đầy đủ.
- Kiểm trên máy thấy dòng "Thấp nhất •••••• ₫ · Cao nhất •••••• ₫" khi ẩn là chữ thường, nên TalkBack đọc các dấu chấm (trái F-009 H3).
  - Đã sửa: khi ẩn, dòng có mô tả "Thấp nhất Số tiền đã ẩn · Cao nhất Số tiền đã ẩn"; `WealthHistoryCardTest` đỏ trước, xanh sau.
  - Ngoài phạm vi F-010: các số tiền đã che nằm trong chữ thường ở những màn khác của F-009 (ví dụ "{số lượng} × •••••• ₫" ở S7) cũng bị đọc như vậy. Sẽ ghi lại để xử lý riêng.

### Checkpoint: Xong
- [x] Mọi Success Criteria của spec đã có test hoặc đã kiểm trên máy. — Đã qua: mọi task của bảng đối chiếu dưới đã tích (MVP release, 09/12/2026).
- [x] Người dùng duyệt trước khi mở PR. — Đã qua: PR đã được duyệt và merge (MVP release, 09/12/2026).

## Đối chiếu Success Criteria của spec

| Tiêu chí | Task |
|---|---|
| Thẻ, kỳ "1 năm", dòng phụ "12 tháng qua · ▲ +79.000.000 ₫ (+36,7%)" | T1 (số), T4 (chữ, màu), T6 |
| "Thấp nhất · Cao nhất", nhãn 09/2026 và 12/2026 | T4 |
| Điểm cuối bằng "Tổng tài sản" (W5) | T2, T6 |
| "Tất cả" → "Từ 09/2026 · …" | T4, T5, T6 |
| Ít hơn 2 điểm → câu nhắc, không có nút kỳ | T4, T6 |
| Sửa mốc 20/11 → 11/2026 thành 280 triệu | T2, T6 |
| Đang ẩn số tiền | T4 |
| Biểu đồ S7 vẫn đúng sau khi tách `LineChart` | T3 |
| Cổng xanh, độ phủ | Mọi task |
| Database không đổi version, không log số tiền | T6 |
| Kiểm trên máy sáng / tối | T6 |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Hai `Flow` (dashboard và lịch sử) phát lệch nhau một nhịp, nên ngay sau khi sửa, điểm cuối và D1 có thể khác nhau trong chốc lát | Thấp | W5 kiểm ở trạng thái ổn định. Test luồng chờ bằng `waitUntil`. Không gộp hai use case |
| Không có thay đổi DB nào kích hoạt phát lại, nên khi sang ngày hoặc sang tháng mới mà S0 đang mở, điểm cuối vẫn là ngày cũ | Thấp | Giống cách F-008 đọc "hôm nay" ở mỗi lần phát. Mở lại S0 thì ViewModel mới đọc lại |
| JOIN 12.000 dòng mỗi lần có thay đổi làm S0 chậm | Trung bình | Index `(asset_id, valuation_date)` đã có. T2 đo trong test JVM, T6 đo trên máy. Không đạt thì hỏi trước khi thêm cache |
| `DashboardScreen.kt` vượt 200 dòng | Thấp | T5 tách `DashboardContent.kt` nếu cần |
| Đổi `ValuationChartModel.Point` làm vỡ test S7 | Thấp | T3 chỉ đổi tên kiểu, giữ mọi assertion |

## Open Questions

**Đã chốt 2026-12-06 (chủ sản phẩm chọn theo đề xuất ở cả 3 câu):**

1. **Chiều cao biểu đồ.** Spec ghi "khoảng 140 dp", nhưng `CLAUDE.md` cấm dùng số pixel ngoài token, và token hiện có chỉ là `size.chartHeight = 100dp` (của S7).
   - **Đề xuất:** thêm token `size.trendChartHeight = 140dp` vào `aha-design-tokens.md`, `.json` và `Dimens.kt` (T3).
   - Cách khác: dùng luôn 100dp và sửa spec.
2. **Thứ tự các phần trong thẻ.** Spec liệt kê: tiêu đề, dòng phụ, nút kỳ, biểu đồ, nhãn tháng, "Thấp nhất · Cao nhất". Bản mẫu thì đặt nhóm nút kỳ **dưới cùng**, sau biểu đồ và nhãn.
   - **Đề xuất:** theo bản mẫu: tiêu đề → dòng phụ → biểu đồ → nhãn tháng → "Thấp nhất · Cao nhất" → nút kỳ.
3. **Phần tô dưới đường.** Bản mẫu tô nhạt dưới đường (`primary`, độ mờ 0.08), còn spec chỉ nêu đường, lưới và chấm cuối.
   - **Đề xuất:** không tô, theo spec, để `LineChart` dùng chung giữ đơn giản và S7 không đổi.
