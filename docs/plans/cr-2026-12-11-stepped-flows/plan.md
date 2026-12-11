# Implementation Plan: CR 2026-12-11 — Luồng thêm tài sản 5 bước, ghi giao dịch 4 bước

**Trạng thái:** Đã duyệt 2026-12-11, chọn theo đề xuất ở cả 3 Open Questions. Đang làm theo `/nxv:build auto` trên `feat/stepped-add-flows` (tạo từ `fix/design-pill-controls`).

Spec (chỉ phần đổi ở CR 2026-12-11): [`f-002`](../../specs/f-002-asset-management/spec.md) rev 4 (luồng thêm, S5, S6, S6c, S6d) · [`f-011`](../../specs/f-011-goals/spec.md) rev 4 (G-S7, bỏ G11) · [`f-013`](../../specs/f-013-transactions/spec.md) rev 3 (luồng ghi mới, TX-S0…TX-S3, T7 thành công tắc, bỏ X8). Bản mẫu: `docs/design/prototype/AddAsset.dc.html`, `RecordTransaction.dc.html`.

## Overview

Hai luồng đang là một màn nhập rồi lưu ngay. CR đổi thành các bước như bản mẫu:

- **Thêm tài sản:** S5 "Chọn loại tài sản" (bước 1/4) → S6 "Thông tin tài sản" (2/4) → G-S7 "Phân bổ vào mục tiêu" (3/4, bỏ qua khi không có mục tiêu `ACTIVE`) → S6c "Xem lại và lưu" (4/4) → S6d "Đã thêm tài sản". Tài sản, mốc định giá đầu tiên và phân bổ lưu trong **một transaction**.
- **Ghi giao dịch mới:** TX-S0 "Chọn tài sản" (1/3, toàn màn) → TX-S1 "Chi tiết giao dịch" (2/3) → TX-S2 "Xem trước tác động" (3/3, công tắc T7 mặc định tắt) → TX-S3 "Đã ghi giao dịch". Mở từ S7 thì vào thẳng bước 2. Giao dịch, giá vốn và mốc T7 (khi bật) lưu trong **một transaction**. Hộp thoại T7 và snackbar "Đã ghi …" bị gỡ.
- **Không đổi:** form sửa tài sản và sửa giao dịch vẫn một màn; D-1 (giao dịch không tự đổi giá trị); F-022 ghi nạp/rút một chạm; schema (database vẫn version 8).

Thứ tự làm:
1. Khung bước dùng chung và hai đường ghi nguyên khối (song song được).
2. Luồng thêm tài sản: khung bước → xem lại + đã thêm → bước mục tiêu.
3. Luồng ghi giao dịch: chọn tài sản + chi tiết → xem trước + đã ghi → gỡ hộp thoại cũ.
4. Nghiệm thu, kiểm trên máy.

## Hiện trạng repo (đã kiểm 2026-12-11 trên `fix/design-pill-controls`, gốc `main` 3e0e45e)

**Dữ liệu**
- `AHA_DATABASE_VERSION = 8` (`core/database/AhaDatabase.kt:24`). Các bảng cần ghi đều có sẵn; CR không đổi schema.
- Room 3 (`room3 = "3.0.3"`). Chưa có chỗ nào dùng transaction xuyên DAO (`withTransaction`, `useWriterConnection`). Mẫu nguyên khối duy nhất là phương thức `@Transaction` mặc định trong một DAO: `AssetDao.insertAssetWithValuation` (`AssetDao.kt:42`), `AssetDao.replaceValuation` (`:113`), `TransactionDao.insertWithCostBasis` (`TransactionDao.kt:49`), `GoalDao.replaceAssetAllocations` (`GoalDao.kt:54`).

**Domain**
- `CreateAssetUseCase(input: NewAssetInput): AssetResult` (`domain/asset/CreateAssetUseCase.kt:13-21`) gọi `assets.create(asset, firstValuation)` (`:48`). Dựng tay ở 3 file (`grep -rln "CreateAssetUseCase(" app/src`).
- `AssetError` là `sealed interface` (`AssetResult.kt:16`); câu lỗi map ở `presentation/asset/form/AssetFormText.kt`.
- `SetAssetAllocationsUseCase(assetId, percents)` cần tài sản đã lưu (`:20`); quy tắc M5 trong `AllocationRules` (`MAX_PERCENT`, `AllocationError`). Danh sách mục tiêu có tiến độ: `ObserveGoalsUseCase` → `GoalSummary(goal, progress, …)`; thứ tự M12: `GoalOrder.active`.
- Tổng tài sản của S0 = `ObserveAssetsUseCase().first().total` (`AssetOverview.total`, chỉ tài sản `TRACKED`; `Dashboard.total` lấy từ đây).
- `RecordTransactionUseCase(assetId, input): TransactionResult` (`:14-38`) ghi qua `transactions.record(tx, costBasisAfter)`, trả `Saved(tx, FollowUpValuation.of(tx, current))`. Dựng tay ở 3 file. `TransactionRepository.record` còn được `RecordSwingAsCashFlowUseCase.kt:41` (F-022) gọi.
- T7 hiện là ghi **riêng**: `TransactionFollowUpViewModel.confirm()` (`:74-84`) đổi `FollowUpValuation` thành `ValuationInput` (`toInput`, `:90-104`) rồi gọi `AddValuationUseCase` (kiểm V1, thay mốc cùng ngày V2 qua `assets.addValuation(valuation, replacingId)`).

**Giao diện**
- Điều hướng: một `NavHost` phẳng, không có nested graph hay `hiltViewModel(parentEntry)`. S5 = `AssetRoutes.ADD` (`AhaNavHost.kt:97-104`), S6 = `AssetRoutes.FORM` `asset/new/{categoryId}` (`:136-147`, lưu xong → S7, `popUpTo(ADD) inclusive`). Ghi giao dịch: `TransactionRoutes.NEW` `transaction/new?assetId={assetId}` (`TransactionNavigation.kt:28-48`); lưu xong đặt `RECORDED_ID` vào entry trước rồi đóng; S0 (`AhaNavHost.kt:43-64` → `DashboardRoute.kt:65`) và S7 (`AssetRoutes.kt:40-53` → `AssetDetailRoute.kt:34,134`) đọc key đó để hiện snackbar và `FollowUpDialog`.
- ViewModel: `AssetFormViewModel` (133 dòng) kế thừa `AssetDraftViewModel` (87), dùng chung với `AssetEditViewModel`. `RecordTransactionViewModel` **198 dòng**, `RecordTransactionState` 116. `AssetFormScreen.kt` **222 dòng**, `AmountTextField.kt` 221 (đã vượt 200 trước CR). `AhaNavHost.kt` 181.
- Chọn tài sản nguồn và tài sản nhận đều qua `AssetPickerSheet` (`RecordTransactionRoute.kt`). `AssetListItem(asset, current, platformName, staleDays)` đủ dữ liệu cho chấm màu (`categoryColor(asset.categoryId)`), "{q} {đơn vị}" (`current.quantity`, `asset.unit`).
- Có sẵn: `AhaTopAppBar(title, onBack, actions, navigationIcon, navigationLabel)`, `MoneyText`, `categoryColor`, `AhaChoiceChip`, `AhaSegmentedSwitch` (PR pill, chưa merge). Chưa có thanh dưới cố định dùng chung: S6 và TX-S1 đặt `Button` trong `Scaffold`.

