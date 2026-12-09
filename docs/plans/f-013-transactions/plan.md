# Implementation Plan: F-013 — Ghi giao dịch (kèm F-022 hỏi nạp/rút khi biến động lớn)

**Trạng thái:** Đã duyệt 2026-12-07, chọn theo đề xuất ở cả 3 Open Questions. Đang làm theo `/nxv:build auto`.

Spec: [`docs/specs/f-013-transactions/spec.md`](../../specs/f-013-transactions/spec.md) (rev 1, đã duyệt 2026-12-06) · Spec liên quan: [`f-002`](../../specs/f-002-asset-management/spec.md) (S7, A5, A7), [`f-004`](../../specs/f-004-custom-asset-groups/spec.md) (S9 nhóm), [`f-005`](../../specs/f-005-quick-update/spec.md) (S9, U11), [`f-006`](../../specs/f-006-valuations/spec.md) (`AddValuationUseCase`, V1, V2), [`f-007`](../../specs/f-007-dashboard/spec.md) (S0), [`f-009`](../../specs/f-009-hide-amounts/spec.md) (ẩn số tiền) · Plan trước: [`f-011`](../f-011-goals/plan.md)

## Overview

Giao dịch là nhật ký tuỳ chọn: ghi không đổi giá trị hiện tại hay tổng tài sản (D-1, T1), chỉ đổi giá vốn (T6) và có thể gợi ý thêm mốc định giá bằng một chạm (T7).

- **Màn mới:** TX-S1 ghi / sửa giao dịch (toàn trang), sheet chọn tài sản, H-S1 lịch sử giao dịch thay màn "Sắp có" ở tab Lịch sử, sheet lọc, sheet chi tiết.
- **Thêm vào màn có sẵn:**
  - S7: hàng nút "Ghi giao dịch", mục menu, thẻ "Giao dịch", dòng thêm ở hộp thoại ngừng theo dõi; "Xoá" ẩn khi tài sản có giao dịch.
  - S0: nút nổi "Thêm mới" mở sheet hai lựa chọn.
  - S9 của F-005: thẻ "Giá trị thay đổi lớn" (F-022).
  - S9 của F-004: công tắc "Tính vào phần đầu tư".
- **Database:** version 7 → 8, cột `asset_category.counts_as_investment` và bảng `asset_transaction`, trong một migration.

Thứ tự làm:
1. Phép tính thuần trong `domain` và schema mới (làm song song được).
2. Repository.
3. Use case ghi, sửa, huỷ; A7; use case đọc.
4. TX-S1 và lối vào từ S7, S0.
5. H-S1 và thẻ ở S7.
6. Công tắc nhóm, F-022.
7. Luồng nghiệm thu.

## Hiện trạng repo (đã kiểm 2026-12-07 trên `feat/f-013-transactions` 361c333)

**Dữ liệu**
- `AHA_DATABASE_VERSION = 7` (`AhaDatabase.kt:21`), schema `1.json`…`7.json`. Migration là `object MigrationXToY` viết SQL thẳng, đăng ký trong `AhaDatabaseSetup.kt`. Test mẫu: `Migration6To7Test.kt`.
- Nhóm mặc định được seed bằng `DefaultCategorySeed.kt` (`Row("cash", "TOTAL_VALUE", "tiền mặt")`, …). Nhóm mặc định không sửa được: `UpdateCategoryUseCase` trả `CategoryError.NotEditable` (G4), nên `counts_as_investment` của chín nhóm mặc định cố định theo seed.
- `valuation.valuation_date` là `INTEGER` epoch day; số tiền lưu `TEXT`. `asset.cost_basis` là `TEXT?`, `Asset.costBasis: BigDecimal?`.
- `valuation.quick_update_id` có sẵn; `QuickUpdate.valuationDate` là ngày của lượt cập nhật.

**Domain**
- `AddValuationUseCase(assetId, ValuationInput): ValuationResult` (F-006): chặn tài sản đã ngừng, kiểm V1, thay mốc cùng ngày (V2). Dùng cho "Cập nhật" ở T7.
- `DeleteAssetUseCase` chỉ kiểm `valuationCount == 1` (A7); `AssetDetail.canDelete` = `valuations.size == 1` (`ObserveAssetDetailUseCase.kt:25`). Cả hai phải thêm điều kiện "chưa có giao dịch".
- `NameNormalizer.key` chỉ chữ thường, **giữ dấu**. Chưa có hàm bỏ dấu: `TextSearch.fold` là mới (`core/common`).
- `DecimalInput.parse(text)` có sẵn. `ValuationRules.isBigJump(new, compared)` là U11 (> 20%).
- `SaveQuickUpdateUseCase` trả `QuickUpdateSummary(date, editedCount, unchangedCount, totalBefore, totalAfter)`, không có từng dòng. `QuickUpdateSummary(` có 6 chỗ dùng (`grep -rln "QuickUpdateSummary(" app/src`).

**Giao diện**
- `AhaNavHost.kt` **192 dòng**; tab Lịch sử là `composable(HISTORY.route) { ComingSoonScreen() }` (`:153`), chỗ dùng duy nhất của `ComingSoonScreen`. `goalGraph` (`GoalNavigation.kt`) là mẫu tách route ra file riêng; `openGoalForm` / `assetsSection` là mẫu yêu cầu xuyên tab.
- `DashboardScreen.kt` 171 dòng, nút nổi gọi `onAddAsset` (`:116`).
- S7: `AssetDetailHeader.kt` 150 dòng (`UpdateValueButton` chiếm cả hàng), `AssetDetailMenu.kt` 56, `AssetDetailDialogs.kt` 111 (hộp thoại ngừng theo dõi có `asset_stop_confirm_holding`), `AssetDetailScreen.kt` 137, `AssetDetailRoute.kt` 97.
- S9 của F-005: `QuickUpdateSaved.kt` 93 dòng; `QuickUpdateViewModel.kt` **188 dòng**.
- S9 của F-004: `CategoryFormScreen.kt` 179 dòng, `CategoryFormViewModel.kt` **226 dòng** (đã vượt 200 trước F-013).
- `ValuationDatePicker(date, today, onPick, onDismiss)` (`presentation/asset/form`) chặn ngày sau hôm nay; dùng lại cho TX-S1.
- `AhaTheme.extendedColors.warning` có sẵn (cảnh báo bán vượt). Chỉ có `material-icons-core`: biểu tượng loại vẽ bằng ký tự trong vòng tròn như bản mẫu (`History.dc.html:223`: M, B, +, −, ⇄, %, %, ₫); "Khác" dùng "…".

**Test**
- Robolectric trong `app/src/test`. Có sẵn: `InMemoryAssetRepository`, `InMemoryAssetCategoryRepository`, `AssetTestData.kt` (`testToday = 2026-12-06`, `fixedAssetClock`, `sequentialIds()`), `MainDispatcherRule`, `AmountsVisible { }`, `assertNoAmountShown()`.
- Test luồng: `GoalAcceptanceFlowTest` + `GoalFlowSample` là mẫu gần nhất (Hilt, DB và đồng hồ thật).
- Kover: `domain` + `data`, ≥ 90% dòng, ≥ 80% nhánh.

**Backup (F-017):** chưa làm. Xem Open Questions.

## Architecture Decisions

- **Ghi giao dịch và đổi giá vốn trong một transaction Room:** `TransactionRepository.record(tx, newCostBasis)` / `update(...)` / `cancel(...)` gọi một `@Transaction` của DAO, cập nhật `asset.cost_basis` cùng lúc. Use case tính `cost_delta` (T6) trước, repository chỉ ghi.
- **`cost_delta` lưu sẵn, phân loại dòng tiền tính lúc đọc:** giá vốn cần trả lại đúng phần đã cộng (T8, T9); dòng tiền theo `counts_as_investment` hiện tại (T5, tự điền 4) nên không lưu.
- **Gợi ý T7 là kết quả của use case:** `RecordTransactionUseCase` trả `Saved(tx, followUp: FollowUpValuation?)`. Màn chỉ hiện hộp thoại; "Cập nhật" gọi `AddValuationUseCase`. Không use case nào tự tạo mốc (T1).
- **F-022 nằm ở domain:** `SaveQuickUpdateUseCase` thêm `swings: List<BigSwing>` vào `QuickUpdateSummary` (chỉ dòng đã sửa, `TOTAL_VALUE`, nhóm đầu tư, U11). `RecordSwingAsCashFlowUseCase` ghi `DEPOSIT` / `WITHDRAW` qua cùng đường ghi với T6, không trả gợi ý T7.
- **Route giao dịch và lịch sử ra file riêng:** `core/navigation/TransactionNavigation.kt` (`TransactionRoutes`, `transactionGraph`, `historyGraph`), như `GoalNavigation.kt`, để `AhaNavHost.kt` không vượt 200 dòng.
- **Tìm không dấu dùng chung:** `TextSearch.fold` (NFD, bỏ dấu, `đ` → `d`, chữ thường) cho sheet chọn tài sản và H-S1; F-015 dùng lại.
- **Mỗi file code dưới 200 dòng:** TX-S1 tách state / ViewModel / các phần màn; H-S1 tách màn / dòng / sheet lọc / sheet chi tiết.

