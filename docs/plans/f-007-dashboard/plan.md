# Implementation Plan: F-007 — Dashboard (Tổng quan)

**Trạng thái:** Đã duyệt 2026-12-06 (chủ sản phẩm duyệt cùng ba điểm mới của spec rev 2). Đang làm theo `/nxv:build auto`.

Spec: [`docs/specs/f-007-dashboard/spec.md`](../../specs/f-007-dashboard/spec.md) (rev 2) · Brief: [`docs/requirements/aha-wealth/brief.md`](../../requirements/aha-wealth/brief.md) (rev 2) · Plan trước: [`f-004`](../f-004-custom-asset-groups/plan.md)

## Overview

Thay màn "Sắp có" của tab Tổng quan bằng S0, gồm:
- thẻ Tổng tài sản, có dòng thay đổi D7 và ngày cập nhật;
- thẻ Phân bổ tài sản với hai tab Nhóm / Nền tảng;
- nút nổi và trạng thái trống.

Thêm S8 "Tài sản theo nhóm". Không đổi database (vẫn version 4). Thứ tự làm:
1. Domain trước.
2. Sau đó mỗi task là một đường đi người dùng thấy được.
3. Test query plan làm sớm: nếu không đạt thì phải hỏi để thêm index.

## Hiện trạng repo (đã kiểm 2026-12-06 trên `upstream/main` 1c475be)

**Điều hướng và tab**
- Tab Tổng quan đang là `ComingSoonScreen` (`AhaNavHost.kt:33`). `AhaNavHost.kt` dài 156 dòng; thêm S0 và S8 thì gần chạm mức 200 dòng, nên tách phần route tài sản ra một hàm mở rộng `NavGraphBuilder` nếu vượt.
- `AhaNavigationTest` có 3 chỗ kiểm "Sắp có" (dòng 51, 78, 85). Chỗ ở dòng 51 thuộc tab Tổng quan và phải đổi.
- `AssetsTabScreen` giữ mục đang chọn (`AssetsSection`) bằng `rememberSaveable` ở dòng 54. Có 2 chỗ gọi: `AhaNavHost` và một test.
- `navigateToTopLevel` là hàm private trong `AhaApp.kt:49`, dùng `saveState` / `restoreState`.
- Route `asset/category/{categoryId}` không đụng route nào đang có. `AssetRoutes`: `asset/{id}`, `asset/{id}/edit`, `asset/new/{cat}`. `CategoryRoutes`: `category/...`.

**Domain**
- `ObserveAssetsUseCase` đã có:
  - `AssetOverview.groups`: gom theo `AssetCategory` (gồm cả nhóm tự tạo), xếp theo tổng giảm dần, bằng nhau theo `sortOrder`, có `SharePercent`. Đây là D3.
  - `AssetOverview.tracked`: dùng cho D2.
- D4: danh sách nhóm của một nền tảng đang được tính trong hàm private `RoomPlatformUsageReader.holdingsOf(assets, categories)` ở tầng `data`. `PlatformHoldings(totalValue, assetCount, categories)` nằm trong `domain/platform/PlatformUsageReader.kt`.
- Chưa có qualifier dispatcher. `CoreModule` mới có `Clock`, `IdGenerator`, `ZoneId`.
- `QuickUpdateRepository` chỉ có `save` và `get`; `QuickUpdateDao` chưa có truy vấn `Flow` nào.
- `AssetRepository` chưa có truy vấn "giá trị tại ngày `t`". `Asset.stoppedAt: Long?` có sẵn cho W4.

**Data**
- Truy vấn giá trị hiện tại là `private const val WITH_CURRENT_VALUATION` trong `AssetDao.kt`. Index có sẵn: `valuation(asset_id, valuation_date)`. Chưa có test nào chạy `EXPLAIN QUERY PLAN`.

**Giao diện**
- `AssetRow` (`AssetGroupCard.kt:72`) và `PlatformRow` (`PlatformRow.kt:32`) là `internal`, dùng lại được.
- `categoryColor(categoryId)` trả `chart.other` cho nhóm tự tạo.
- Định dạng: `AssetFormat.percent`, `AssetFormat.date`.
- Màu tăng / giảm: `AhaTheme.extendedColors.gain` / `.loss`.
- Dòng thay đổi của F-005 (`QuickUpdateChange.kt`) dùng dạng "· +x%". D7 và F-010 dùng dạng "(+x%)", nên D7 tự định dạng, không dùng lại hàm của F-005.

**Test**
- Fakes có sẵn: `InMemoryAssetRepository`, `InMemoryPlatformRepository`, `InMemoryAssetCategoryRepository`, `InMemoryQuickUpdateRepository`, `MainDispatcherRule`.

## Architecture Decisions