**Test**
- Luồng: `AddAssetFlowTest`, `TransactionAcceptanceFlowTest` (+ `TransactionFlowSample`): `@HiltAndroidTest`, Robolectric, `createAndroidComposeRule<MainActivity>()`, DB trong bộ nhớ (`InMemoryDatabaseModule`).
- ViewModel: `MainDispatcherRule`, fake `InMemoryAssetRepository`, `InMemoryGoalRepository`, `InMemoryTransactionRepository`, `fixedAssetClock`, `sequentialIds()`. DAO: `TransactionDaoTest`, `GoalDaoTest` (Room thật trong bộ nhớ).
- Test mã hoá luật cũ, sẽ đỏ và phải sửa trước: `AddAssetFlowTest:64`, `AssetFormScreenTest:194,206`, `TransactionAcceptanceFlowTest:105,123,142,162`, `RecordTransactionScreenTest:83`, `RecordTransactionViewModelTest:168`, `AssetPickerSheetTest`; xoá cùng code: `FollowUpDialogTest`, `TransactionFollowUpViewModelTest`, phần dựng `TransactionFollowUpViewModel` ở `AssetDetailScreenTest:485`.

## Architecture Decisions

- **Mỗi luồng là một route, các bước là trạng thái của một ViewModel.** S6 → G-S7 → S6c → S6d nằm trong route `asset/new/{categoryId}`; TX-S0 → TX-S3 nằm trong route `transaction/new?assetId=`. ViewModel giữ `step`, `BackHandler` lùi bước. Lý do: dữ liệu giữ nguyên khi lùi mà không cần nested graph hay ViewModel chia sẻ (repo chưa có mẫu nào); "S5 → S6c rời back stack" chỉ là `popUpTo(ADD) inclusive`. S5 vẫn là route riêng vì có lối tạo nhóm mới (`CategoryRoutes.NEW_TO_PICK`) quay về S6.
- **Ghi nguyên khối bằng một phương thức `@Transaction` của DAO**, theo mẫu có sẵn, không thêm lớp bọc transaction mới:
  - `AssetDao.insertAssetWithValuation(asset, valuation, allocations: List<GoalAllocationEntity>)` (thêm `@Insert insertAllocations`).
  - `TransactionDao.insertWithCostBasis(transaction, costBasis, valuation: ValuationEntity? = null, replacingValuationId: String? = null)` (thêm `@Insert` / `DELETE` cho `valuation`).
- **Kiểm phân bổ ở use case tạo tài sản:** `CreateAssetUseCase(input, allocations: Map<String, Int> = emptyMap())` kiểm M5 (1–100, Σ ≤ 100, mục tiêu tồn tại và `ACTIVE`) bằng `AllocationRules`; sai → `AssetResult.Invalid(setOf(AssetError.AllocationRejected))`. G-S7 kiểm trước trên màn, use case là chốt cuối.
- **T7 vào trong use case ghi:** `RecordTransactionUseCase(assetId, input, applyFollowUp: Boolean = false)`; bật thì dựng mốc từ `FollowUpValuation` (V1 qua `ValuationRules.validate`, thay mốc cùng ngày V2) và ghi cùng transaction. `Saved` thêm `valuation: Valuation?` cho TX-S3. `toInput()` chuyển từ `TransactionFollowUpViewModel` vào domain (`FollowUpValuation.toValuationInput()`). Gợi ý cho TX-S2 lấy từ `PreviewFollowUpUseCase(assetId, input): FollowUpValuation?`, cùng phép tính `FollowUpValuation.of`, không ghi gì.
- **Khung bước dùng chung ở `core/designsystem`:** `AhaStepScaffold` (dòng "Bước n/N" hoặc "Ghi giao dịch · Bước n/N", tiêu đề, nút đóng/quay lại, thanh tiến độ N đoạn, thanh dưới cố định) và `AhaDoneLayout` (dấu tích trong vòng `primaryContainer`, tiêu đề, dòng phụ, thẻ, hai nút). Hai luồng đều dùng.
- **Mỗi file code dưới 200 dòng.** `AssetFormScreen.kt` (222) và `RecordTransactionViewModel.kt` (198) được tách trước khi thêm bước (prefactor trong T4 và T7).
- **Ngoài phạm vi:** giữ bản nháp qua lúc app bị hệ thống huỷ (hôm nay S6 và TX-S1 cũng không giữ); các control khác chưa đổi sang pill (lịch sử, CashFlowCard); scrim của 9 sheet còn lại.

## Sơ đồ phụ thuộc

| Wave | Task | Blocked by | Song song với |
|---|---|---|---|
| 1 | T1 Khung bước dùng chung | — | T2, T3 |
| 1 | T2 Tạo tài sản kèm phân bổ, một transaction | — | T1, T3 |
| 1 | T3 Ghi giao dịch kèm mốc T7, một transaction | — | T1, T2 |
| 2 | T4 S5 và S6 trong khung bước | T1 | T7 |
| 2 | T7 TX-S0 và TX-S1 trong khung bước | T1 | T4 |
| 3 | T5 S6c Xem lại và S6d Đã thêm | T4 | T8 |
| 3 | T8 TX-S2 Xem trước và TX-S3 Đã ghi | T3, T7 | T5 |
| 4 | T6 G-S7 Phân bổ vào mục tiêu | T2, T5 | T9 |
| 4 | T9 Gỡ hộp thoại T7 và key `RECORDED_ID` | T8 | T6 |
| 5 | T10 Nghiệm thu, kiểm trên máy | T6, T9 | — |

Critical path: T1 → T4 → T5 → T6 → T10 (song song: T3 → T8 → T9).

T4 và T7 cùng sửa `strings.xml`: làm song song thì gộp cẩn thận; ngoài ra không chung file.

## Task List

### Phase 1: Nền

#### Task 1: Khung bước dùng chung

**Description:** Thêm vào `core/designsystem`:
- `AhaStepScaffold(eyebrow: String?, title: String, step: Int?, stepCount: Int?, navigation: Close | Back, onNavigate, bottomBar: @Composable () -> Unit, content)`. Thanh tiến độ N đoạn: đoạn ≤ `step` màu `primary`, còn lại `outlineVariant`. Thanh dưới cố định: nền `background`, đường kẻ trên `outlineVariant`. Nội dung cuộn riêng.
- `AhaDoneLayout(title, subtitle, card: @Composable () -> Unit, primary: label + onClick, secondary: label + onClick)`: không thanh trên; dấu tích trong vòng `primaryContainer`.

Chỉ dùng token theme (`AhaSpace`, `AhaRadius`, `AhaSize`, `colorScheme`).

**Acceptance criteria:**
- [x] "Bước 2/4" và tiêu đề hiện; thanh tiến độ đọc được bằng trình đọc màn hình là bước 2 trên 4 (`ProgressBarRangeInfo` hoặc mô tả).
- [x] Nội dung 40 dòng cuộn đến cuối mà nút ở thanh dưới vẫn hiện, không bị đẩy ra ngoài.
- [x] `step = null` (form sửa) → không có dòng bước và thanh tiến độ.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.core.designsystem.*"`, rồi `spotlessCheck`.

