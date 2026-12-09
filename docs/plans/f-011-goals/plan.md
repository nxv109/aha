# Implementation Plan: F-011 — Mục tiêu tài chính (kèm F-012 phân bổ và tiến độ)

**Trạng thái:** Đã duyệt 2026-12-06, chọn theo đề xuất ở cả 3 Open Questions. Đang làm theo `/nxv:build auto`.

Spec: [`docs/specs/f-011-goals/spec.md`](../../specs/f-011-goals/spec.md) (rev 2, đã duyệt 2026-12-06) · Spec liên quan: [`f-002`](../../specs/f-002-asset-management/spec.md) (S7, A7, A8), [`f-007`](../../specs/f-007-dashboard/spec.md) (S0), [`f-009`](../../specs/f-009-hide-amounts/spec.md) (ẩn số tiền), [`f-010`](../../specs/f-010-wealth-history-chart/spec.md) (W2–W4) · Plan trước: [`f-010`](../f-010-wealth-history-chart/plan.md)

## Overview

Tab Mục tiêu thay màn "Sắp có". Người dùng tạo, sửa, tạm dừng, hoàn thành, xoá mục tiêu, rồi gán một % của tài sản vào mục tiêu. Tiến độ luôn tính từ giá trị hiện tại của tài sản.

- **Màn mới:** G-S1 danh sách, G-S2 chi tiết, các sheet G-S3 (tạo / sửa), G-S4 (phân bổ từ mục tiêu), G-S5 (sửa phân bổ), G-S6 (phân bổ từ tài sản).
- **Thêm vào màn có sẵn:** thẻ "Phân bổ vào mục tiêu" ở S7 và tab "Mục tiêu" trong thẻ Phân bổ ở S0.
- **Database:** version 6 → 7, thêm hai bảng `goal` và `goal_allocation`.

Thứ tự làm:
1. Phép tính thuần trong `domain` và hai bảng mới (làm song song được).
2. Repository.
3. Use case ghi và use case đọc.
4. Các màn của tab Mục tiêu.
5. S7 và S0.
6. Luồng nghiệm thu.

## Hiện trạng repo (đã kiểm 2026-12-06 trên `feat/f-011-goals` 58332ff)

**Dữ liệu**
- `AHA_DATABASE_VERSION = 6` (`AhaDatabase.kt:18`), `exportSchema = true`, schema ở `app/schemas/com.aha.wealth.core.database.AhaDatabase/1.json`…`6.json`.
- Migration là `object MigrationXToY : Migration(x, y)` viết SQL thẳng, đăng ký trong `AhaDatabaseSetup.kt` (`withAhaSetup()`). Test mẫu: `app/src/test/.../core/database/Migration5To6Test.kt` (`MigrationTestHelper`, `BundledSQLiteDriver`).
- `ValuationEntity` là mẫu cho FK `CASCADE` và index. Số tiền lưu `String`, thời điểm lưu `Long` epoch ms.
- Xoá tài sản là `DELETE FROM asset WHERE id = :id` (`AssetDao.kt:90`), nên FK `CASCADE` từ `goal_allocation` sẽ chạy.
- DAO đọc trả `Flow` không `suspend`; ghi nhiều bước dùng `@Transaction` (`AssetDao.insertAssetWithValuation`).
- Mỗi khu có `<X>DataModule` `@Binds` repository và `@Provides` DAO từ `AhaDatabase` (ví dụ `QuickUpdateDataModule`). `InMemoryDatabaseModule` (test) chỉ thay `DatabaseModule`, nên module mới dùng được trong test Hilt.

**Domain**
- Use case `@Inject constructor(...)` nhận repository, `IdGenerator`, `Clock` (`nowMillis()`), `ZoneId`. Kết quả là `sealed interface` (`AssetResult { Saved(id); Invalid(errors: Set<AssetError>); Missing }`).
- `NameNormalizer.displayName` / `key` (`core/common/NameNormalizer.kt`). Kiểm trùng tên bằng `repository.findByNameKey(key)` (`CreatePlatformUseCase.kt:17`).
- `ObserveAssetsUseCase()` phát `AssetOverview(trackedCount, total, groups, stopped)`. `total` chính là "Tổng tài sản" S0 dùng. `AssetListItem(asset, current, platformName, staleDays)` cho giá trị hiện tại (A8) và tên nền tảng.
- `AssetRepository.observeValuationTimeline(): Flow<List<AssetTimeline>>` và `AssetTimeline.valueAt` / `countedAt` (F-010) có sẵn cho M10.
- `SharePercent.of(part, whole)`: 1 chữ số thập phân, half-up, `null` khi mẫu bằng 0 (`ObserveAssetsUseCase.kt:108`).
- `Collator.getInstance(Locale.forLanguageTag("vi-VN"))` dùng ở 4 use case; `@DefaultDispatcher` + `flowOn` ở `ObserveDashboardUseCase`.
- `DecimalInput.parse(text)` bỏ dấu chấm hàng nghìn, nhận dấu phẩy thập phân.

**Giao diện**
- `AhaNavHost.kt` **184 dòng**; tab Mục tiêu là `composable(GOALS.route) { ComingSoonScreen() }` (`:144`). `settingsGraph(navController)` (`SettingsNavigation.kt:15`) là mẫu tách một nhóm route ra file riêng. `assetsSection` (`rememberSaveable`, `:34`) là mẫu yêu cầu xuyên tab.
- `DashboardScreen.kt` **193 dòng**, `AllocationCard.kt` 143 dòng, `DashboardViewModel.kt` 79 dòng. `enum class AllocationTab { CATEGORY, PLATFORM }` nằm trong `DashboardViewModel.kt:38`, lưu ở `SavedStateHandle` khoá `"allocationTab"`.
- `ShareListItem(headline, summary, amount, share, onClick: () -> Unit, …, showChevron)` luôn `clickable`. Có 2 chỗ gọi trong `app/src/main` (`AllocationCard.kt`, `PlatformRow.kt`) và `ShareListItemTest` (`grep -rn "ShareListItem(" app/src`).
- `AssetDetailScreen.kt` **176 dòng**. Sheet cập nhật giá có ViewModel riêng (`ValuationSheetViewModel`), `ModalBottomSheet`, chặn đóng khi đã sửa, dùng `DiscardDialog` (`presentation/asset/form/AssetFormSections.kt:108`, internal). Snackbar: `LaunchedEffect(message)` rồi `onMessageShown()`.
- `AmountVisualTransformation` (`presentation/asset/form`), `MoneyText(amount, …, entered)`, `rememberMoneyFormatter()`, `rememberEnteredMoneyFormatter()`.
- Không có bộ chọn tháng / năm; chỉ có `ValuationDatePicker` (Material 3 `DatePicker`).
- Token: `AhaSize.chartHeight = 100dp`, `trendChartHeight = 140dp`; **không** có token độ dày thanh tiến độ. Bản mẫu vẽ thanh 8px (G-S1) / 10px (G-S2), biểu đồ lịch sử cao 120px tính cả nhãn. Xem Open Questions.
- `aha-design-tokens.md` ghi `accent` cho "thanh tiến độ", nhưng bản mẫu (`Goals.dc.html:295`) và spec cùng dùng `primary` / `gain`. Theo spec.
- Chuỗi ở `res/values/strings.xml`, tiếng Việt viết thẳng, khoá snake_case có tiền tố màn (`tab_goals` đã có).

**Test**
- Toàn bộ test là Robolectric trong `app/src/test`; không có `androidTest`.
- Có sẵn: `InMemoryAssetRepository`, `AssetTestData.kt` (`testZone`, `testToday = 2026-12-06`, `fixedAssetClock`, `sequentialIds()`), `MainDispatcherRule`, `AmountsVisible { }`, `assertNoAmountShown()`, `MoneyFormattingArchitectureTest`.
- Test luồng mẫu: `WealthHistoryFlowTest` (Hilt + `createAndroidComposeRule<MainActivity>`). Nó dời dữ liệu mẫu theo tháng hiện tại thay vì thay `Clock`.
- Kover: `domain` + `data`, ≥ 90% dòng, ≥ 80% nhánh.

