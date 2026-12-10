# Implementation Plan: F-027 — Bàn phím tính toán cho ô tiền

**Trạng thái:** Đã duyệt 2026-12-10. Đang làm: xong T1–T9 phần tự động; còn xem trên máy Z2461 (bản debug đang khoá PIN, chờ người dùng mở).

Spec: [`docs/specs/f-027-amount-keypad/spec.md`](../../specs/f-027-amount-keypad/spec.md) (rev 1, đã duyệt 2026-12-10) · Spec liên quan: [`f-002`](../../specs/f-002-asset-management/spec.md), [`f-005`](../../specs/f-005-quick-update/spec.md) (CR F-027), [`f-009`](../../specs/f-009-hide-amounts/spec.md) (H6) · Brief: [`docs/requirements/aha-wealth/brief.md`](../../requirements/aha-wealth/brief.md) (rev 3)

## Overview

Mọi ô tiền (`NumericInput.AMOUNT`) dùng bàn phím của app có + − × ÷ thay cho bàn phím số của hệ thống. Ô hiện biểu thức, dòng dưới ô hiện kết quả xem trước, và biểu thức được chốt thành số khi bấm "=", "Xong" / "Tiếp", rời ô, Back hoặc nút lưu.

Thứ tự làm:
1. Phần tính biểu thức (`domain`), không phụ thuộc giao diện.
2. Cách hiện biểu thức, bàn phím, chỗ đặt bàn phím, ô tiền mới. Trong lúc chuyển, ô tiền ở màn chưa có chỗ đặt bàn phím vẫn dùng bàn phím hệ thống.
3. Gắn vào từng màn / sheet.
4. Bỏ đường cũ, nghiệm thu, xem trên máy thật.

## Hiện trạng repo (đã kiểm 2026-12-10 trên `upstream/main` 52392ee)

**Ô tiền**
- Mọi ô số đi qua `AssetTextField` (`presentation/asset/form/AssetFormFields.kt:42-77`). `NumericInput.AMOUNT` chỉ chọn `KeyboardType.Number`, thêm hậu tố "₫" và `AmountVisualTransformation`.
- 12 chỗ gọi với `AMOUNT`, ở 9 file: `TransactionFields.kt:103`, `TransactionTradeFields.kt:65,77`, `AssetQuantityFields.kt:69`, `AssetFormSections.kt:88`, `AssetFormScreen.kt:185`, `ValuationSheetFields.kt:53,66`, `GoalFormSheet.kt:106`, `QuickUpdateRowFields.kt:53,70` (qua `NumberField` :81-101).
- `AmountVisualTransformation` nhóm nghìn cho **một** số (đếm vị trí trên cả chuỗi), không dùng được cho biểu thức. Test khoá cách ánh xạ con trỏ: `AmountVisualTransformationTest.kt:19-24`.

**ViewModel**
- Ô tiền lọc bằng `digits()` (`ValuationSheetInput.kt:22`; bản riêng ở `AssetDraftViewModel.kt:83`; `GoalFormViewModel.kt:61` viết thẳng `filter(Char::isDigit)`), parse bằng `DecimalInput.parse`.
- Có số tự tính ngay khi gõ từ ô tiền: "Giá trị hiện tại" (F-002), dòng thay đổi (F-005), tổng mua / bán `TradeSum` (F-013), "Giá trị mới" (F-006). Vì vậy ViewModel phải nhận số ngay khi gõ, không chỉ khi chốt.

**Màn / sheet chứa ô tiền**

| Nơi | Bố cục | Nút lưu | Back |
|---|---|---|---|
| `AssetFormScreen` | Scaffold → Column `imePadding` + `verticalScroll` | Trong vùng cuộn :201 | `BackHandler` :131 |
| `RecordTransactionScreen` | Scaffold → Column `imePadding` + `verticalScroll` | Trong vùng cuộn :122 | `BackHandler` :64 |
| `QuickUpdateScreen` | Column `imePadding` :179 → vùng cuộn + `SaveBar` cố định :197 | `SaveBar` (`QuickUpdateParts.kt:28`) | `BackHandler(enabled = askFirst)` :119 |
| `ValuationSheet` | `ModalBottomSheet` :71 → nội dung `imePadding` | Trong vùng cuộn :103 | `onDismissRequest` của sheet |
| `GoalFormSheet` | `ModalBottomSheet` :65 → nội dung `imePadding` | Trong vùng cuộn :121 | `onDismissRequest` của sheet |