| Quyết định | Lý do |
|---|---|
| `ObserveDashboardUseCase` ghép `ObserveAssetsUseCase()` (cho D1–D3) với `PlatformRepository.observeAll()`. D4 tính từ danh sách tài sản đang theo dõi | Số trên S0 trùng với S4 vì dùng chung một nguồn |
| Prefactor: `PlatformHoldings.of(assets, categories)` vào domain. `RoomPlatformUsageReader` và D4 cùng gọi hàm này | S1 và tab Nền tảng không thể lệch nhau. Có test sẵn che |
| D6: thêm qualifier `@DefaultDispatcher` và provider `Dispatchers.Default` trong `core/common`. Use case gọi `flowOn(dispatcher)` | Đúng spec. F-010 dùng lại qualifier này (W9) |
| D7 tách thành `ObserveTotalChangeUseCase`, nhận D1 từ dashboard. Nó dựa trên hai truy vấn đọc mới: `QuickUpdateRepository.observeLatest()` và `AssetRepository.observeValuesOn(day)` (dùng `flatMapLatest` theo ngày `b`). Quy tắc W4 (đã ngừng trước `b`) áp ở domain | DAO chỉ chọn mốc gần nhất ≤ `t`, cùng kiểu A8; quy tắc tính nằm trong domain. F-010 dùng lại `observeValuesOn` cho từng điểm |
| S8 chọn nhóm trong `ObserveAssetsUseCase().groups` theo `categoryId`, ngay trong ViewModel | Không có quy tắc mới |
| Mục đang chọn của tab Tài sản đưa lên `AhaNavHost` (`rememberSaveable`) và truyền xuống qua `section` / `onSectionChange`. `navigateToTopLevel` chuyển sang `core/navigation` | Không phải thêm tham số vào route của tab cấp cao nhất, việc này dễ vướng `restoreState` |
| Tab Nhóm / Nền tảng lưu trong `SavedStateHandle` của `DashboardViewModel` | Điểm tự điền 4 |
| `PlatformRow` thêm `showChevron: Boolean = false` | S1 không đổi |
| Thanh chia phần: `Row` với `weight(fraction)` và `widthIn(min = AhaSpace.xs)`, khe `AhaSize.chartSegmentGap`, `clearAndSetSemantics {}` | Không thêm thư viện. Chỉ ở đây `BigDecimal` mới đổi sang `Float` |
| Test query plan đọc hằng SQL của DAO (`private const` → `internal const`) | Test kiểm đúng câu SQL app chạy |

## Dependency Graph

```
T1 Prefactor PlatformHoldings.of ── T2 Domain dashboard + @DefaultDispatcher ── T4 S0 thẻ tổng, trống, nút nổi
T3 Test hiệu năng + query plan (truy vấn hiện tại)                                │
T5 Đọc lượt cập nhật nhanh gần nhất ─┐                                            │
T6 Đọc giá trị tại ngày t (+ plan) ──┴── T7 D7 domain + dòng thay đổi trên S0 ────┤
T8 S8 Tài sản theo nhóm ──────────────────────────────────── T9 Thẻ Phân bổ, tab Nhóm → S8
                                                              └─ T10 Tab Nền tảng → S3
T4 ── T11 Chạm tổng → tab Tài sản, mục "Tài sản"
T7, T9, T10, T11 ── T12 Luồng nghiệm thu và kiểm trên máy
```

Có thể chạy song song: T1, T3, T5, T6, T8 (không sửa chung file). Trong lần build này vẫn làm tuần tự theo số task.

## Task List

### Phase 1: Nền

#### Task 1: Prefactor — `PlatformHoldings.of` vào domain

**Description:** Chuyển thân của `RoomPlatformUsageReader.holdingsOf` thành `PlatformHoldings.of(assets: List<AssetWithValue>, categories: Map<String, AssetCategory>)` (companion trong `domain/platform`). `RoomPlatformUsageReader` gọi hàm này. Hành vi không đổi.

**Acceptance criteria:**
- [x] Unit test `PlatformHoldings.of` kiểm ba trường hợp:
  - hai nhóm khác giá trị;
  - hai nhóm bằng giá trị thì xếp theo `sortOrder` (Cổ phiếu trước ETF);
  - nhóm không có trong map thì là `AssetCategory.unknown`; danh sách rỗng cho tổng 0, 0 tài sản.
- [x] `RoomPlatformUsageReaderTest`, `PlatformListScreenTest` xanh mà không phải sửa.

**Verification:** cổng đầy đủ (`spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`).

**Blocked by:** None.

**Files likely touched:** `domain/platform/PlatformUsageReader.kt`, `data/asset/RoomPlatformUsageReader.kt`, `test/.../domain/platform/PlatformHoldingsTest.kt` (mới).

**Estimated scope:** S

**Kết quả (2026-12-06):** `PlatformHoldings.of(assets, categories)` nằm trong `domain/platform`, `RoomPlatformUsageReader` gọi nó. 3 test mới; cổng xanh, 584 test, độ phủ dòng 99,0 %, nhánh 93,8 %, lint 6 cảnh báo như trước.

#### Task 2: Domain dashboard (D1–D6) và `@DefaultDispatcher`

**Description:** Thêm các phần sau, theo D1–D6 (chưa có D7):
- `Dashboard`: `total`, `lastValuationDate: LocalDate?`, `byCategory: List<AssetGroup>`, `byPlatform: List<PlatformListItem>` (Task 10 bỏ `PlatformShare` để dùng lại dòng S1), `isEmpty`, `hasStoppedOnly`.
- `PlatformShare`: `platform`, `holdings`, `sharePercent`.
- `ObserveDashboardUseCase`.
- Qualifier `@DefaultDispatcher` và provider trong `CoreModule`.

**Acceptance criteria:**
- [x] Với dữ liệu mẫu của spec:
  - tổng 315.000.000, ngày 05/12/2026;
  - nhóm theo thứ tự Tiền gửi, Cổ phiếu, Vàng, ETF, với 63,5 / 27,0 / 4,8 / 4,8;
  - nền tảng theo thứ tự Vietcombank, TCBS (100.000.000, 31,7, nhóm `[stock, etf]`), Két nhà.