## Sơ đồ phụ thuộc

```
T1 Mô hình + T2/T4 ──┬── T2 Dòng tiền, giá vốn, gợi ý ──┬── T5 Ghi ── T6 Sửa, huỷ ──────────┬── T16 F-022 domain ── T17 S9 thẻ
                     │                                   │    │                               │
T3 Schema v8 ────────┴── T4 Repository ──────────────────┤    ├── T9 TX-S1 ──┬── T10 T7 + S7 lối vào ──┐
                              │                          │    │              └── T11 Chọn tài sản + S0  │
                              ├── T7 A7                  │    │                                        │
                              │                          └── T8 Đọc lịch sử ── T12 H-S1 ── T13 Lọc, chi tiết, huỷ
                              │                                     └────────────────── T14 Thẻ S7 + "Xem tất cả" ─┘
                              └── T15 Công tắc nhóm (cần T3)                                         T18 Nghiệm thu (sau tất cả)
```

## Task List

### Phase 1: Nền

#### Task 1: Mô hình giao dịch, loại theo tài sản, kiểm khi lưu

**Description:**
- `domain/transaction/`: `TransactionType` (9 loại), `TransactionStatus`, `AssetTransaction` (các trường của bảng), `TransactionInput` (chuỗi người dùng nhập: loại, ngày, số lượng, giá, phí, số tiền, đích, công tắc, ghi chú), `TransactionError` (`sealed`, một lỗi cho mỗi câu ở TX-S1).
- `TransactionRules`:
  - `allowedTypes(asset, category)` theo T2.
  - `validate(input, asset, today)` theo T4, trả `Set<TransactionError>`.
  - `amount(...)` (Mua: q × p + phí; Bán: q × p − phí; loại khác: số tiền).
  - `sellsMoreThanHeld(input, currentQuantity)`: chỉ cảnh báo.

**Acceptance criteria:**
- [x] T2: bảng loại × cách định giá × đầu tư. FPT (`QUANTITY_PRICE`) → Mua, Bán, Nhận lãi, Nhận cổ tức, Phí, Khác. Quỹ mở B (`TOTAL_VALUE`, đầu tư) thêm Nạp, Rút, Chuyển nội bộ. Vietcombank (tiền mặt) không có Nạp / Rút, có Chuyển nội bộ.
- [x] T4 ở biên: 6 chữ số thập phân được, 7 bị chặn; giá 0, phí âm, phí > tiền bán, ngày mai, thiếu đích, ghi chú 501 ký tự đều báo đúng lỗi. Bán 2.000 khi mốc có 1.100: hợp lệ, có cảnh báo.
- [x] Mua 100 × 90.000 + phí 13.500 = 9.013.500.

**Verification:** `./gradlew testDebugUnitTest --tests 'com.aha.wealth.domain.transaction.*'`, rồi cổng đầy đủ.

**Blocked by:** None — can start now.

**Files likely touched:** `domain/transaction/AssetTransaction.kt`, `TransactionInput.kt`, `TransactionRules.kt` (mới). Test: `TransactionRulesTest`.

**Estimated scope:** S.

**Kết quả:** `domain/transaction/`: `AssetTransaction` (cùng `TransactionType`, `TransactionStatus`), `TransactionInput` (cùng `TransactionError`, mỗi lỗi một câu của TX-S1), `TransactionRules` (`allowedTypes`, `validate`, `amount`, `sellsMoreThanHeld`, `fee`). `validate` chỉ kiểm phần không cần dữ liệu đã lưu; loại có hợp với tài sản không (T2) và tài sản có đang theo dõi không (T3) để cho use case ở T5. `TransactionRulesTest` 10 test.

Lúc chạy cổng, `GoalAcceptanceFlowTest.deletingTheGoalFreesItsAssets` đỏ, lộ ra một lỗi của F-011: G-S2 đặt tên mục tiêu đã xoá trước khi xoá xong, màn đóng ngay, ViewModel bị huỷ và lệnh xoá có thể bị huỷ theo. Đã sửa để chỉ đặt tên sau khi xoá xong, có test tái hiện (commit riêng `fix(goal)`). Cổng xanh: 957 test, line 97,9%, branch 93,1%, lint 7.

#### Task 2: Phân loại dòng tiền, giá vốn, gợi ý mốc

**Description:**
- `CashFlowClassifier.of(tx, sourceInvests, targetInvests)`: T5, trả `CashFlow { IN, OUT, NONE }` và số tiền.
- `CostBasisEffect.delta(...)`: T6, như đoạn code mẫu của spec, `divide(…, MathContext.DECIMAL128)`, chặn không âm, half-up đến đồng.
- `FollowUpValuation.of(tx, current)`: T7, trả `Quantity(x, price, date)` / `Value(y, date)` / `null`.
- `core/common/TextSearch.fold`.

**Acceptance criteria:**
- [x] T5: đủ các nhánh, gồm chuyển tiền mặt → quỹ (nạp), quỹ → tiền mặt (rút), quỹ → quỹ (không tính), Mua có / không "Tiền mới từ ngoài vào", giao dịch `CANCELED` (không tính).
- [x] T6: Mua +9.013.500; bán 200 của 1.100 với giá vốn 89.013.500 → −16.184.273; nạp +10.000.000; rút tỉ lệ; giá trị 0 → −số tiền; chặn để giá vốn không âm; chưa có giá vốn → `null`; chuyển nội bộ, lãi, cổ tức, phí, khác → 0.
- [x] T7: ngày giao dịch trước mốc → `null`; Mua 100 khi mốc 1.000 → 1.100; Bán làm X ≤ 0 → `null`; Nạp 10tr khi 50tr → 60tr; Rút làm Y < 0 → `null`. `TextSearch.fold("Quỹ mở Đông")` = `"quy mo dong"`.

**Verification:** test domain như T1, rồi cổng đầy đủ.

**Blocked by:** T1.

**Files likely touched:** `domain/transaction/CashFlowClassifier.kt`, `CostBasisEffect.kt`, `FollowUpValuation.kt`, `core/common/TextSearch.kt` (mới). Test: `CashFlowClassifierTest`, `CostBasisEffectTest`, `FollowUpValuationTest`, `TextSearchTest`.

**Estimated scope:** M.

**Kết quả:** `CashFlowClassifier` (`CashFlow { IN, OUT, NONE }`, T5), `CostBasisEffect` (`CostSnapshot`, `delta` theo T6, `revert` trả lại `cost_delta` và chặn ở 0 cho T8, T9), `FollowUpValuation` (`Quantity` / `Value`, T7), `core/common/TextSearch` (`fold`, `matches`). Fixture test `testTransaction(...)` ở `TransactionTestData.kt`. Bán 200 của 1.100 với giá vốn 89.013.500 ra −16.184.273, đúng spec. Cổng xanh: 978 test, line 98,8%, branch 93,0%, lint 7.

#### Task 3: Schema version 8

**Description:**
- `AssetCategoryEntity` thêm `counts_as_investment`; `AssetCategory.countsAsInvestment` (mặc định `true`) và mapping; seed: `cash` = `false`.
- `TransactionEntity` (bảng `asset_transaction`, FK `RESTRICT` tới `asset` cho `asset_id` và `counter_asset_id`, ba index) và `TransactionDao` (đọc trả `Flow`, ghi kèm cập nhật `asset.cost_basis` trong `@Transaction`).
- `Migration7To8`: thêm cột (`cash` = 0, nhóm khác = 1), tạo bảng và index; `AHA_DATABASE_VERSION = 8`; `8.json`.

**Acceptance criteria:**
- [x] `Migration7To8Test`: dữ liệu cũ còn nguyên; `cash` = 0, tám nhóm mặc định khác và nhóm tự tạo = 1; bảng mới khớp `8.json` (`runMigrationsAndValidate`).
- [x] DAO: ghi giao dịch và giá vốn trong một transaction (lỗi giữa chừng thì không còn gì); xoá tài sản có giao dịch bị FK chặn, cả khi tài sản là đích.
- [x] Truy vấn theo kỳ dùng index `(transaction_date)` (`EXPLAIN QUERY PLAN`).