**Blocked by:** None — can start now.

**Files likely touched:** `core/designsystem/AhaStepScaffold.kt`, `AhaDoneLayout.kt` (mới). Test: `AhaStepScaffoldTest`, `AhaDoneLayoutTest` (mới).

**Estimated scope:** S.

**Kết quả:** `AhaStepScaffold(title, onNavigate, bottomBar, progress: StepProgress?, navigation: StepNavigation)` và `AhaDoneLayout(title, subtitle, primary…, secondary…, card)`. Thêm token `size.stepBarHeight` 4dp, `size.doneBadge` 72dp (JSON, doc, `AhaSize`) và icon `ic_check`. `AhaStepScaffoldTest` 5 test, `AhaDoneLayoutTest` 2 test. Toàn bộ 2039 test xanh.

#### Task 2: Tạo tài sản kèm phân bổ trong một transaction

**Description:**
- `AssetDao`: `@Insert insertAllocations(List<GoalAllocationEntity>)`; `insertAssetWithValuation` nhận thêm `allocations` và chèn sau mốc định giá.
- `AssetRepository.create(asset, firstValuation, allocations: Map<String, Int> = emptyMap(), now: Long)`; `RoomAssetRepository` và fake `InMemoryAssetRepository` theo (đếm: `grep -rln "override suspend fun create(" app/src` → 4 file, chỉ 2 là của tài sản).
- `CreateAssetUseCase(input, allocations = emptyMap())`: thêm phụ thuộc `GoalRepository`; kiểm M5 bằng `AllocationRules`; lỗi → `AssetError.AllocationRejected`. `AssetFormText.kt` thêm câu cho lỗi này (đếm `when` trên `AssetError`: `grep -rln "AssetError.UnitInvalid" app/src/main` → 4 file, `AssetValidation`, `AssetEditRules`, `ImportValidator` không cần nhánh mới nếu không dùng `when` vét cạn; kiểm khi biên dịch).
- Ba chỗ dựng tay `CreateAssetUseCase(` thêm tham số `goals`.

**Acceptance criteria:**
- [x] Lưu "Sổ tiết kiệm A" 200tr với `{Quỹ khẩn cấp: 60, Mua xe: 40}` → có tài sản, một mốc, hai phân bổ.
- [x] Phân bổ trỏ tới mục tiêu không tồn tại (lỗi khoá ngoại ở DAO) → không có tài sản, không mốc, không phân bổ (test DAO với Room trong bộ nhớ).
- [x] Σ 101%, mục tiêu `PAUSED`, phần trăm 0 hoặc 101 → `Invalid(AllocationRejected)`, không ghi gì. Không truyền `allocations` → hành vi như cũ (test cũ của `CreateAssetUseCaseTest` vẫn xanh).

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.asset.*" --tests "com.aha.wealth.data.asset.*"`, rồi cổng đầy đủ (Kover `domain` + `data`).

**Blocked by:** None — can start now.

**Files likely touched:** `data/asset/AssetDao.kt`, `data/asset/RoomAssetRepository.kt`, `domain/asset/AssetRepository.kt`, `domain/asset/CreateAssetUseCase.kt`, `domain/asset/AssetResult.kt`, `presentation/asset/form/AssetFormText.kt`. Test: `InMemoryAssetRepository`, `CreateAssetUseCaseTest`, `AssetDaoTest`.

**Estimated scope:** M (6 file code; nếu vượt, tách phần `AssetFormText` sang T6).

**Kết quả:** `AssetDao.insertAssetWithValuation(asset, valuation, allocations = emptyList())` + `insertGoalAllocations`; `AssetRepository.create(asset, firstValuation, allocations: Map<String, Int> = emptyMap())`, phân bổ lấy `createdAt` của tài sản. `CreateAssetUseCase(input, allocations)` thêm phụ thuộc `GoalRepository`, lỗi `AssetError.AllocationRejected` (không có ô, không có câu: G-S7 chặn trước). Không cần tham số `now` như plan ghi. Test: 2 test DAO (lưu cùng nhau; phân bổ hỏng thì không còn tài sản, mốc — bỏ `@Transaction` làm test này đỏ), 2 test use case. 2043 test xanh, Kover đạt.

#### Task 3: Ghi giao dịch kèm mốc T7 trong một transaction

**Description:**
- `TransactionDao.insertWithCostBasis(transaction, costBasis, valuation: ValuationEntity? = null, replacingValuationId: String? = null)`: giá vốn → giao dịch → (xoá mốc bị thay) → mốc mới, một `@Transaction`.
- `TransactionRepository.record(tx, costBasis, valuation: Valuation? = null, replacingValuationId: String? = null)`; `RoomTransactionRepository`, `InMemoryTransactionRepository` theo. `RecordSwingAsCashFlowUseCase` không đổi (giá trị mặc định).
- `FollowUpValuation.toValuationInput()` (domain, chuyển từ `TransactionFollowUpViewModel.toInput`).
- `RecordTransactionUseCase(assetId, input, applyFollowUp = false)`: bật và có gợi ý → kiểm V1, dựng mốc (`ValuationInput.toValuation`), `replacingValuationId` = mốc cùng ngày (V2), ghi chung. `TransactionResult.Saved` thêm `valuation: Valuation?`.
- `PreviewFollowUpUseCase(assetId, input): FollowUpValuation?`: dựng giao dịch tạm, trả `FollowUpValuation.of(tx, current)`, không ghi.

**Acceptance criteria:**
- [x] FPT 1.000 cp, mốc 01/12 85.000: Mua 100 × 90.000 phí 13.500, `applyFollowUp = true` → mốc 1.100 × 90.000 = 99tr ngày giao dịch, giá vốn 89.013.500; `false` → giá trị vẫn 85tr, giá vốn 89.013.500.
- [x] Mua ngày 30/11 (trước mốc 01/12), bật → mốc 01/12 bị thay bằng 1.100 × 85.000 (ghi bù). Nạp 10tr vào Quỹ mở B 50tr, bật → mốc 60tr.
- [x] Mốc mới không chèn được (test DAO: id mốc trùng) → không có giao dịch, giá vốn giữ nguyên, mốc cũ còn.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.transaction.*" --tests "com.aha.wealth.data.transaction.*"`, rồi cổng đầy đủ.

**Blocked by:** None — can start now.

**Files likely touched:** `data/transaction/TransactionDao.kt`, `data/transaction/RoomTransactionRepository.kt`, `domain/transaction/TransactionRepository.kt`, `RecordTransactionUseCase.kt`, `FollowUpValuation.kt`, `PreviewFollowUpUseCase.kt` (mới), `TransactionResult.kt`. Test: `InMemoryTransactionRepository`, `RecordTransactionUseCaseTest`, `PreviewFollowUpUseCaseTest` (mới), `TransactionDaoTest`.

**Estimated scope:** M (7 file code nhưng mỗi file đổi vài dòng; nếu nặng, tách `PreviewFollowUpUseCase` sang T8).