- [x] Tài sản `STOPPED` không được tính. Ngừng theo dõi FPT thì ngày còn 03/12/2026 và TCBS chỉ còn `[etf]`. Một nhóm tự tạo có tài sản thì có trong `byCategory`.
- [x] Không có tài sản nào thì `isEmpty` và ngày `null`. Chỉ có tài sản đã ngừng thì `hasStoppedOnly`. Hai nền tảng bằng giá trị thì xếp theo tên.

**Verification:** cổng đầy đủ.

**Blocked by:** Task 1

**Files likely touched:** `core/common/DefaultDispatcher.kt` (mới), `core/common/CoreModule.kt`, `domain/dashboard/Dashboard.kt` (mới), `domain/dashboard/ObserveDashboardUseCase.kt` (mới), `test/.../domain/dashboard/ObserveDashboardUseCaseTest.kt` (mới).

**Estimated scope:** M

**Kết quả (2026-12-06):** `Dashboard`, `PlatformShare`, `ObserveDashboardUseCase` (ghép `ObserveAssetsUseCase` với danh sách nền tảng, `flowOn(@DefaultDispatcher)`), qualifier `@DefaultDispatcher` và provider `Dispatchers.Default`. Dữ liệu mẫu của spec nằm trong `DashboardSample` (test) để các task sau dùng lại. 7 test mới; cổng xanh, 591 test, độ phủ dòng 99,1 %, nhánh 94,1 %, lint 6 cảnh báo như trước.

#### Task 3: Test hiệu năng DAO (100 tài sản × 120 mốc) và query plan của truy vấn giá trị hiện tại

**Description:** Thêm test DAO trên Room in-memory, với bộ dữ liệu 20 nền tảng, 100 tài sản, mỗi tài sản 120 mốc hằng tháng (có mốc trùng ngày khác `created_at`):
- Kiểm giá trị hiện tại của từng tài sản và D1, so với số tính tay.
- Chạy `EXPLAIN QUERY PLAN` trên `WITH_CURRENT_VALUATION` (qua `useReaderConnection` / `usePrepared`). Kiểm rằng `valuation` được tìm qua `index_valuation_asset_id_valuation_date` và không có `SCAN valuation`.

**Acceptance criteria:**
- [x] Giá trị hiện tại của cả 100 tài sản và tổng đều đúng.
- [x] Query plan dùng index.
- [x] Nếu query plan **không** đạt: dừng, báo kết quả và hỏi trước khi thêm index (Ask first). Không tự đổi schema. — Không xảy ra: query plan đã đạt (MVP release, 09/12/2026).

**Verification:** cổng đầy đủ.

**Blocked by:** None.

**Files likely touched:** `data/asset/AssetDao.kt` (`private const` → `internal const`), `test/.../data/asset/AssetDaoPerformanceTest.kt` (mới).

**Estimated scope:** S

**Kết quả (2026-12-06):** `AssetDaoPerformanceTest` dựng 20 nền tảng × 100 tài sản × 120 mốc (mỗi tài sản thứ mười có hai mốc cùng ngày cuối). Giá trị hiện tại của cả 100 tài sản và tổng 5.061.970 đúng. Query plan đạt: `SCAN a`, `SEARCH v USING INDEX sqlite_autoindex_valuation_1 (id=?)`, `SEARCH valuation USING INDEX index_valuation_asset_id_valuation_date (asset_id=?)`, `USE TEMP B-TREE FOR LAST TERM OF ORDER BY`. Không cần thêm index. Cổng xanh, 593 test, độ phủ dòng 99,1 %, nhánh 94,1 %.

#### Task 4: S0 — thẻ Tổng tài sản, trạng thái trống, nút nổi

**Description:**
- `DashboardViewModel` với `UiState` gồm `Loading`, `Empty(stoppedOnly)` và `Content(dashboard, tab)`.
- `DashboardScreen`:
  - Thanh trên chỉ có "aha." (dấu chấm màu `accentText`).
  - Thẻ "Tổng tài sản": số tiền `AmountHero` và dòng "Cập nhật dd/MM/yyyy". Chạm thẻ chưa làm gì; Task 11 nối tiếp.
  - Trạng thái trống: hai câu chữ và nút "Thêm tài sản đầu tiên".
  - Nút nổi "Thêm tài sản". Cả hai nút mở S5.
  - Khi đang tải thì không hiện gì.
- Cắm S0 vào `OVERVIEW`.

**Acceptance criteria:**
- [x] ViewModel: không phát `Empty` trước dữ liệu đầu tiên. Đi từ `Loading` sang `Content` / `Empty` đúng.
- [x] UI:
  - Trống: "Chưa có tài sản nào" / "Thêm tài sản đầu tiên để thấy tổng tài sản của bạn.", không có nút nổi.
  - Chỉ còn tài sản đã ngừng: "Chưa có tài sản đang theo dõi".
  - Có dữ liệu: "Tổng tài sản", số tiền, "Cập nhật 05/12/2026", không có chữ "Tài sản ròng".
- [x] Luồng Hilt: S0 trống → "Thêm tài sản đầu tiên" → S5 → lưu → S7 → quay lại về S0 có tổng mới. Trong `AhaNavigationTest`, chỗ kiểm tab Tổng quan (dòng 51) được sửa.

**Verification:** cổng đầy đủ.

**Blocked by:** Task 2