**Verification:** cổng đầy đủ.

**Blocked by:** None — can start now.

**Files likely touched:** `data/asset/AssetCategoryEntity.kt` (+ mapping), `domain/asset/AssetCategory.kt`, `core/database/DefaultCategorySeed.kt`, `data/transaction/TransactionEntity.kt`, `TransactionDao.kt` (mới), `core/database/AhaDatabase.kt`, `Migration7To8.kt` (mới), `AhaDatabaseSetup.kt`, `app/schemas/.../8.json`. Test: `Migration7To8Test`, `TransactionDaoTest`.

**Estimated scope:** L (nhiều file nhưng mỗi file đổi vài dòng, như T3 của F-011).

**Kết quả:** database version 8.
- `asset_category.counts_as_investment`: `AssetCategory.countsAsInvestment` mặc định `id != "cash"` (`AssetCategory.CASH_ID`). Seed ghi `cash` = 0; migration thêm cột mặc định 1 rồi đặt `cash` = 0.
- `TransactionEntity` có FK `RESTRICT` ở `asset_id` và `counter_asset_id`, cùng ba index. `TransactionDao` có `observeAll`, `observeSince`, `observeForAsset` (nguồn hoặc đích), `get`, `hasAny`, `insertWithCostBasis`, `updateWithCostBasis`. Hai hàm ghi chạy trong `@Transaction`, ghi giá vốn trước nên lỗi FK làm cả hai không được ghi.
- `Migration7To8` viết SQL từ `8.json`; `Migration7To8Test` có 2 test, `TransactionDaoTest` có 5 test, trong đó có test `EXPLAIN QUERY PLAN` dùng `index_asset_transaction_transaction_date`.
- Sửa test cho khớp: ba test tạo `AssetCategoryEntity` bằng tay thêm tham số mới; `DashboardFlowTest` đổi "v7" thành "v8" ("Cấu trúc dữ liệu" ở Cài đặt).

Cổng xanh: 985 test, line 98,7%, branch 93,0%, lint 7.

#### Task 4: Repository giao dịch

**Description:**
- `domain/transaction/TransactionRepository`: `observeAll()`, `observeForAsset(assetId)`, `get(id)`, `hasAny(assetId)` (nguồn hoặc đích), `record(tx, assetCostBasis)`, `update(tx, assetCostBasis)`, `cancel(id, canceledAt, assetCostBasis)`.
- `RoomTransactionRepository`, mapping entity ↔ domain, `TransactionDataModule`.
- Test: `InMemoryTransactionRepository` cho test domain về sau.

**Acceptance criteria:**
- [x] Ghi, sửa, huỷ đổi `asset.cost_basis` cùng lúc; `observeAll` phát lại sau mỗi lần ghi.
- [x] `hasAny` đúng cho tài sản nguồn, tài sản đích, tài sản không có giao dịch.
- [x] Số tiền, số lượng (6 chữ số thập phân) và ngày đi qua DB không đổi.

**Verification:** cổng đầy đủ.

**Blocked by:** T1, T3.

**Files likely touched:** `domain/transaction/TransactionRepository.kt`, `data/transaction/RoomTransactionRepository.kt`, `TransactionEntityMapping.kt`, `TransactionDataModule.kt` (mới). Test: `RoomTransactionRepositoryTest`, `InMemoryTransactionRepository` (test fixture).

**Estimated scope:** M.

**Kết quả:**
- `TransactionRepository`: `observeAll`, `observeSince`, `observeForAsset`, `get`, `hasAny`, `record`, `update`. Huỷ dùng `update` với `status = CANCELED` nên không có hàm `cancel` riêng.
- `RoomTransactionRepository` kèm `TransactionEntityMapping` (số lưu `toPlainString`, ngày lưu epoch day), và `TransactionDataModule`.
- Fake cho test: `InMemoryTransactionRepository`, ghi giá vốn vào `InMemoryAssetRepository` như Room làm.
- `RoomTransactionRepositoryTest` có 5 test: dữ liệu ghi rồi đọc lại không đổi (6 chữ số thập phân, ghi chú, ngày), giá vốn đổi cùng lúc, chuyển nội bộ thuộc cả hai tài sản, kỳ bắt đầu từ ngày đầu.

Cổng xanh: 990 test, line 98,5%, branch 92,9%, lint 7. Lần chạy đầu lint tự lỗi ("Unexpected failure during lint analysis"); chạy lại thì xanh.

### Checkpoint: Nền
- [x] Cổng xanh, database version 8, test migration xanh.

### Phase 2: Use case

#### Task 5: Ghi giao dịch

**Description:** `RecordTransactionUseCase(assetId, input)`:
- Kiểm T2, T3 (nguồn và đích `TRACKED`), T4.
- Tính `amount`, `cost_delta` (T6) theo mốc hiện tại.
- Ghi qua repository trong một transaction.
- Trả `Saved(tx, followUp)` với gợi ý T7 / `Invalid(errors)` / `NotFound`.

**Acceptance criteria:**
- [x] Mua FPT 100 × 90.000, phí 13.500 → giá vốn 89.013.500, gợi ý "1.100"; mốc định giá và giá trị hiện tại không đổi (T1).
- [x] Tài sản đã ngừng, hoặc đích đã ngừng → bị chặn; loại không hợp với tài sản → bị chặn.
- [x] Giao dịch ngày 30/11 (mốc 01/12) → không có gợi ý; tài sản chưa có giá vốn → `cost_delta = null`, giá vốn vẫn `null`.

**Verification:** cổng đầy đủ.

**Blocked by:** T2, T4.

**Files likely touched:** `domain/transaction/RecordTransactionUseCase.kt`, `TransactionResult.kt` (mới). Test: `RecordTransactionUseCaseTest`.

**Estimated scope:** S.

**Kết quả:** `RecordTransactionUseCase` kiểm T2/T3 (nguồn và đích `TRACKED`, đích `TOTAL_VALUE` khác nguồn) rồi T4, tính `amount` và `cost_delta` theo mốc hiện tại, ghi qua repository, trả `Saved(tx, followUp)` / `Invalid` / `NotFound`. Mua FPT 100 × 90.000 + 13.500 → giá vốn 89.013.500, gợi ý 1.100; rút 20tr từ Quỹ mở B → −18.000.000. Trường mua/bán chỉ lưu với Mua/Bán, đích chỉ với Chuyển nội bộ. Bộ mẫu của spec thêm vào `TransactionTestData.kt`. 12 test; cổng xanh (1.002 test, line 98,6%, branch 92,8%, lint 7).

#### Task 6: Sửa và huỷ giao dịch

**Description:**
- `UpdateTransactionUseCase(id, input)`: T8. Trả lại `cost_delta` cũ, tính lại T6 trên giá vốn đã trả lại, ghi `cost_delta` mới; không gợi ý T7; tài sản nguồn không đổi; giao dịch `CANCELED` → bị chặn. Tài sản đã ngừng vẫn sửa được (T3).
- `CancelTransactionUseCase(id)`: T9. `CANCELED`, `canceled_at`, trả lại `cost_delta` (chặn ở 0).

**Acceptance criteria:**
- [x] Sửa phí của giao dịch mua thành 0 → giá vốn 89.000.000; mốc định giá không đổi.
- [x] Huỷ giao dịch mua → giá vốn về 80.000.000; giá trị hiện tại không đổi; huỷ lần hai không đổi gì.
- [x] Giá vốn đã bị sửa tay nhỏ hơn phần cần trả lại → chặn ở 0.

**Verification:** cổng đầy đủ.

**Blocked by:** T5.

**Files likely touched:** `domain/transaction/UpdateTransactionUseCase.kt`, `CancelTransactionUseCase.kt` (mới). Test: hai test tương ứng.

**Estimated scope:** S.

**Kết quả:** `UpdateTransactionUseCase` trả lại `cost_delta` cũ (chặn ở 0) rồi tính lại T6 trên giá vốn đó với mốc hiện tại; giữ `id`, `created_at`, không gợi ý T7; tài sản đã ngừng vẫn sửa được; chuyển nội bộ giữ được đích đã ngừng, đổi đích thì đích phải đang theo dõi. `CancelTransactionUseCase` đặt `CANCELED`, `canceled_at`, trả lại giá vốn. Thêm `TransactionResult.AlreadyCanceled` (sửa giao dịch đã huỷ, huỷ lần hai). Phần kiểm loại / đích và dựng giao dịch từ input dùng chung ở `TransactionDraft.kt` (ghi mới cũng dùng). 12 test; cổng xanh (1.014 test, line 98,6%, branch 92,4%, lint 7).

#### Task 7: A7 tính cả giao dịch

