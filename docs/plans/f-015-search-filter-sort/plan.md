# Implementation Plan: F-015 — Tìm kiếm, lọc, sắp xếp tài sản

**Trạng thái:** Đã duyệt 2026-12-08; Open Question 1 chọn theo đề xuất (giữ cách tìm của F-013).

Spec: [`docs/specs/f-015-search-filter-sort/spec.md`](../../specs/f-015-search-filter-sort/spec.md) (rev 1, đã duyệt 2026-12-06) · Spec liên quan: [`f-002`](../../specs/f-002-asset-management/spec.md) (S4), [`f-011`](../../specs/f-011-goals/spec.md) (phân bổ, M12), [`f-013`](../../specs/f-013-transactions/spec.md) (`TextSearch`) · Bản mẫu: `docs/design/prototype/AssetList.dc.html`

## Overview

Thêm vào S4 (mục "Tài sản" của tab Tài sản):
- ô tìm;
- nút "Lọc · N";
- chip nhóm;
- dòng đếm;
- trạng thái "Không có tài sản phù hợp";
- sheet "Lọc và sắp xếp".

Tìm không phân biệt dấu, theo từng từ. Lọc theo nhóm, nền tảng, mục tiêu, trạng thái; sắp xếp trong nhóm theo giá trị, tên, ngày cập nhật. Lọc chạy trong `domain`, ngoài luồng giao diện, trên `Flow` của S4. Trạng thái nằm trong `SavedStateHandle`.

**Không đổi database**, không thêm thư viện.

## Hiện trạng (đọc lại repo 2026-12-08)

- **`core/common/TextSearch.kt` đã có từ F-013**, nhưng khác spec F-015:
  - `fold` chưa bỏ khoảng trắng đầu cuối và chưa gộp khoảng trắng (F1);
  - `matches(query, vararg fields)` khớp **nguyên chuỗi** tìm trong một trường, còn F2 cần **mọi từ** khớp ở ít nhất một trường.
  - Hai chỗ dùng: `domain/transaction/TransactionRowLookup.kt` (H-S1) và `presentation/transaction/AssetPickerSheet.kt`. Có `TextSearchTest`.
- **S4:**
  - `ObserveAssetsUseCase` trả `AssetOverview` gồm `groups` (chỉ `TRACKED`, nhóm theo tổng giảm dần, trong nhóm theo giá trị rồi tên) và `stopped`. `AssetListItem` có `asset`, `current` (mốc hiện tại, có `valuationDate`), `platformName`, `staleDays`.
  - `AssetListViewModel` chỉ có `stoppedExpanded`.
  - `AssetListScreen.kt` (140 dòng) có `Summary`, `EmptyAssets` và phần "Đã ngừng theo dõi" mở / thu bằng `StoppedHeader`.
  - `StoppedHeader` còn được `PlatformDetailScreen` dùng, nên giữ nguyên.
- **F-011 có sẵn:**
  - `GoalRepository.observeGoals()` và `observeAllocations()` (`GoalAllocation(goalId, assetId, percent)`);
  - `GoalOrder.active` / `byLatestChange` (M12);
  - chuỗi `goal_label_paused` / `goal_label_completed` ("{tên} · Tạm dừng" / "… · Đã xong").
- **Điều hướng:**
  - tab Tài sản là một đích của `NavHost`; `navigateToTopLevel` dùng `saveState` / `restoreState`;
  - ViewModel của S4 ở trên entry đó, nên đi sang S7 hay đổi tab rồi quay lại vẫn giữ `SavedStateHandle`;
  - chạm tổng tài sản ở S0 gọi `onOpenAssets`, đặt `assetsSection = ASSETS` rồi `navigateToTopLevel(ASSETS)`. F11 ("giữ nguyên bộ lọc") vì thế đã được bảo đảm, chỉ cần test.

## Architecture Decisions