**Kết quả:** `TransactionDao.insertWithCostBasis(tx, costBasis, valuation = null, replacingValuationId = null)`; `TransactionRepository.record` thêm hai tham số mặc định (F-022 không đổi). Đơn giản hơn plan: không đi qua `ValuationInput` mà dựng mốc thẳng bằng `FollowUpValuation.toValuation(assetId, id, createdAt)`; gợi ý trước khi lưu là `RecordTransactionUseCase.followUpFor(assetId, input)` thay cho use case riêng, để `RecordTransactionViewModel` không thêm phụ thuộc. `TransactionResult.Saved` thêm `valuation`. Test: 5 test use case, 2 test DAO (bỏ `@Transaction` làm 2 test đỏ). 2050 test xanh, Kover đạt.

### Checkpoint: Nền
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug` xanh.
- [x] Chưa có thay đổi người dùng thấy được; mọi test cũ còn xanh.

### Phase 2: Luồng thêm tài sản

#### Task 4: S5 và S6 trong khung bước

**Description:**
- Prefactor: tách `AssetFormScreen.kt` (222 dòng) thành phần khung và phần thân trường nhập, không đổi hành vi (test hiện có xanh).
- S5 dùng `AhaStepScaffold`: "Bước 1/4", "Chọn loại tài sản", nút đóng, thanh dưới "Chọn một loại để tiếp tục".
- S6 khi thêm: "Bước 2/4", "Thông tin tài sản", nút quay lại (về S5, "Bỏ thay đổi?" khi đã nhập như cũ), nút "Tiếp tục" ở thanh dưới. Khi sửa: "Sửa tài sản", "Lưu", không bước, không thanh tiến độ.
- `AssetFormViewModel` thêm `step` (`DETAILS`, `GOALS`, `REVIEW`, `DONE`) trong file state riêng. Ở task này "Tiếp tục" kiểm như "Lưu" cũ và **vẫn lưu → S7** cho đến T5, để mỗi task giữ app chạy được.

**Acceptance criteria:**
- [x] S5 hiện "Bước 1/4", "Chọn loại tài sản", "Chọn một loại để tiếp tục"; chạm "Tiền gửi" → S6 "Bước 2/4", "Thông tin tài sản", nút "Tiếp tục".
- [x] Bấm "Tiếp tục" khi tên trống → "Nhập tên tài sản" như cũ, không rời bước 2.
- [x] Form sửa (S7 → Sửa) không có dòng bước, tiêu đề "Sửa tài sản", nút "Lưu" (`AssetEditScreenTest` xanh).

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.asset.*"`, rồi cổng đầy đủ.

**Blocked by:** T1.

**Files likely touched:** `presentation/asset/category/CategoryPickerScreen.kt`, `presentation/asset/form/AssetFormScreen.kt` (+ file tách ra), `AssetFormViewModel.kt`, `AddAssetStep.kt` (mới), `res/values/strings.xml`. Test: `AssetFormScreenTest:194,206`, `AssetFormViewModelTest`, `CategoryPickerScreenTest`.

**Estimated scope:** M.

**Kết quả:** S5 và S6 dùng `AhaStepScaffold` (thêm tham số `actions` cho nút "Quản lý nhóm" của S5). Thân form tách sang `AssetFormBody.kt`; `AssetFormScreen.kt` 222 → 164 dòng. `AmountKeypadHost` bọc cả khung để nút ở thanh dưới vẫn gọi được `commitAmountsThen`. Form sửa cũng có nút "Lưu" ở thanh dưới cố định. `step` trong ViewModel để sang T5, nơi nó có việc. 9 test luồng cũ (thêm tài sản, nhóm, Tổng quan) đổi từ cuộn tới "Lưu" sang bấm "Tiếp tục" / "Lưu" ở thanh dưới; 3 test mới. 2053 test xanh.

#### Task 5: S6c "Xem lại và lưu" và S6d "Đã thêm tài sản"

**Description:**
- "Tiếp tục" ở S6 → S6c (bước mục tiêu đến ở T6). S6c: thẻ tóm tắt theo spec (Loại tài sản, Tên, Nền tảng, Số lượng / Giá hiện tại 1 {đơn vị} hoặc "NAV / CCQ hiện tại", Giá trị hiện tại, Ngày định giá "dd/MM/yyyy · nhập tay", Giá vốn khi có, Mục tiêu "Chưa phân bổ"); thẻ "Tác động sau khi lưu" "Tổng tài sản" `{tổng} → {tổng + giá trị}`, "▲ +{giá trị}" màu `gain`. Tổng lấy từ `ObserveAssetsUseCase().first().total`. Số tiền qua `MoneyText`.
- "Lưu tài sản" → `CreateAssetUseCase` → S6d. Quay lại ở S6c → S6 giữ dữ liệu.
- S6d (`AhaDoneLayout`): "Đã thêm tài sản", "{tên} · {giá trị}", "Tổng tài sản mới", "Chưa phân bổ vào mục tiêu nào". "Về Tổng quan" → S0; "Thêm tài sản khác" → S5 mới. Nút quay lại hệ thống → màn đã mở luồng (`popBackStack(ADD, inclusive = true)`).
- `AhaNavHost` bỏ điều hướng lưu xong → S7 (`:140`).

**Acceptance criteria:**
- [x] Tổng hiện tại 335tr, thêm "Sổ tiết kiệm 12 tháng" 200tr → S6c "335.000.000 ₫ → 535.000.000 ₫", "▲ +200.000.000 ₫"; chưa có gì được lưu trước khi bấm "Lưu tài sản".
- [x] "Lưu tài sản" → S6d "Sổ tiết kiệm 12 tháng · 200.000.000 ₫", "Tổng tài sản mới" 535tr; "Về Tổng quan" về S0; mở từ S4 rồi bấm quay lại hệ thống ở S6d → về S4, không về S5/S6.
- [x] "Thêm tài sản khác" → S5 "Bước 1/4", ô trống. Bật ẩn số tiền → S6c, S6d che số tiền.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.asset.*"` (`AddAssetFlowTest` sửa trước theo luồng mới, đỏ rồi xanh), rồi cổng đầy đủ.

**Blocked by:** T4.

**Files likely touched:** `presentation/asset/form/AddAssetReview.kt`, `AddAssetDone.kt` (mới), `AssetFormViewModel.kt`, `core/navigation/AhaNavHost.kt`, `res/values/strings.xml`. Test: `AddAssetFlowTest:64`, `AssetFormViewModelTest`, `AddAssetReviewTest` (mới).

**Estimated scope:** M.

**Kết quả:** `AddAssetStep { DETAILS, REVIEW }` ("Đã thêm" là trạng thái `savedAssetId != null`, không phải một bước). `AssetFormViewModel.next()` kiểm như "Lưu" rồi lấy tổng từ `ObserveAssetsUseCase` (phụ thuộc mới); `back()` lùi bước, ở bước 2 thì hỏi "Bỏ thay đổi?". Lưu ở S6c mà use case trả lỗi (tên trùng, nhóm vừa lưu trữ) → về S6 kèm lỗi. `AssetFormRoute(onExit, onOverview, onAddAnother, onLeave, …)`; `AhaNavHost` bỏ lối lưu xong → S7. Test: 4 test ViewModel, 3 test S6c/S6d (`AddAssetReviewTest`, gồm ẩn số tiền), `AddAssetFlowTest` viết lại 3 luồng; 4 test luồng khác (nhóm, Tổng quan) đi qua S6c. 2060 test xanh, Kover đạt.