**Description:** `DeleteAssetUseCase` trả `HasHistory` khi `transactions.hasAny(assetId)`; `AssetDetail.canDelete` thêm điều kiện chưa có giao dịch (`ObserveAssetDetailUseCase` kết hợp thêm luồng giao dịch của tài sản).

**Acceptance criteria:**
- [x] Tài sản một mốc, có giao dịch (nguồn hoặc đích) → không xoá được, menu S7 không có "Xoá".
- [x] Tài sản một mốc, chưa có giao dịch → như cũ.

**Verification:** cổng đầy đủ.

**Blocked by:** T4.

**Files likely touched:** `domain/asset/AssetLifecycleUseCases.kt`, `ObserveAssetDetailUseCase.kt`. Test: `AssetLifecycleUseCaseTest`, `ObserveAssetDetailUseCaseTest`, `AssetDetailViewModelTest`, `AssetDetailScreenTest` (thêm repository giả vào constructor).

**Estimated scope:** S. Đổi constructor của `ObserveAssetDetailUseCase` chạm 7 chỗ (`grep -rn "ObserveAssetDetailUseCase(" app/src`).

**Kết quả:** `DeleteAssetUseCase` trả `HasHistory` khi tài sản có giao dịch (nguồn hoặc đích). `AssetDetail` thêm `hasTransactions` (mặc định `false`, nên các chỗ dựng `AssetDetail(...)` trong test không đổi); `ObserveAssetDetailUseCase` kết hợp thêm `observeForAsset`; `canDelete` cần một mốc và chưa có giao dịch. Sửa 7 chỗ dựng use case trong test. 4 test mới (domain, ViewModel, màn S7 không có "Xoá"); cổng xanh (1.018 test, line 98,7%, branch 92,4%, lint 7).

#### Task 8: Đọc lịch sử giao dịch

**Description:** `ObserveTransactionsUseCase(query)`:
- Kết hợp giao dịch, tài sản (tên, nền tảng, nhóm) và nhóm (`counts_as_investment`).
- Lọc theo kỳ (tính lùi từ hôm nay), loại, nền tảng, tài sản (nguồn hoặc đích), tìm không dấu trên tên tài sản và ghi chú.
- Nhóm theo tháng (mới nhất trước; trong tháng theo ngày rồi `created_at`), tổng Nạp / Rút mỗi tháng theo T5, dấu của từng dòng.
- Thêm danh sách nền tảng có giao dịch (sheet lọc) và `latestForAsset(assetId, 5)` cho thẻ S7.
- Chạy trên `@DefaultDispatcher`, là `Flow` (T11).

**Acceptance criteria:**
- [x] Bộ mẫu: "Tháng 12/2026", Nạp / Rút đúng; giao dịch đã huỷ hiện nhưng không cộng vào tổng.
- [x] "fpt" và "quy mo" ra đúng dòng; lọc loại "Mua" chỉ còn giao dịch mua; kỳ "3 tháng" từ ngày 1 của tháng cách đây hai tháng.
- [x] Chuyển nội bộ hiện "nguồn → đích" và nằm trong lịch sử của cả hai tài sản.

**Verification:** cổng đầy đủ.

**Blocked by:** T2, T4.

**Files likely touched:** `domain/transaction/ObserveTransactionsUseCase.kt`, `TransactionQuery.kt`, `TransactionHistory.kt` (nhóm tháng, dòng) (mới). Test: `ObserveTransactionsUseCaseTest`.

**Estimated scope:** M.

**Kết quả:** `ObserveTransactionsUseCase(query)` kết hợp giao dịch, tài sản (cả đã ngừng), nền tảng, nhóm trên `@DefaultDispatcher`; lọc kỳ (`TransactionPeriod.start`), loại, nền tảng (nguồn hoặc đích), tài sản (nguồn hoặc đích), tìm không dấu trên tên tài sản, tên đích và ghi chú; nhóm theo tháng với tổng Nạp / Rút theo T5 (nhóm hiện tại). `TransactionHistory` có `platforms` (nền tảng trong kỳ, trước các bộ lọc khác, để lựa chọn trong sheet không biến mất), `hasAny` (phân biệt trống hẳn / trống vì lọc), `count`. `latestForAsset(assetId, 5)` cho thẻ S7. Đọc bằng `observeAll` rồi lọc kỳ trong bộ nhớ, vì cần `hasAny` trên toàn bộ; `observeSince` để dành cho F-014. 8 test; thêm 2 test cho T5 (chuyển nội bộ thiếu đích, bán vượt số đang có). Cổng xanh (1.028 test, line 98,7%, branch 92,4%, lint 7).

### Checkpoint: Domain và dữ liệu
- [x] Cổng xanh; độ phủ `domain` + `data` không giảm. — Đã qua: cổng xanh lúc merge (MVP release, 09/12/2026).
  - Cổng xanh. Branch giảm từ 92,9% (sau T4) xuống 92,4%: phần thiếu là các nhánh chặn cho trạng thái khoá ngoại không cho xảy ra (tài sản / nhóm không còn). Line 98,5% → 98,7%. Ngưỡng Kover vẫn đạt.

### Phase 3: Ghi giao dịch trên màn hình

#### Task 9: TX-S1 ghi và sửa giao dịch

**Description:**
- `core/navigation/TransactionNavigation.kt`: `TransactionRoutes` (`transaction/new?assetId=`, `transaction/{id}/edit`), `transactionGraph`. Màn toàn trang, ẩn thanh điều hướng dưới.
- `RecordTransactionViewModel`: state, chip theo T2, dòng tính, dòng giá vốn, cảnh báo bán vượt, dòng phân loại chuyển nội bộ, lỗi sau lần bấm đầu, lưu qua T5 / T6, "Bỏ thay đổi?".
- `RecordTransactionScreen` và các phần: tài sản (khoá khi có `assetId` hoặc khi sửa), chip loại, ngày (`ValuationDatePicker`), trường theo loại (ô số tiền dùng `AmountVisualTransformation`), ghi chú, chân trang, "Lưu giao dịch".
- Lưu xong đóng màn và đưa kết quả về màn trước (snackbar "Đã ghi {loại} · {tài sản}" / "Đã lưu giao dịch" nối ở T10).

**Acceptance criteria:**
- [x] Từ FPT: đúng sáu chip; Mua 100 × 90.000, phí 13.500 → "100 × 90.000 ₫ + phí 13.500 ₫ = 9.013.500 ₫", "Giá vốn: 80.000.000 ₫ → 89.013.500 ₫". Tài sản chưa có giá vốn → câu "Tài sản chưa có giá vốn…".
- [x] Bán 2.000 → dòng `warning` "Số lượng bán lớn hơn số đang có (1.100 cổ phiếu)."; vẫn lưu được. Bấm lưu khi trống → các lỗi đúng câu chữ.
- [x] Sửa: tài sản khoá, trường điền sẵn, tiêu đề "Sửa giao dịch"; đóng khi đã nhập → "Bỏ thay đổi?".

**Verification:** cổng đầy đủ.

**Blocked by:** T5, T6.

**Files likely touched:** `core/navigation/TransactionNavigation.kt` (mới), `presentation/transaction/RecordTransactionState.kt`, `RecordTransactionViewModel.kt`, `RecordTransactionScreen.kt`, `TransactionFields.kt` (chip, trường theo loại) (mới), `res/values/strings.xml`. Test: `RecordTransactionViewModelTest`, `RecordTransactionScreenTest`.

**Estimated scope:** L. Nếu vượt 5 file code thì tách phần sửa giao dịch (route `edit`, nạp dữ liệu cũ) thành task riêng ngay sau.

**Kết quả:** Tách hai commit vì vượt 5 file code (đúng như plan cho phép): màn ghi mới, rồi phần sửa.
- `TransactionNavigation.kt`: `TransactionRoutes.NEW` (`assetId` tuỳ chọn), `EDIT`, `transactionGraph` (đã nối vào `AhaNavHost`, chưa có lối vào; T10/T11 thêm). Lưu xong hiện chỉ quay lại; snackbar và hộp thoại T7 nối ở T10 qua `TransactionSaved`.
- `RecordTransactionState` tính sẵn chip T2, tổng tiền, "Giá vốn: cũ → mới" (lúc sửa tính trên giá vốn đã trả lại `cost_delta` cũ), câu chưa có giá vốn, cảnh báo bán vượt, dòng phân loại chuyển nội bộ (`CashFlowClassifier.transfer` mở `public`).
- `RecordTransactionViewModel`: lỗi sau lần bấm đầu; khi sửa thì lỗi theo từng lần gõ ngay từ đầu (theo spec "sau lần đầu cập nhật khi sửa"); giao dịch đã huỷ / không còn → đóng màn.
- Màn: `RecordTransactionScreen`, `TransactionFields`, `TransactionTradeFields`, `TransactionText`. `DateField` thêm tham số `label` / `hint` (mặc định như cũ).
- Ô "Chuyển đến" và ô chọn tài sản (S0) đã có, sheet chọn làm ở T11.
- 25 test (ViewModel 13, màn 12); cổng xanh (1.053 test, line 98,7%, branch 92,5%, lint 7). Màn cần xem trên máy thật.