| Quyết định | Lý do |
|---|---|
| F2 là hàm mới `TextSearch.matchesEveryWord(query, fields)`. `matches` của F-013 giữ nguyên hành vi. | Spec F-015 chỉ nói F-013 "dùng chung `TextSearch.fold`". Đổi `matches` sang khớp từng từ sẽ làm kết quả tìm giao dịch rộng ra, ngoài phạm vi. (Open Question 1) |
| `fold` thêm bỏ khoảng trắng đầu cuối và gộp khoảng trắng (F1). | Spec F1. Với F-013, việc này chỉ làm chữ tìm có khoảng trắng thừa vẫn khớp, không làm mất kết quả nào. |
| Tìm và lọc là hàm thuần `AssetFilter.apply(overview, allocations, query): FilteredAssets` trong `domain/asset/filter/`; `FilterAssetsUseCase` ghép `Flow` của S4 với phân bổ và mục tiêu, `flowOn(Dispatchers.Default)` (F12). | Hàm thuần test nhanh ở mọi nhánh; use case chỉ ghép luồng. |
| `AssetQuery` là data class: `text`, `categoryId?`, `platformId?`, `goal` (`All` / `Unallocated` / `Goal(id)`), `status` (`TRACKED` mặc định / `STOPPED` / `ALL`), `sort` (`VALUE` mặc định / `NAME` / `OLDEST_UPDATE`). | Một kiểu cho cả ViewModel, domain và `SavedStateHandle` (lưu từng trường dạng chuỗi). |
| Chờ 300 ms (F3) đặt ở ViewModel: chữ trong ô cập nhật ngay, còn chữ dùng để lọc đi qua `debounce(300)`. | Ô tìm không trễ; lọc chỉ chạy một lần khi gõ liên tục. |
| Phần "Đã ngừng theo dõi" ở trạng thái "Tất cả" luôn mở, không có nút mở / thu (F6). `stoppedExpanded` và `toggleStopped` bị bỏ khỏi S4. | Spec F6: bộ lọc trạng thái thay cho nút mở / thu. |
| Sheet dùng `ModalBottomSheet` và `FilterChip`. | Material 3 có sẵn; không thêm thư viện. |

## Dependencies

| Wave | Task | Blocked by | Song song với |
|---|---|---|---|
| 1 | T1 `TextSearch` F1, F2 | — | — |
| 2 | T2 `AssetFilter`: tìm, lọc, trạng thái, đếm, chip (F2, F4, F6, F7, F8) | T1 | — |
| 3 | T3 sắp xếp, số bộ lọc, lựa chọn nền tảng và mục tiêu, `FilterAssetsUseCase` (F5, F9, F10, F12) | T2 | — |
| 4 | T4 `AssetListViewModel`: `SavedStateHandle`, chờ 300 ms (F3, F11) | T3 | — |
| 5 | T5 S4: ô tìm, nút "Lọc", chip, dòng đếm, không có kết quả | T4 | — |
| 6 | T6 sheet "Lọc và sắp xếp" | T5 | — |
| 7 | T7 luồng nghiệm thu và kiểm trên máy | T6 | — |

Critical path: T1 → T2 → T3 → T4 → T5 → T6 → T7 (một chuỗi, làm từ trên xuống).

## Task List

### Phase 1: Domain

#### Task 1: `TextSearch` theo F1, F2

**Description:**
- `fold`: thêm `trim()` và gộp khoảng trắng.
- Hàm mới `matchesEveryWord(query: String, fields: List<String?>): Boolean`: tách chữ tìm đã chuẩn hoá thành từ; khớp khi mọi từ là chuỗi con của ít nhất một trường; chữ tìm rỗng thì khớp.
- `matches` của F-013 không đổi.

**Acceptance criteria:**
- [x] "Tiết Kiệm" → "tiet kiem"; "Đồng" → "dong"; NFC và NFD cho cùng kết quả; "  sổ   tiết  " → "so tiet".
- [x] "fpt tcbs" khớp ("FPT", "TCBS", null); "fpt vcb" không khớp; "dao han" khớp ghi chú "đáo hạn tháng 6"; chữ tìm chỉ có khoảng trắng khớp mọi thứ; trường `null` bị bỏ qua.
- [x] `TextSearchTest` cũ của F-013 vẫn xanh.

**Verification:** `./gradlew testDebugUnitTest --tests "*TextSearchTest"` + cổng.

**Blocked by:** —

**Files likely touched:** `core/common/TextSearch.kt`, `test/.../core/common/TextSearchTest.kt`.

**Estimated scope:** XS.

#### Task 2: `AssetFilter`: tìm, lọc, trạng thái, đếm, chip nhóm