#### Task 6: G-S7 "Phân bổ vào mục tiêu"

**Description:**
- Có mục tiêu `ACTIVE` → "Tiếp tục" ở S6 sang G-S7 (bước 3/4); không có → thẳng S6c, thanh tiến độ vẫn 4 đoạn.
- G-S7: câu dẫn; mỗi mục tiêu `ACTIVE` (thứ tự `GoalOrder.active`) một dòng: ô đánh dấu, tên, "Đang có {đã có} / {đích}" (từ `ObserveGoalsUseCase`). Đánh dấu → ô "Phần trăm phân bổ" (số nguyên 1–100, hậu tố "%") và "≈ {số tiền}". Thẻ tổng: "Giá trị tài sản", "Đã phân bổ {Σ}% · ≈ {số tiền}", "Chưa phân bổ {100 − Σ}%". Σ > 100 → câu lỗi màu `error`, "Tiếp tục" mờ; ô đánh dấu để trống → "Nhập số nguyên từ 1 đến 100." khi bấm. "Bỏ qua" bỏ hết phân bổ → S6c.
- Trạng thái bước tách thành lớp thuần (`GoalStepState`) để test không cần Compose.
- S6c: dòng "Mục tiêu" mỗi mục tiêu "{tên} {p}%". S6d: "Đã phân bổ {Σp}% vào {n} mục tiêu". "Lưu tài sản" truyền `allocations` cho `CreateAssetUseCase` (T2).

**Acceptance criteria:**
- [x] Có "Quỹ khẩn cấp" (`ACTIVE`) và "Mua xe" (`PAUSED`): G-S7 chỉ có "Quỹ khẩn cấp"; đánh dấu, gõ 60 với tài sản 200tr → "≈ 120.000.000 ₫", "Chưa phân bổ 40%"; lưu → G-S2 của Quỹ khẩn cấp có tài sản 60%.
- [x] Hai mục tiêu 60 + 50 → "Tổng phân bổ vượt 100%. Giảm ở một mục tiêu.", "Tiếp tục" mờ; đánh dấu mà để trống → "Nhập số nguyên từ 1 đến 100.".
- [x] "Bỏ qua" sau khi đã đánh dấu → S6c "Chưa phân bổ", S6d "Chưa phân bổ vào mục tiêu nào", không có phân bổ trong DB. Quay lại từ S6c → G-S7 còn ô đã đánh dấu. Ẩn số tiền → che "Đang có …", "≈ …", "Giá trị tài sản"; không che %.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.asset.*" --tests "com.aha.wealth.presentation.goal.*"`, rồi cổng đầy đủ.

**Blocked by:** T2, T5.

**Files likely touched:** `presentation/asset/form/AddAssetGoalsStep.kt`, `GoalStepState.kt` (mới), `AssetFormViewModel.kt`, `AddAssetReview.kt`, `AddAssetDone.kt`, `res/values/strings.xml`. Test: `GoalStepStateTest`, `AddAssetGoalsStepTest` (mới), `AddAssetFlowTest`.

**Estimated scope:** M (sát L; nếu vượt 5 file code, tách dòng "Mục tiêu" ở S6c/S6d thành task riêng).

**Kết quả:** `AddAssetStep { DETAILS, GOALS, REVIEW }`. Trạng thái bước là lớp thuần `GoalStep` (+ `GoalChoice`) trong `GoalStep.kt`, không phải `GoalStepState.kt`; màn là `AddAssetGoals.kt`. `AssetFormViewModel` dùng `ObserveGoalsUseCase` (thay `ObserveAssetsUseCase`, cho cả tổng S0 lẫn danh sách mục tiêu `ACTIVE` đúng thứ tự). Thẻ tổng theo bản mẫu: ba dòng nhãn trái / số phải. Ô % dùng lại `PercentField` của G-S6, dòng "≈" qua bộ định dạng có che. Để `AssetFormViewModel.kt` dưới 200 dòng (211 → 197): dùng lại `decimal()` sẵn có ở `ValuationSheetInput.kt` thay cho bản sao riêng. Test: 5 `GoalStepTest`, 4 ViewModel, 4 `AddAssetGoalsTest` (gồm ẩn số tiền), 2 dòng mục tiêu ở S6c/S6d, 3 `AddAssetGoalsFlowTest` trên DB thật (đúng 3 tiêu chí G-S7 của F-011 rev 4). Đột biến (bỏ phân bổ khi lưu; bật "Tiếp tục" khi vượt 100%) làm 4 test đỏ. 2078 test xanh, Kover đạt.

### Checkpoint: Luồng thêm tài sản
- [x] Cổng đầy đủ xanh (2078 test, Kover, lint, assemble, R8).
- [x] Đi tay trên máy: thêm → S0; có / không có mục tiêu `ACTIVE` (S4 trống không đi được vì máy đã có tài sản; test luồng phủ).
- [ ] Người dùng xem trước khi làm luồng giao dịch.

### Phase 3: Luồng ghi giao dịch

#### Task 7: TX-S0 "Chọn tài sản" và TX-S1 trong khung bước

**Description:**
- Prefactor: tách `RecordTransactionViewModel` (198 dòng) phần chọn tài sản / bước ra file riêng, không đổi hành vi.
- Ghi mới mở từ S0 → TX-S0 (bước 1/3, nút đóng): ô tìm bo tròn có kính lúp "Tìm theo tên hoặc nền tảng" (`TextSearch.fold`), thẻ danh sách `TRACKED` có chấm màu nhóm, tên, nền tảng, giá trị, "{q} {đơn vị}" hoặc "Số dư"; trống "Không tìm thấy tài sản phù hợp."; thanh dưới "Chọn tài sản có giao dịch". Chạm dòng → TX-S1.
- TX-S1 (bước 2/3, "Chi tiết giao dịch"): thẻ tài sản (chấm màu, tên, "{số đang có} · {giá trị}"); đến từ TX-S0 có "Đổi" (`accentText`) → TX-S0, dữ liệu đã nhập giữ. Mở từ S7 → bắt đầu ở bước 2, nút đóng, không "Đổi".
- Tài sản nhận (chuyển nội bộ) vẫn dùng `AssetPickerSheet`. Ở task này nút vẫn "Lưu giao dịch" như cũ cho đến T8.
- Sửa giao dịch: không đổi ("Sửa giao dịch", nút đóng, không bước).

**Acceptance criteria:**
- [x] Từ S0 "Thêm mới" → "Ghi giao dịch" → "Ghi giao dịch · Bước 1/3", "Chọn tài sản"; gõ "quy mo" → còn "Quỹ mở B"; gõ "zzz" → "Không tìm thấy tài sản phù hợp.". Dòng FPT có "1.000 cổ phiếu", Vietcombank có "Số dư".
- [x] Chạm FPT → "Bước 2/3", thẻ FPT có "Đổi", chip Mua, Bán, Nhận lãi, Nhận cổ tức, Phí, Khác; "Đổi" → TX-S0, chọn lại FPT → loại đã chọn còn nguyên.
- [x] Từ S7 của FPT "Ghi giao dịch" → thẳng "Bước 2/3", không có "Đổi".

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.transaction.*"`, rồi cổng đầy đủ.