- Chỉ `QuickUpdateScreen` có xoá chọn (`clearFocus` :173). `QuickUpdateFocus.FieldFocus` (:42-55): `imeAction(key)` = Done ở ô cuối, Next ở ô khác; `next(key)` chuyển ô hoặc gọi `onDone`.

**Bàn phím có sẵn:** `PinPad` (`presentation/lock/PinPad.kt`): phím `Box` + `clickable(role = Role.Button)`, cao từ `AhaSize.touchTarget` đến 72dp, bo `MaterialTheme.shapes.large`, chữ `headlineSmall`.

**Khác:**
- Compose BOM `2026.12.00`.
- Kover chỉ tính `domain` và `data` (`app/build.gradle.kts:97-99`), ≥ 90% dòng, ≥ 80% nhánh.
- Chuỗi tiếng Việt ở `res/values/strings.xml`. Chưa có chuỗi cho lỗi mới và nhãn phím.
- Test tìm ô theo nhãn: `onNode(hasSetTextAction() and hasText(label))` rồi `performTextInput` (81 lần trong ~26 file, khoảng 10 lần vào ô tiền). Không có `testTag` cho ô.
- Ô đang nhập định dạng tiền bằng `rememberEnteredMoneyFormatter()` (không bị che, F-009 H6). `MoneyFormattingArchitectureTest` cấm gọi `formatVnd` ngoài `core/designsystem`.

## Architecture Decisions

| # | Quyết định | Lý do |
|---|---|---|
| AD1 | **Ô tiền giữ biểu thức, ViewModel chỉ nhận số.** Ô giữ chuỗi biểu thức của mình (`rememberSaveable`). Mỗi lần gõ, nếu tính được thì gửi kết quả (chuỗi chữ số) qua `onValueChange`; ô trống gửi `""`; chia cho 0 / quá lớn thì không gửi. | Không phải sửa 6 ViewModel, bộ lọc `digits()`, quy tắc kiểm tra và câu chữ lỗi của chúng. Số tự tính (Giá trị hiện tại, tổng mua / bán…) vẫn cập nhật ngay khi gõ. |
| AD1b | **Kết quả âm đi tới ViewModel với dấu trừ.** Ba bộ lọc ô tiền (`digits()` ở `ValuationSheetInput.kt`, bản riêng ở `AssetDraftViewModel`, `filter` ở `GoalFormViewModel`) gộp thành `amountDigits()`, giữ một dấu `-` ở đầu. `DecimalInput.parse` từ chối số âm nên ô hiện đúng câu lỗi hiện có (spec Q6). Thêm khi làm T5. | `digits()` bỏ dấu trừ: `50 − 100` sẽ thành `50` và lưu sai. |
| AD2 | **Đồng bộ ngược:** khi giá trị từ ViewModel đổi mà khác kết quả của biểu thức đang giữ (điền sẵn, đổi loại giao dịch, đặt lại), ô thay biểu thức bằng giá trị đó. | Ô không bao giờ lệch với dữ liệu thật. |
| AD3 | **Biểu thức thô** chỉ gồm chữ số và `+ − × ÷` (U+2212, U+00D7, U+00F7), không có dấu chấm, không có khoảng trắng. `AmountExpressionTransformation` thêm dấu chấm nghìn cho từng số và khoảng trắng quanh dấu. | Quy tắc gõ và phép tính làm trên chuỗi đơn giản; hiển thị tách riêng. |
| AD4 | **`AmountKeypadHost`** đặt bàn phím ở đáy nội dung của mỗi màn / sheet, cung cấp `LocalAmountKeypad` cho các ô. Host nhận ô đang chọn, hiện bàn phím, xử lý Back khi bàn phím mở (K8), chạm vùng trống thì bỏ chọn ô. | Một chỗ cho vị trí bàn phím (Q8) ở cả màn đầy đủ và sheet; sheet là cửa sổ riêng nên bàn phím phải nằm trong sheet. |
| AD5 | **Chặn bàn phím hệ thống bằng `readOnly = true`** trên ô tiền. Ô vẫn nhận chọn; không mở phiên nhập của hệ thống, không có menu dán. | Không cần can thiệp IME. T5 kiểm trên máy thật trước khi làm tiếp. |
| AD6 | **Ô tiền vẫn có hành động trợ năng `SetText` / `InsertTextAtCursor`**, chạy qua đúng quy tắc gõ K4. | Test cũ (`hasSetTextAction`, `performTextInput`) chạy tiếp không cần sửa; dịch vụ trợ năng vẫn nhập được. |
| AD7 | **Nút lưu gọi `keypad.commitAll()` trước `onSave`.** Hàm chốt mọi ô đã đăng ký; còn ô lỗi K7 thì trả `false`, ô hiện lỗi, không gọi `onSave`. | K6 "chốt khi bấm lưu" ở cả 5 nơi; ViewModel không biết gì về biểu thức. |
| AD8 | **Lỗi K7 là lỗi riêng của ô**, hiện ở vị trí lỗi dưới ô và che lỗi từ ViewModel. Dòng xem trước dùng chính dòng phụ dưới ô khi không có lỗi. | Không thêm loại lỗi mới vào từng tính năng. |
| AD9 | **Phím hành động** lấy từ `imeAction` sẵn có của `AssetTextField`: `Next` → "Tiếp", còn lại → "Xong". Chốt trước, rồi gọi `onImeAction` nếu có; không có thì bỏ chọn ô. | F-005 giữ nguyên `FieldFocus`, không phải viết lại. |