**Description:**
- `domain/asset/filter/AssetQuery.kt` (mới): `AssetQuery`, `GoalFilter`, `StatusFilter`, `AssetSort`.
- `domain/asset/filter/AssetFilter.kt` (mới): `apply(overview, allocations, query): FilteredAssets` với `FilteredAssets(groups, stopped, count, total, categoryChips, effectiveCategoryId)`.
  - F2: tìm trên tên tài sản, tên nền tảng, ghi chú.
  - F4: AND giữa nhóm, nền tảng, mục tiêu ("Chưa phân bổ" = không có dòng `goal_allocation` nào), trạng thái.
  - F6:
    - `TRACKED` → các nhóm như S4;
    - `STOPPED` → chỉ tài sản `STOPPED`, gom theo nhóm;
    - `ALL` → các nhóm `TRACKED`, rồi `stopped` ở cuối.
  - F7: `count` là số tài sản khớp, `total` chỉ tính `TRACKED`; ở `STOPPED` thì không có `total`.
  - F8:
    - chip là các nhóm có ít nhất một tài sản trong trạng thái đang chọn, theo thứ tự nhóm của S4;
    - chip tính trước khi áp tìm và các bộ lọc khác, đúng như bản mẫu;
    - nhóm đang chọn không còn trong danh sách chip thì `effectiveCategoryId = null` ("Tất cả").
  - Thứ tự nhóm theo tổng giảm dần tính trên tài sản còn lại (F5, phần thứ tự nhóm). `sharePercent` tính trên `total` sau lọc.

**Acceptance criteria (dữ liệu mẫu của spec):**
- [x] "tiet kiem" → hai sổ tiết kiệm, `count` 2; "tcbs" → FPT, E1VFVN30; "fpt tcbs" → FPT; "dao han" → "Sổ tiết kiệm 12 tháng"; "xyz" → rỗng.
- [x] Nhóm "Cổ phiếu" → FPT; nền tảng TCBS → FPT, E1VFVN30; "Chưa phân bổ" → chỉ tài sản không có phân bổ; một mục tiêu → chỉ tài sản có phân bổ vào nó; kết hợp tìm + nền tảng + nhóm.
- [x] `STOPPED` → chỉ "Vàng nhẫn", chip chỉ có "Vàng", không có tổng; `ALL` → nhóm `TRACKED` rồi phần đã ngừng; tổng chỉ cộng `TRACKED`.
- [x] Đang chọn "Tiền gửi" rồi đổi sang `STOPPED` → `effectiveCategoryId` về `null`.

- Ghi chú:
  - `AssetFilter.apply` nhận danh sách phẳng `AssetListItem` cùng bản đồ nhóm, không nhận `AssetOverview`. `AssetOverview` không có nhóm của tài sản đã ngừng; danh sách phẳng cũng giúp dữ liệu test viết thẳng được.
  - Chip nhóm xếp theo `sortOrder` của nhóm (thứ tự trong "Nhóm tài sản"), không theo tổng như thẻ nhóm, để chip không đổi chỗ khi giá trị đổi.
  - Nhóm của tài sản đã ngừng (trạng thái `STOPPED`) có tổng nhưng không có tỉ lệ %.

**Verification:** `./gradlew testDebugUnitTest --tests "*AssetFilterTest"` + cổng.

**Blocked by:** T1.

**Files likely touched:** `domain/asset/filter/AssetQuery.kt` (mới), `domain/asset/filter/AssetFilter.kt` (mới), `test/.../domain/asset/filter/AssetFilterTest.kt` (mới), `test/.../domain/asset/filter/FilterSampleData.kt` (mới, dữ liệu mẫu của spec).

**Estimated scope:** M.

#### Task 3: Sắp xếp, số bộ lọc, lựa chọn trong sheet, `FilterAssetsUseCase`

**Description:**
- F5 trong `AssetFilter`:
  - `VALUE`: giá trị giảm dần, bằng nhau thì theo tên;
  - `NAME`: `Collator` vi-VN;
  - `OLDEST_UPDATE`: `current.valuationDate` tăng dần, bằng nhau thì theo tên.