**Backup (F-017):** chưa làm. Xem Open Questions.

## Architecture Decisions

| Quyết định | Lý do |
|---|---|
| `domain/goal`: `Goal(id, name, targetAmount: BigDecimal, targetMonth: YearMonth?, description: String?, status: GoalStatus, statusChangedAt: Long?, createdAt, updatedAt)`, `enum GoalStatus { ACTIVE, PAUSED, COMPLETED }`, `GoalAllocation(goalId, assetId, percent: Int)` | Đúng bảng của spec. `targetMonth` lưu `"yyyy-MM"`, số tiền lưu chuỗi như `valuation.value` |
| `GoalRepository`: `observeGoals(): Flow<List<Goal>>`, `observeAllocations(): Flow<List<GoalAllocation>>`, `get(id)`, `findByNameKey(key)`, `create`, `update`, `delete` (xoá cả phân bổ trong transaction), `allocationsOf(assetId)`, `upsertAllocation`, `deleteAllocation`, `replaceAssetAllocations(assetId, Map<goalId, percent>)` (`@Transaction`) | Chỉ đọc hai `Flow` toàn bảng: ~30 tài sản, vài mục tiêu, nên tính trong `domain` rẻ hơn viết JOIN riêng cho từng màn. Một chỗ đọc, một chỗ tính (M13) |
| Mọi tổng hợp là hàm thuần trong `domain/goal/allocation`: `GoalProgress.of` (M7, M8), `PaceHint.of` (M9), `GoalHistory.lastSixMonths` (M10, dùng `AssetTimeline`), `AllocationRules` (M5, M6, phần còn trống), `GoalOrder` (M12), `Unallocated.of` (M11) | Test không cần coroutine; M7 làm tròn sau khi cộng chỉ nằm ở một chỗ |
| Use case đọc ghép `GoalRepository` với `ObserveAssetsUseCase()` (giá trị hiện tại, trạng thái, tên nền tảng, `total`) bằng `combine`, rồi `flowOn(@DefaultDispatcher)`. Chỉ `ObserveGoalDetailUseCase` đọc thêm `observeValuationTimeline()` | "Tổng tài sản" và "Chưa phân bổ" (M11) cùng nguồn với S0, nên tab Mục tiêu ở S0 luôn cộng đủ 100%. Tài sản `STOPPED` lấy từ `AssetOverview.stopped` |
| "Hôm nay" đọc lại ở mỗi lần phát qua `Clock` + `ZoneId` | Cùng mẫu F-008, F-010; M2, M9, M10 cần tháng hiện tại |
| Dòng hạn: `domain` trả số tháng còn lại (`GoalDeadline.monthsLeft(targetMonth, today)`), giao diện ghép chuỗi "còn {a} năm {b} tháng" | Chuỗi tiếng Việt ở tầng giao diện, phép tính có unit test |
| Tách route mục tiêu ra `core/navigation/GoalNavigation.kt`: `object GoalRoutes { DETAIL = "goals/{goalId}" … }` và `NavGraphBuilder.goalGraph(...)` | `AhaNavHost.kt` đã 184 dòng; cùng cách `settingsGraph` |
| Yêu cầu "mở G-S3" từ G-S6: biến `rememberSaveable` `openGoalForm` trong `AhaNavHost`, truyền vào G-S1 kèm `onGoalFormHandled` | Spec rev 2; cùng cách `assetsSection` |
| Mỗi sheet có ViewModel riêng (`GoalFormViewModel`, `AllocateViewModel`, `EditAllocationViewModel`, `AssetAllocationsViewModel`), mẫu `ValuationSheetViewModel` | Màn chính không phình; mỗi file dưới 200 dòng |
| `DiscardDialog` đang `internal` trong `presentation/asset/form`; G-S3 gọi thẳng (cùng module) | Không chép lại; không đổi chỗ đặt |
| Prefactor `ShareListItem`: `onClick: (() -> Unit)?`, `null` thì không `clickable` | Dòng "Chưa phân bổ" ở S0 không chạm được. 2 chỗ gọi truyền lambda như cũ |
| Thanh tiến độ: `GoalProgressBar(percent, done)` ở `presentation/goal`, `LinearProgressIndicator` với `gapSize = 0`, không có stop indicator, độ dày theo OQ1 | Spec: một thanh liền, đầy ở 100% |
| Biểu đồ lịch sử: `GoalHistoryChart` vẽ cột bằng `Canvas`, chiều cao theo OQ2 | Spec: không thêm thư viện |
| Hộp thoại chọn tháng: `MonthYearPickerDialog` (hai `LazyColumn` tháng / năm trong `AlertDialog`), năm từ năm hiện tại đến +50, ẩn các tháng đã qua của năm hiện tại | Spec M2 và điểm tự điền 7. +50 năm đủ cho "Nghỉ hưu" |
| Ô số tiền mục tiêu chỉ nhận chữ số (bỏ dấu phẩy), `AmountVisualTransformation` | M1: số nguyên > 0 |

## Dependency Graph

```
T1 Quy tắc mục tiêu ──┬── T2 Phép tính tiến độ ──┬── T6 UC phân bổ ─────────────┬── T12 G-S4, G-S5 ──┐
                      │                          ├── T7 UC đọc: danh sách, S0 ──┼── T9 G-S1 ──┐      │
T3 Bảng + migration ──┴── T4 Repository ─────────┤                              │             ├── T10 G-S2 ── T11 G-S3 ── T13 S7 + G-S6 ──┐
                                                 ├── T8 UC đọc: chi tiết, S7 ───┴─────────────┘                            T14 S0 ────┴── T15 Nghiệm thu
                                                 └── T5 UC mục tiêu ───────────────────────────────┘
```

- T1 và T3 làm song song được (không sửa chung file). T2 cần `GoalStatus` của T1.
- T5–T8 song song được sau T4 (mỗi task file riêng).
- T14 cần T7 và route G-S2 (T10); làm song song với T11–T13 được.
- Lần build này vẫn làm tuần tự theo số task.

## Task List

### Phase 1: Phép tính và dữ liệu

#### Task 1: Quy tắc mục tiêu trong `domain/goal`

**Description:**
- `Goal`, `GoalStatus`, `GoalInput(name, targetAmountText, targetMonth, description)`.
- `GoalValidation.validate(input, today, previousMonth: YearMonth?)`: trả `Set<GoalError>` theo M1, M2. Giữ nguyên hạn đã qua khi sửa thì hợp lệ.
- `GoalStatus` chuyển trạng thái theo M3 (`canPause`, `canComplete`, `canResume`).
- `GoalDeadline.monthsLeft(targetMonth, today)` (dòng hạn) và `GoalOrder` (M12, `Collator` tiếng Việt).

**Acceptance criteria:**
- [x] M1: tên 50 ký tự được, 51 lỗi; tên chỉ có khoảng trắng lỗi; số tiền "0", "", "1,5" lỗi, "1" được; mô tả 501 ký tự lỗi, rỗng thành `null`.
- [x] M2: tạo với 11/2026 (hôm nay 06/12/2026) lỗi, 12/2026 được; sửa giữ 10/2026 được, đổi sang 11/2026 lỗi.
- [x] M12: `ACTIVE` theo hạn tăng dần, không hạn xuống cuối, cùng hạn theo tên ("Ă" sau "A"); `PAUSED` / `COMPLETED` theo `statusChangedAt` mới nhất trước. `monthsLeft(06/2027, 06/12/2026) = 6`, tháng này = 0, quá hạn < 0.