## Dependency Graph

```
T1 AmountExpression (domain)
 ├── T2 AmountExpressionTransformation
 └── T3 AmountKeypad (phím)
        └── T4 AmountKeypadHost
               └── T5 Ô tiền mới trong AssetTextField (kèm đường cũ khi không có host)
                      ├── T6 AssetFormScreen + RecordTransactionScreen
                      ├── T7 ValuationSheet + GoalFormSheet
                      └── T8 QuickUpdateScreen
                             └── T9 Bỏ đường cũ, nghiệm thu, máy thật
```

T6, T7, T8 độc lập với nhau sau T5.

## Task List

### Phase 1: Phép tính

#### Task 1: `AmountExpression` — quy tắc gõ và phép tính
- **Acceptance:**
  - `type(current, key)` theo K4, K5: không mở đầu bằng dấu; dấu sau thay dấu trước; `0` + chữ số thay `0`; `000` không làm gì khi chưa có số hoặc số đang là `0`; tối đa 15 chữ số mỗi số; ⌫ xoá một ký tự; xoá hết.
  - `evaluate(expression)`: nhân chia trước (K2); chia giữ đủ chữ số (`MathContext.DECIMAL128`), làm tròn kết quả cuối half-up về đồng (K3); bỏ dấu cuối nếu dở dang; `DivideByZero`; `TooLarge` khi kết quả quá 15 chữ số; chuỗi rỗng → `Empty`.
  - `sanitize(text)` cho đường `SetText` (AD6): gõ lần lượt từng ký tự qua `type`, bỏ ký tự lạ, nhận `-` `*` `/` `x` như `− × ÷`.
- **Verify:** `AmountExpressionTest` đỏ → xanh; Kover `domain` đạt ngưỡng.
- **Files:** `domain/amount/AmountExpression.kt`, `domain/amount/AmountKey.kt`, `domain/amount/AmountResult.kt`, `test/.../domain/amount/AmountExpressionTest.kt`

### Checkpoint: Phép tính
- [ ] Cổng xanh. Chưa đổi gì người dùng thấy.

### Phase 2: Bàn phím và ô tiền

#### Task 2: `AmountExpressionTransformation`
- **Acceptance:** `1200000+350000` → `1.200.000 + 350.000`; `100000÷` → `100.000 ÷`; một số giữ đúng kết quả của `AmountVisualTransformation`; ánh xạ con trỏ đúng hai chiều ở mọi vị trí.
- **Verify:** `AmountExpressionTransformationTest` đỏ → xanh.
- **Files:** `presentation/asset/form/AmountExpressionTransformation.kt` (cạnh `AmountVisualTransformation`, dùng lại `group()`; `core` không phụ thuộc `presentation`), test tương ứng.

#### Task 3: `AmountKeypad`
- **Acceptance:** bố cục Q9 (4 cột × 5 hàng, "=" và phím hành động mỗi phím 2 cột); nhãn hành động "Xong" / "Tiếp" theo tham số; phím cao ≥ `AhaSize.touchTarget`; giữ lâu ⌫ gọi xoá hết; mô tả trợ năng theo spec; màu, chữ, bo góc từ theme.
- **Verify:** `AmountKeypadTest` (Compose UI, Robolectric): mỗi phím gọi đúng `AmountKey`; mô tả trợ năng; giữ lâu ⌫.
- **Files:** `core/designsystem/AmountKeypad.kt`, `res/values/strings.xml` (nhãn, mô tả, hai câu lỗi), test.