**Files likely touched:** `presentation/dashboard/DashboardViewModel.kt`, `DashboardScreen.kt`, `DashboardEmpty.kt` (mới); `res/values/strings.xml`; `core/navigation/AhaNavHost.kt`. Test: `DashboardViewModelTest`, `DashboardScreenTest`, `DashboardFlowTest` (mới); `AhaNavigationTest`.

**Estimated scope:** M

**Kết quả (2026-12-06):** `DashboardViewModel` (`Loading` / `Empty(stoppedOnly)` / `Content`), `DashboardScreen` với chữ "aha." (dấu chấm `accentText`), `TotalCard` (`AmountHero`, "Cập nhật dd/MM/yyyy"), `DashboardEmpty` và nút nổi. Tab Tổng quan mở S0 thay "Sắp có"; `AhaNavigationTest` kiểm S0 trống thay chữ "Sắp có". Lưu ý cho test: `MoneyFormatter` dùng NBSP trước "₫", nên test ghi ` ₫`. Cổng xanh, 602 test, độ phủ dòng 99,1 %, nhánh 94,1 %.

### Checkpoint: Nền (sau Task 1–4)
- [x] Cổng xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.
- [x] Query plan đạt, hoặc người dùng đã quyết về index.

### Phase 2: Dòng thay đổi D7

#### Task 5: Đọc lượt cập nhật nhanh gần nhất

**Description:**
- `QuickUpdateDao.observeLatest()`: `ORDER BY valuation_date DESC, saved_at DESC LIMIT 1`.
- `QuickUpdateRepository.observeLatest(): Flow<QuickUpdate?>`, cài ở `RoomQuickUpdateRepository` và ở fake `InMemoryQuickUpdateRepository`.

**Acceptance criteria:**
- [x] Repository test: chưa có lượt nào thì `null`. Lượt có ngày lớn hơn thắng; cùng ngày thì `saved_at` lớn hơn thắng. Lưu thêm một lượt thì `Flow` phát lại.

**Verification:** cổng đầy đủ.

**Blocked by:** None.

**Files likely touched:** `data/quickupdate/QuickUpdateDao.kt`, `RoomQuickUpdateRepository.kt`, `domain/quickupdate/QuickUpdateRepository.kt`, test `RoomQuickUpdateRepositoryTest.kt`, `InMemoryQuickUpdateRepository.kt`.

**Estimated scope:** S

**Kết quả (2026-12-06):** `QuickUpdateDao.observeLatest()` (`ORDER BY valuation_date DESC, saved_at DESC LIMIT 1`), `QuickUpdateRepository.observeLatest()` ở bản Room và bản giả (bản giả giờ giữ các lượt trong `MutableStateFlow`). Test repository: chưa có lượt thì `null`, ngày lớn hơn thắng, cùng ngày thì `saved_at` lớn hơn thắng, lưu lượt mới thì phát lại. Trong lúc chạy cổng, `EditAssetFlowTest` chập chờn (gõ trước khi form nạp xong tên); đã sửa cho test chờ ô tên có dữ liệu, commit riêng. Cổng xanh, 603 test, độ phủ dòng 99,1 %, nhánh 94,2 %.

#### Task 6: Đọc giá trị tại ngày `t`, kèm query plan

**Description:**
- Truy vấn `AssetDao.observeValuesOn(epochDay)`: với mỗi tài sản, mốc có `valuation_date` lớn nhất ≤ `t`, bằng nhau thì `created_at` lớn hơn. Trả về `asset_id`, `status`, `stopped_at` và `value`; tài sản không có mốc ≤ `t` thì không có dòng.
- `AssetRepository.observeValuesOn(day: LocalDate): Flow<List<AssetValueOn>>`, cài ở `RoomAssetRepository` và ở fake.
- Thêm `EXPLAIN QUERY PLAN` của truy vấn này vào test hiệu năng.

**Acceptance criteria:**
- [x] DAO / repository test:
  - mốc sau `t` bị bỏ qua, mốc đúng ngày `t` được lấy;
  - hai mốc cùng ngày thì lấy mốc có `created_at` lớn hơn;
  - tài sản chỉ có mốc sau `t` thì không có dòng;
  - `status` và `stopped_at` đúng;
  - thêm một mốc thì `Flow` phát lại.
- [x] Query plan dùng `index_valuation_asset_id_valuation_date`. Nếu không đạt thì dừng và hỏi.

**Verification:** cổng đầy đủ.

**Blocked by:** Task 3 (dùng chung bộ dữ liệu hiệu năng)

**Files likely touched:** `data/asset/AssetDao.kt`, `RoomAssetRepository.kt`, `domain/asset/AssetRepository.kt` (+ `AssetValueOn`), test `RoomAssetRepositoryTest.kt`, `AssetDaoPerformanceTest.kt`, `InMemoryAssetRepository.kt`.

**Estimated scope:** M

**Kết quả (2026-12-06):** truy vấn `VALUES_ON_DAY` / `AssetDao.observeValuesOn(epochDay)` (mốc gần nhất ≤ `t`, bằng nhau theo `created_at`, kèm `status`, `stopped_at`), `AssetRepository.observeValuesOn(day)` trả `AssetValueOn` ở bản Room và bản giả. Query plan trên bộ 100 × 120 dùng `index_valuation_asset_id_valuation_date`, không quét bảng. Cổng xanh, 606 test, độ phủ dòng 99,1 %, nhánh 94,2 %.

#### Task 7: D7 — `ObserveTotalChangeUseCase` và dòng thay đổi trên S0