**Verification:** `./gradlew testDebugUnitTest --tests 'com.aha.wealth.domain.goal.*'`, sau đó cổng đầy đủ.

**Blocked by:** None.

**Files likely touched (mới):** `domain/goal/Goal.kt` (`Goal`, `GoalStatus`, `GoalAllocation`), `GoalInput.kt`, `GoalValidation.kt` (kèm `GoalError`), `GoalOrder.kt` (kèm `GoalDeadline`). Test: `GoalValidationTest`, `GoalOrderTest`.

**Estimated scope:** M (hàm thuần).

**Kết quả (2026-12-06):** Xong. Cổng xanh: 791 test; độ phủ `domain` + `data` 98,6% dòng, 93,8% nhánh; lint 7 cảnh báo có sẵn.
- `GoalStatus.canBecome(next)` giữ M3; `GoalValidation.targetAmount` dùng `DecimalInput.parse` rồi chặn số lẻ và số ≤ 0; `GoalValidation.description` đổi mô tả rỗng thành `null`.
- `GoalOrder.byLatestChange` dùng cho cả nhóm tạm dừng và nhóm đã xong.

#### Task 2: Phép tính tiến độ trong `domain/goal/allocation`

**Description:**
- `AllocatedAsset(assetId, name, platformName, status, currentValue, percent)`.
- `GoalProgress.of(target, allocations)` → `held`, `percent`, `missing?` (M7, M8).
- `PaceHint.of(goal, progress, today)` → `PerMonth(amount)` / `Overdue` / `null` (M9).
- `AllocationRules`: `freePercent(assetId, allocations, exceptGoalId?)`, `check(...)` theo M5, M6 → `AllocationError { NotWhole, Exceeds(free), StoppedCannotGrow }`. `suggestedPercent(free, missing, value)` cho G-S4.
- `GoalHistory.lastSixMonths(allocations: Map<assetId, percent>, timelines, today, zone)` (M10).
- `Unallocated.of(total, heldSum)` (M11, chặn ở 0).

**Acceptance criteria:**
- [x] M7, M8: ba phân bổ 33% của tài sản 100 đồng → đã có 99 (làm tròn sau khi cộng); tài sản `STOPPED` góp 0; ⌊⌋ (169.999.999 / 200.000.000 → 84%), vượt 100 (250%); đủ đích → `missing = null`.
- [x] M9: còn thiếu 30.000.000, hạn 06/2027, hôm nay 06/12/2026 → 7 tháng → 4.286.000; hạn tháng này → chia 1; quá hạn → `Overdue`; `PAUSED`, không hạn hay đã đủ → `null`.
- [x] M5, M6: Σ 100 được, 101 → `Exceeds(free)` tính cả mục tiêu tạm dừng / đã xong; tài sản `STOPPED` giảm được, tăng → `StoppedCannotGrow`.
- [x] M10: tối đa 6 điểm, bắt đầu không sớm hơn tháng có mốc đầu của các tài sản đã phân bổ, dùng % hiện tại cho mọi tháng, điểm cuối bằng `GoalProgress.held`. M11: không âm.

**Verification:** `./gradlew testDebugUnitTest --tests 'com.aha.wealth.domain.goal.allocation.*'`, sau đó cổng đầy đủ.

**Blocked by:** T1 (`GoalStatus`, `Goal`).

**Files likely touched (mới):** `domain/goal/allocation/GoalProgress.kt` (kèm `AllocatedAsset`, `Unallocated`), `PaceHint.kt`, `AllocationRules.kt`, `GoalHistory.kt`. Test: `GoalProgressTest`, `PaceHintTest`, `AllocationRulesTest`, `GoalHistoryTest`.

**Estimated scope:** M.

**Kết quả (2026-12-06):** Xong. Cổng xanh: 810 test; độ phủ 98,9% dòng, 94,0% nhánh; lint 7 cảnh báo có sẵn.
- `AllocatedAsset` có `exactAmount` (chưa làm tròn, cộng vào M7) và `amount` (làm tròn cho từng dòng). Test 3 × 15% của 5 đồng = 2 đồng giữ quy tắc làm tròn sau khi cộng.
- `AllocationRules.check(status, current, wanted, free)` xét theo thứ tự: ngoài 1–100, tài sản đã ngừng tăng %, vượt phần còn trống. `parsePercent` cho ô %.
- `GoalHistory.lastSixMonths` dùng `MonthlyPoint` của F-010.

#### Task 3: Bảng `goal`, `goal_allocation` và migration 6 → 7

**Description:**
- `GoalEntity`, `GoalAllocationEntity` (PK `(goal_id, asset_id)`, FK `CASCADE` về `goal` và `asset`, index `asset_id`; index thường `name_key` trên `goal`).
- `GoalDao`: `observeGoals`, `observeAllocations`, `getGoal`, `findByNameKey`, `insertGoal`, `updateGoal`, `deleteGoal`, `allocationsOfAsset`, `upsertAllocation`, `deleteAllocation`, `@Transaction replaceAssetAllocations`.
- `AhaDatabase` version 7, thêm entity và `goalDao()`. `Migration6To7` (SQL khớp schema Room sinh ra), đăng ký trong `AhaDatabaseSetup`. Sinh `7.json`.

**Acceptance criteria:**
- [x] `Migration6To7Test`: DB version 6 có tài sản và mốc → migrate → validate với schema 7; dữ liệu cũ còn nguyên; hai bảng mới rỗng.
- [x] `GoalDaoTest`: thêm trùng `(goal_id, asset_id)` thì thay; xoá tài sản → mất phân bổ; xoá mục tiêu → mất phân bổ; `replaceAssetAllocations` với một `percent` không hợp lệ ở giữa (vỡ ràng buộc) thì không ghi gì.
- [x] `observeAllocations` phát lại khi tài sản bị xoá.

**Verification:** `./gradlew testDebugUnitTest --tests 'com.aha.wealth.core.database.*' --tests 'com.aha.wealth.data.goal.*'`, sau đó cổng đầy đủ.

**Blocked by:** None.

**Files likely touched:** `data/goal/GoalEntity.kt` (mới, cả hai entity), `data/goal/GoalDao.kt` (mới), `core/database/AhaDatabase.kt`, `AhaDatabaseSetup.kt`, `Migration6To7.kt` (mới), `app/schemas/.../7.json` (sinh). Test: `Migration6To7Test`, `GoalDaoTest` (mới).

**Estimated scope:** M (một file sinh tự động).

**Kết quả (2026-12-06):** Xong. Cổng xanh: 816 test; độ phủ 98,9% dòng, 94,0% nhánh; lint 7 cảnh báo có sẵn.
- `Migration6To7Test` đỏ với migration rỗng (Room báo thiếu bảng), xanh sau khi chép SQL từ `7.json`.
- Room không có ràng buộc `CHECK`, nên test "tất cả hoặc không" của `replaceAssetAllocations` dùng một mục tiêu không tồn tại (vỡ FK) ở dòng thứ hai: không dòng nào được ghi.
- `DashboardFlowTest` kiểm "Cấu trúc dữ liệu v6" trong Cài đặt: đổi thành "v7" theo version mới.

#### Task 4: `GoalRepository` và bản Room

**Description:**
- `domain/goal/GoalRepository` (chữ ký ở Architecture Decisions).
- `RoomGoalRepository` + mapping entity ↔ domain (`targetMonth` `"yyyy-MM"`, số tiền chuỗi). `GoalDataModule` `@Binds` repository, `@Provides` `GoalDao`.
- `InMemoryGoalRepository` (test) cho các test domain và ViewModel sau.

**Acceptance criteria:**
- [x] `RoomGoalRepositoryTest`: ghi rồi đọc lại đủ trường (kể cả `targetMonth = null`, mô tả `null`); `delete` xoá cả phân bổ; `replaceAssetAllocations` với 0 thì gỡ.
- [x] Hilt dựng được graph: một test Hilt có sẵn (ví dụ `DashboardFlowTest`) vẫn xanh.