#### Task 4: `AmountKeypadHost` và `LocalAmountKeypad`
- **Acceptance:** host xếp nội dung ở trên, bàn phím ở đáy khi có ô đang chọn; ô đăng ký / bỏ đăng ký; `commitAll()` (AD7); Back khi bàn phím mở → chốt, bỏ chọn, không chạy Back của màn (K8); chạm vùng trống → bỏ chọn.
- **Verify:** `AmountKeypadHostTest` với một ô giả: hiện / ẩn bàn phím; Back lần một đóng bàn phím, lần hai tới `BackHandler` của màn; `commitAll` trả `false` khi ô có lỗi.
- **Files:** `core/designsystem/AmountKeypadHost.kt`, `core/designsystem/AmountKeypadState.kt`, test.

#### Task 5: Ô tiền mới trong `AssetTextField`
- **Acceptance:**
  - Có host: ô `readOnly`, không mở bàn phím hệ thống (AD5); giữ biểu thức và gửi số theo AD1, AD2; hiện biểu thức qua T2; dòng xem trước `= … ₫` (`rememberEnteredMoneyFormatter`) khi có dấu và tính được (Q7); chốt khi "=", phím hành động (AD9), mất chọn; lỗi K7 theo AD8; `SetText` / `InsertTextAtCursor` theo AD6; khi bàn phím mở, ô tự cuộn vào vùng nhìn thấy (`BringIntoViewRequester`).
  - Không có host: giữ nguyên hành vi cũ (bàn phím số hệ thống). Đường này chỉ sống tới T9.
- **Verify:** `AmountTextFieldTest` trong một host giả: gõ bằng phím → ô và dòng xem trước đúng; `onValueChange` nhận số; "=" chốt và bàn phím còn mở; "Xong" chốt và đóng; chia cho 0 → lỗi, không gửi số; `performTextInput("1200000+350000")` cho cùng kết quả. **Trên máy Z2461:** chạm ô tiền không mở bàn phím hệ thống (nếu có mở thì dừng, hỏi lại cách chặn).
- **Files:** `presentation/asset/form/AmountTextField.kt` (mới), `presentation/asset/form/AssetFormFields.kt`, test.

### Checkpoint: Bàn phím và ô tiền
- [ ] Cổng xanh; test cũ của mọi màn vẫn xanh (chưa có màn nào dùng host).
- [ ] Đã xem trên Z2461 rằng bàn phím hệ thống không mở (AD5). Chuyển sang ngay sau T6: cần một màn có host mới mở được ô tiền mới trên máy.

### Phase 3: Gắn vào từng nơi

#### Task 6: Thêm / sửa tài sản và ghi giao dịch
- **Acceptance:** cả hai màn bọc nội dung bằng host; nút "Lưu" gọi `commitAll()` trước; ô số lượng vẫn mở bàn phím hệ thống.
- **Verify:** `AssetFormScreenTest`, `RecordTransactionScreenTest` thêm ca: gõ `5000000 + 200000` bằng phím rồi bấm "Lưu" (không bấm "=") → giá trị lưu 5.200.000; `100000 ÷ 0` → lỗi, không lưu; "Giá trị hiện tại" và tổng mua / bán cập nhật khi đang gõ; Back khi bàn phím mở chỉ đóng bàn phím.
- **Files:** `AssetFormScreen.kt`, `RecordTransactionScreen.kt`, hai file test.

#### Task 7: Sheet cập nhật giá và sheet mục tiêu
- **Acceptance:** host nằm trong nội dung `ModalBottomSheet`; Back khi bàn phím mở chỉ đóng bàn phím, không đóng sheet; nút lưu gọi `commitAll()` trước.
- **Verify:** `ValuationSheetContentTest`, `GoalFormSheetTest` thêm các ca như T6; một ca Back trong sheet.
- **Files:** `ValuationSheet.kt`, `GoalFormSheet.kt`, hai file test.