- F10: `AssetQuery.activeFilterCount` đếm nền tảng, mục tiêu, trạng thái và sắp xếp khác mặc định (chip nhóm và chữ tìm không tính).
- F9: `FilterOptions`:
  - nền tảng: mọi nền tảng có ít nhất một tài sản (kể cả nền tảng đã lưu trữ), theo tên;
  - mục tiêu: các mục tiêu theo M12 (`ACTIVE` theo `GoalOrder.active`, rồi `PAUSED` / `COMPLETED` theo `GoalOrder.byLatestChange`), kèm trạng thái để giao diện gắn hậu tố, rồi "Chưa phân bổ";
  - chỉ có mục tiêu khi có ít nhất một mục tiêu.
- `FilterAssetsUseCase(query: Flow<AssetQuery>): Flow<FilteredAssetsWithOptions>`:
  - `combine(observeAssets(), goals.observeAllocations(), goals.observeGoals(), query)`;
  - `flowOn(Dispatchers.Default)`, dispatcher tiêm vào để test (F12).

**Acceptance criteria:**
- [x] "Cập nhật lâu nhất": trong Tiền gửi, "Sổ tiết kiệm online" (15/10/2026) đứng trước "Sổ tiết kiệm 12 tháng" (01/12/2026); "Tên A–Z": "Sổ tiết kiệm 12 tháng" đứng trước; thứ tự nhóm vẫn theo tổng.
- [x] Số bộ lọc: mặc định 0; nền tảng TCBS → 1; thêm sắp xếp "Tên A–Z" → 2; chip nhóm và chữ tìm → không tăng.
- [x] Lựa chọn nền tảng có nền tảng đã lưu trữ còn tài sản, không có nền tảng không có tài sản; mục tiêu theo M12; không có mục tiêu nào → không có nhóm "Mục tiêu".
- [x] Use case: dữ liệu đổi (thêm tài sản, thêm phân bổ) → kết quả mới phát ra mà không đổi `query`.

- Ghi chú: `FilterAssetsUseCase` trả `AssetSearchResult(overview, filtered, options)`; `overview` giữ lại để S4 biết khi nào là trạng thái trống của F-002. Mục tiêu không `ACTIVE` xếp chung theo lần đổi trạng thái gần nhất, như `ObserveAssetAllocationsUseCase` đang làm.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.asset.filter.*"` + cổng.

**Blocked by:** T2.

**Files likely touched:** `domain/asset/filter/AssetFilter.kt`, `domain/asset/filter/FilterOptions.kt` (mới), `domain/asset/filter/FilterAssetsUseCase.kt` (mới), test tương ứng.

**Estimated scope:** M.

### Checkpoint: Domain
- [x] Cổng xanh (gói `domain/asset/filter`: 114/114 dòng, 57/58 nhánh); độ phủ `domain` ≥ 90% dòng, ≥ 80% nhánh; mọi quy tắc F1–F10 có test.

### Phase 2: Giao diện

#### Task 4: `AssetListViewModel` giữ query trong `SavedStateHandle` và chờ 300 ms

**Description:**
- `AssetListViewModel(savedState, filterAssets)`:
  - mỗi trường của `AssetQuery` là một khoá trong `SavedStateHandle`;
  - `searchText` (cho ô tìm) cập nhật ngay; chữ đưa vào lọc qua `debounce(300)`;
  - các bộ lọc khác áp ngay;
  - thao tác: `onSearchChange`, `onCategory`, `onPlatform`, `onGoal`, `onStatus`, `onSort`, `resetSheet` (về mặc định nền tảng, mục tiêu, trạng thái, sắp xếp; không đụng chữ tìm và chip nhóm), `clearAll` (về mặc định mọi thứ).
- `AssetListUiState` có `overview` (để biết S4 trống), `filtered`, `options`, `searchText`, `query`, `filterCount`. Bỏ `stoppedExpanded`, `toggleStopped`.

**Acceptance criteria:**
- [x] Gõ "t", "ti", "tiet" liên tiếp trong 300 ms → lọc chỉ chạy một lần với "tiet" (Turbine, thời gian ảo); ô tìm hiện ngay từng chữ.
- [x] Một `SavedStateHandle` có sẵn chữ tìm và bộ lọc (giả lập quay lại hoặc xoay màn) → ViewModel mới mở ra đúng trạng thái đó.
- [x] `resetSheet` giữ chữ tìm và chip nhóm; `clearAll` về mặc định hết.