**Verification:** cổng đầy đủ.

**Blocked by:** T1, T3.

**Files likely touched:** `domain/goal/GoalRepository.kt`, `data/goal/RoomGoalRepository.kt`, `data/goal/GoalEntityMapping.kt`, `data/goal/GoalDataModule.kt` (mới). Test: `RoomGoalRepositoryTest`, `domain/goal/InMemoryGoalRepository.kt` (mới).

**Estimated scope:** M.

**Kết quả (2026-12-06):** Xong. Cổng xanh: 820 test; độ phủ 98,5% dòng, 93,9% nhánh; lint 7 cảnh báo có sẵn. Các test luồng Hilt có sẵn vẫn xanh với `GoalDataModule`.
- Test repository xanh ngay vì viết cùng code. Đã thử bỏ phần giữ `created_at`: 2 test đỏ, rồi trả lại.
- `GoalAllocation` của domain không mang thời điểm; `RoomGoalRepository` giữ `created_at` cũ khi đổi %, và giữ `updated_at` cũ khi `replaceAssetAllocations` không đổi % của dòng đó.
- `InMemoryGoalRepository` không xoá phân bổ khi xoá tài sản (không biết bảng tài sản): use case đọc phải bỏ qua phân bổ trỏ tới tài sản không còn (T7, T8).

### Checkpoint: Nền
- [x] Cổng xanh; database version 7; chưa có thay đổi nào người dùng thấy.

### Phase 2: Use case

#### Task 5: Use case ghi mục tiêu

**Description:** `CreateGoalUseCase`, `UpdateGoalUseCase`, `ChangeGoalStatusUseCase`, `DeleteGoalUseCase`, kết quả `GoalResult { Saved(id); Invalid(errors: Set<GoalError>); Missing }`. Trùng tên kiểm bằng `findByNameKey` trên mọi trạng thái (khi sửa thì bỏ qua chính nó).

**Acceptance criteria:**
- [x] Tạo "quỹ khẩn cấp" khi đã có "Quỹ khẩn cấp" (đang tạm dừng) → `NameTaken`; sửa chính nó đổi hoa thường được.
- [x] Đổi trạng thái ghi `statusChangedAt = clock.nowMillis()`, về `ACTIVE` thì `null`; chuyển không hợp lệ (ví dụ `PAUSED` → `COMPLETED`) không ghi. Phân bổ không đổi.
- [x] Sửa / đổi trạng thái / xoá mục tiêu không còn → `Missing`.

**Verification:** cổng đầy đủ.

**Blocked by:** T1, T4.

**Files likely touched (mới):** `domain/goal/GoalResult.kt`, `CreateGoalUseCase.kt`, `UpdateGoalUseCase.kt`, `GoalStatusUseCases.kt` (đổi trạng thái + xoá). Test: `CreateGoalUseCaseTest`, `UpdateGoalUseCaseTest`, `GoalStatusUseCasesTest`.

**Estimated scope:** M.

**Kết quả (2026-12-06):** Xong. Cổng xanh: 831 test; độ phủ 98,7% dòng, 93,1% nhánh; lint 7 cảnh báo có sẵn.
- `ChangeGoalStatusUseCase` và `DeleteGoalUseCase` trả `Boolean` (false khi mục tiêu không còn hoặc M3 không cho), không cần kiểu kết quả riêng: giao diện chỉ hiện các thao tác hợp lệ, và G-S2 tự quay về khi mục tiêu không còn.
- Trùng tên chỉ kiểm khi tên không rỗng, nên tên rỗng chỉ báo `NameEmpty`.

#### Task 6: Use case phân bổ

**Description:** `AllocateUseCase(goalId, assetId, percent)` (G-S4), `UpdateAllocationUseCase(goalId, assetId, percent)` (G-S5; 0 hoặc "Gỡ" là xoá), `SetAssetAllocationsUseCase(assetId, Map<goalId, percent>)` (G-S6, một transaction). Kiểm bằng `AllocationRules` trên dữ liệu đọc lúc ghi. Kết quả `AllocationResult { Saved; Invalid(error); Missing }`.

**Acceptance criteria:**
- [x] Phân bổ 50% khi tài sản chỉ còn 40% → `Exceeds(40)`, không ghi; mục tiêu không `ACTIVE` → không nhận phân bổ mới từ `AllocateUseCase`.
- [x] Tài sản `STOPPED`: `UpdateAllocationUseCase` giảm được, tăng bị chặn; `AllocateUseCase` bị chặn.
- [x] `SetAssetAllocationsUseCase` Σ 101 → không ghi gì; hợp lệ → ghi hết, 0 thì gỡ.

**Verification:** cổng đầy đủ.

**Blocked by:** T2, T4.

**Files likely touched (mới):** `domain/goal/allocation/AllocationResult.kt`, `AllocateUseCase.kt`, `UpdateAllocationUseCase.kt`, `SetAssetAllocationsUseCase.kt`. Test: một file test cho mỗi use case.

**Estimated scope:** M.

**Kết quả (2026-12-06):** Xong. Cổng xanh: 841 test; độ phủ 98,7% dòng, 92,8% nhánh; lint 7 cảnh báo có sẵn.
- `AllocationError` có thêm `TotalExceeds` (G-S6, tổng > 100) và `GoalNotActive` (phân bổ mới vào mục tiêu không `ACTIVE`).
- Gỡ phân bổ là `UpdateAllocationUseCase.remove(goalId, assetId)`, không kiểm M5, M6.
- G-S6: phân bổ mới vào mục tiêu không `ACTIVE` báo `GoalNotActive` trước `StoppedCannotGrow`; phân bổ đã có của mục tiêu tạm dừng vẫn tăng được (M6 chỉ chặn phân bổ mới).

#### Task 7: Use case đọc cho G-S1 và tab S0

**Description:**
- `ObserveGoalsUseCase(): Flow<GoalsOverview>`: `total`, `allocatedShare` (`SharePercent`), `unallocated` (M11), `active`, `paused`, `completed` (M12), mỗi mục tiêu kèm `GoalProgress`, `PaceHint`, `monthsLeft`.
- `ObserveGoalSharesUseCase(): Flow<GoalShares>`: mục tiêu có đã có > 0 (mọi trạng thái) theo đã có giảm dần rồi tên, `SharePercent` trên tổng; dòng chưa phân bổ.

**Acceptance criteria:**
- [x] Bộ mẫu của spec (A 200tr, B 50tr, FPT 85tr; "Quỹ khẩn cấp" 60% A + 100% B): đã có 170.000.000, 85%; chia sẻ 50,7%; chưa phân bổ 165.000.000 (49,3%).
- [x] Cập nhật giá A thành 210tr (repository giả) → phát lại 176.000.000, 88%. Ngừng theo dõi B → B góp 0, tổng tài sản theo `ObserveAssetsUseCase`.
- [x] Chạy trên `@DefaultDispatcher`; tổng tài sản = 0 thì `allocatedShare = null`.

**Verification:** cổng đầy đủ.

**Blocked by:** T2, T4.

**Files likely touched (mới):** `domain/goal/ObserveGoalsUseCase.kt`, `ObserveGoalSharesUseCase.kt`, `domain/goal/GoalSample.kt` (test, bộ mẫu của spec). Test: `ObserveGoalsUseCaseTest`, `ObserveGoalSharesUseCaseTest`.

**Estimated scope:** M.

**Kết quả (2026-12-06):** Xong. Cổng xanh: 848 test; độ phủ 98,8% dòng, 92,6% nhánh; lint 7 cảnh báo có sẵn.
- `allocatedAssetsOf(goalId, allocations, overview)` (`domain/goal/GoalAssets.kt`) ghép phân bổ với `AssetOverview` (cả `tracked` và `stopped`), bỏ qua phân bổ của tài sản không còn. T8 dùng lại.
- `ObserveGoalSharesUseCase` không cần `Clock` / `ZoneId` (không có gợi ý nhịp hay hạn), nên constructor chỉ có repository, `ObserveAssetsUseCase` và dispatcher.
- Dữ liệu mẫu của spec ở `GoalSample` (test), dựng từ `DashboardSample`.