**Description:**
- `TotalChange(amount, percent: BigDecimal?, quickUpdateDate: LocalDate)`.
- `ObserveTotalChangeUseCase`: lượt `Q` gần nhất, ngày `b = Q.valuationDate − 1`, tổng `B` theo W3 / W4 từ `observeValuesOn(b)`, rồi thay đổi = D1 − `B`. Chạy `flowOn(@DefaultDispatcher)`.
- `Dashboard` có thêm `change: TotalChange?`.
- S0 hiện dòng thay đổi dưới số tổng, theo spec:
  - tăng: "▲ +… ₫ (+x,x%)" màu `gain`; giảm: "▼ −… ₫ (−x,x%)" màu `loss`; bằng 0: "Không đổi";
  - theo sau là "so với trước lần cập nhật nhanh dd/MM/yyyy";
  - số tiền đi qua `MoneyText`.

**Acceptance criteria:**
- [x] Unit test, trên dữ liệu mẫu của spec:
  - có thay đổi +5.000.000 và 1,6;
  - chưa có lượt nào thì `null`;
  - ngừng theo dõi FPT ngày 06/12 thì −80.000.000 và −25,8;
  - tài sản ngừng ngày ≤ `b` thì không có trong `B`;
  - tài sản chưa có mốc ≤ `b` thì không có trong `B`;
  - `B` = 0 thì không có `%`; không có tài sản nào ở `b` thì `null`;
  - thay đổi bằng 0.
- [x] UI: hiện đủ bốn dạng (tăng, giảm, không đổi, không có dòng) với đúng chữ. Không có chữ "lãi" hay "trong 30 ngày".
- [x] Luồng Hilt: có tài sản → tab Tài sản → Cập nhật nhanh → sửa một khoản → lưu → về S0 thấy dòng thay đổi của lượt đó.

**Verification:** cổng đầy đủ.

**Blocked by:** Task 4, Task 5, Task 6

**Files likely touched:** `domain/dashboard/ObserveTotalChangeUseCase.kt` (mới), `Dashboard.kt`, `ObserveDashboardUseCase.kt`, `presentation/dashboard/TotalCard.kt` (mới, tách từ `DashboardScreen`), `strings.xml`. Test: use case, `DashboardScreenTest`, `DashboardFlowTest`.

**Estimated scope:** M

**Kết quả (2026-12-06):** D7 tách làm hai phần:
- `ObserveChangeBaselineUseCase` cho tổng so sánh `B` tại ngày `b`, theo W3 / W4, với ngày ngừng tính theo `ZoneId` của máy.
- `TotalChange.between(total, baseline)` lấy D1 trừ đi `B`.

`ObserveDashboardUseCase` ghép thêm phần này vào `Dashboard.change`. Plan ghi tên `ObserveTotalChangeUseCase`; khi làm, tên đổi thành `ObserveChangeBaselineUseCase` vì use case này chỉ cho mốc so sánh.

`TotalCard` hiện dòng thay đổi bằng một `Text` duy nhất, tô màu `gain` / `loss` cho phần số. Số tiền định dạng bằng `MoneyFormatter`, giống dòng thay đổi của F-005, không qua `MoneyText`; F-009 phải che cả hai chỗ này.

Test: 9 test domain, 5 test UI và 1 test luồng (cập nhật nhanh từ tab Tài sản rồi về Tổng quan thấy "▲ +10.000.000 ₫ (+5,0%) …"). Cổng xanh, 621 test, độ phủ dòng 99,1 %, nhánh 94,1 %.

### Checkpoint: Dòng thay đổi (sau Task 5–7)
- [x] Cổng xanh, độ phủ đạt; query plan của cả hai truy vấn đạt.

### Phase 3: Phân bổ và điều hướng

#### Task 8: S8 — Tài sản theo nhóm

**Description:**
- Route `AssetRoutes.CATEGORY = "asset/category/{categoryId}"` và `category(id)`.
- `CategoryAssetsViewModel` chọn nhóm trong `ObserveAssetsUseCase().groups`.
- `CategoryAssetsScreen`:
  - Thanh trên là tên nhóm.
  - Đầu trang: tổng (`AmountLarge`) và dòng "{N} tài sản · {x,x}% tổng tài sản".
  - Danh sách dùng `AssetRow`; chạm một dòng thì mở S7.
  - Nhóm không còn tài sản: hiện "Nhóm này không còn tài sản đang theo dõi.", 0 ₫, không có %.
- Tên của nhóm tự tạo lấy từ `AssetCategory`; nhóm mặc định lấy từ `categoryLabelRes`.

**Acceptance criteria:**
- [x] ViewModel: nhóm có tài sản thì hiện nội dung; nhóm mất tài sản cuối cùng thì sang trạng thái "không còn tài sản".
- [x] UI: S8 "Tiền gửi" hiện 200.000.000 ₫, "1 tài sản · 63,5% tổng tài sản" và "Sổ tiết kiệm 12 tháng". Không có mục "Đã ngừng theo dõi", không có nút nổi. Nhóm tự tạo hiện đúng tên.
- [x] Luồng Hilt: route S8 → chạm tài sản → S7 → quay lại về S8 (che bởi test luồng của Task 9).

**Verification:** cổng đầy đủ.

**Blocked by:** None.

**Files likely touched:** `core/navigation/AssetRoutes.kt`, `AhaNavHost.kt`, `presentation/asset/category/CategoryAssetsViewModel.kt`, `CategoryAssetsScreen.kt` (mới), `strings.xml`. Test: ViewModel, Screen, flow.