- Ghi chú:
  - Xoá chữ tìm (kể cả "Xoá tìm kiếm và bộ lọc") áp ngay, không chờ 300 ms; chỉ khi gõ mới chờ.
  - `AssetSearchResult` mang theo `query` đã áp, nên `uiState.query` luôn khớp với danh sách đang hiện.
  - F8: khi kết quả báo nhóm đang chọn không còn trong chip, ViewModel ghi `null` vào trạng thái đã lưu, nên chip về "Tất cả" thật chứ không chỉ trên màn.
  - Để task này biên dịch, S4 đã đổi sang vẽ từ kết quả đã lọc. Nút mở / thu phần đã ngừng tạm giữ bằng `rememberSaveable` trong màn; T5 thay nó theo F6.

**Verification:** `./gradlew testDebugUnitTest --tests "*AssetListViewModelTest"` + cổng.

**Blocked by:** T3.

**Files likely touched:** `presentation/asset/list/AssetListViewModel.kt`, `test/.../presentation/asset/list/AssetListViewModelTest.kt`.

**Estimated scope:** S.

#### Task 5: S4: ô tìm, nút "Lọc", chip nhóm, dòng đếm, không có kết quả

**Description:**
- `presentation/asset/list/AssetSearchBar.kt` (mới):
  - `OutlinedTextField` với `AhaRadius.input`, nhãn trình đọc màn hình "Tìm tài sản", gợi ý "Tên, nền tảng, ghi chú", kính lúp;
  - nút xoá chữ "Xoá tìm kiếm" khi có chữ; IME "Tìm" thì đóng bàn phím;
  - bên phải là nút "Lọc" / "Lọc · {N}", mô tả "Lọc và sắp xếp, đang bật {N}".
- `presentation/asset/list/CategoryChips.kt` (mới): hàng `FilterChip` cuộn ngang, "Tất cả" + các nhóm của F8.
- `AssetListScreen.kt`:
  - danh sách theo `filtered`;
  - dòng đếm F7: "{N} tài sản" + tổng; ở trạng thái `STOPPED` là "{N} tài sản đã ngừng theo dõi", không tổng;
  - trạng thái `ALL` hiện tiêu đề "Đã ngừng theo dõi" và các dòng, không mở / thu;
  - không có kết quả: "Không có tài sản phù hợp" / "Thử từ khoá khác hoặc bỏ bớt bộ lọc." / nút "Xoá tìm kiếm và bộ lọc";
  - S4 trống giữ như F-002, không có ô tìm, nút "Lọc", chip.
- Hàng tài sản và thẻ nhóm dùng lại `AssetGroupCard.kt`. Mỗi file dưới 200 dòng.

**Acceptance criteria:**
- [x] Ô tìm có gợi ý; gõ chữ → nút xoá chữ hiện, bấm → ô trống.
- [x] Chip "Cổ phiếu" → chỉ FPT; nút vẫn là "Lọc".
- [x] `filterCount` 1 → nút "Lọc · 1"; mô tả đúng.
- [x] Không có kết quả → đủ ba dòng chữ; bấm nút → gọi `clearAll`.
- [x] `STOPPED` → "1 tài sản đã ngừng theo dõi", không có số tiền tổng.
- [x] S4 trống → không có "Tìm tài sản", không có "Lọc".

- Ghi chú:
  - T5 và T6 vào chung một commit: F6 bỏ nút mở / thu "Đã ngừng theo dõi (N)", nên bốn flow test cũ (`AssetLifecycleFlowTest`, `ArchivedCategoryFlowTest` ×2, `StaleDataFlowTest`) chỉ còn đường tới tài sản đã ngừng qua sheet "Lọc". Các test đó nay đi "Lọc" → "Đã ngừng theo dõi" → "Xem N tài sản".

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.asset.list.*"` + cổng.

**Blocked by:** T4.

**Files likely touched:** `presentation/asset/list/AssetSearchBar.kt` (mới), `presentation/asset/list/CategoryChips.kt` (mới), `presentation/asset/list/AssetListScreen.kt`, `res/values/strings.xml`, `test/.../presentation/asset/list/AssetListScreenTest.kt`.

**Estimated scope:** M.

#### Task 6: Sheet "Lọc và sắp xếp"