#### Task 8: Use case đọc cho G-S2 và S7

**Description:**
- `ObserveGoalDetailUseCase(goalId): Flow<GoalDetail?>`: mục tiêu, tiến độ, gợi ý nhịp, `monthsLeft`, lịch sử 6 tháng (`GoalHistory`), danh sách tài sản đã phân bổ theo số tiền giảm dần; `null` khi mục tiêu không còn.
- `ObserveAssetAllocationsUseCase(assetId): Flow<AssetAllocations>`: các mục tiêu đang có phân bổ từ tài sản (tên, trạng thái, %, số tiền), phần còn trống (%, số tiền), danh sách mục tiêu `ACTIVE` cho G-S6.

**Acceptance criteria:**
- [x] G-S2 của bộ mẫu: hai dòng (A 120tr trước B 50tr), lịch sử điểm cuối 170tr; xoá A (A7) → còn một dòng; xoá mục tiêu → phát `null`.
- [x] S7 của A: "Quỹ khẩn cấp" 60% 120tr, còn trống 40% 80tr; tài sản chưa phân bổ → danh sách rỗng, còn trống 100%.

**Verification:** cổng đầy đủ.

**Blocked by:** T2, T4.

**Files likely touched (mới):** `domain/goal/ObserveGoalDetailUseCase.kt`, `ObserveAssetAllocationsUseCase.kt`. Test: `ObserveGoalDetailUseCaseTest`, `ObserveAssetAllocationsUseCaseTest`.

**Estimated scope:** M.

**Kết quả (2026-12-06):** Xong. Cổng xanh: 854 test; độ phủ 98,8% dòng, 92,6% nhánh; lint 7 cảnh báo có sẵn.
- `GoalSummary.of(goal, assets, today)` gom M7–M9 và số tháng còn lại, dùng chung cho G-S1 và G-S2.
- `AssetAllocations.editableGoals` cho G-S6: mục tiêu `ACTIVE` theo M12, rồi các mục tiêu khác đang có phân bổ từ tài sản (mới đổi trạng thái trước).
- Xoá tài sản trong repository giả phát hai lần (tài sản rồi mốc), nên test đọc lần phát cuối (`expectMostRecentItem`).

### Checkpoint: Domain
- [x] Cổng xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh. Mọi quy tắc M1–M13 có unit test.

### Phase 3: Tab Mục tiêu

#### Task 9: G-S1 và route mục tiêu

**Description:**
- Prefactor: `core/navigation/GoalNavigation.kt` (`GoalRoutes`, `goalGraph`); `AhaNavHost` gọi `goalGraph(...)` thay `ComingSoonScreen()` ở tab Mục tiêu.
- `GoalsScreen` + `GoalsViewModel`: thanh trên, thẻ tóm tắt, thẻ mục tiêu `ACTIVE`, hai nhóm thu gọn, nút nổi, trạng thái trống. `GoalProgressBar`, hàm ghép dòng hạn.
- Chạm thẻ → `goals/{goalId}` (tạm thời màn trống tới T10). Nút nổi / "Tạo mục tiêu đầu tiên" gọi `onCreateGoal` (nối ở T11).

**Acceptance criteria:**
- [x] Trống: "Chưa có mục tiêu nào", câu giải thích, nút "Tạo mục tiêu đầu tiên", không có nút nổi.
- [x] Bộ mẫu: thẻ tóm tắt "50,7% tổng tài sản", "Chưa phân bổ 165.000.000 ₫ trên tổng 335.000.000 ₫. …"; thẻ "Quỹ khẩn cấp" có "Hạn 06/2027 · còn 6 tháng", "85%", "Còn thiếu 30.000.000 ₫", gợi ý nhịp. Có mục tiêu tạm dừng → nhóm "Tạm dừng · 1" thu gọn, chạm thì mở.
- [x] Đang ẩn: `assertNoAmountShown()` xanh, "85%" vẫn hiện. Thanh tiến độ đọc "85% hoàn thành".

**Verification:** cổng đầy đủ.

**Blocked by:** T7.

**Files likely touched:** `core/navigation/GoalNavigation.kt` (mới), `core/navigation/AhaNavHost.kt`, `presentation/goal/GoalsScreen.kt`, `GoalsViewModel.kt`, `GoalProgressBar.kt` (kèm dòng hạn) (mới), `res/values/strings.xml`. Test: `GoalsScreenTest`, `GoalsViewModelTest`. Nếu OQ1 chọn token: `Dimens.kt`, `aha-design-tokens.md`, `.json` (OQ1: thêm `size.progressBarHeight = 8dp`).

**Estimated scope:** L ở giới hạn trên (route + màn). Nếu vượt 5 file code thì tách prefactor route thành task riêng.

**Kết quả (2026-12-06):** Xong. Cổng xanh: 861 test; độ phủ 98,9% dòng, 92,7% nhánh; lint 7 cảnh báo có sẵn.
- Token `size.progressBarHeight = 8dp` (OQ1) đã thêm ở `aha-design-tokens.md`, `.json` và `Dimens.kt`.
- File: `GoalsScreen.kt` (190 dòng, màn + nhóm thu gọn), `GoalCard.kt` (thẻ tóm tắt, thẻ mục tiêu), `GoalText.kt` (`GoalProgressBar`, `deadlineText`, `PaceText`, `MoneySentence`), `GoalsViewModel.kt`. `AhaNavHost.kt` vẫn 184 dòng.
- `MoneySentence(id, args…)` ghép câu có số tiền qua `rememberMoneyFormatter()`; khi ẩn, mô tả cho trình đọc màn hình thay số bằng "Số tiền đã ẩn" (H3), tránh lỗi đọc dấu chấm mà F-010 đã gặp.
- Route `goals/{goalId}` tạm hiện `ComingSoonScreen` tới T10; nút "Tạo mục tiêu" chưa làm gì tới T11.
- `AhaNavigationTest` mong tab Mục tiêu hiện "Sắp có": đổi thành "Chưa có mục tiêu nào"; tab Lịch sử vẫn "Sắp có".
- Chuỗi số tiền trong test viết ` ₫` như các test có sẵn (`MoneyFormatter` dùng khoảng trắng không ngắt).

#### Task 10: G-S2 chi tiết mục tiêu

**Description:**
- `GoalDetailScreen` + `GoalDetailViewModel`: thanh trên và menu theo trạng thái, dải trạng thái, phần tiến độ, "Lịch sử tiến độ" (`GoalHistoryChart`), "Tài sản đã phân bổ", chân trang.
- Đổi trạng thái kèm snackbar; hộp thoại xoá → về G-S1 với snackbar. Mục tiêu không còn → quay về.
- Nút "Phân bổ thêm tài sản" và chạm dòng tài sản gọi callback (nối ở T12); "Sửa mục tiêu" gọi callback (nối ở T11).

**Acceptance criteria:**
- [x] Bộ mẫu: "170.000.000 ₫", "trên mục tiêu 200.000.000 ₫ · 85%", "Còn thiếu 30.000.000 ₫", "Cần thêm khoảng 4.286.000 ₫ mỗi tháng để kịp hạn.", hai dòng tài sản; dòng tài sản đã ngừng "100% · Đã ngừng theo dõi".
- [x] "Tạm dừng" → dải "Đang tạm dừng.", không gợi ý nhịp, không nút "Phân bổ thêm tài sản", snackbar "Đã tạm dừng Quỹ khẩn cấp"; "Tiếp tục" → `ACTIVE`. "Đánh dấu hoàn thành" → "Chúc mừng! Đã hoàn thành Quỹ khẩn cấp". Hạn đã qua → "Đã quá hạn. …".
- [x] Biểu đồ: tối đa 6 cột, mô tả "Lịch sử tiến độ 6 tháng, từ {x}% đến {y}%", ghi chú "Tính theo phân bổ hiện tại.". Xoá → hộp thoại đúng câu chữ → về G-S1, "Đã xoá mục tiêu Quỹ khẩn cấp".