**Blocked by:** T1.

**Files likely touched:** `presentation/transaction/RecordTransactionViewModel.kt` (+ file tách ra), `RecordTransactionScreen.kt`, `RecordTransactionRoute.kt`, `ChooseAssetStep.kt` (mới), `res/values/strings.xml`. Test: `RecordTransactionScreenTest`, `RecordTransactionViewModelTest`, `AssetPickerSheetTest`, `ChooseAssetStepTest` (mới).

**Estimated scope:** M.

**Kết quả:** Prefactor: phần dựng nháp khi sửa thành hàm thuần `AssetTransaction.toDraft()` (`RecordTransactionState.kt`), ViewModel 198 → 181 dòng, test cũ xanh trước khi đổi hành vi. `RecordStep { CHOOSE, DETAILS }` trong state; ghi mới không kèm tài sản bắt đầu ở `CHOOSE`. `changeAsset()` ("Đổi") và `back()` (TX-S1 → TX-S0 khi tài sản chọn ở TX-S0, ngược lại thì rời luồng, hỏi "Bỏ thay đổi?" nếu đã gõ). TX-S0 là `ChooseAssetStep.kt` (tên file khác plan: không có "Screen" vì không phải route riêng). TX-S1 vào `AhaStepScaffold`; "Lưu giao dịch" ghim ở thanh dưới; thẻ tài sản thay ô "Tài sản"; sheet chọn tài sản chỉ còn cho "Chuyển đến". Test: 2 ViewModel, 3 `ChooseAssetStepTest` (gồm ẩn số tiền), 2 màn TX-S1 thay test cũ "lưu khi chưa chọn tài sản" (quy tắc cũ), 2 luồng trên DB thật; 6 lần bấm "Lưu giao dịch" đổi từ cuộn sang bấm thẳng. Đột biến ("Đổi" luôn hiện; quay lại luôn đóng) làm test đỏ. 2086 test xanh, Kover đạt. Còn lại: lỗi `AssetMissing` không còn chỗ hiện trên TX-S1 (chỉ xảy ra khi tài sản mở từ S7 bị xoá giữa chừng).

#### Task 8: TX-S2 "Xem trước tác động" và TX-S3 "Đã ghi giao dịch"

**Description:**
- TX-S1 ghi mới: nút "Xem trước tác động" kiểm lỗi như "Lưu giao dịch" cũ → TX-S2. Sửa: giữ "Lưu giao dịch".
- TX-S2: ngày, "{loại} · {tài sản}" (chuyển nội bộ "{nguồn} → {đích}"); thẻ giao dịch ("{q} {đơn vị} × {giá}", "Phí và thuế", "Tổng" / "Số tiền", "Ghi chú"); ô viền `outline` có biểu tượng thông tin: câu T5 và dòng giá vốn; công tắc T7 (4 biến thể, gợi ý từ `PreviewFollowUpUseCase`), mặc định tắt; chân trang "Giao dịch là nhật ký, không tự đổi giá trị hiện tại của tài sản."; nút "Ghi giao dịch" → `RecordTransactionUseCase(…, applyFollowUp)`.
- TX-S3 (`AhaDoneLayout`): "Đã ghi giao dịch", "{loại} · {tài sản}"; công tắc bật → "Đã lưu giá trị {giá trị} ngày dd/MM/yyyy"; luôn "Có thể sửa hoặc huỷ giao dịch này trong Lịch sử.". Mở từ S0: "Về Tổng quan" / "Ghi giao dịch khác" → TX-S0. Mở từ S7: "Về chi tiết tài sản" / "Ghi giao dịch khác" → TX-S1 cùng tài sản. Quay lại hệ thống → màn đã mở luồng.

**Acceptance criteria:**
- [x] FPT: Mua 100 × 90.000 phí 13.500 → TX-S1 "Giá vốn: 80.000.000 ₫ → 89.013.500 ₫"; "Xem trước tác động" → công tắc "Cập nhật số lượng thành 1.100 cổ phiếu" tắt; bật → "Ghi giao dịch" → TX-S3 "Đã lưu giá trị 99.000.000 ₫ ngày …" → "Về chi tiết tài sản" → S7 99.000.000 ₫, giá vốn 89.013.500 ₫.
- [x] Để tắt → TX-S3 không có dòng "Đã lưu giá trị"; S7 vẫn 85.000.000 ₫. Ngày 30/11 → công tắc "Cộng vào số lượng hiện tại". Nạp 10tr Quỹ mở B → "Cập nhật giá trị thành 60.000.000 ₫". Phí / Khác → không có công tắc.
- [x] Chuyển nội bộ 20tr Vietcombank → Quỹ mở B → ô thông tin "Tính là nạp vào phần đầu tư."; quay lại từ TX-S2 → TX-S1 còn dữ liệu.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.transaction.*"` (`TransactionAcceptanceFlowTest:105,123,142,162` sửa trước, đỏ rồi xanh), rồi cổng đầy đủ.

**Blocked by:** T3, T7.

**Files likely touched:** `presentation/transaction/PreviewStep.kt`, `RecordedStep.kt` (mới), `RecordTransactionViewModel.kt` (hoặc file tách ở T7), `core/navigation/TransactionNavigation.kt`, `res/values/strings.xml`. Test: `PreviewStepTest` (mới), `RecordTransactionViewModelTest:168`, `TransactionAcceptanceFlowTest`.

**Estimated scope:** M (sát L).

**Kết quả:** Prefactor: việc đọc tài sản, tài sản nhận và giao dịch cần sửa gom vào `TransactionAssets` (ViewModel 196 → 159 dòng). `RecordStep.PREVIEW`; `preview()` kiểm như "Lưu" rồi lấy gợi ý T7 bằng `RecordTransactionUseCase.followUpFor` (không có `PreviewFollowUpUseCase` riêng, đã nói ở T3), công tắc tắt mỗi lần vào; `save()` truyền `applyFollowUp`; lỗi từ use case đưa về TX-S1. Câu T5 dùng chung luật với giao dịch đã lưu: `CashFlowClassifier.of(type, externalMoney, …)`. Màn: `PreviewStep.kt` + `PreviewParts.kt` (thẻ giao dịch, ô thông tin) + `FollowUpSwitch.kt` (4 biến thể), `RecordedStep.kt` (TX-S3 trên `AhaDoneLayout`). Route: ghi mới xong hiện TX-S3, sửa xong đóng màn; "Ghi giao dịch khác" mở lại route với cùng `assetId` (thay route cũ khỏi back stack). Route ghi mới không còn đặt `RECORDED_ID`; phần đọc và hộp thoại gỡ ở T9. `TransactionSaved.followUp` không còn ai đọc nên bỏ; thêm `valuation`. Test: 3 ViewModel, 8 `PreviewStepTest` (gồm TX-S3 và ẩn số tiền), 4 test luồng mới/viết lại (mua FPT bật công tắc, để tắt, "Ghi giao dịch khác" từ S7 và từ S0 cùng nút quay lại), test chuyển nội bộ thêm bước xem trước và quay lại giữ dữ liệu, `ReportsAcceptanceFlowTest` đi qua TX-S2/TX-S3. Đột biến (công tắc bật sẵn; bỏ qua công tắc khi ghi) làm 3 test đỏ. 2100 test xanh, Kover đạt. Một lần chạy cả bộ, `StaleDataFlowTest.aValuationOfTodayOnTheDetailClearsTheMarkAndTheBanner` đỏ rồi xanh 3/3 khi chạy riêng và xanh ở lần chạy cả bộ sau: test chập chờn có sẵn (kiểm ngay sau snackbar, không chờ dải biến mất), không thuộc CR này.

