# Implementation Plan: F-006 — Định giá từng tài sản và lịch sử định giá

**Trạng thái:** Đã duyệt 2026-12-06 (người dùng chạy `/nxv:build auto` sau khi xem plan). Làm trong worktree riêng `../aha-f006` vì thư mục repo chính đang được các phiên khác dùng.

Spec: [`docs/specs/f-006-valuations/spec.md`](../../specs/f-006-valuations/spec.md) · Brief: [`docs/requirements/aha-wealth/brief.md`](../../requirements/aha-wealth/brief.md) · Plan trước: [`f-002`](../f-002-asset-management/plan.md)

## Overview

Thêm vào S7 cách ghi mốc định giá mới (sheet S8), sửa và xoá mốc (sheet S9), và biểu đồ lịch sử. Không đổi cấu trúc database. Làm tầng dữ liệu và domain trước (Phase 1), rồi mỗi task giao diện là một đường đi người dùng thấy được (Phase 2).

## Hiện trạng repo (đã kiểm 2026-12-06)

- `AssetRepository` có 10 hàm, chưa có hàm ghi, sửa hay xoá một mốc. Có 2 bản cài đặt: `RoomAssetRepository` (main) và `InMemoryAssetRepository` (test). Lệnh kiểm: `grep -rln ': AssetRepository' app/src`.
- `AssetDao` có `insertValuation`, `valuations`, `observeValuations`, `valuationCount`. Chưa có truy vấn mốc theo ngày, chưa có sửa hay xoá mốc.
- `AssetValidation` đã có các kiểm tra số lượng, giá và số tiền (`quantityError`, `isPositiveWhole`), nhưng đang là `private`.
- `AssetError` là `sealed interface`. Chỉ một chỗ `when` phải liệt kê đủ các trường hợp: `AssetError.field` trong `presentation/asset/form/AssetFormText.kt`.
- Ở `presentation/asset/form/` có sẵn để dùng lại: `AssetTextField` (với `NumericInput.QUANTITY` / `AMOUNT`), `DateField`, `ValuationDatePicker`, `amountLabelRes`, `messageFor`, `AmountVisualTransformation`. `DiscardDialog` nhận `AssetFormActions` (1 chỗ gọi, `AssetFormScreen.kt:212`).
- App **chưa có** `ModalBottomSheet` và **chưa có** Snackbar nào. Token đã có sẵn: `AhaRadius.bottomSheet` (24dp), `AhaSize.chartStroke` (2dp); `inverseSurface` dùng cho Snackbar, `surfaceContainerLow` (= `surface`) cho bottom sheet.
- `AssetDetailScreen.kt` dài 293 dòng, quá mức 200 dòng mỗi file. `AssetFormScreen.kt` dài 213 dòng, nhưng F-006 không sửa file này.

## Architecture Decisions

| Quyết định | Lý do |
|---|---|
| Repository thêm 5 hàm: `getValuation(id)`, `findValuationOn(assetId, date)`, `addValuation(valuation, replacingId: String?)`, `updateValuation(valuation)`, `deleteValuation(id)`. DAO thay mốc cùng ngày bằng một hàm `@Transaction` (xoá rồi chèn) | V2 cần thay mốc trong một transaction. Use case quyết định có thay hay không, DAO chỉ làm cho nguyên tử |
| Lỗi theo trường dùng lại `AssetError` (`QuantityInvalid`, `QuantityTooPrecise`, `PriceInvalid`, `AmountInvalid`, `DateInFuture`) và thêm `AssetError.DateTaken` (trường `DATE`) cùng `AssetError.ValuationAmountInvalid` (trường `AMOUNT`, "Số tiền phải là số nguyên từ 0 trở lên.": mốc của tài sản `TOTAL_VALUE` nhận 0 theo spec rev 2, còn tạo tài sản theo A1 vẫn cần > 0). Kết quả use case là `ValuationResult`: `Saved`, `Invalid(errors)`, `NotFound`, `AssetStopped`, `LastValuation` | Câu lỗi giống S6 nên dùng lại `messageFor`. Các trường hợp bị chặn có kiểu riêng, giống `AssetActionResult` |
| `ValuationRules` (domain) gom V1 (kiểm số và ngày), giá trị mới (`ValuationMath`), mức chênh và % V5. Đổi `quantityError` / `isPositiveWhole` của `AssetValidation` thành `internal` để dùng chung | Mọi phép tính tiền ở domain và có unit test (Boundaries của spec). Presentation chỉ định dạng |
| ViewModel riêng cho sheet: `ValuationSheetViewModel` (`@HiltViewModel`). Lấy trong `AssetDetailRoute` trên cùng back stack entry với S7 nên đọc được `ARG_ID`. Nó giữ chế độ (thêm, hoặc sửa mốc `id`), bản nháp, lỗi, cờ "đã bấm lưu", hộp thoại bỏ thay đổi / xoá và thông báo cho snackbar | `AssetDetailViewModel` giữ nguyên kích thước. Trạng thái sheet sống qua xoay màn |
| Snackbar: S7 bọc nội dung trong `Scaffold` có `SnackbarHost`. ViewModel phát `message: StateFlow<ValuationMessage?>`; màn hình hiện rồi gọi `onMessageShown()` | Snackbar đầu tiên của app. Dùng state chứ không dùng `Channel` để test được bằng Turbine và không mất khi xoay màn |
| Phần nội dung sheet (`ValuationSheetContent`) tách khỏi `ModalBottomSheet`. Test màn hình gọi thẳng phần nội dung; test luồng Hilt đi qua sheet thật | `ModalBottomSheet` mở trong cửa sổ riêng và có hoạt ảnh. Tách ra để phần lớn test không phụ thuộc vào nó |
| Biểu đồ: hàm thuần `ValuationChartModel.of(valuations, method)` tính toạ độ 0..1 từ `BigDecimal` (chuyển sang `Float` ở bước cuối), ngày đầu, ngày cuối và giá trị đầu, cuối cho câu mô tả. `ValuationChart` chỉ vẽ bằng `Canvas` | Phần tính toán có unit test riêng, phần vẽ không chứa logic. Boundaries cho phép dùng `Float` cho toạ độ vẽ |
| Sửa mốc giữ `id` và `createdAt`, đặt `source = MANUAL` | Spec, mục Dữ liệu |