**Description:**
- `presentation/asset/list/AssetFilterSheet.kt` (mới):
  - `ModalBottomSheet`, tiêu đề "Lọc và sắp xếp", nút đóng "Đóng bộ lọc";
  - các nhóm chip chọn một, theo thứ tự: "Nền tảng" (F9) · "Mục tiêu" (F9, chỉ khi có mục tiêu; hậu tố " · Tạm dừng" / " · Đã xong") · "Trạng thái" · "Sắp xếp trong nhóm";
  - chọn chip áp ngay vào danh sách;
  - "Đặt lại" gọi `resetSheet`; "Xem {N} tài sản" (đếm sống) đóng sheet.
- S4 mở sheet từ nút "Lọc"; trạng thái mở / đóng dùng `rememberSaveable`.

**Acceptance criteria:**
- [x] Sheet có đủ bốn nhóm theo thứ tự (khi có mục tiêu); không có mục tiêu thì không có nhóm "Mục tiêu".
- [x] Chọn "TCBS" → danh sách phía sau còn FPT, E1VFVN30; nút "Xem 2 tài sản"; nút ngoài là "Lọc · 1".
- [x] "Đặt lại" → về mặc định trong sheet, chữ tìm và chip nhóm còn nguyên.
- [x] "Xem {N} tài sản" và "Đóng bộ lọc" đóng sheet.

- Ghi chú: hai tiêu chí giữa và cuối kiểm trên S4 thật trong `AssetSearchFlowTest` (Hilt); nội dung sheet kiểm riêng trong `AssetFilterSheetTest`. T7 thêm các ca giữ trạng thái vào cùng file này.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.asset.list.*"` + cổng.

**Blocked by:** T5.

**Files likely touched:** `presentation/asset/list/AssetFilterSheet.kt` (mới), `presentation/asset/list/AssetListScreen.kt`, `res/values/strings.xml`, `test/.../presentation/asset/list/AssetFilterSheetTest.kt` (mới).

**Estimated scope:** M.

### Phase 3: Nghiệm thu

#### Task 7: Luồng nghiệm thu và kiểm trên máy

**Description:**
- Flow test (Hilt, `MainActivity`), dữ liệu mẫu của spec:
  1. tab Tài sản, gõ "tiet kiem" → chỉ hai sổ tiết kiệm → chạm một sổ → S7 → quay lại → chữ tìm và danh sách lọc còn nguyên;
  2. chọn bộ lọc, sang S0, chạm tổng tài sản → tab Tài sản giữ nguyên bộ lọc (F11);
  3. tạo lại activity với trạng thái đã lưu → giữ nguyên; mở app mới → mặc định.
- Kiểm trên máy (bật `stay awake` khi test, tắt khi xong; sao lưu dữ liệu app trước, trả lại sau):
  - gõ không dấu, lọc khi gõ, chip, sheet, "Đặt lại", "Xem N tài sản", không có kết quả, xoay màn;
  - chế độ sáng và tối.

**Acceptance criteria:**
- [x] Mọi Success Criteria của spec có test hoặc đã kiểm trên máy (bảng đối chiếu dưới).
- [x] Database vẫn version 8; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh (97,6% dòng, 92,3% nhánh).

- Ghi chú:
  - `AssetSearchFlowTest` có năm ca: sheet nối với danh sách, "Đặt lại" / "Đóng bộ lọc", "tiet kiem" qua S7 rồi quay lại, S0 → "Tổng tài sản" giữ bộ lọc (F11), tạo lại activity.
  - `recreate()` giữ nguyên ViewModel, nên trường hợp tiến trình bị dừng do `AssetListViewModelTest` phủ (ViewModel mới đọc cùng `SavedStateHandle`).
  - Kiểm trên máy (Android 15, 08/12/2026, dữ liệu mẫu của spec, sáng và tối): gõ không dấu "tiet kiem" → hai sổ; "dao han" → sổ 12 tháng; "xyz" → không có kết quả, nút xoá đưa về đủ; sheet: TCBS → "Xem 2 tài sản", "Lọc · 1"; "Đã ngừng theo dõi" → "Vàng nhẫn", chip "Tất cả" + "Vàng"; "Quỹ khẩn cấp" → 1; "Đặt lại"; xoay màn, S7, S0 → tổng tài sản đều giữ; dừng hẳn app rồi mở lại → mặc định. Dữ liệu app trên máy đã trả lại như trước.