#### Task 9: Gỡ hộp thoại T7 và key `RECORDED_ID`

**Description:** Sau T8, hộp thoại và snackbar "Đã ghi …" không còn đường vào. Xoá phần code do CR này làm thừa:
- `FollowUpDialog.kt`, `TransactionFollowUpViewModel.kt`, `TransactionRoutes.RECORDED_ID` và chỗ đọc ở `AhaNavHost.kt:43-64`, `AssetRoutes.kt:40-53`, `TransactionNavigation.kt:40-43`, `AssetDetailRoute.kt:34,134`, `DashboardRoute.kt:65`.
- Chuỗi chỉ `FollowUpDialog` dùng: `transaction_recorded`, các `follow_up_*` (12 chuỗi; kiểm lại từng chuỗi bằng `grep -rn "R.string.<tên>" app/src` trước khi xoá).
- Test: `FollowUpDialogTest`, `TransactionFollowUpViewModelTest`, phần dựng ở `AssetDetailScreenTest:485`.

**Acceptance criteria:**
- [x] `grep -rn "FollowUpDialog\|TransactionFollowUpViewModel\|RECORDED_ID" app/src` rỗng.
- [x] Sửa giao dịch vẫn đóng màn sau khi lưu; F-022 "Ghi nạp" ở S9 vẫn ghi và hiện "Đã ghi nạp …" (test F-022 hiện có xanh).
- [x] `lintDebug` không có cảnh báo chuỗi thừa mới.

**Verification:** cổng đầy đủ.

**Blocked by:** T8.

**Files likely touched:** 5 file code ở trên + `strings.xml`; xoá 2 file code và 2 file test.

**Estimated scope:** S (xoá là chính).

**Kết quả:** Xoá `FollowUpDialog.kt`, `TransactionFollowUpViewModel.kt` (gồm `FollowUpOffer`, `FollowUpMessage`, `FollowUpState`), `TransactionRoutes.RECORDED_ID` và chỗ đọc ở `AhaNavHost`, `AssetRoutes`, `AssetDetailRoute`, `AssetDetailScreen`, `DashboardRoute` (cả `SnackbarHostState` riêng chỉ để chia cho hộp thoại), import thừa ở `DashboardScreen`. 13 chuỗi (`transaction_recorded`, 12 `follow_up_*`) kiểm từng chuỗi trước khi xoá; `valuation_saved` vẫn dùng nên giữ. Xoá `FollowUpDialogTest`, `TransactionFollowUpViewModelTest`, test "Đã ghi Mua · FPT" ở S7 và phần dựng view model ở `AssetDetailScreenTest`. Thêm test luồng sửa từ Lịch sử: "Lưu giao dịch" lưu và đóng, không có bước xem trước. Spec F-013: 3 dòng mô tả cấu trúc / chiến lược test còn nhắc hộp thoại T7 sửa cho khớp. 2089 test xanh, Kover đạt, lint 52 cảnh báo như trước (không có `UnusedResources`).

### Checkpoint: Luồng ghi giao dịch
- [x] Cổng đầy đủ xanh.
- [x] Đi tay trên máy: ghi từ S0 và từ S7, bật / tắt công tắc.

### Phase 4: Nghiệm thu

#### Task 10: Nghiệm thu và kiểm trên máy

**Description:**
- Đối chiếu từng tiêu chí Success Criteria đã đổi của F-002 rev 4 và F-013 rev 3 với test; tiêu chí nào chưa có test luồng thì thêm vào `AddAssetFlowTest` / `TransactionAcceptanceFlowTest`. Tick tiêu chí trong spec.
- Kiểm trên Z2461 (Android 15), sáng và tối, có chụp màn hình: đủ 5 bước thêm, 4 bước ghi, chip 40dp (chưa kiểm ở PR pill). Bật `stayon usb` trước, trả về `false` sau.
- Bấm giờ thêm một tài sản tiền gửi không phân bổ (brief F-002: ≤ 1 phút).

**Acceptance criteria:**
- [x] Mỗi tiêu chí trong bảng "Đối chiếu" dưới đây có test xanh hoặc ảnh chụp trên máy.
- [x] Ảnh chụp sáng / tối cho S5, S6, G-S7, S6c, S6d, TX-S0, TX-S1, TX-S2, TX-S3.
- [ ] Thêm tài sản tiền gửi đi hết luồng dưới 1 phút (ghi thời gian vào báo cáo).

**Verification:** `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug :app:minifyReleaseWithR8`.

**Blocked by:** T6, T9.

**Files likely touched:** `AddAssetFlowTest.kt`, `TransactionAcceptanceFlowTest.kt`, `TransactionFlowSample.kt`, spec F-002 / F-011 / F-013 (tick).

**Estimated scope:** S.

**Kết quả:** Tiêu chí đã đổi có test xanh và đã tick trong spec: F-002 "Từ S4 trống…"; 3 tiêu chí G-S7 của F-011; F-013 rev 3 (chip FPT, mua có bật công tắc, để công tắc tắt, ghi lùi ngày 30/11, chuyển nội bộ, nạp 10tr). Thêm vào `TransactionAcceptanceFlowTest`: để công tắc tắt thì giá vốn 89.013.500 ₫, giá trị vẫn 85tr; nạp 10tr hiện "Giá vốn: 45.000.000 ₫ → 55.000.000 ₫" ở bước xem trước. Lần chạy cổng đầu đỏ 2 test luồng do bước hiện tiêu đề trước khi nội dung tải xong; test chờ nội dung rồi mới dùng, cổng chạy lại xanh (2089 test). `StaleDataFlowTest.aValuationOfTodayOnTheDetailClearsTheMarkAndTheBanner` đỏ một lần rồi xanh 3/3, có từ trước, không thuộc thay đổi này. Kiểm trên Z2461 còn treo: bản debug đã cài nhưng app khoá bằng mã PIN của người dùng, chưa chụp sáng / tối, chưa bấm giờ; `stayon` đã trả về `false`. Sau khi người dùng mở khoá: đi tay trên Z2461 (Android 15), chụp sáng / tối đủ 9 màn. Luồng thêm: không có mục tiêu `ACTIVE` thì nhảy từ bước 2 sang "Bước 4/4"; có "Quỹ khẩn cấp" thì G-S7 hiện, 60% của 50tr ra "≈ 30.000.000 ₫", xem lại "Quỹ khẩn cấp 60%", đã lưu "Đã phân bổ 60% vào 1 mục tiêu". Chip nền tảng cao ≈ 40dp (84 px ở mật độ 340). Luồng ghi: từ S0 qua Bước 1/3; từ S7 thẳng Bước 2/3, nút Đóng, không có "Đổi"; nạp 10tr bật công tắc → S7 210tr; rút 1tr để tắt → S7 giữ 210tr, nhật ký có "−1.000.000 ₫". Đổi sáng / tối giữa chừng giữ nguyên dữ liệu đã nhập. Bấm giờ: 70 giây đồng hồ cho một tài sản tiền gửi, nhưng gồm thời gian xử lý giữa các lệnh tự động (14 lần chạm và gõ tên), không phải thời gian người bấm; tiêu chí ≤ 1 phút để người dùng bấm tay. Phát hiện: bàn phím hệ thống (ô tên, ô %) che thanh nút dưới đáy, phải đóng bàn phím mới thấy "Tiếp tục". Đã sửa: `AhaStepScaffold` đệm cả khung lên trên bàn phím (`imePadding()`), bỏ 3 `imePadding()` thừa trong nội dung; test `theBottomBarSitsAboveTheSoftKeyboard` đỏ trước (867dp so với mép bàn phím 591dp), xanh sau; trên máy nút nằm ngay trên bàn phím, bàn phím số của app không đổi; cổng đầy đủ xanh, 2090 test. Dữ liệu thử: xoá "Vi KT" và mục tiêu "Quỹ khẩn cấp"; "So tiet kiem KT" có giao dịch nên chỉ ngừng theo dõi được (F-002 A7), tổng về 67tr.