## Dependency Graph

```
T1 Room + repository (5 hàm)
 └── T2 Thêm mốc (domain) ──────┤
      └── T3 Sửa / xoá mốc (domain) ─┤
T4 Tách AssetDetailScreen ──────┤
                                ├── T5 Sheet thêm mốc (S8) ── T6 Sheet sửa / xoá mốc (S9)
T7 Biểu đồ (không phụ thuộc task nào; cùng file AssetDetailSections.kt với T6 nên làm sau T6)
```

## Task List

### Phase 1: Dữ liệu và quy tắc

#### Task 1: Ghi, thay, sửa, xoá mốc trong Room

**Description:** Thêm vào `AssetRepository` 5 hàm ghi mốc, cài đặt cho `RoomAssetRepository` (DAO thêm truy vấn mốc theo ngày, `@Transaction` thay mốc, `@Update`, xoá theo id) và cho `InMemoryAssetRepository`. Task này chưa có use case.

**Acceptance criteria:**
- [x] `addValuation(v, replacingId = id cũ)` xoá mốc cũ và chèn mốc mới trong một transaction. Nếu bước chèn lỗi (ví dụ `assetId` không tồn tại, vi phạm khoá ngoại) thì mốc cũ vẫn còn.
- [x] `findValuationOn(assetId, date)` trả mốc của đúng tài sản và đúng ngày. `updateValuation` đổi ngày và các số, giữ `id`. `deleteValuation` chỉ xoá mốc đó.
- [x] Sau khi thêm một mốc mới hơn, `observeById` trả giá trị mới. Thêm một mốc cũ hơn thì giá trị hiện tại không đổi (A8).

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests '*AssetDaoTest' --tests '*RoomAssetRepositoryTest'`
- [x] Cổng: `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Kết quả (2026-12-06):** Xong. Cổng xanh: 342 test (thêm 5), độ phủ `domain` + `data` 659/661 dòng (99,7%), 307/332 nhánh (92,5%); lint 0 lỗi, 4 cảnh báo (như trước).
- Test mới ở file riêng `RoomValuationWritesTest` (Room in-memory), vì `RoomAssetRepositoryTest` đã 215 dòng.
- `replaceValuation` (`@Transaction`) xoá rồi chèn: chèn lỗi vì khoá ngoại thì mốc cũ còn nguyên (có test).
- Test đỏ vì assertion trước: em thêm hàm rỗng vào `RoomAssetRepository` để test biên dịch được rồi mới cài đặt. Bản giả `InMemoryAssetRepository` cài đặt luôn vì nó là hạ tầng test.