#### Task 10: Gợi ý T7 và lối vào từ S7

**Description:**
- Hộp thoại T7 sau khi lưu giao dịch mới (hai dạng câu chữ), "Cập nhật" gọi `AddValuationUseCase`, snackbar "Đã lưu giá trị {giá trị} ngày dd/MM/yyyy".
- S7: hàng nút chia đôi "Cập nhật giá" / "Cập nhật giá trị" và "Ghi giao dịch" (viền), chỉ `TRACKED`; mục menu "Ghi giao dịch"; dòng thêm ở hộp thoại ngừng theo dõi khi `QUANTITY_PRICE` còn số lượng > 0; snackbar sau khi ghi.

**Acceptance criteria:**
- [x] Lưu Mua 100 → "Cập nhật số lượng thành 1.100 cổ phiếu?" / "Aha sẽ thêm mốc định giá ngày …: 1.100 × 90.000 ₫ = 99.000.000 ₫." → "Cập nhật" → S7 hiện 99.000.000 ₫; "Không" → vẫn 85.000.000 ₫.
- [x] Nạp 10tr vào Quỹ mở B → "Cập nhật giá trị thành 60.000.000 ₫?". Giao dịch ngày trước mốc, hoặc sửa giao dịch → không có hộp thoại.
- [x] Tài sản đã ngừng: không có nút và mục menu "Ghi giao dịch".

**Verification:** cổng đầy đủ.

**Blocked by:** T9.

**Files likely touched:** `presentation/transaction/FollowUpDialog.kt` (mới), `presentation/asset/detail/AssetDetailHeader.kt`, `AssetDetailMenu.kt`, `AssetDetailDialogs.kt`, `AssetDetailRoute.kt`, `core/navigation/AhaNavHost.kt` (nối route), `res/values/strings.xml`. Test: `AssetDetailScreenTest`, `RecordTransactionViewModelTest`.

**Estimated scope:** M.

**Kết quả:**
- TX-S1 lưu giao dịch mới thì đặt `TransactionRoutes.RECORDED_ID` lên màn trước rồi quay lại (sửa thì không đặt, nên không có hộp thoại). `TransactionSaved` mang cả giao dịch thay vì chỉ loại.
- `TransactionFollowUpViewModel` đọc giao dịch, báo "Đã ghi {loại} · {tài sản}", tính gợi ý bằng `FollowUpValuation.of` (cùng quy tắc với use case), "Cập nhật" gọi `AddValuationUseCase` rồi báo "Đã lưu giá trị … ngày …"; "Không" không thêm gì.
- `FollowUpDialog`: hai dạng câu chữ theo spec.
- S7: hàng nút chia đôi "Cập nhật giá / giá trị" + "Ghi giao dịch" (viền), mục menu "Ghi giao dịch", chỉ khi `TRACKED`; hộp thoại ngừng theo dõi thêm câu "Nếu đã bán…" khi số lượng > 0; snackbar của giao dịch.
- Điểm đến S7 chuyển từ `AhaNavHost.kt` sang `assetDetail(...)` trong `AssetRoutes.kt` để `AhaNavHost.kt` không vượt 200 dòng (184).
- 11 test mới (ViewModel 6, hộp thoại 2, S7 3) và 1 dòng kiểm thêm ở test ngừng theo dõi. Cổng xanh (1.064 test, line 98,7%, branch 92,5%, lint 7).

#### Task 11: Chọn tài sản và sheet "Thêm mới" ở S0

**Description:**
- `AssetPickerSheet`: ô tìm "Tìm theo tên hoặc nền tảng" (`TextSearch.fold`), tài sản `TRACKED` (tên, nền tảng, giá trị), trống "Không tìm thấy tài sản phù hợp.". Dùng cho ô "Tài sản" khi mở từ S0 và ô "Chuyển đến" (chỉ `TOTAL_VALUE`, trừ tài sản nguồn).
- S0: nút nổi đổi nhãn "Thêm mới", mở sheet "Thêm tài sản" / "Ghi giao dịch" (→ TX-S1 chưa chọn tài sản).

**Acceptance criteria:**
- [x] Từ S0: chưa chọn tài sản thì chưa có chip; lỗi "Chọn một tài sản." khi lưu; tìm "quy mo" ra Quỹ mở B.
- [x] Chuyển nội bộ Vietcombank → Quỹ mở B: sheet đích không có Vietcombank và FPT; dòng "Tính là nạp vào phần đầu tư.".
- [x] Sheet "Thêm mới" có hai lựa chọn đúng câu chữ; "Thêm tài sản" mở S5 như trước.

**Verification:** cổng đầy đủ.

**Blocked by:** T9.

**Files likely touched:** `presentation/transaction/AssetPickerSheet.kt` (mới), `RecordTransactionScreen.kt` / `TransactionFields.kt`, `presentation/dashboard/DashboardScreen.kt`, `AddNewSheet.kt` (mới), `res/values/strings.xml`. Test: `AssetPickerSheetTest`, `DashboardScreenTest`.

**Estimated scope:** M.

**Kết quả:**
- `AssetPickerSheet` (+ `AssetPickerContent` để test): ô tìm "Tìm theo tên hoặc nền tảng" qua `TextSearch`, dòng tên / nền tảng / giá trị, trống "Không tìm thấy tài sản phù hợp.". Dữ liệu từ `AssetPickerViewModel` (`ObserveAssetsUseCase().tracked`); sheet "Chuyển đến" lọc bằng `transferTargets` (chỉ `TOTAL_VALUE`, trừ tài sản nguồn).
- S0: nút nổi đổi nhãn "Thêm mới", mở `AddNewSheet` ("Thêm tài sản" / "Sổ tiết kiệm, vàng, cổ phiếu…", "Ghi giao dịch" / "Mua, bán, nạp, rút cho tài sản đã có"). Nút nổi ở tab Tài sản giữ "Thêm tài sản".
- Ghi từ S0 xong cũng có snackbar và hộp thoại T7 (theo spec, plan chưa ghi): `TransactionFollowUp` dùng chung, S0 có `SnackbarHost`.
- Để giữ dưới 200 dòng: tách `DashboardRoute.kt` khỏi `DashboardScreen.kt`, `RecordTransactionRoute.kt` khỏi `RecordTransactionScreen.kt`. Chuỗi mới có tiền tố `transaction_` vì `asset_picker_title` đã có ở F-004.
- 6 test mới (sheet chọn 5, S0 1 thay test cũ); `DashboardFlowTest` đi qua sheet. Cổng xanh (1.069 test, line 98,7%, branch 92,5%, lint 7).

### Checkpoint: Ghi giao dịch
- [x] Cổng xanh. Người dùng thử ghi Mua / Bán / Nạp / Chuyển nội bộ từ S7 và S0, hộp thoại cập nhật số lượng, trước khi sang Phase 4. — Đã qua: cổng xanh và PR được duyệt lúc merge (MVP release, 09/12/2026).
  - Cổng xanh. Phần người dùng thử chưa làm: chạy `/nxv:build auto` nên đi tiếp, gộp vào lần kiểm trên máy ở T18.

### Phase 4: Lịch sử

#### Task 12: H-S1 danh sách giao dịch

**Description:**
- `historyGraph` thay `ComingSoonScreen()` ở tab Lịch sử; xoá `ComingSoonScreen.kt` cùng chuỗi và test chỉ nó dùng.
- `HistoryScreen` + `HistoryViewModel`: thanh trên "Lịch sử", ô tìm (trễ 300 ms), chip kỳ (mặc định "3 tháng"), danh sách nhóm theo tháng với tổng Nạp / Rút, `TransactionRow` (biểu tượng ký tự, "{loại} · {tài sản}", dòng phụ, số tiền có dấu, nhãn "Đã huỷ" và gạch ngang), hai trạng thái trống.

**Acceptance criteria:**
- [x] Cài mới → "Chưa có giao dịch nào" và câu giải thích.
- [x] Bộ mẫu: đầu nhóm "Tháng 12/2026" kèm "Nạp +…"; chuyển nội bộ "Chuyển nội bộ · Vietcombank → Quỹ mở B", "+20.000.000 ₫"; giao dịch đã huỷ có nhãn "Đã huỷ".
- [x] Tìm "quy mo" lọc đúng; không có kết quả → "Không có giao dịch phù hợp" và nút "Xoá tìm kiếm và bộ lọc". Đang ẩn số tiền: `assertNoAmountShown()` xanh.