**Verification:** cổng đầy đủ.

**Blocked by:** T5, T8, T9.

**Files likely touched (mới):** `presentation/goal/GoalDetailScreen.kt`, `GoalDetailViewModel.kt`, `GoalDetailSections.kt` (tiến độ, danh sách tài sản, dải trạng thái), `GoalHistoryChart.kt`; sửa `GoalNavigation.kt`, `strings.xml`. Test: `GoalDetailScreenTest`, `GoalDetailViewModelTest`, `GoalHistoryChartTest`.

**Estimated scope:** L (màn lớn nhất); giữ mỗi file dưới 200 dòng.

**Kết quả:** G-S2 (`GoalDetailScreen`, `GoalDetailViewModel`, `GoalDetailSections`, `GoalDetailMenu`, `GoalHistoryChart`) nối vào `GoalRoutes.DETAIL`. Xoá xong quay về G-S1 qua `savedStateHandle[GoalRoutes.DELETED_NAME]`, G-S1 hiện snackbar "Đã xoá mục tiêu {tên}". Mục tiêu bị xoá ở nơi khác thì G-S2 tự đóng. `FoldedGoals` tách khỏi `GoalsScreen.kt` để file dưới 200 dòng. Lint thêm 1 `PluralsCandidate` ("%d tài sản"), cùng loại với cảnh báo đã có. 876 test, line 98,9%, branch 92,7%.

#### Task 11: G-S3 tạo / sửa mục tiêu

**Description:**
- `GoalFormSheet` + `GoalFormViewModel`: chip gợi ý (chỉ khi tạo), bốn ô, lỗi kiểm khi bấm rồi cập nhật khi gõ, "Bỏ thay đổi?" (`DiscardDialog`).
- `MonthYearPickerDialog` với "Bỏ hạn".
- Nối: nút nổi và nút trống của G-S1 mở sheet tạo; tạo xong mở G-S2 của mục tiêu mới, snackbar "Đã tạo mục tiêu {tên}". "Sửa mục tiêu" ở G-S2 mở sheet sửa, "Đã lưu mục tiêu".

**Acceptance criteria:**
- [x] Tạo "Quỹ khẩn cấp", 200.000.000, hạn 06/2027 → G-S2, snackbar, dòng hạn "Hạn 06/2027 · còn 6 tháng"; tên "quỹ khẩn cấp" → "Đã có mục tiêu tên này.".
- [x] Hộp thoại chọn tháng không có tháng trước tháng hiện tại; ViewModel nhận hạn đã qua (domain trả lỗi) → "Hạn phải từ tháng này trở đi.". Đủ sáu câu lỗi.
- [x] Ô số tiền hiện "200.000.000" khi gõ, kể cả khi đang ẩn số tiền (H6). Đóng khi đã sửa → "Bỏ thay đổi?".

**Verification:** cổng đầy đủ.

**Blocked by:** T5, T10.

**Files likely touched (mới):** `presentation/goal/form/GoalFormSheet.kt`, `GoalFormViewModel.kt`, `MonthYearPickerDialog.kt`; sửa `GoalsScreen.kt`, `GoalDetailScreen.kt`, `strings.xml`. Test: `GoalFormSheetTest`, `GoalFormViewModelTest`, `MonthYearPickerDialogTest`.

**Estimated scope:** M–L.

**Kết quả:** `presentation/goal/form/`: `GoalFormState`, `GoalFormViewModel`, `GoalFormSheet` (+ `GoalFormFields`), `MonthYearPickerDialog`, `GoalFormRoute` (sheet dùng chung cho G-S1 và G-S2). Tạo xong G-S1 mở `goals/{id}` và đặt `savedStateHandle[GoalRoutes.CREATED_NAME]` lên entry mới, G-S2 hiện "Đã tạo mục tiêu {tên}"; sửa xong G-S2 hiện "Đã lưu mục tiêu". Lỗi "Đã có mục tiêu tên này." giữ nguyên khi tên chưa đổi, các lỗi khác cập nhật theo lúc gõ sau lần bấm đầu. `GoalFlowTest` (Hilt, đồng hồ thật, hạn = tháng này + 6) tạo mục tiêu và thử trùng tên; T15 thêm tiếp. Bản mẫu có dòng gợi ý nhịp trong sheet tạo, spec không có nên không làm. 898 test, line 98,9%, branch 92,9%, lint vẫn 8.

#### Task 12: G-S4 phân bổ và G-S5 sửa phân bổ

**Description:**
- `AllocateSheet` + `AllocateViewModel`: danh sách chọn một (tài sản `TRACKED` còn trống, chưa trong mục tiêu này), ô % điền sẵn theo `suggestedPercent`, "≈ {số tiền}", lỗi, snackbar.
- `EditAllocationSheet` + `EditAllocationViewModel`: ô %, "Còn trống thêm {p}%", dòng phụ cho tài sản đã ngừng, "Lưu" và "Gỡ phân bổ".
- Nối từ G-S2.

**Acceptance criteria:**
- [x] "Mua xe" mới tạo, chọn A, gõ 50 → "Tài sản này chỉ còn 40% chưa phân bổ."; "Quỹ khẩn cấp" thiếu 30tr, chọn FPT (85tr, chưa phân bổ) → điền sẵn min(100, ⌈30/85 × 100⌉) = 36; A không có trong danh sách vì đã thuộc mục tiêu này.
- [x] Không còn tài sản nào → "Không còn tài sản nào có phần chưa phân bổ.". Phân bổ xong → snackbar "Đã phân bổ 36% FPT vào Quỹ khẩn cấp".
- [x] G-S5 tài sản đã ngừng: tăng → lỗi; "Gỡ phân bổ" → "Đã gỡ phân bổ". Đang ẩn: dòng tài sản ở G-S4 che "≈ {x}", "≈" dưới ô % không che.

**Verification:** cổng đầy đủ.

**Blocked by:** T6, T10.

**Files likely touched (mới):** `presentation/goal/allocation/AllocateSheet.kt`, `AllocateViewModel.kt`, `EditAllocationSheet.kt`, `EditAllocationViewModel.kt`; sửa `GoalDetailScreen.kt`, `strings.xml`. Test: `AllocateSheetTest`, `AllocateViewModelTest`, `EditAllocationSheetTest`.

**Estimated scope:** M–L.

**Kết quả:** `presentation/goal/allocation/`: `AllocateSheet` + `AllocateViewModel` (G-S4), `EditAllocationSheet` + `EditAllocationViewModel` (G-S5), phần chung `AllocationSheetParts` (`PercentField`, câu lỗi), `AllocationSheetRoutes`. Thêm `ObserveAllocationChoicesUseCase` ở `domain/goal` (plan chưa có): mọi tài sản kèm phần của mục tiêu này, phần còn trống và số còn thiếu, nên danh sách G-S4 và "Còn trống thêm" của G-S5 tính trong domain (M13). `GoalDetailRoute` tách ra file riêng, mở ba sheet trên G-S2 và hiện snackbar "Đã phân bổ {p}% {tài sản} vào {mục tiêu}" / "Đã gỡ phân bổ". Spec không ghi snackbar cho "Lưu" ở G-S5 nên sheet đóng không báo gì. Cổng xanh, line 98,9%, branch 93,1%, lint vẫn 8. Luồng phân bổ đầu-cuối nằm ở T15.