**Blocked by:** None — có thể bắt đầu ngay.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/asset/AssetRepository.kt`
- `app/src/main/java/com/aha/wealth/data/asset/AssetDao.kt`, `RoomAssetRepository.kt`
- `app/src/test/java/com/aha/wealth/domain/asset/InMemoryAssetRepository.kt`
- Test: `AssetDaoTest`, `RoomAssetRepositoryTest`

**Estimated scope:** S (5 file, mỗi file sửa ít)

#### Task 2: Thêm mốc (domain: V1, V2, V5, V7)

**Description:** Thêm `ValuationInput`, `ValuationRules`, `ValuationResult` và `AddValuationUseCase`. Use case kiểm V1, chặn tài sản `STOPPED`, tìm mốc cùng ngày để thay (V2) và tính giá trị bằng `ValuationMath`. `ValuationRules` có thêm hàm tính mức chênh và % V5, để sheet hiện trước khi lưu. Hàm này dùng chung cho thêm và sửa.

**Acceptance criteria:**
- [x] V1 ở các biên: số lượng 6 / 7 chữ số thập phân, giá 0 / 1, số tiền −1 / 0 (0 lưu được, trống hoặc âm → `ValuationAmountInvalid`), ngày hôm nay / ngày mai. Ngày trước mốc đầu tiên vẫn lưu được. Tài sản `STOPPED` trả `AssetStopped`, tài sản không còn trả `NotFound`.
- [x] V2: thêm vào ngày đã có mốc thì thay mốc cũ, số mốc không đổi, giá trị là số mới. `source = MANUAL`, `currency = "VND"`, tài sản "Tổng giá trị" có `quantity` và `unitPrice` là `null`.
- [x] V5: chênh đúng 20% thì không cảnh báo, 20,01% thì có. Giá trị so sánh bằng 0 (tài khoản trống) thì không cảnh báo. % làm tròn đến số nguyên, có dấu (850.000 so với 85.000 → +900). Mức chênh bằng tiền tính bằng `BigDecimal`.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests '*ValuationRulesTest' --tests '*AddValuationUseCaseTest'`
- [x] Cổng như Task 1

**Kết quả (2026-12-06):** Xong. Cổng xanh: 355 test (thêm 13), độ phủ `domain` + `data` 720/723 dòng (99,6%), 345/374 nhánh (92,2%); lint 0 lỗi, 4 cảnh báo (như trước).
- Lỗi mới tên `AssetError.ValuationAmountInvalid` (plan ban đầu gọi `AmountNegative`), vì nó gồm cả ô trống và số lẻ, không chỉ số âm. Câu chữ "Số tiền phải là số nguyên từ 0 trở lên." (spec rev 2).
- `ValuationRules`: `validate` (V1), `value` (giá trị mới, `null` khi số chưa hợp lệ, để sheet hiện "Nhập số…"), `bigJump` (V5) và `change` (mức chênh). `ValuationInput.toValuation` dùng chung cho thêm và sửa (Task 3).
- `ValuationResult.Saved` mang theo mốc vừa lưu để snackbar có giá trị và ngày.

**Blocked by:** Task 1

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/asset/ValuationRules.kt` (mới), `AddValuationUseCase.kt` (mới; gồm `ValuationInput`, `ValuationResult`)
- `app/src/main/java/com/aha/wealth/domain/asset/AssetValidation.kt` (hai hàm thành `internal`), `AssetResult.kt` (`ValuationAmountInvalid`), `presentation/asset/form/AssetFormText.kt` (câu lỗi)
- Test: `ValuationRulesTest`, `AddValuationUseCaseTest` (mới)

**Estimated scope:** M

#### Task 3: Sửa và xoá mốc (domain: V2, V3, V4)

**Description:** Thêm `UpdateValuationUseCase` và `DeleteValuationUseCase`, và `AssetError.DateTaken` (gắn vào trường `DATE` trong `AssetFormText.kt`). Sửa được cả khi tài sản `TRACKED` lẫn `STOPPED`.

**Acceptance criteria:**
- [x] Sửa giữ `id` và `createdAt`, đặt `source = MANUAL`, kiểm như V1. Đổi sang ngày của một mốc khác → `Invalid({DateTaken})`, không lưu gì. Giữ nguyên ngày thì lưu được.
- [x] Xoá được khi có từ 2 mốc, kể cả khi `STOPPED`. Mốc duy nhất → `LastValuation`. Mốc hoặc tài sản không còn → `NotFound`.
- [x] Sau khi xoá mốc gần nhất, giá trị hiện tại là của mốc trước đó (kiểm qua repository giả).

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests '*UpdateValuationUseCaseTest' --tests '*DeleteValuationUseCaseTest'`
- [x] Cổng như Task 1