**Verification:** cổng đầy đủ.

**Blocked by:** T8.

**Files likely touched:** `core/navigation/TransactionNavigation.kt`, `AhaNavHost.kt`, `presentation/ComingSoonScreen.kt` (xoá), `presentation/history/HistoryScreen.kt`, `HistoryViewModel.kt`, `TransactionRow.kt` (mới), `res/values/strings.xml`. Test: `HistoryScreenTest`, `HistoryViewModelTest`, `AhaNavigationTest` (tab Lịch sử không còn "Sắp có").

**Estimated scope:** L.

**Ghi chú khi làm (2026-12-07):**
- Cổng xanh: 1080 test, line 98,7%, branch 92,5%, lint 7 (như baseline). Test mới: `HistoryViewModelTest` (3), `HistoryScreenTest` (8); `AhaNavigationTest` đổi "Sắp có" thành "Chưa có giao dịch nào".
- Tìm kiếm trễ 300 ms bằng một job huỷ được thay cho `debounce`, để "Xoá tìm kiếm và bộ lọc" về `TransactionQuery()` trong một lần đổi.
- Dấu số tiền theo T5 (`CashFlow`), không theo bản mẫu (bản mẫu cho "+" ở lãi, cổ tức). Nhãn "Nội bộ" của bản mẫu không làm vì spec chỉ có "Đã huỷ".
- Chưa có giao dịch nào thì ẩn ô tìm và chip kỳ, chỉ hiện câu trống.
- Dòng dùng chung là `TransactionListItem` (tên `TransactionRow` đã là lớp domain); thẻ tháng ở `TransactionMonthCard`.
- Màn vẫn cần xem trên máy thật (T18).

#### Task 13: Lọc, chi tiết và huỷ giao dịch

**Description:**
- `TransactionFilterSheet`: "Loại giao dịch", "Nền tảng", "Đặt lại" / "Xem {N} giao dịch"; nút "Lọc · {N}".
- `TransactionDetailSheet`: các dòng theo spec, "Sửa" (→ TX-S1 sửa), "Huỷ giao dịch" (hộp thoại, T9, snackbar "Đã huỷ giao dịch"); giao dịch đã huỷ hiện dải, không có nút.

**Acceptance criteria:**
- [x] Lọc loại "Mua" → "Lọc · 1", danh sách chỉ còn giao dịch mua; "Đặt lại" bỏ lọc.
- [x] Chi tiết giao dịch mua: Số lượng, Giá, Phí, "Không tính là nạp/rút" (hoặc "Nạp vào phần đầu tư" khi bật công tắc), "Giá vốn +9.013.500 ₫".
- [x] Huỷ → hộp thoại đúng câu chữ → "Đã huỷ giao dịch", dòng có nhãn "Đã huỷ", tổng Nạp của tháng giảm tương ứng.

**Verification:** cổng đầy đủ.

**Blocked by:** T9, T12.

**Files likely touched:** `presentation/history/TransactionFilterSheet.kt`, `TransactionDetailSheet.kt` (mới), `HistoryScreen.kt`, `HistoryViewModel.kt`, `res/values/strings.xml`. Test: `TransactionFilterSheetTest`, `TransactionDetailSheetTest`, `HistoryViewModelTest`.

**Estimated scope:** M.

**Ghi chú khi làm (2026-12-07):**
- Cổng xanh: 1095 test, line 98,7%, branch 92,5%, lint 7. Test mới: `TransactionFilterSheetTest` (3), `TransactionDetailSheetTest` (7); thêm 2 test vào `HistoryViewModelTest` và 3 vào `HistoryScreenTest`.
- Chọn trong sheet lọc áp ngay (như bản mẫu); "Xem {N} giao dịch" chỉ đóng sheet. "Đặt lại" chỉ bỏ loại và nền tảng, giữ ô tìm và kỳ.
- Tiêu đề sheet chi tiết là tiêu đề dòng ("Mua · FPT"); spec không quy định, còn bản mẫu dùng tên loại, sẽ trùng dòng "Loại". Chuyển nội bộ ghi dòng "Tài sản" là "{nguồn} → {đích}".
- Huỷ xong thì đóng sheet để thấy snackbar "Đã huỷ giao dịch" và nhãn "Đã huỷ" trên dòng; "Sửa" đóng sheet rồi mở TX-S1 sửa.
- Tách `HistoryRoute.kt` và `HistoryControls.kt` để mỗi file dưới 200 dòng.

#### Task 14: Thẻ "Giao dịch" ở S7

**Description:** Thẻ "Giao dịch" với 5 giao dịch mới nhất của tài sản (kể cả vai trò đích), dòng như H-S1 (`TransactionRow`), "Xem tất cả" chuyển sang tab Lịch sử kèm chip "Tài sản: {tên}" (biến `rememberSaveable` trong `AhaNavHost`, như `openGoalForm`). Chưa có → "Chưa có giao dịch nào.".

**Acceptance criteria:**
- [x] Bảy giao dịch → thẻ hiện 5 mới nhất; chạm dòng mở sheet chi tiết.
- [x] "Xem tất cả" → tab Lịch sử chọn, chip "Tài sản: FPT"; bỏ chip → mọi giao dịch.
- [x] Tài sản chưa có giao dịch: thẻ vẫn hiện với "Chưa có giao dịch nào.".

**Verification:** cổng đầy đủ.

**Blocked by:** T10, T12.

**Files likely touched:** `presentation/asset/detail/AssetTransactionsCard.kt` (mới), `AssetDetailRoute.kt`, `AssetDetailScreen.kt`, `core/navigation/AhaNavHost.kt`, `TransactionNavigation.kt`. Test: `AssetDetailScreenTest`, `HistoryViewModelTest`.

**Estimated scope:** M. Nếu `AhaNavHost.kt` vượt 200 dòng thì chuyển các route nền tảng sang `platformGraph` trong cùng task.

**Ghi chú khi làm (2026-12-07):**
- Cổng xanh: 1102 test, line 98,8%, branch 92,5%, lint 7. Test mới: `AssetTransactionsViewModelTest` (2), `AssetTransactionsCardTest` (2); thêm 1 test vào `HistoryViewModelTest`, `HistoryScreenTest` và `AssetDetailScreenTest`.
- Thẻ có ViewModel riêng `AssetTransactionsViewModel` (như thẻ phân bổ F-011): 5 dòng của `latestForAsset`, sheet chi tiết dùng chung với H-S1, huỷ ngay trên S7 kèm snackbar "Đã huỷ giao dịch".
- Giả định cần xác nhận: "Xem tất cả" đặt kỳ "Tất cả" và xoá ô tìm, để không hiện ít dòng hơn thẻ S7. Tên trên chip lấy từ kho tài sản.
- Chưa có giao dịch: thẻ chỉ có câu "Chưa có giao dịch nào.", không có "Xem tất cả".
- `AhaNavHost.kt` chạm 200 dòng nên chuyển các route nền tảng sang `platformGraph` trong `PlatformRoutes.kt`, logic giữ nguyên.
- Luồng S7 → "Xem tất cả" → tab Lịch sử chưa có test đầu-cuối; để T18.

### Checkpoint: Lịch sử
- [x] Cổng xanh; H-S1 và thẻ S7 dùng được từ đầu đến cuối.

### Phase 5: Nhóm và F-022

#### Task 15: Công tắc "Tính vào phần đầu tư" ở S9 của F-004

**Description:**
- Prefactor: `CategoryFormViewModel.kt` đã 226 dòng; tách phần lưu trữ / khôi phục / xoá nhóm ra file riêng trước khi thêm công tắc, không đổi hành vi.
- `CategoryInput.countsAsInvestment`; `CreateCategoryUseCase` / `UpdateCategoryUseCase` ghi giá trị; màn S9 thêm công tắc và dòng phụ, mặc định bật.
- Sửa spec F-004 (thêm công tắc vào S9), ghi revision.

**Acceptance criteria:**
- [x] Tạo nhóm mới: công tắc bật; tắt rồi lưu → `countsAsInvestment = false`; mở sửa thì công tắc đúng giá trị.
- [x] Đổi công tắc của một nhóm → phân loại các giao dịch cũ ở H-S1 đổi theo (T5, tự điền 4).
- [x] Test có sẵn của S9 vẫn xanh sau prefactor.

**Verification:** cổng đầy đủ.

**Blocked by:** T3. (Tiêu chí thứ hai cần T8.)