#### Task 8: Cập nhật nhanh
- **Acceptance:** host bọc cả vùng cuộn và `SaveBar`, nên "Lưu (n)" nằm trên bàn phím (Q8); phím hành động "Tiếp" chốt rồi `focus.next(key)`, ô cuối "Xong" (F-005 phím "Tiếp"); ô số lượng giữa các ô tiền vẫn mở bàn phím hệ thống, "Tiếp" từ ô tiền vẫn chuyển được sang ô số lượng; "Lưu (n)" gọi `commitAll()`; Back khi bàn phím mở không mở hộp thoại bỏ thay đổi.
- **Verify:** `QuickUpdateScreenTest`: "Tiếp" qua các dòng, ô cuối "Xong"; dòng thay đổi "▲ +…" cập nhật khi đang gõ; lưu với biểu thức chưa chốt.
- **Files:** `QuickUpdateScreen.kt`, `QuickUpdateRowFields.kt`, `QuickUpdateScreenTest.kt`.

### Checkpoint: Gắn vào từng nơi
- [ ] Cổng xanh; mọi test luồng cũ (`TransactionAcceptanceFlowTest`, `AddAssetFlowTest`, `GoalFlowTest`, `QuickUpdateFlowTest`…) xanh.

### Phase 4: Dọn và nghiệm thu

#### Task 9: Bỏ đường cũ, nghiệm thu
- **Acceptance:** ô tiền luôn cần host (thiếu host thì báo lỗi rõ khi chạy debug); `NumericInput.AMOUNT` không còn `KeyboardType.Number`; một test luồng: thêm tài sản bằng biểu thức → chi tiết hiện đúng số; bật "Ẩn số tiền" → ô và dòng xem trước vẫn hiện số thật (K9).
- **Verify:** cổng đầy đủ `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug :app:minifyReleaseWithR8`. Trên Z2461, sáng và tối, ở cả 5 nơi: bàn phím không che ô đang nhập và nút lưu; TalkBack đọc đúng tên phím.
- **Files:** `AssetFormFields.kt`, `AmountTextField.kt`, một test luồng.

### Checkpoint: Xong
- [ ] Mọi Success Criteria của spec có test hoặc đã xem trên máy.
- [ ] Người dùng duyệt trước khi mở PR.

## Đối chiếu Success Criteria của spec

| Tiêu chí | Task |
|---|---|
| Bàn phím F-027 ở mọi ô tiền, ô số lượng / % vẫn bàn phím hệ thống | T5–T9 |
| Biểu thức và dòng xem trước | T2, T5 |
| `100000 + 50000 × 2`, `100000 ÷ 3` | T1, T5 |
| Ô có sẵn số, gõ thêm, bấm lưu | T6–T8 |
| Chia cho 0 → lỗi, không lưu | T1, T5–T8 |
| Back lần một đóng bàn phím | T4, T6–T8 |
| F-005 "Tiếp" / "Xong", "Lưu (n)" trên bàn phím | T8 |
| F-009 ẩn số tiền không che ô | T9 |
| Trình đọc màn hình | T3, T9 |
| Cổng, độ phủ | Mọi task |
| Xem trên Z2461 sáng / tối | T5, T9 |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| `readOnly` vẫn để bàn phím hệ thống mở trên một số máy | Cao | Kiểm ngay ở T5 trên Z2461 trước khi gắn vào màn nào; nếu mở thì dừng, hỏi cách khác |
| Back trong `ModalBottomSheet` không tới `BackHandler` của host | Trung bình | T7 có test riêng; nếu không được thì dùng `onDismissRequest` của sheet: bàn phím đang mở thì chỉ đóng bàn phím |
| Đồng bộ ngược (AD2) tạo vòng lặp hoặc xoá biểu thức đang gõ | Trung bình | Chỉ thay khi giá trị từ ViewModel khác kết quả của biểu thức; T5 có ca gõ liên tục |
| `performTextInput` của test cũ không đi qua hành động trợ năng mới | Trung bình | AD6; T5 có ca `performTextInput` vào ô tiền; checkpoint Phase 3 chạy lại mọi test luồng |
| Bàn phím cao ~5 × 48dp làm vùng cuộn của sheet quá thấp trên máy nhỏ | Thấp | Xem trên Z2461 (~423dp ngang) ở T9; phím cao đúng 48dp, không dùng chiều cao lớn như `PinPad` |

## Open Questions

Không còn. Các quyết định trên là cách làm, không đổi hành vi đã chốt trong spec.