**Kết quả (2026-12-06):** Xong. Cổng xanh: 361 test (thêm 6), độ phủ `domain` + `data` 744/746 dòng (99,7%), 358/388 nhánh (92,3%); lint 0 lỗi, 4 cảnh báo (như trước).
- Thêm `ValuationResult.Deleted(valuation)` (plan chưa có) để snackbar "Đã xoá mốc ngày …" có ngày của mốc.
- Nhánh thiếu duy nhất trong `UpdateValuationUseCase`: mốc còn mà tài sản đã mất, điều Room không cho xảy ra (xoá tài sản kéo theo mốc).

**Blocked by:** Task 2 (dùng `ValuationRules` và `ValuationResult`)

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/asset/EditValuationUseCases.kt` (mới; `UpdateValuationUseCase`, `DeleteValuationUseCase`)
- `app/src/main/java/com/aha/wealth/domain/asset/AssetResult.kt`, `presentation/asset/form/AssetFormText.kt`
- Test: `EditValuationUseCaseTest` (mới)

**Estimated scope:** M

### Checkpoint: Dữ liệu và quy tắc (sau Task 1–3)
- [x] Cổng xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.
- [x] Không có file schema mới (`app/schemas/.../` chỉ có `1.json`, `2.json`).

**Kết quả (2026-12-06):** Cổng xanh sau Task 3 (361 test, 99,7% dòng / 92,3% nhánh). `app/schemas/com.aha.wealth.core.database.AhaDatabase/` vẫn chỉ có `1.json`, `2.json`.

### Phase 2: Giao diện

#### Task 4: Tách `AssetDetailScreen.kt` (không đổi hành vi)

**Description:** Chuyển `StoppedBanner`, `AssetHeader`, `AssetStats`, `StatTile` sang file mới `AssetDetailHeader.kt`, để `AssetDetailScreen.kt` còn dưới 200 dòng và có chỗ cho nút "Cập nhật giá". Đổi `DiscardDialog(actions: AssetFormActions)` thành `DiscardDialog(onConfirm, onDismiss)` để sheet dùng lại (1 chỗ gọi).

**Acceptance criteria:**
- [x] Mọi test hiện có xanh, không sửa test nào.
- [x] `AssetDetailScreen.kt` < 200 dòng, các file mới < 200 dòng.

**Verification:**
- [x] Cổng như Task 1 (số test không đổi)

**Kết quả (2026-12-06):** Xong. Cổng xanh: 361 test (không đổi, không sửa test nào); lint 0 lỗi, 4 cảnh báo (như trước).
- Tách thành hai file thay vì một: `AssetDetailHeader.kt` (dải đã ngừng, đầu trang, dòng định giá) và `AssetDetailStats.kt` (các ô thống kê), để còn chỗ cho nút "Cập nhật giá" ở Task 5. `AssetDetailScreen.kt` còn 100 dòng.
- `DiscardDialog(onConfirm, onDismiss)`; chỗ gọi duy nhất ở `AssetFormScreen.kt` truyền hai hàm của `AssetFormActions`.

**Blocked by:** None — có thể bắt đầu ngay.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/asset/detail/AssetDetailScreen.kt`, `AssetDetailHeader.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/asset/form/AssetFormSections.kt`, `AssetFormScreen.kt`

**Estimated scope:** S

#### Task 5: Sheet "Cập nhật giá" / "Cập nhật giá trị" (S8)

**Description:** Thêm `ValuationSheetViewModel` (chế độ thêm), `ValuationSheet.kt` (`ModalBottomSheet` bọc `ValuationSheetContent`), nút chính dưới dòng định giá, mục menu đặt sau "Sửa" (chỉ khi `TRACKED`), `SnackbarHost` ở S7. Sheet điền sẵn số hiện tại; ô ngày dùng `DateField` và `ValuationDatePicker`; có dòng "Ngày này đã có mốc {giá trị}, lưu sẽ thay mốc đó.", ô "Giá trị mới" kèm mức chênh, cảnh báo V5, lỗi sau lần bấm đầu, hỏi "Bỏ thay đổi?" khi đóng lúc đã sửa số, snackbar sau khi lưu.