**Verification:** cổng đầy đủ + kiểm tay trên máy.

**Blocked by:** T6.

**Files likely touched:** `test/.../presentation/asset/list/AssetSearchFlowTest.kt` (mới), `docs/plans/f-015-search-filter-sort/plan.md`.

**Estimated scope:** S.

#### Sửa giao diện sau khi kiểm trên máy

- [x] Nút "Lọc" cao bằng ô tìm (`AhaSize.inputHeight`).
- [x] Ô tìm bỏ focus khi bấm "Tìm" trên bàn phím, khi đóng bàn phím bằng nút quay lại, và khi mở sheet, nên viền đậm không còn đọng lại.
- [x] "Lọc · {N}" tô màu chính như bản mẫu; "Lọc" giữ viền.

- Ghi chú:
  - Ô tìm hẹp lại khi nút thành "Lọc · {N}": bản mẫu cũng vậy (`flex: none`), nên giữ.
  - Ô tìm vẫn bo `AhaRadius.input` theo spec, dù bản mẫu bo tròn hết.
  - Đã kiểm trên máy, sáng và tối; test: `AssetListSearchScreenTest` (chiều cao, hai ca bỏ focus). Màu của nút chỉ kiểm bằng mắt.

### Checkpoint: Xong
- [x] Mọi Success Criteria của spec đã có test hoặc đã kiểm trên máy.
- [x] Người dùng duyệt trước khi mở PR. — Đã qua: PR đã được duyệt và merge (MVP release, 09/12/2026).

## Đối chiếu Success Criteria của spec

| Tiêu chí | Task |
|---|---|
| "tiet kiem" → hai sổ, "2 tài sản" | T1, T2, T5, T7 |
| "tcbs", "fpt tcbs", "dao han" | T1, T2 |
| "xyz" → không có kết quả; "Xoá tìm kiếm và bộ lọc" → đủ danh sách | T2, T4, T5 |
| Chip "Cổ phiếu" → FPT; chip không đổi số trên "Lọc" | T2, T3, T5 |
| Sheet: TCBS → FPT, E1VFVN30, "Lọc · 1"; "Đặt lại" | T3, T6 |
| "Cập nhật lâu nhất" / "Tên A–Z" và "Lọc · 1" | T3, T6 |
| "Đã ngừng theo dõi" → "Vàng nhẫn", "1 tài sản đã ngừng theo dõi", chip "Tất cả" + "Vàng" | T2, T5 |
| "Chưa phân bổ" → tài sản không có phân bổ | T2, T6 |
| S7 rồi quay lại giữ nguyên; mở lại app về mặc định | T4, T7 |
| Cổng xanh, độ phủ `domain` | mọi task |
| Database không đổi version | T7 |
| Kiểm trên máy sáng / tối | T7 |

## Risks and Mitigations

| Rủi ro | Mức | Cách xử lý |
|---|---|---|
| `fold` thêm gộp khoảng trắng ảnh hưởng tìm giao dịch (F-013) | Low | Chỉ làm khớp thêm khi có khoảng trắng thừa; `TextSearchTest` và test H-S1 cũ phải xanh. |
| `debounce` trong ViewModel làm flow test chờ thật 300 ms | Low | Flow test dùng `waitUntil`; test ViewModel dùng thời gian ảo. |
| `AssetListScreen.kt` vượt 200 dòng | Med | Ô tìm, chip, sheet, trạng thái không có kết quả nằm ở file riêng. |
| Bỏ nút mở / thu phần đã ngừng làm hỏng test S4 cũ | Low | Sửa các test đó theo F6 trong T5; `StoppedHeader` của S6 (`PlatformDetailScreen`) không đụng. |

## Open Questions

1. **F2 cho tìm giao dịch (F-013).** Khuyên dùng: F-015 dùng hàm mới `matchesEveryWord`, tìm giao dịch giữ cách khớp nguyên chuỗi như hiện tại. Cách khác: đổi luôn `matches` sang khớp từng từ cho cả F-013 (tìm giao dịch "fpt tcbs" sẽ ra kết quả, nhưng đây là đổi hành vi của F-013 ngoài spec này).