**Estimated scope:** M

**Kết quả (2026-12-06):**
- Route `AssetRoutes.CATEGORY`.
- `CategoryAssetsViewModel`: lấy nhóm trong `ObserveAssetsUseCase().groups`. Tên nhóm lấy từ `AssetCategoryRepository`, để nhóm không còn tài sản vẫn có tiêu đề.
- `CategoryAssetsScreen`: tổng `AmountLarge`, dòng "{N} tài sản · {x,x}% tổng tài sản", các dòng `AssetRow`. Khi nhóm hết tài sản thì hiện "Nhóm này không còn tài sản đang theo dõi.", 0 ₫, không có %.
- Test luồng Hilt "S8 → S7 → quay lại" dời sang Task 9: chỉ đi vào S8 được từ dòng nhóm ở S0, mà test Hilt không điều hướng thẳng tới route.

Kết quả kiểm tra: 3 test ViewModel và 3 test UI. Cổng xanh, 627 test, độ phủ dòng 99,1 %, nhánh 94,1 %.

#### Task 9: Thẻ Phân bổ tài sản, tab Nhóm → S8

**Description:** Thêm `AllocationCard` gồm:
- tiêu đề, nút chuyển hai tab "Nhóm" | "Nền tảng" (lưu trong `SavedStateHandle`);
- `AllocationBar`;
- dòng nhóm: chấm màu `categoryColor`, tên, "{N} tài sản", tổng, "{x,x}%" và mũi tên. Chạm một dòng thì mở S8.

**Acceptance criteria:**
- [x] UI:
  - 4 dòng theo đúng thứ tự, kèm % như spec;
  - có thanh chia phần, và thanh này không có node nào trong cây semantics;
  - phần 1% vẫn rộng ít nhất `AhaSpace.xs`.
- [x] Luồng Hilt: S0 → "Tiền gửi" → S8 → quay lại, tab vẫn là Nhóm.

**Verification:** cổng đầy đủ.

**Blocked by:** Task 4, Task 8

**Files likely touched:** `presentation/dashboard/AllocationCard.kt`, `AllocationBar.kt` (mới), `DashboardScreen.kt`, `DashboardViewModel.kt`, `AhaNavHost.kt`, `strings.xml`. Test: Screen, ViewModel, flow.

**Estimated scope:** M

**Kết quả (2026-12-06):**
- `AllocationCard` gồm:
  - tiêu đề "Phân bổ tài sản" (heading);
  - nút chuyển hai tab "Nhóm" | "Nền tảng", tab lưu trong `SavedStateHandle` của `DashboardViewModel`;
  - `AllocationBar`;
  - dòng nhóm: chấm màu, tên, "{N} tài sản", tổng, "%" và mũi tên.
- Thanh chia phần dùng `segmentWidths`, có unit test: phần nhỏ giữ tối thiểu `AhaSpace.xs`, các phần lớn nhường lại theo tỉ lệ. Thanh có `clearAndSetSemantics {}` nên không có node con, và có tag `allocation_bar` để test tìm.
- Thanh cao `AhaSpace.md`, vì bộ token chưa có token chiều cao riêng cho thanh này.
- Tab Nền tảng làm tiếp ở Task 10.
- Test luồng: S0 → "Tiền gửi" → S8 → tài sản → S7 → quay lại S8 → quay lại S0, tab vẫn là Nhóm. Test này cũng che tiêu chí luồng của Task 8.

Cổng xanh, 634 test.

#### Task 10: Tab Nền tảng → S3

**Description:** Tab Nền tảng dùng `PlatformRow(showChevron = true)`, không có thanh chia phần. Chạm một dòng thì mở S3.

**Acceptance criteria:**
- [x] UI:
  - Vietcombank "1 tài sản · Tiền gửi" 63,5%;
  - TCBS 100.000.000 ₫ "2 tài sản · Cổ phiếu, ETF" 31,7%;
  - Két nhà 4,8%;
  - không có thanh chia phần; đúng hai tab.
- [x] S1 không đổi: `PlatformListScreenTest` xanh.
- [x] Luồng Hilt: S0 → tab Nền tảng → "TCBS" → S3 → quay lại, tab vẫn là Nền tảng.

**Verification:** cổng đầy đủ.

**Blocked by:** Task 9

**Files likely touched:** `presentation/platform/list/PlatformRow.kt`, `presentation/dashboard/AllocationCard.kt`, `AhaNavHost.kt`. Test: Screen, flow.

**Estimated scope:** S

**Kết quả (2026-12-06):**
- Tab Nền tảng dùng lại `PlatformRow` của S1 với tham số mới `showChevron = true`, không có thanh chia phần. Chạm một dòng thì mở S3 (`PlatformRoutes.detail`).
- `Dashboard.byPlatform` giờ là `List<PlatformListItem>`, kiểu S1 đang dùng; `PlatformShare` bị bỏ vì trùng với kiểu này.
- S1 không đổi: `PlatformListScreenTest` vẫn xanh vì `showChevron` mặc định là `false`.
- Test luồng: S0 → tab Nền tảng → "TCBS" → S3 → quay lại, tab vẫn là Nền tảng.

Cổng xanh, 636 test, độ phủ dòng 99,1 %, nhánh 94,1 %, lint 6 cảnh báo như trước.

#### Task 11: Chạm tổng tài sản → tab Tài sản, mục "Tài sản"