**Acceptance criteria:**
- [x] "FPT" (1.000 × 85.000): nút và tiêu đề "Cập nhật giá", điền sẵn 1.000 và 85.000. Gõ 90.000 → "1.000 × 90.000 ₫ = 90.000.000 ₫" và "+5.000.000 ₫". Lưu → S7 hiện 90.000.000 ₫, lịch sử có 2 mốc, snackbar "Đã lưu giá trị 90.000.000 ₫ ngày …". Tài sản Tiền gửi: "Cập nhật giá trị", một ô "Số dư gốc". Tài sản đã ngừng: không có nút, không có mục menu.
- [x] Gõ 850.000 → cảnh báo "Giá trị mới chênh +900% so với hiện tại…" và vẫn lưu được. Ngày đã có mốc → hiện dòng "lưu sẽ thay mốc đó". Lỗi (số lượng 7 chữ số thập phân, giá 0, số tiền trống → "Số tiền phải là số nguyên từ 0 trở lên.") chỉ hiện sau lần bấm đầu; số tiền 0 lưu được.
- [x] Luồng Hilt: thêm mốc mới → giá trị đổi ở S7, S4 và S1; "Xoá" tài sản biến mất khỏi menu S7. Đóng sheet khi đã sửa số → "Bỏ thay đổi?".

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests '*ValuationSheet*' --tests '*AssetDetail*' --tests '*AddValuationFlowTest'`
- [x] Cổng như Task 1
- [x] Manual (điện thoại, ở checkpoint): sheet không bị bàn phím che, bàn phím số, dấu chấm nghìn khi gõ.

**Kết quả (2026-12-06):** Xong, trừ phần kiểm tay trên điện thoại (để đến checkpoint). Cổng xanh: 381 test (thêm 20); độ phủ `domain` + `data` không đổi (744/746 dòng, 358/388 nhánh) vì task này chỉ thêm presentation; lint 0 lỗi, 4 cảnh báo (như trước). Lần chạy cổng đầu, lint bị crash nội bộ khi phân tích `NoPermissionsManifestTest.kt` (lỗi của lint, file không đổi); chạy lại thì xanh.
- Có 4 file mới: `ValuationSheetViewModel.kt`, `ValuationSheet.kt`, `ValuationSheetFields.kt` và `ValuationSheetState.kt` (trạng thái, chế độ, `ValuationMessage`). Mọi file dưới 200 dòng.
- Snackbar dùng `Box` + `SnackbarHost` đặt dưới đáy S7, không dùng `Scaffold`. Thanh trên cùng của S7 vẫn nằm trong cột như cũ.
- Test mới: `ValuationSheetViewModelTest` (8), `ValuationSheetContentTest` (6), `AssetDetailUpdateValueTest` (4: nút và mục menu, Tiền gửi, tài sản đã ngừng, snackbar), `AddValuationFlowTest` (2). `AssetDetailScreenTest.anUnknownAssetGoesBack` chỉ đổi phần dựng: truyền thêm `ValuationSheetViewModel`, vì test đó chạy ngoài Hilt.
- Test luồng không dùng Espresso, vì Espresso không có trên classpath, và task này không thêm thư viện. Để đóng sheet, test vuốt xuống (đi qua `confirmValueChange` thật). Để quay lại, test gọi `onBackPressedDispatcher` của activity. Menu đóng bằng cách chọn "Sửa" rồi quay lại, vì popup không nhận back của activity.
- Màn S1 nằm ở mục "Nền tảng" trong tab "Tài sản", nên luồng kiểm S4 và S1 trên cùng tab đó.

**Blocked by:** Task 2, Task 4

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/asset/detail/ValuationSheetViewModel.kt`, `ValuationSheet.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/asset/detail/AssetDetailScreen.kt`, `AssetDetailHeader.kt`, `AssetDetailMenu.kt`
- `app/src/main/res/values/strings.xml`
- Test: `ValuationSheetViewModelTest`, `ValuationSheetContentTest`, `AddValuationFlowTest` (mới), `AssetDetailScreenTest`

**Estimated scope:** M–L. Nếu `ValuationSheet.kt` vượt 200 dòng thì tách phần ô nhập ra `ValuationSheetFields.kt`.

#### Task 6: Sửa và xoá mốc (S9)

**Description:** Dòng lịch sử chạm được, mở sheet ở chế độ sửa: tiêu đề "Sửa mốc định giá", điền sẵn số và ngày của mốc, không có dòng "thay mốc". Mức chênh và V5 so với giá trị cũ của mốc. Nút "Lưu" và nút chữ "Xoá mốc" (chỉ khi có từ 2 mốc), hộp thoại "Xoá mốc ngày dd/MM/yyyy?", snackbar "Đã lưu mốc ngày …" / "Đã xoá mốc ngày …". Dùng được cả khi tài sản `STOPPED`.