### Checkpoint: Tab Mục tiêu
- [x] Cổng xanh. Người dùng thử tab Mục tiêu (trống, tạo, phân bổ, tạm dừng, hoàn thành, xoá, ẩn số tiền) trước khi sang Phase 4. — Đã qua: cổng xanh và PR được duyệt lúc merge (MVP release, 09/12/2026).

### Phase 4: S7 và S0

#### Task 13: Thẻ "Phân bổ vào mục tiêu" ở S7 và sheet G-S6

**Description:**
- `AssetAllocationCard` (thanh hai phần chỉ trang trí, dòng mỗi mục tiêu, dòng "Chưa phân bổ", trạng thái chưa phân bổ, không thẻ khi `STOPPED` không phân bổ). Chạm dòng → G-S2.
- `AssetAllocationsSheet` + `AssetAllocationsViewModel`: một ô % mỗi mục tiêu, dòng tổng, lỗi vượt 100%, khoá tăng khi `STOPPED`, trạng thái chưa có mục tiêu với nút "Tạo mục tiêu".
- `AhaNavHost`: `onOpenGoal` cho S7; "Tạo mục tiêu" đặt `openGoalForm = true` rồi `navigateToTopLevel(GOALS)`; G-S1 mở G-S3 và báo đã xử lý.

**Acceptance criteria:**
- [x] S7 của A: "Quỹ khẩn cấp 60%", "Chưa phân bổ 40%"; "Sửa" → G-S6; gõ 70 vào "Mua xe" → "Tổng phân bổ vượt 100%. Giảm ở một mục tiêu.", "Lưu" mờ; sửa hợp lệ → "Đã lưu phân bổ".
- [x] Chưa có mục tiêu → "Chưa có mục tiêu nào." + "Tạo mục tiêu" → tab Mục tiêu với sheet tạo đang mở.
- [x] Các test S7 có sẵn (`AssetDetailScreenTest`, `AssetDetailFlowTest`…) vẫn xanh; `AssetDetailScreen.kt` dưới 200 dòng.

**Verification:** cổng đầy đủ.

**Blocked by:** T6, T8, T11.

**Files likely touched:** `presentation/asset/detail/AssetAllocationCard.kt`, `AssetAllocationsSheet.kt`, `AssetAllocationsViewModel.kt` (mới); `AssetDetailScreen.kt`, `core/navigation/AhaNavHost.kt` / `GoalNavigation.kt`, `strings.xml`. Test: `AssetAllocationCardTest`, `AssetAllocationsSheetTest`, `AssetAllocationsViewModelTest`.

**Estimated scope:** L ở giới hạn trên; tách card và sheet thành hai task nếu vượt.

**Kết quả:** S7 có thẻ "Phân bổ vào mục tiêu" (`AssetAllocationCard`, thanh hai phần chỉ trang trí, dòng mỗi mục tiêu kèm "· Tạm dừng" / "· Đã xong", dòng "Chưa phân bổ" luôn có). G-S6: `AssetAllocationsSheet` + `AssetAllocationsViewModel` (tài sản đã ngừng: ô không nhận số lớn hơn phần đang có). `AssetDetailRoute` tách khỏi `AssetDetailScreen.kt` (137 dòng), màn nhận thẻ qua slot `allocationCard`; `SectionCard` thêm slot `action` cho nút "Sửa". "Tạo mục tiêu" ở G-S6 đặt `openGoalForm` rồi chuyển tab; `goalGraph` đọc yêu cầu bằng lambda `openForm()` lúc compose (đọc lúc dựng graph thì tab Mục tiêu không thấy thay đổi). `AssetDetailScreenTest.anUnknownAssetGoesBack` truyền thêm `AssetAllocationsViewModel`. `GoalFlowTest` thêm hai luồng từ S7. 935 test, line 98,9%, branch 93,1%, lint vẫn 8.

#### Task 14: Tab "Mục tiêu" trong thẻ Phân bổ ở S0

**Description:**
- Prefactor `ShareListItem(onClick: (() -> Unit)?)`.
- `AllocationTab.GOAL`; `DashboardUiState.Content` thêm `goalShares`; `DashboardViewModel` `combine` thêm `ObserveGoalSharesUseCase`.
- `GoalShares.kt`: dòng mỗi mục tiêu ("Đạt {x}% · mục tiêu {đích}", đích qua `rememberMoneyFormatter()`), dòng "Chưa phân bổ" không chạm được, câu gợi ý khi chưa có phân bổ. `DashboardRoute` nhận `onOpenGoal`.

**Acceptance criteria:**
- [x] Bộ mẫu: "Quỹ khẩn cấp · Đạt 85% · mục tiêu 200.000.000 ₫ · 170.000.000 ₫ · 50,7%" và "Chưa phân bổ 165.000.000 ₫ · 49,3%"; chạm dòng mục tiêu → G-S2; dòng "Chưa phân bổ" không có hành động chạm.
- [x] Chưa mục tiêu nào có phân bổ → chỉ "Chưa phân bổ" (100,0%) và "Gán tài sản vào mục tiêu ở tab Mục tiêu.". Đang ẩn: `assertNoAmountShown()` xanh.
- [x] `ShareListItemTest`, `DashboardScreenTest`, `DashboardViewModelTest` vẫn xanh; `DashboardScreen.kt` dưới 200 dòng (tách `DashboardContent.kt` nếu cần).

**Verification:** cổng đầy đủ.

**Blocked by:** T7, T10.

**Files likely touched:** `core/designsystem/ShareListItem.kt`, `presentation/dashboard/AllocationCard.kt`, `GoalShares.kt` (mới), `DashboardViewModel.kt`, `DashboardScreen.kt`, `AhaNavHost.kt`, `strings.xml`. Test: `ShareListItemTest`, `DashboardScreenTest`, `DashboardViewModelTest`.

**Estimated scope:** M (nhiều file, mỗi file sửa ít).

- Kết quả: tab "Mục tiêu" trong thẻ phân bổ ở Tổng quan (S0): mỗi mục tiêu đang giữ tài sản một dòng "Đạt {x}% · mục tiêu {đích}", chạm mở G-S2; dòng "Chưa phân bổ" cuối cùng, không chạm được; chưa có phân bổ nào thì hiện gợi ý. Khi ẩn số tiền, đích đọc là "Số tiền đã ẩn". `ShareListItem` nhận `onClick` null và `summaryDescription`. `DashboardContent` tách khỏi `DashboardScreen` để file dưới 200 dòng. Hai test của `DashboardViewModelTest` chờ đúng trạng thái vì luồng phân bổ mục tiêu cũng theo dõi tài sản. Gate xanh: 941 test, line 98,9%, branch 93,1%, lint 8.

### Phase 5: Nghiệm thu

#### Task 15: Luồng nghiệm thu và kiểm trên máy

**Description:**
- `GoalFlowTest` (Hilt + `MainActivity`), bộ mẫu của spec, hạn đặt theo tháng hiện tại + 6 (như `WealthHistoryFlowTest`, không thay `Clock`):
  1. Tạo mục tiêu → phân bổ hai tài sản → G-S2 đúng số.
  2. Cập nhật giá A ở S7 → G-S2 88%.
  3. Ngừng theo dõi B → tiến độ giảm, "Tổng tài sản" ở S0 chỉ đổi theo F-002.
  4. Tab "Mục tiêu" ở S0 cộng đủ 100%.
  5. Xoá mục tiêu → phân bổ được giải phóng ở S7.
- Kiểm trên máy thật ở chế độ sáng và tối: G-S1–G-S6, hộp thoại chọn tháng, thẻ S7, tab S0, TalkBack ở thanh tiến độ và biểu đồ.