**Description:**
- Đưa `AssetsSection` lên `AhaNavHost` qua `section` / `onSectionChange`.
- Chuyển `navigateToTopLevel` sang `core/navigation/TopLevelNavigation.kt`.
- Chạm thẻ tổng thì đặt `ASSETS` rồi chuyển tab.

**Acceptance criteria:**
- [x] Luồng Hilt: tab Tài sản → "Nền tảng" → tab Tổng quan → chạm thẻ tổng → tab Tài sản ở mục "Tài sản".
- [x] Bấm tab Tài sản ở thanh dưới vẫn giữ mục đã chọn trước đó.
- [x] Các test luồng hiện có xanh.

**Verification:** cổng đầy đủ.

**Blocked by:** Task 4

**Files likely touched:** `presentation/assets/AssetsTabScreen.kt`, `AhaNavHost.kt`, `presentation/AhaApp.kt`, `core/navigation/TopLevelNavigation.kt` (mới). Test: `DashboardFlowTest`, test của `AssetsTabScreen`.

**Estimated scope:** M

**Kết quả (2026-12-06):**
- Mục đang chọn của tab Tài sản (`AssetsSection`) nay nằm ở `AhaNavHost` (`rememberSaveable`). `AssetsTabScreen` nhận `section` / `onSectionChange`.
- `navigateToTopLevel` chuyển sang `core/navigation/TopLevelNavigation.kt`, dùng chung cho thanh dưới và thẻ tổng.
- Cả thẻ "Tổng tài sản" là một nút (`Surface(onClick)`, đọc thành một node). Chạm thẻ thì đặt mục `ASSETS` rồi chuyển tab như thanh dưới.
- Hai test màn hình đếm dòng nhóm/nền tảng theo "có click và chứa 'tài sản'" nay loại thẻ tổng ra (`!hasText("Tổng tài sản")`).
- Test luồng mới:
  - Tab Tài sản → "Nền tảng" → Tổng quan → chạm thẻ tổng → tab Tài sản, mục "Tài sản".
  - Thanh dưới vẫn giữ mục "Nền tảng" đã chọn trước đó.

Cổng xanh, 639 test, độ phủ dòng 99,1 %, nhánh 94,1 %, lint 6 cảnh báo như trước.

### Checkpoint: Phân bổ và điều hướng (sau Task 8–11)
- [x] Cổng xanh, độ phủ đạt (sau Task 11: 639 test, dòng 99,1 %, nhánh 94,1 %).

### Phase 4: Nghiệm thu

#### Task 12: Luồng nghiệm thu theo dữ liệu mẫu và kiểm trên máy

**Description:**
- Thêm các tiêu chí "Cập nhật theo dữ liệu" vào `DashboardFlowTest`:
  - ngừng theo dõi FPT;
  - ngừng theo dõi Vàng nhẫn khi đang ở S8 "Vàng";
  - thêm tài sản từ nút nổi.
- Đối chiếu từng mục Success Criteria với test, rồi đánh dấu vào spec.
- Kiểm trên máy.

**Acceptance criteria:**
- [x] Ngừng theo dõi FPT thì S0 hiện:
  - 230.000.000 ₫;
  - "▼ −80.000.000 ₫ (−25,8%) …";
  - "Cập nhật 03/12/2026";
  - không còn dòng Cổ phiếu;
  - TCBS còn 15.000.000 ₫ "1 tài sản · ETF".
- [x] S8 "Vàng" → S7 → ngừng theo dõi → quay lại: "Nhóm này không còn tài sản đang theo dõi.", 0 ₫.
- [x] Mọi mục Success Criteria được đánh dấu kèm test che nó, trừ mục kiểm trên máy.

**Verification:** cổng đầy đủ, rồi kiểm trên máy:
- Bật `stayon usb` trước khi kiểm. Sao lưu APK và DB trước; sau đó khôi phục và so hash.
- Kiểm ở chế độ sáng, chế độ tối và cỡ chữ hệ thống lớn nhất.
- Xong thì trả lại chế độ tối và tắt `stayon`.
- Trên máy, DB đang ở version 2. Bản mới sẽ migrate lên 4, nên khôi phục bằng APK cũ (`install -r -d`) cùng file tar của DB.

**Blocked by:** Task 7, Task 9, Task 10, Task 11

**Files likely touched:** `DashboardFlowTest.kt`, `docs/specs/f-007-dashboard/spec.md`, `docs/plans/f-007-dashboard/plan.md`.

**Estimated scope:** S

**Kết quả (2026-12-06):**
- Ba test luồng mới trong `DashboardFlowTest`, dựng đúng dữ liệu mẫu của spec vào Room (cả lượt cập nhật nhanh 05/12/2026):
  - ngừng theo dõi FPT qua S8 "Cổ phiếu" → S7 → S0;
  - ngừng theo dõi Vàng nhẫn khi đang ở S8 "Vàng";
  - thêm tài sản từ nút nổi.