**Acceptance criteria:**
- [x] Chạm một dòng → sheet điền sẵn đúng mốc. Sửa và lưu → dòng đổi, nguồn "nhập tay". Đổi sang ngày của mốc khác → "Ngày này đã có mốc định giá" dưới ô ngày, không lưu.
- [x] Tài sản chỉ có 1 mốc: không có "Xoá mốc". Có 2 mốc: xoá mốc gần nhất (sau khi xác nhận) → giá trị về mốc trước đó ở S7, S4 và S1 (luồng Hilt).
- [x] Tài sản đã ngừng vẫn mở được sheet sửa và xoá được mốc.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests '*ValuationSheet*' --tests '*EditValuationFlowTest'`
- [x] Cổng như Task 1

**Kết quả (2026-12-06):** Xong. Cổng xanh: 395 test (thêm 14); độ phủ `domain` + `data` không đổi (744/746 dòng, 358/388 nhánh); lint 0 lỗi, 4 cảnh báo (như trước).
- Sheet dùng chung cho S8 và S9; chế độ `Edit(valuationId)` đổi tiêu đề, nút "Lưu", dòng chênh "… so với trước khi sửa", câu cảnh báo V5 và thêm nút chữ "Xoá mốc" (màu `error`, chỉ khi từ 2 mốc). Hộp thoại xoá dùng lại `ConfirmDialog` của S7 (đổi thành `internal`); ngày trong câu hỏi là ngày đã lưu của mốc, không phải ngày đang sửa.
- Lỗi "Ngày này đã có mốc định giá" hiện ngay khi chọn ngày của mốc khác, không đợi bấm "Lưu"; các lỗi khác vẫn chỉ hiện sau lần bấm đầu. Luật cập nhật bản nháp chuyển vào `ValuationSheetState.withDraft`, phần chuyển số ↔ chữ của ô nhập sang `ValuationSheetInput.kt`, để `ValuationSheetViewModel.kt` còn 176 dòng.
- Không sửa `AssetDetailDialogs.kt` ngoài việc mở `ConfirmDialog`. Dòng lịch sử đổi `semantics(mergeDescendants)` thành `clickable`, nên vẫn gộp nội dung cho trình đọc màn hình.
- Test mới: 6 test ViewModel, 4 test nội dung sheet, 2 test S7 (chạm dòng lịch sử cả khi đã ngừng; snackbar sửa / xoá), `EditValuationFlowTest` (2: sửa rồi xoá mốc gần nhất qua S7, S4, S1; tài sản đã ngừng xoá được mốc nhưng không xoá được mốc cuối).
- Lưu ý: có một lần chạy cổng `EditAssetFlowTest.editingTheNameAndPlatformReturnsToTheDetailWithTheSameValue` (test của F-002, không bị task này đụng tới) đỏ, vì không tìm thấy ô tên "FPT" trên cây đã gộp. Chạy riêng 5 lần đều xanh, chạy lại cả bộ cũng xanh. Có vẻ là chạy đua thời gian khi cả bộ chạy nặng; chưa sửa.

**Blocked by:** Task 3, Task 5

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/asset/detail/ValuationSheetViewModel.kt`, `ValuationSheet.kt`, `AssetDetailSections.kt`, `AssetDetailDialogs.kt`
- `app/src/main/res/values/strings.xml`
- Test: `ValuationSheetViewModelTest`, `ValuationSheetContentTest`, `EditValuationFlowTest` (mới)

**Estimated scope:** M

#### Task 7: Biểu đồ lịch sử định giá

**Description:** `ValuationChartModel` (hàm thuần) và `ValuationChart` (`Canvas`) đặt đầu thẻ "Lịch sử định giá", chỉ hiện khi có từ 2 mốc. Bên phải tiêu đề thẻ: "Giá 1 {đơn vị}" hoặc "Giá trị". Dưới biểu đồ: ngày đầu và ngày cuối. Có câu mô tả cho trình đọc màn hình. Đường và chấm dùng `colorScheme.primary`, lưới dùng `outlineVariant`, nét `AhaSize.chartStroke`.