**Acceptance criteria:**
- [x] Luồng trên xanh; không log số tiền (`grep -rn "Log\." app/src/main` không thêm chỗ nào).
- [x] Mọi Success Criteria của spec đã có test hoặc đã kiểm trên máy (bảng đối chiếu dưới).
- [x] Trên máy: đúng màu theme ở hai chế độ; G-S5, G-S6 và hộp thoại chọn tháng (không có bản mẫu) dùng được.

**Verification:** cổng đầy đủ; kiểm tay trên máy (bật `stay awake` khi test, tắt khi xong; sao lưu DB trước khi nhập mẫu, khôi phục sau).

**Blocked by:** T12, T13, T14.

**Files likely touched:** `app/src/test/.../presentation/goal/GoalFlowTest.kt` (mới), `docs/plans/f-011-goals/plan.md`.

**Estimated scope:** S.

**Kết quả:** `GoalAcceptanceFlowTest` (Hilt, DB thật, đồng hồ thật) chạy trên `GoalFlowSample` (bộ mẫu của spec, hạn = tháng này + 6). Tách khỏi `GoalFlowTest` vì file đó đã 182 dòng. Năm luồng:
  1. Phân bổ 60% A và 100% B từ G-S2: 85%, "Còn thiếu 30.000.000 ₫", gợi ý 4.286.000 ₫. Thêm định giá 210.000.000 ₫ thì lên 88%.
  2. Ngừng theo dõi B: G-S2 hiện "100% · Đã ngừng theo dõi", còn 60%. Tổng ở S0 từ 335tr xuống 285tr theo F-002, phân bổ không đổi tổng.
  3. Tab "Mục tiêu" ở S0: 50,7% / 49,3%, chạm mở G-S2.
  4. Tạm dừng → tiếp tục → hoàn thành: phân bổ giữ, vẫn 85%. Ẩn số tiền thì không còn số tiền nào trên G-S2.
  5. Xoá mục tiêu: phân bổ bị xoá, S7 về "Chưa phân bổ vào mục tiêu nào."

Bước cập nhật giá và ngừng theo dõi ghi qua repository; giao diện của hai bước này do F-006 và F-002 đã test. Không thêm `Log.` nào trong `app/src/main`.

Kiểm trên Z2461 ở chế độ sáng và tối, dùng dữ liệu mẫu nhập bằng SQL; DB được sao lưu trước và khôi phục sau, khớp từng byte. Đã xem S0 (tab Mục tiêu, ẩn số tiền), G-S1 (nhóm thu gọn và mở), G-S2 (biểu đồ, menu, ẩn số tiền), G-S3, hộp thoại chọn tháng, G-S4 (điền sẵn 36%), G-S5, thẻ S7 và G-S6 (vượt 100%: lỗi màu `error`, "Lưu" mờ). TalkBack đọc "85% hoàn thành" và "Lịch sử tiến độ 3 tháng, từ 57% đến 85%".

Sửa một lỗi: dòng "Chưa phân bổ" ở S0 không có mũi tên nên số tiền lệch so với các dòng mục tiêu; nay chừa chỗ bằng `AhaSize.icon + AhaSpace.sm` (commit riêng `fix(goal)`). Cổng xanh: 946 test, line 98,9%, branch 93,1%, lint 8.

### Checkpoint: Xong
- [x] Mọi Success Criteria của spec đã có test hoặc đã kiểm trên máy (backup chuyển sang F-017 theo OQ3).
- [x] Người dùng duyệt trước khi mở PR.

## Đối chiếu Success Criteria của spec

| Tiêu chí | Task |
|---|---|
| Tab trống "Chưa có mục tiêu nào" | T9 |
| Tạo "Quỹ khẩn cấp" → G-S2, snackbar, dòng hạn | T11, T15 |
| Trùng tên; bộ chọn không có 11/2026, domain báo lỗi hạn | T1, T5, T11 |
| 60% A + 100% B → 170tr, 85%, còn thiếu, gợi ý 4.286.000 | T2, T7, T10, T15 |
| Cập nhật giá A → 176tr, 88% | T7, T15 |
| "Mua xe" 50% A → "chỉ còn 40%" | T6, T12 |
| S7 60% / 40%; G-S6 vượt 100%, "Lưu" mờ | T8, T13 |
| Ngừng theo dõi B → góp 0, tổng không đổi vì phân bổ | T2, T7, T10, T15 |
| Xoá tài sản → mất phân bổ | T3, T8 |
| Tạm dừng / tiếp tục; nhóm "Tạm dừng · 1" | T5, T9, T10 |
| Hoàn thành ở 85%, phân bổ giữ | T5, T10 |
| Xoá mục tiêu → giải phóng phân bổ | T3, T5, T10, T15 |
| Tab "Mục tiêu" S0: 50,7% / 49,3% | T7, T14, T15 |
| Thẻ tóm tắt G-S1 | T7, T9 |
| Ẩn số tiền ở G-S2 | T9, T10, T11, T12, T14 |
| Lịch sử tiến độ ≤ 6 cột, cột cuối khớp | T2, T8, T10 |
| Database version 7, migration, schema, test | T3 |
| Backup mang theo mục tiêu (F-017) | Chuyển sang F-017 (OQ3) |
| Cổng xanh, độ phủ | Mọi task |
| Kiểm trên máy sáng / tối | T15 |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| SQL của `Migration6To7` lệch schema Room sinh ra (FK, index, `NOT NULL`) | Cao | `runMigrationsAndValidate` trong T3 so với `7.json`; viết SQL từ chính `7.json` |
| `AhaNavHost.kt` (184), `DashboardScreen.kt` (193), `AssetDetailScreen.kt` (176) vượt 200 dòng | Trung bình | Route mục tiêu ở `GoalNavigation.kt` (T9); thẻ, sheet ở file riêng; T14 tách `DashboardContent.kt` nếu cần |
| `combine` ba `Flow` phát lệch nhịp: ngay sau khi sửa, S0 và G-S1 khác nhau trong chốc lát | Thấp | Cùng nguồn `ObserveAssetsUseCase`; test kiểm ở trạng thái ổn định, test luồng chờ bằng `waitUntil` |
| Kiểm M5 ở use case rồi mới ghi: hai lần ghi cùng lúc có thể vượt 100% | Thấp | Một người dùng, một màn tại một thời điểm. Ghi chú trong code, không thêm khoá |
| Sang tháng mới khi màn đang mở: gợi ý nhịp, dòng hạn còn theo tháng cũ | Thấp | Như F-008 / F-010: đọc lại "hôm nay" ở mỗi lần phát; mở lại màn thì đúng |
| T9, T10, T13 ở cỡ L | Trung bình | Tách như ghi trong từng task nếu vượt 5 file code |

## Open Questions

**Đã chốt 2026-12-06 (chủ sản phẩm chọn theo đề xuất ở cả 3 câu):**

1. **Độ dày thanh tiến độ.** Không có token. Bản mẫu vẽ 8px (G-S1, thẻ tóm tắt) và 10px (G-S2); `LinearProgressIndicator` mặc định 4dp.
   - **Đề xuất:** thêm token `size.progressBarHeight = 8dp` (dùng cho cả G-S1 và G-S2) vào `aha-design-tokens.md`, `.json` và `Dimens.kt`, như F-010 đã thêm `trendChartHeight` (T9).
   - Cách khác: dùng 4dp mặc định, không thêm token.
2. **Chiều cao biểu đồ lịch sử tiến độ.** Bản mẫu 120px, gồm cả nhãn tháng.
   - **Đề xuất:** dùng `AhaSize.chartHeight` (100dp) cho phần cột, nhãn "MM/yy" nằm dưới; không thêm token.
   - Cách khác: thêm token 120dp.
3. **Tiêu chí "file backup mang theo mục tiêu và phân bổ".** F-017 chưa làm, nên F-011 không kiểm được.
   - **Đề xuất:** chuyển tiêu chí này sang F-017: khi làm backup, kiểm thêm hai bảng mới. F-011 chỉ cần có schema 7 và migration.