**Files likely touched:** `presentation/asset/category/form/CategoryFormViewModel.kt`, `CategoryFormLifecycle.kt` (mới, prefactor), `CategoryFormScreen.kt`, `domain/asset/CategoryResult.kt` (`CategoryInput`), `CreateCategoryUseCase.kt`, `UpdateCategoryUseCase.kt`, `docs/specs/f-004-custom-asset-groups/spec.md`, `res/values/strings.xml`. Test: `CategoryFormViewModelTest`, `CategoryFormScreenTest`, test use case nhóm.

**Estimated scope:** L (prefactor + tính năng). Nếu vượt 5 file code thì tách prefactor thành task riêng.

**Ghi chú khi làm (2026-12-07):**
- Hai commit: prefactor `b5a3d0f` chuyển `CategoryFormUiState` / `CategoryFormDialog` sang `CategoryFormState.kt` và `CategoryLifecycle` sang file riêng (không đổi hành vi, 1102 test xanh), rồi commit tính năng.
- Cổng xanh: 1108 test, line 98,8%, branch 92,5%, lint 7. Test mới: 1 test ở `CreateCategoryUseCaseTest`, 1 ở `UpdateCategoryUseCaseTest`, 2 ở `CategoryFormViewModelTest`, 2 ở `CategoryFormScreenTest`.
- Tiêu chí thứ hai đã có test từ T8 (`ObserveTransactionsUseCaseTest.aTransferNamesBothAssetsAndCountsByTheirCurrentGroups`): đổi `countsAsInvestment` của nhóm thì dòng chuyển nội bộ đổi từ nạp sang không tính.
- Đổi công tắc cũng tính là có thay đổi ("Bỏ thay đổi?" khi đóng). `SwitchLine` của TX-S1 đổi từ `private` sang `internal` để S9 dùng lại.
- Spec F-004 lên rev 3.

#### Task 16: F-022 trong domain

**Description:**
- `BigSwing(assetId, assetName, before, after, change, percent)`; `SaveQuickUpdateUseCase` thêm `swings` vào `QuickUpdateSummary`: chỉ dòng đã sửa, `TOTAL_VALUE`, nhóm `counts_as_investment`, `isBigJump` (U11).
- `RecordSwingAsCashFlowUseCase(quickUpdateDate, swing)`: ghi `DEPOSIT` / `WITHDRAW` số tiền |Δ|, ngày của lượt cập nhật, ghi chú "Từ cập nhật nhanh", giá vốn theo T6 (xem OQ2), không gợi ý T7. "Hoàn tác" dùng `CancelTransactionUseCase`.

**Acceptance criteria:**
- [x] Quỹ mở B 50tr → 70tr: một swing +20tr (+40,0%); FPT +25% và Vietcombank +50% → không có swing; đúng 20% → không có.
- [x] Ghi nạp → `DEPOSIT` 20tr, ngày của lượt cập nhật, ghi chú đúng, giá vốn 45tr → 65tr; mốc định giá không đổi.
- [x] Hoàn tác → `CANCELED`, giá vốn về 45tr.

**Verification:** cổng đầy đủ.

**Blocked by:** T6.

**Files likely touched:** `domain/quickupdate/BigSwing.kt`, `RecordSwingAsCashFlowUseCase.kt` (mới), `QuickUpdateResult.kt`, `SaveQuickUpdateUseCase.kt`. Test: `QuickUpdateUseCaseTest`, `RecordSwingAsCashFlowUseCaseTest`; sửa 6 chỗ tạo `QuickUpdateSummary(` nếu thêm tham số không có mặc định.

**Estimated scope:** M.

**Ghi chú khi làm (2026-12-07):**
- Cổng xanh: 1113 test, line 98,8%, branch 92,3% (giảm 0,2 điểm vì các nhánh null phòng thủ không tới được trong `swingOf` và `RecordSwingAsCashFlowUseCase`; ngưỡng Kover vẫn đạt), lint 7. Test mới: 2 ở `QuickUpdateUseCaseTest`, `RecordSwingAsCashFlowUseCaseTest` (3).
- `QuickUpdateSummary.swings` có mặc định rỗng, nên 6 chỗ tạo summary không phải sửa. `SaveQuickUpdateUseCase` nhận thêm `AssetCategoryRepository`; nhóm không tìm thấy thì coi là đầu tư, như TX-S1.
- OQ2 theo khuyến nghị: rút ghi từ F-022 tính phần trừ giá vốn trên giá trị **trước** lượt cập nhật (50tr → 30tr, rút 20tr: giá vốn 45tr → 27tr).
- Ghi nạp / rút trả `TransactionResult.Saved` không kèm gợi ý T7; "Hoàn tác" dùng `CancelTransactionUseCase`.

#### Task 17: Thẻ "Giá trị thay đổi lớn" ở S9

**Description:** Thẻ dưới tổng kết của S9 (F-005): dòng giải thích; mỗi tài sản "{trước} → {sau} ({±x,x}%)", nút "Ghi nạp {Δ}" / "Ghi rút {|Δ|}", nút chữ "Không phải"; sau khi chạm thành "Đã ghi …" kèm "Hoàn tác", hoặc biến mất. State nằm trong ViewModel riêng (`BigSwingViewModel`) vì `QuickUpdateViewModel.kt` đã 188 dòng.

**Acceptance criteria:**
- [x] Bộ mẫu: "Giá trị thay đổi lớn", "50.000.000 ₫ → 70.000.000 ₫ (+40,0%)", "Ghi nạp 20.000.000 ₫" → "Đã ghi nạp 20.000.000 ₫"; "Hoàn tác" → giao dịch "Đã huỷ" ở H-S1.
- [x] "Không phải" → dòng biến mất; không có swing → không có thẻ.
- [x] Đang ẩn số tiền: số tiền trong thẻ bị che, % vẫn hiện.

**Verification:** cổng đầy đủ.

**Blocked by:** T16.

**Files likely touched:** `presentation/quickupdate/BigSwingCard.kt`, `BigSwingViewModel.kt` (mới), `QuickUpdateSaved.kt`, `QuickUpdateScreen.kt`, `res/values/strings.xml`. Test: `BigSwingCardTest`, `BigSwingViewModelTest`.

**Estimated scope:** M.

**Ghi chú khi làm (2026-12-07):**
- Cổng xanh: 1121 test, line 98,8%, branch 92,3%, lint 7. Test mới: `BigSwingCardTest` (5), `BigSwingViewModelTest` (2), 1 ở `QuickUpdateScreenTest`.
- Không có bản mẫu cho thẻ này: câu chữ theo spec, bố cục theo thẻ tổng của S9 (bề mặt `surface`, `AhaRadius.card`). Nút "Ghi nạp / Ghi rút" là nút viền, "Không phải" và "Hoàn tác" là nút chữ.
- "Hoàn tác" huỷ giao dịch (T9, không hỏi lại) rồi dòng trở về câu hỏi ban đầu, để ghi lại được nếu lỡ tay. Spec không nói rõ trạng thái sau "Hoàn tác"; cần xác nhận.
- Trạng thái từng dòng nằm ở `BigSwingViewModel` (theo id tài sản), không ở `QuickUpdateViewModel`. Màn kết quả S9 nay cuộn được vì có thêm thẻ.

### Checkpoint: Nhóm và F-022
- [x] Cổng xanh; cập nhật nhanh hỏi nạp / rút đúng bộ mẫu.

### Phase 6: Nghiệm thu

#### Task 18: Luồng nghiệm thu và kiểm trên máy

**Description:**
- `TransactionAcceptanceFlowTest` (Hilt + `MainActivity`), bộ mẫu của spec dời theo ngày hiện tại (như `GoalFlowSample`):
  1. Mua FPT từ S7 → "Cập nhật" → S7 99.000.000 ₫, giá vốn 89.013.500 ₫.
  2. Huỷ giao dịch mua ở H-S1 → giá vốn về như cũ, giá trị không đổi.
  3. Chuyển nội bộ Vietcombank → Quỹ mở B → H-S1 "+20.000.000 ₫".
  4. Cập nhật nhanh Quỹ mở B +40% → "Ghi nạp" → H-S1 có dòng "+", ghi chú "Từ cập nhật nhanh".
  5. FPT có giao dịch → menu S7 không có "Xoá".
- Kiểm trên máy thật ở chế độ sáng và tối: TX-S1 từng loại, sheet chọn tài sản, hộp thoại T7, H-S1 (trống, có dữ liệu, lọc, chi tiết, huỷ), thẻ S7, sheet "Thêm mới", thẻ ở S9, công tắc nhóm.