**Acceptance criteria:**
- [x] `ValuationChartModel`: trục ngang theo tỉ lệ ngày thật, mốc cũ nhất ở trái; trục dọc từ nhỏ nhất đến lớn nhất; mọi giá trị bằng nhau thì đường nằm giữa. Tài sản "Số lượng × giá" dùng `unitPrice`, "Tổng giá trị" dùng `value`. Dưới 2 mốc thì không có biểu đồ.
- [x] S7 của "FPT" (2 mốc 85.000 → 90.000) có nhãn "Giá 1 cổ phiếu" và mô tả "Biểu đồ giá 1 cổ phiếu từ … đến …, từ 85.000 ₫ đến 90.000 ₫". Tài sản Tiền gửi có nhãn "Giá trị". Tài sản 1 mốc không có biểu đồ.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests '*ValuationChart*' --tests '*AssetDetailScreenTest'`
- [x] Cổng như Task 1

**Kết quả (2026-12-06):** Xong. Cổng xanh: 402 test (thêm 7); độ phủ `domain` + `data` không đổi (744/746 dòng, 358/388 nhánh); lint 0 lỗi, 4 cảnh báo (như trước).
- Thêm 2 token kích thước, `size.chartHeight` (100dp) và `size.chartDot` (6dp), vào `aha-design-tokens.json`, `aha-design-tokens.md` và `AhaSize`, vì CLAUDE.md không cho chép kích thước từ CSS của bản mẫu. Vòng `surface` quanh chấm rộng `size.chartStroke`, nên chấm có bán kính 3dp và vòng 5dp như bản mẫu. Đường lưới dùng nét mảnh 1px (`Stroke.HairlineWidth`). Bài kiểm parity token vẫn xanh.
- Thẻ lịch sử chuyển sang file mới `ValuationHistory.kt` (cùng dòng lịch sử và câu mô tả biểu đồ), để `AssetDetailSections.kt` còn dưới 200 dòng. `SectionCard` đổi thành `internal` và nhận thêm nhãn bên phải (`trailing`).
- Nhãn "Giá 1 {đơn vị}" / "Giá trị" chỉ hiện khi có biểu đồ, vì spec xếp nó vào phần biểu đồ.
- Sửa test cũ `AssetDetailScreenTest.theHistoryListsEveryValuationInTheGivenOrderWithQuantityTimesPrice`: ngày đầu và ngày cuối giờ hiện cả dưới biểu đồ, nên test tìm dòng lịch sử (`hasText(ngày) and hasClickAction()`) thay vì tìm chữ ngày. Điều test kiểm tra không đổi.

**Blocked by:** None về logic. Làm sau Task 6 vì cùng sửa `AssetDetailSections.kt`.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/asset/detail/ValuationChartModel.kt`, `ValuationChart.kt` (mới), `AssetDetailSections.kt`
- `app/src/main/res/values/strings.xml`
- Test: `ValuationChartModelTest` (mới), `AssetDetailScreenTest`

**Estimated scope:** M

### Checkpoint: Hoàn tất F-006
- [x] Cổng xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh; database vẫn version 2.
- [x] Mọi tiêu chí trong mục Success Criteria của spec đã đánh dấu (bảng đối chiếu dưới).
- [x] Manual trên điện thoại (sáng và tối), sao lưu DB trước và khôi phục sau:
  - thêm, thay, sửa và xoá mốc trên một tài sản mỗi cách định giá;
  - sheet khi bàn phím mở;
  - biểu đồ;
  - snackbar.

  Sau khi kiểm: bật lại chế độ tối, tắt giữ màn hình sáng.