### Checkpoint: Xong
- [ ] Mọi tiêu chí đã đổi có test hoặc đã kiểm trên máy.
- [ ] Người dùng duyệt trước khi mở PR.

## Đối chiếu Success Criteria của spec

| Tiêu chí | Task |
|---|---|
| F-002: S4 trống → Tiền gửi "Sổ tiết kiệm 12 tháng" 200tr → Tiếp tục → (Bỏ qua) → S6c "{tổng} → {tổng + 200tr}" → "Lưu tài sản" → S6d → "Về Tổng quan"; S7 200tr, một mốc | T4, T5, T6, T10 |
| F-002 rev 4: "Bước n/4", thanh tiến độ, thanh dưới cố định, quay lại giữ dữ liệu, "Bỏ thay đổi?" | T1, T4, T5 |
| F-002 rev 4: không có mục tiêu `ACTIVE` → bỏ bước 3 | T6 |
| F-002 rev 4: lưu tài sản, mốc, phân bổ trong một transaction | T2, T6 |
| F-002 rev 4: S6d hai nút, quay lại → màn mở luồng; sửa vẫn một màn | T4, T5 |
| F-011 G-S7: ACTIVE, %, "≈", Σ > 100 mờ "Tiếp tục", ô trống, "Bỏ qua", ẩn số tiền | T6 |
| F-013: FPT chip Mua, Bán, Nhận lãi, Nhận cổ tức, Phí, Khác | T7 |
| F-013: Mua 100 × 90.000 → bật công tắc → TX-S3 → S7 99tr, giá vốn 89.013.500 | T3, T8, T10 |
| F-013: để công tắc tắt → 85tr, giá vốn 89.013.500 | T3, T8 |
| F-013: 30/11 → công tắc "Cộng vào số lượng hiện tại", mặc định tắt | T3, T8 |
| F-013: Nạp 10tr Quỹ mở B → công tắc "Cập nhật giá trị thành 60.000.000 ₫" | T3, T8 |
| F-013 rev 3: TX-S0 tìm không dấu, trống; mở từ S7 vào bước 2; "Đổi" | T7 |
| F-013 rev 3: lưu giao dịch, giá vốn, mốc T7 trong một transaction | T3, T8 |
| F-013 rev 3: TX-S3 nút theo nơi mở; không còn hộp thoại và snackbar "Đã ghi …" | T8, T9 |
| Kiểm trên máy sáng / tối | T10 |
| Cổng xanh, độ phủ | Mọi task |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Luồng thêm dài hơn (5 bước), có thể vượt "≤ 1 phút" của brief F-002 | Trung bình | Bước 3 tự bỏ khi không có mục tiêu `ACTIVE`; bước 1 chạm là đi; bấm giờ ở T10 và báo nếu vượt |
| `@Transaction` default method trong DAO interface của Room 3 không rollback như mong đợi khi chèn bảng khác | Cao | Mẫu này đã chạy ở `insertWithCostBasis`, `replaceValuation`; test rollback bằng Room trong bộ nhớ ở T2, T3 trước khi làm UI |
| Tách bước trong một ViewModel làm `AssetFormViewModel` / `RecordTransactionViewModel` vượt 200 dòng | Trung bình | Prefactor ở T4, T7; trạng thái bước và G-S7 là lớp thuần file riêng |
| `AssetFormViewModel` dùng chung lớp cha với `AssetEditViewModel`; đổi `save()` có thể đụng form sửa | Trung bình | Bước chỉ thêm ở `AssetFormViewModel`; `AssetEditScreenTest`, `EditAssetFlowTest` phải xanh ở T4, T5 |
| Gỡ `RECORDED_ID` làm mất snackbar ở chỗ khác ngoài T7 | Thấp | T9 grep toàn bộ trước khi xoá; test S0, S7 hiện có chạy trong cổng |
| PR lớn (10 task, cả hai luồng) | Trung bình | Checkpoint sau Phase 2 cho người dùng xem; có thể mở PR riêng cho luồng thêm tài sản và luồng giao dịch (OQ1) |

## Open Questions

**Đã chốt 2026-12-11:** (1) một nhánh `feat/stepped-add-flows`, một PR, rebase lên `main` sau khi PR pill merge; (2) đã thêm 3 tiêu chí G-S7 vào spec F-011; (3) luồng thêm tài sản trước, luồng giao dịch sau.

1. **Nhánh và PR.** CR dùng `AhaChoiceChip`, `AhaSegmentedSwitch` của PR pill (đang chưa commit trên `fix/design-pill-controls`); bản nháp spec của CR cũng đang nằm ở cây làm việc đó. Đề xuất: commit và mở PR pill trước (chỉ code pill + token doc), rồi tạo `feat/stepped-add-flows` từ nhánh pill, mang theo spec rev 4/4/3 và plan này; rebase lên `main` sau khi PR pill merge. Một PR cho cả CR, hoặc hai PR (thêm tài sản: T1, T2, T4–T6; giao dịch: T3, T7–T9) nếu người dùng muốn PR nhỏ hơn.
2. **F-011 chưa có Success Criteria cho G-S7.** Spec F-011 rev 4 có mô tả màn nhưng không có tiêu chí kiểm. Đề xuất: thêm vào "Phân bổ và tiến độ" ba dòng đúng như tiêu chí nghiệm thu của T6 (chỉ mục tiêu `ACTIVE`, 60% → "≈ 120.000.000 ₫", Σ vượt 100 mờ "Tiếp tục", "Bỏ qua" không ghi phân bổ), trong cùng PR. Cần người dùng duyệt vì là sửa spec.
3. **Thứ tự hai luồng.** Plan để hai luồng song song sau Phase 1. Đề xuất: làm luồng thêm tài sản trước (critical path dài hơn), luồng giao dịch sau, để checkpoint giữa có cái cho người dùng xem.