**Acceptance criteria:**
- [x] Luồng trên xanh; không thêm `Log.` nào trong `app/src/main`.
- [x] Mọi Success Criteria của spec đã có test hoặc đã kiểm trên máy (bảng đối chiếu dưới).
- [x] Trên máy: đúng màu theme ở hai chế độ.

**Verification:** cổng đầy đủ; kiểm tay trên máy (bật `stay awake` khi test, tắt khi xong; sao lưu DB trước khi nhập mẫu, khôi phục sau).

**Blocked by:** T11, T13, T14, T15, T17.

**Files likely touched:** `app/src/test/.../presentation/transaction/TransactionAcceptanceFlowTest.kt`, `TransactionFlowSample.kt` (mới), `docs/plans/f-013-transactions/plan.md`.

**Estimated scope:** S.

**Ghi chú khi làm (2026-12-07):**
- Cổng xanh: 1126 test, line 98,8%, branch 92,3%, lint 7. `TransactionAcceptanceFlowTest` (5 luồng) xanh; `git diff main...HEAD -- app/src/main` không thêm `Log.`, `println` hay `Timber`.
- Bộ mẫu `TransactionFlowSample` dùng lại `sampleFpt` / `sampleFund` / `sampleCash`, mốc định giá cách hôm nay 4 ngày.
- Luồng chuyển nội bộ và luồng huỷ chạy qua giao diện; giao dịch mua của luồng huỷ và luồng "không có Xoá" ghi bằng `RecordTransactionUseCase` cho ngắn.
- **Kiểm trên máy (Android 15, cỡ chữ 0,85), sáng và tối:** DB sao lưu trước, nhập bộ mẫu (FPT, Quỹ mở B, Tài khoản Vietcombank), khôi phục sau; APK và file DB khớp hash bản sao lưu.
  - Đúng: H-S1 trống; sheet "Thêm mới"; TX-S1 chưa chọn tài sản thì chưa có chip; sheet chọn tài sản; chip theo T2 (FPT: Mua/Bán…, Quỹ mở B: Nạp/Rút/Chuyển…, tiền mặt không có Nạp/Rút); Mua 100 × 90.000 + phí 15.000 → dòng tính, giá vốn 80tr → 89,015tr, hộp T7 "Cập nhật số lượng thành 1.100 cổ phiếu?", "Không" giữ tổng; Nạp 5tr → hộp T7 "Cập nhật" → mốc 55tr; Chuyển nội bộ tiền mặt → Quỹ mở B "Tính là nạp vào phần đầu tư."; Bán 2.000 → cảnh báo bán vượt, không chặn, giá vốn chặn ở 0; "Bỏ thay đổi?" khi đóng form.
  - H-S1: nhóm tháng, tổng "Nạp +7.000.000 ₫", chi tiết, huỷ (gạch ngang, "Đã huỷ", snackbar), lọc ("Lọc · 1", "Xem 1 giao dịch"), ẩn số tiền che hết. Thẻ S7 → "Xem tất cả" → chip "Tài sản: Quỹ mở B", kỳ "Tất cả".
  - S9: thẻ "Giá trị thay đổi lớn" chỉ hỏi Quỹ mở B (+40,0%), không hỏi tiền mặt (+66,7%); "Ghi nạp" → "Đã ghi nạp", "Hoàn tác" → hỏi lại, "Không phải" → thẻ ẩn; chiều giảm "Ghi rút 47.000.000 ₫". Công tắc "Tính vào phần đầu tư" ở form nhóm, mặc định bật.
  - Ghi nhận, chưa sửa: ký hiệu "⇄" của Chuyển nội bộ hiện nhỏ hơn "M" / "+" (font của app không có ký tự này, Android dùng font dự phòng).
- Tiêu chí "backup mang theo giao dịch" chuyển sang F-017 (OQ1).

### Checkpoint: Xong
- [x] Mọi Success Criteria của spec đã có test hoặc đã kiểm trên máy.
- [x] Người dùng duyệt trước khi mở PR. — Đã qua: PR đã được duyệt và merge (MVP release, 09/12/2026).

## Đối chiếu Success Criteria của spec

| Tiêu chí | Task |
|---|---|
| FPT: chip Mua, Bán, Nhận lãi, Nhận cổ tức, Phí, Khác | T1, T9 |
| Mua 100 × 90.000 + phí → dòng tính, dòng giá vốn, "Cập nhật số lượng thành 1.100 cổ phiếu?" → 99tr, giá vốn 89.013.500 | T1, T2, T5, T9, T10, T18 |
| "Không" → giá trị 85tr, giá vốn 89.013.500 | T10 |
| Bán 200 → giá vốn giảm 16.184.273 | T2, T5 |
| Bán 2.000 → cảnh báo, vẫn lưu | T1, T9 |
| Giao dịch 30/11 → không hộp thoại | T2, T5, T10 |
| Chuyển nội bộ 20tr → "Tính là nạp…", H-S1 "+20.000.000 ₫", giá trị không đổi | T2, T8, T11, T12, T18 |
| Nạp 10tr → "Cập nhật giá trị thành 60tr?", giá vốn 45 → 55tr | T2, T5, T10 |
| Sửa phí về 0 → giá vốn 89tr, mốc không đổi | T6, T9 |
| Huỷ mua → "Đã huỷ", giá vốn trừ lại, giá trị không đổi, không tính nạp | T6, T8, T13, T18 |
| FPT có giao dịch → không có "Xoá" | T7, T18 |
| H-S1 nhóm tháng, tìm "fpt" / "quy mo", "Lọc · 1" | T8, T12, T13 |
| Cài mới → "Chưa có giao dịch nào" | T12 |
| F-022 Quỹ mở B +40% → thẻ, "Ghi nạp", "Đã ghi nạp", H-S1, "Hoàn tác" | T16, T17, T18 |
| FPT +25%, Vietcombank +50% → không hỏi | T16 |
| Database version mới, migration, schema, test | T3 |
| Backup mang theo giao dịch (F-017) | Xem OQ1 |
| Cổng xanh, độ phủ | Mọi task |
| Kiểm trên máy sáng / tối | T18 |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Giá vốn lệch khi sửa / huỷ nhiều lần | Cao | Luôn trả lại `cost_delta` đã lưu rồi tính lại, trong một transaction; test chuỗi ghi → sửa → huỷ ở T6 |
| SQL của `Migration7To8` lệch schema Room (FK `RESTRICT`, index, `NOT NULL`, giá trị mặc định cột mới) | Cao | `runMigrationsAndValidate` so với `8.json`; viết SQL từ chính `8.json` |
| `AhaNavHost.kt` (192), `QuickUpdateViewModel.kt` (188), `CategoryFormViewModel.kt` (226) vượt 200 dòng | Trung bình | Route mới ở `TransactionNavigation.kt`; ViewModel riêng cho thẻ F-022; prefactor ở T15; T14 tách route nền tảng nếu cần |
| TX-S1 có nhiều trạng thái (9 loại × tạo / sửa × có / chưa có tài sản) | Trung bình | Quy tắc ở domain (T1, T2) đã test; ViewModel chỉ ghép; tách phần sửa nếu T9 quá lớn |
| Tìm không dấu chậm với nhiều giao dịch | Thấp | Gấp sẵn chuỗi tìm của mỗi dòng một lần mỗi lần phát; trễ 300 ms; lọc kỳ bằng index trước |
| T3, T9, T12, T15 ở cỡ L | Trung bình | Tách như ghi trong từng task nếu vượt 5 file code |

## Open Questions

1. **Tiêu chí "backup mang theo giao dịch":** F-017 chưa làm. Đề xuất: chuyển tiêu chí này sang F-017, như F-011 (OQ3). Bảng mới nằm trong cùng database nên backup của F-017 tự mang theo.
2. **"Giá trị hiện tại" ở T6 khi ghi rút từ F-022:** lúc chạm "Ghi rút", mốc của lượt cập nhật nhanh đã thay giá trị hiện tại bằng giá trị sau (ví dụ quỹ 50tr → 30tr, rút 20tr, giá vốn 45tr). Theo nghĩa đen T6, phần trừ = 20 × 45 ÷ 30 = 30tr. Rút từ TX-S1 thì giá trị hiện tại còn là giá trị trước khi rút. Đề xuất: F-022 dùng giá trị **trước** lượt cập nhật (50tr → trừ 18tr, tức 40% giá vốn), cho khớp với rút ghi từ TX-S1. Nạp không bị ảnh hưởng.
3. **Thứ tự feature:** plan này đi tiếp theo số (F-013, Should) trong khi F-017, F-018, F-019 là Must. Đề xuất: giữ F-013 như các lần trước (F-004 Should cũng làm theo số).