- [x] Người dùng duyệt trước khi bắt đầu chức năng tiếp theo (2026-12-06, PR #5).

**Kết quả (2026-12-06):** Người dùng đã duyệt.
- Cổng xanh: 403 test, 0 lỗi; độ phủ `domain` + `data` 744/746 dòng (99,7%), 358/388 nhánh (92,3%); lint 0 lỗi, 4 cảnh báo (như trước). `app/schemas/…/AhaDatabase/` vẫn chỉ có `1.json`, `2.json`. Không có lệnh log nào trong `app/src/main`; manifest không có `INTERNET`.
- Thêm `AddValuationFlowTest.aNewQuantityBecomesTheQuantityAndTheAverageCostOnTheDetail` và kiểm dòng định giá sau khi lưu, để phủ đầu-cuối hai tiêu chí trong spec trước đó chỉ phủ ở domain.
- Mọi tiêu chí Success Criteria của spec đã đánh dấu.
- Kiểm trên điện thoại (Android 15), sao lưu DB trước bằng `run-as` + `tar` (version 2, 2 nền tảng, 0 tài sản):
  - Chế độ tối: tạo "FPT" (1.000 × 85.000). Sheet điền sẵn và có dòng "Ngày này đã có mốc 85.000.000 ₫, lưu sẽ thay mốc đó.". Gõ 850.000 → "+765.000.000 ₫" màu tăng và cảnh báo +900% màu cảnh báo; bàn phím số, sheet nằm trên bàn phím, dấu chấm nghìn khi gõ. Lưu 90.000 → thay mốc cùng ngày, snackbar "Đã lưu giá trị 90.000.000 ₫ ngày 06/12/2026". Thêm mốc 01/12 giá 85.000 → chỉ vào lịch sử, biểu đồ hiện với nhãn "Giá 1 cổ phiếu" và đúng câu mô tả. S9: "Sửa mốc định giá", "+5.000.000 ₫ so với trước khi sửa", chọn ngày 01/12 → "Ngày này đã có mốc định giá", lưu → snackbar "Đã lưu mốc ngày 06/12/2026". Xoá mốc → hộp thoại "Xoá mốc ngày 06/12/2026?", về 85.000.000 ₫, snackbar "Đã xoá mốc ngày 06/12/2026". Mốc duy nhất không có "Xoá mốc"; vuốt đóng khi đã sửa số → "Bỏ thay đổi?"; menu: Sửa · Cập nhật giá · Ngừng theo dõi · Xoá.
  - Chế độ sáng: sheet S8, biểu đồ, S9 với mức giảm màu `loss` và cảnh báo -22%.
  - Dọn dữ liệu: dừng app, khôi phục bản sao lưu; bốn file DB giống hệt bản sao lưu (so mã băm); app mở lại thấy "Chưa có tài sản nào". Bật lại chế độ tối, tắt giữ màn hình sáng (`stay_on_while_plugged_in` = 0). Trên máy giờ là bản build F-006.
  - Điểm cần người dùng nhìn lại: khi sheet mở từ một dòng lịch sử, nút "Quay lại" phía sau có vòng tròn sáng như đang được focus.


## Đối chiếu tiêu chí của spec → task

| Tiêu chí của spec | Task |
|---|---|
| Sheet "Cập nhật giá" điền sẵn, giá trị mới, lưu, snackbar | T5 (domain: T2) |
| Tiền gửi "Cập nhật giá trị", một ô "Số dư gốc" | T5 |
| Đổi số lượng trong sheet → số lượng, giá vốn trung bình ở S7 | T2, T5 |
| Mốc ngày hôm qua không đổi giá trị hiện tại | T1, T2 |
| Ngày đã có mốc → báo, lưu thay mốc cũ | T1, T2, T5 |
| Ngày mai, số lượng 7 chữ số thập phân, giá 0, số tiền trống bị chặn | T2, T5 |
| Cảnh báo +900% vẫn lưu được | T2, T5 |
| Tài sản đã ngừng không có "Cập nhật giá" | T2, T5 |
| Chạm dòng → "Sửa mốc định giá", lưu, nguồn "nhập tay" | T3, T6 |
| Sửa sang ngày của mốc khác bị chặn | T3, T6 |
| Xoá mốc gần nhất → giá trị về mốc trước ở S7, S4, S1 | T1, T3, T6 |
| 1 mốc không có "Xoá mốc"; 2 mốc có, và "Xoá" tài sản biến mất | T3, T5, T6 |
| Tài sản đã ngừng vẫn sửa / xoá được mốc | T3, T6 |
| Biểu đồ khi từ 2 mốc, ngày đầu / cuối | T7 |
| Nhãn "Giá 1 cổ phiếu" / "Giá trị", câu mô tả | T7 |
| Cổng xanh, độ phủ | Mọi task, checkpoint |
| Database vẫn version 2 | Checkpoint Phase 1 và Hoàn tất |
| Không log dữ liệu, không `INTERNET` | Mọi task (`NoPermissionsManifestTest` đã có) |
| Kiểm trên máy sáng / tối | Checkpoint Hoàn tất |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| `ModalBottomSheet` (lần đầu dùng) khó test trên Robolectric: cửa sổ riêng, hoạt ảnh | Med | Tách `ValuationSheetContent` để test màn hình gọi thẳng. Luồng Hilt đi qua sheet thật; tìm nút bằng `useUnmergedTree` và `waitFor` như các test luồng hiện có. Nếu vẫn không chạy được, thử `skipPartiallyExpanded = true` hoặc tắt hoạt ảnh bằng `mainClock` |
| Bàn phím che ô nhập trong sheet | Med | Nội dung sheet cuộn được và có `imePadding`. Kiểm trên điện thoại ở checkpoint |
| `DatePickerDialog` mở từ trong sheet bị lỗi thứ tự cửa sổ | Low | Dùng lại `ValuationDatePicker` đã chạy ở S6; kiểm trong test luồng và trên máy |
| Thay mốc cùng ngày để lại hai mốc hoặc mất mốc khi lỗi | High | `@Transaction` trong DAO; test DAO cho cả trường hợp bước chèn lỗi (T1) |
| Thêm `AssetError.DateTaken` làm vỡ `when` liệt kê đủ trường hợp | Low | Chỉ một chỗ (`AssetFormText.kt`); trình biên dịch báo ngay |
| Snackbar mất hoặc hiện hai lần khi xoay màn | Low | Thông báo là state trong ViewModel, xoá sau khi hiện (`onMessageShown`); test bằng Turbine |

## Open Questions

Không còn. Spec đã duyệt 2026-12-06, kèm bốn điểm tự điền.