- Đối chiếu Success Criteria → test:
  - Thẻ tổng (số, ngày, không có "Tài sản ròng"…): `DashboardScreenTest.theTotalCardShows…`, `ObserveDashboardUseCaseTest.theSampleAddsUp…`; dòng +5.000.000 ₫ (+1,6%): `TotalChangeTest.theSampleRose…`, `DashboardScreenTest.aRise…`.
  - Chưa có lượt cập nhật nhanh: `TotalChangeTest.noQuickUpdateYetHasNoChange`, `DashboardScreenTest.noQuickUpdateYetHasNoChangeLine`.
  - Cập nhật nhanh xong → S0: `DashboardFlowTest.aQuickUpdateFromTheAssetsTab…`.
  - Chạm thẻ → mục "Tài sản": `DashboardFlowTest.theTotalOpensTheAssetsSection…`.
  - Tab Nhóm, hai tab, thanh: `DashboardScreenTest.theGroupTab…`, `theBarIsDecorationOnly…`, `AllocationBarTest`. Màu từng phần lấy từ `categoryColor` của nhóm; trên máy thấy hai nhóm hai màu khác nhau.
  - Tab Nền tảng: `DashboardScreenTest.thePlatformTab…`; chạm → S3: `DashboardFlowTest.aPlatformRowOpensItsDetail…`.
  - Tiền gửi → S8 → S7: `CategoryAssetsScreenTest.aGroupShows…` (63,5%), `DashboardFlowTest.aGroupRowOpensItsAssets…`.
  - Ba tiêu chí "Cập nhật theo dữ liệu": ba test luồng mới ở trên.
  - Hai trạng thái trống: `DashboardScreenTest.noAssetAsks…`, `onlyStoppedAssets…`, `DashboardFlowTest.theAppOpensOnTheEmptyOverview…`.
  - DAO 100 × 120 và query plan: `AssetDaoPerformanceTest`.
  - Không log, không `INTERNET`, DB version 4: không có lệnh log trong code mới; manifest, schema và migration không đổi so với `upstream/main`.
- Kiểm trên máy (Android 15): sáng, tối, cỡ chữ 2.0.
  - Cỡ chữ 2.0 làm lộ một lỗi: ở tab Nền tảng, tên nền tảng bị bẻ từng chữ vì cột số tiền chiếm gần hết chiều ngang.
  - Đã sửa trong commit riêng: `ShareListItem` (core/designsystem). Từ cỡ chữ 1.5 trở lên, số tiền và % xuống dưới dòng phụ, chỉ còn mũi tên ở cuối. Có test `ShareListItemTest`.
  - S1 dùng chung dòng này nên cũng đổi theo ở cỡ chữ lớn; ở cỡ chữ thường không đổi.
  - Dữ liệu thử thêm trên máy đã xoá bằng cách khôi phục bản sao lưu: hash của DB và APK khớp với trước khi kiểm. Đã trả lại cỡ chữ 0.85 và chế độ tối, tắt `stayon`.

Cổng xanh, 644 test, độ phủ dòng 99,1 %, nhánh 94,1 %, lint 6 cảnh báo như trước.

### Checkpoint: Hoàn tất
- [x] Mọi Success Criteria đạt; cổng xanh; độ phủ đạt (644 test, dòng 99,1 %, nhánh 94,1 %).
- [x] Tóm tắt bằng tiếng Việt, chờ duyệt rồi mới push và mở PR vào `upstream/main` (PR #9, 2026-12-06).

## Đối chiếu Success Criteria → Task

| Tiêu chí của spec | Task |
|---|---|
| Thẻ tổng: số, dòng thay đổi, ngày, không có "Tài sản ròng" / "trong 30 ngày" | T2, T4, T7 |
| Chưa có lượt cập nhật nhanh → không có dòng thay đổi | T7 |
| Cập nhật nhanh xong → S0 có dòng thay đổi | T7 |
| Chạm thẻ tổng → mục "Tài sản" | T11 |
| Tab Nhóm: thứ tự, %, thanh chia phần | T2, T9 |
| Tab Nền tảng: dòng phụ, %, không có thanh | T2, T10 |
| Chỉ hai tab | T9, T10 |
| Chạm Tiền gửi → S8 → S7 | T8, T9 |
| Chạm TCBS → S3 | T10 |
| Ngừng theo dõi FPT / Vàng nhẫn, thêm từ nút nổi | T4, T12 |
| Hai trạng thái trống | T4 |
| DAO 100 × 120 và query plan của hai truy vấn | T3, T6 |
| Cổng, độ phủ, không log, không `INTERNET`, version 4 | Mọi task, T12 |
| Kiểm trên máy (sáng / tối / chữ lớn) | T12 |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Query plan quét toàn bảng `valuation` | Cao: vướng NFR ≤ 2 s, sửa phải đổi schema | T3 và T6 làm sớm. Nếu không đạt thì dừng và hỏi (Ask first) |
| `flatMapLatest` theo ngày `b` phát một giá trị cũ trong lúc lượt mới vừa lưu | Thấp: dòng đổi ngay sau đó | Test luồng chờ đến khi có chữ đúng. Không dùng `distinctUntilChanged` trên giá trị trung gian |
| Đưa mục của tab Tài sản lên `AhaNavHost` làm hỏng `saveState` / `restoreState` | Trung bình | T11 kiểm cả hai đường và chạy lại mọi test luồng |
| `AhaNavHost.kt` vượt 200 dòng | Thấp | Tách các route tài sản thành `NavGraphBuilder.assetRoutes(...)` khi cần |
| Nhiều nhóm tự tạo cùng màu `chart.other` nằm cạnh nhau trên thanh chia phần | Thấp: vẫn có khe và danh sách chú thích | Đúng spec. Ghi lại để xem trên máy |

## Open Questions

Ba điểm mới của spec rev 2 (Open Questions 6–8) đã được duyệt cùng plan này (2026-12-06). Câu hỏi về index chỉ phát sinh nếu T3 hoặc T6 không đạt.
