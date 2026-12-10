# Spec: F-005 — Cập nhật nhanh (kèm đường ghi mốc định giá dùng chung với F-006)

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-06 | Bản đầu, từ brief `docs/requirements/aha-wealth/brief.md` (rev 1), code sau F-002 và hai vòng hỏi đáp F-005 (20 câu, chủ sản phẩm chấp nhận cả 20 khuyến nghị). Chủ sản phẩm đã duyệt 2026-12-06, kèm năm điểm tự điền |
| 2 | 2026-12-06 | Thống nhất với spec F-006 và F-004 (chủ sản phẩm chốt): mốc cùng ngày bị thay theo V2 (U10); cảnh báo khi chênh > 20% theo V5 (U11); dùng lại phần ghi mốc của F-006, không tự xây; thứ tự làm F-006 → F-005 → F-004, F-005 lấy DB version 3 |
| 3 | 2026-12-10 | CR F-027: ô số tiền và ô giá dùng bàn phím tính toán của F-027; phím "Tiếp" / "Xong" giữ hành vi, nằm trên bàn phím đó |

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất của app (brief §3).

**Vì sao:** đây là luồng chính của app (brief §4, luồng 2). Mỗi tháng chủ sở hữu mở app của từng nền tảng, chép số sang Aha. Luồng này phải nhanh hơn Excel rõ rệt, nếu không thì app thua chính anti-goal của nó (brief §2). Mục tiêu: 20 khoản trong ≤ 3 phút (Assumed).

**Phạm vi spec này:**
- **F-005:** màn Cập nhật nhanh, màn kết quả sau khi lưu, nút mở màn từ tab Tài sản.
- **Ghi nhiều mốc một lần:** dùng lại quy tắc ghi mốc của F-006 (V1 kiểm số, V2 thay mốc cùng ngày, V5 cảnh báo chênh lớn) và thêm hàm ghi mốc cho nhiều tài sản trong một transaction. F-006 làm trước F-005.
- **Bản ghi lượt cập nhật nhanh:** mỗi lần lưu ghi một dòng `QuickUpdate`, các mốc của lượt đó trỏ về nó. Phần này để F-007 tính "thay đổi so với lần cập nhật nhanh trước" và F-021 tính "đã N ngày chưa cập nhật nhanh".

**User stories:**
- Là chủ sở hữu, tôi mở một màn thấy mọi tài sản đang theo dõi, nhóm theo nền tảng, mỗi dòng có số lần trước, để chép số mới mà không phải mở từng tài sản.
- Là chủ sở hữu, sổ tiết kiệm không đổi thì tôi chạm "Không đổi" một lần, không phải gõ lại số.
- Là chủ sở hữu, với cổ phiếu tôi chỉ gõ giá mới, số lượng tự lấy từ lần trước.
- Là chủ sở hữu, xong các khoản quan trọng thì tôi chạm "Các khoản còn lại không đổi" rồi lưu một lần.
- Là chủ sở hữu, tôi rời sang app ngân hàng để xem số rồi quay lại, số đã gõ vẫn còn.

**Ngoài phạm vi spec này:**

| Phần | Để ở |
|---|---|
| Hỏi "Có phải bạn nạp/rút tiền?" khi biến động lớn | F-022 |
| Thông báo nhắc cập nhật, mở thẳng màn này | F-021 (dùng route `quick-update` của spec này) |
| Nhắc backup sau khi lưu | F-017 (thêm vào màn kết quả khi F-017 có) |
| Dấu số liệu cũ trên dòng | F-008 |
| "Thay đổi so với lần cập nhật nhanh trước" trên dashboard | F-007 (đọc bảng `quick_update`) |
| Thêm / sửa / xoá mốc của một tài sản, sheet "Cập nhật giá" | F-006 |
| Ẩn số tiền | F-009 (mọi số tiền vẫn đi qua `MoneyText`) |
| Nợ, ngoại tệ, tỷ giá | Q-001, Q-002 của brief |

## Dữ liệu

Database lên **version 3** (F-006 không đổi DB; F-004 làm sau, lên version 4), có migration 2 → 3: thêm bảng `quick_update`, thêm cột `quick_update_id` vào bảng `valuation`. Không đổi dữ liệu có sẵn.

### `QuickUpdate` (mới)

| Trường | Kiểu | Quy tắc |
|---|---|---|
| `id` | String (UUID) | Sinh khi lưu |
| `valuationDate` | Long | Ngày cập nhật của lượt (epoch day), cũng là `valuationDate` của mọi mốc trong lượt |
| `savedAt` | Long | Epoch millis UTC lúc lưu |
| `editedCount` | Int | Số tài sản đã sửa số trong lượt |
| `unchangedCount` | Int | Số tài sản đã xác nhận không đổi trong lượt |

### `Valuation` (thêm một trường)

| Trường | Kiểu | Quy tắc |
|---|---|---|
| `quickUpdateId` | String? | FK → `QuickUpdate`, `ON DELETE SET NULL`, có index. Mốc ghi từ cập nhật nhanh có giá trị này; mốc tạo cùng tài sản (F-002) và mốc thêm / sửa ở F-006 để `null` (sửa một mốc của lượt cập nhật nhanh ở F-006 thì đặt lại `null`). Mốc cũ sau migration là `null` |

Các trường khác của `Valuation` giữ nguyên như spec F-002. Mốc của cập nhật nhanh có `source = MANUAL`.

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| U1 | Màn liệt kê mọi tài sản `TRACKED`. Tài sản `STOPPED` không có mặt. |
| U2 | Một lượt có **một ngày cập nhật**: mặc định hôm nay, chọn được ngày trước đó, không được sau hôm nay. |
| U3 | **Dòng khoá:** tài sản có mốc mới nhất *sau* ngày cập nhật thì dòng chỉ đọc, kèm ghi chú "Đã có mốc ngày dd/MM/yyyy, sau ngày cập nhật". Dòng khoá không tính vào N của "n/N", không bị "Các khoản còn lại không đổi" đánh dấu, không ghi gì. Mốc mới nhất *cùng ngày* thì dòng không khoá (lưu sẽ thay mốc đó, U10). Đổi ngày cập nhật thì tính lại các dòng khoá; dòng trở thành khoá bị bỏ phần đã nhập. |
| U4 | Mỗi dòng không khoá ở một trong ba trạng thái: **chưa động tới**, **đã sửa** (có số trong ít nhất một ô), **không đổi** (đã chạm "Không đổi"). |
| U5 | **Tài sản `TOTAL_VALUE`:** một ô số tiền, để trống. Gõ số → đã sửa. Số tiền là số nguyên ≥ 0 (cho phép 0: tài khoản đang trống nhưng vẫn theo dõi), như V1 của F-006. |
| U6 | **Tài sản `QUANTITY_PRICE`:** hai ô số lượng và giá, để trống, chữ mờ là số lần trước. Có số ở ít nhất một ô → đã sửa. Ô để trống lấy giá trị của mốc hiện tại. Số lượng > 0, tối đa 6 chữ số thập phân; giá là số nguyên > 0. Giá trị = `ValuationMath.value(số lượng, giá)`. |
| U7 | **"Không đổi"** (mỗi dòng): chạm → xoá số đang nhập ở dòng đó, chuyển sang không đổi. Chạm lần nữa → về chưa động tới. Gõ vào dòng đang không đổi → chuyển sang đã sửa. |
| U8 | **"Các khoản còn lại không đổi"**: mọi dòng chưa động tới (không khoá) chuyển sang không đổi. Không đụng dòng đã sửa, không lưu. Bỏ đánh dấu từng dòng như U7. |
| U9 | **Lưu** được khi có ít nhất một dòng đã sửa hoặc không đổi. Còn dòng chưa động tới thì vẫn lưu, không hỏi. Có dòng sửa sai (U5, U6) thì không lưu, cuộn tới dòng lỗi đầu tiên. |
| U10 | Lưu ghi trong **một transaction**: một `QuickUpdate` và với mỗi dòng đã sửa / không đổi một `Valuation` mới (`valuationDate` = ngày cập nhật, `source = MANUAL`, `quickUpdateId` = lượt này). Dòng không đổi chép `quantity`, `unitPrice`, `value` của mốc hiện tại. Tài sản đã có mốc vào ngày cập nhật thì mốc đó bị **thay** (V2 của F-006: xoá mốc cũ, ghi mốc mới), số mốc không đổi; mốc ngày khác không bị đụng tới. Dòng chưa động tới và dòng khoá không ghi gì. Lỗi giữa chừng → không ghi gì. |
| U11 | **Thay đổi của một dòng** = giá trị mới − giá trị hiện tại. % = thay đổi ÷ giá trị hiện tại, một chữ số thập phân; giá trị hiện tại = 0 thì không hiện %. Chênh **> 20%** thì hiện màu cảnh báo, không chặn lưu (cùng hàm với V5 của F-006). |
| U12 | **Kết quả lượt:** tổng trước = tổng giá trị hiện tại của mọi tài sản `TRACKED` ngay trước khi lưu; tổng sau = tổng đó ngay sau khi lưu; thay đổi = sau − trước. Gọi là "thay đổi", không gọi "lãi" (D-1). U3 bảo đảm mọi mốc vừa ghi đều thành giá trị hiện tại nên con số này đúng. Mốc bị thay (U10) đã nằm trong tổng trước. |

## Màn hình

Không có artboard trong bản mẫu. Spec mô tả hành vi; bố cục dựng từ theme và các mẫu có sẵn ở S4/S7 (thẻ, dòng tài sản, `MoneyText`, ô số tiền có `AmountVisualTransformation`). Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Thẻ và ô nhập truyền `AhaRadius.card` / `AhaRadius.input`.

**Lối vào — tab Tài sản.** Thêm thanh trên cho tab: tiêu đề "Tài sản", bên phải nút "Cập nhật nhanh" (biểu tượng + chữ). Nút hiện ở cả hai mục Tài sản và Nền tảng, mở S8.

**S8 — Cập nhật nhanh** (màn toàn trang, route `quick-update`).
- Thanh trên: nút đóng, tiêu đề "Cập nhật nhanh".
- Đầu màn:
  - Dòng **"Ngày cập nhật: dd/MM/yyyy"**, chạm mở bộ chọn ngày (U2). Dòng phụ "Nguồn: nhập tay".
  - Bộ đếm **"Đã xong n/N"**: n = số dòng đã sửa + không đổi; N = số dòng không khoá.
- Thân màn: mỗi nền tảng một thẻ, xếp như S1 (tổng giá trị giảm dần, bằng nhau theo tên `Collator` tiếng Việt). Đầu thẻ: tên nền tảng, "n/N xong" của nền tảng đó. Trong thẻ: tài sản xếp theo giá trị hiện tại giảm dần, bằng nhau theo tên.
- Mỗi dòng:
  - Tên tài sản; dòng phụ **"Lần trước: {giá trị} · dd/MM/yyyy"** (`QUANTITY_PRICE` thêm "· {số lượng} {đơn vị} × {giá}").
  - Ô nhập theo U5 / U6. Nhãn ô: `TOTAL_VALUE` theo nhóm như S6 ("Số dư", "Số dư gốc", "Giá trị ước tính", "Giá trị hiện tại"); `QUANTITY_PRICE` "Số lượng ({đơn vị})" và "Giá 1 {đơn vị}" (quỹ mở: "NAV / CCQ"). Chữ mờ trong ô là số lần trước. Dấu chấm nghìn hiện khi gõ. Ô số tiền và ô giá dùng bàn phím tính toán (F-027); ô số lượng dùng bàn phím số, "," là phân cách thập phân.
  - Nút **"Không đổi"** (dạng chip bật / tắt, U7). Khi bật: ô nhập ẩn, dòng hiện "Không đổi · {giá trị lần trước}".
  - Khi đã sửa: dòng **thay đổi** "▲ +{số tiền} · +{x,x}%" / "▼ −{số tiền} · −{x,x}%", màu tăng / giảm từ `AhaTheme.extendedColors`; U11 chênh > 20% thì màu cảnh báo; thay đổi = 0 thì "Không đổi". `QUANTITY_PRICE` thêm dòng "= {giá trị mới}".
  - Dòng khoá (U3): mờ đi, không có ô nhập và nút, hiện ghi chú của U3.
- Cuối danh sách: nút **"Các khoản còn lại không đổi"** (U8), ẩn khi không còn dòng chưa động tới.
- Nút **"Lưu (n)"** cố định ở đáy, tắt khi n = 0 (U9).
- Phím "Tiếp" trên bàn phím (bàn phím hệ thống hoặc F-027) chuyển sang ô kế tiếp, qua cả dòng và thẻ nền tảng (bỏ qua dòng khoá và dòng không đổi); ô cuối cùng hiện "Xong" và đóng bàn phím.
- Lỗi dưới ô tương ứng, kiểm khi bấm Lưu; sau lần bấm đầu, lỗi cập nhật ngay khi sửa:
  - Số tiền không hợp lệ → "Số tiền phải là số nguyên từ 0 trở lên."
  - Số lượng ≤ 0 → "Số lượng phải lớn hơn 0." · quá 6 chữ số thập phân → "Số lượng tối đa 6 chữ số thập phân"
  - Giá ≤ 0 → "Giá phải lớn hơn 0."
- Trống (không có tài sản `TRACKED`): "Chưa có tài sản nào đang theo dõi" / "Thêm tài sản để cập nhật giá trị mỗi tháng tại đây." + nút "Thêm tài sản" → S5.
- Thoát (nút đóng hoặc back) khi có dòng đã sửa / không đổi → hỏi "Bỏ thay đổi?" (Bỏ / Tiếp tục sửa), như S6.
- **Giữ số đã nhập:** ngày cập nhật, số trong ô và trạng thái từng dòng nằm trong `SavedStateHandle` để còn nguyên khi chuyển sang app khác rồi quay lại, kể cả khi Android tắt tiến trình. Rời màn có chủ ý (Bỏ, hoặc lưu xong) thì bỏ bản nháp.

**S9 — Kết quả cập nhật** (trạng thái cuối của S8 sau khi lưu, không quay lại được phần nhập).
- Tiêu đề "Đã cập nhật {n} tài sản"; dòng phụ "{a} đã sửa · {b} không đổi · ngày dd/MM/yyyy".
- **Tổng tài sản:** "{tổng trước} → {tổng sau}" và dòng thay đổi "▲ +{số tiền} · +{x,x}%" (màu tăng / giảm), hoặc "Không đổi" (U12).
- Nút "Xong" → quay về màn đã mở S8. Back cũng vậy.

**Điều hướng:** route `quick-update` (S8, S9 là trạng thái của nó), mở từ tab Tài sản. F-007 và F-021 sẽ mở cùng route này.

## Tech Stack

Như spec F-002. Không thêm thư viện.

## Commands

```
Build debug:       ./gradlew assembleDebug
Install debug:     ./gradlew installDebug
Format fix:        ./gradlew spotlessApply
Cổng trước commit: ./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug
```

Đọc độ phủ sau khi chạy `koverXmlReportDebug` (`koverVerifyDebug` không sinh lại file XML).

## Project Structure

Thêm vào cấu trúc của spec F-002:

```
app/src/main/java/com/aha/wealth/
  core/database/                   → AhaDatabase version 3, Migration2To3
  domain/quickupdate/              → QuickUpdate, QuickUpdateDraft / QuickUpdateRow (trạng thái dòng, U3–U8),
                                     QuickUpdateRepository, ObserveQuickUpdateRowsUseCase,
                                     SaveQuickUpdateUseCase (kiểm từng dòng bằng ValuationRules của F-006),
                                     QuickUpdateResult/QuickUpdateSummary
  data/quickupdate/                → QuickUpdateEntity, QuickUpdateDao, RoomQuickUpdateRepository, QuickUpdateDataModule
  data/asset/ValuationEntity.kt    → thêm cột quick_update_id; ghi nhiều mốc dùng cùng cách thay mốc cùng ngày của F-006
  presentation/quickupdate/        → QuickUpdateScreen, QuickUpdateRow (composable), QuickUpdateSummary,
                                     QuickUpdateViewModel
  presentation/assets/             → thanh trên của tab Tài sản, nút "Cập nhật nhanh"
  core/navigation/QuickUpdateRoutes.kt
app/schemas/.../3.json             → Schema version 3 (commit)
```

Mỗi file code dưới 200 dòng.

## Code Style

Như spec F-001 và F-002: quy tắc nghiệp vụ trong `domain`, lỗi là kiểu `sealed`, ViewModel phát một `StateFlow<UiState>`, màn hình không giữ trạng thái, tiền và số lượng là `BigDecimal`, chuỗi gõ vào đi qua `DecimalInput.parse`. Trạng thái dòng là kiểu `sealed`, để U4 không có trạng thái thứ tư:

```kotlin
sealed interface RowEntry {
    data object Untouched : RowEntry
    data object Unchanged : RowEntry
    data class Edited(val first: String, val second: String = "") : RowEntry
}
```

- Logic chuyển trạng thái (U3, U7, U8) là hàm thuần trên `QuickUpdateDraft` trong `domain`, test được không cần Android.
- Ngày cập nhật là `LocalDate`, lấy "hôm nay" qua `Clock` và múi giờ máy.

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, coroutines-test, repository giả | U3 khoá theo ngày (mốc sau / cùng ngày / trước ngày), đổi ngày làm dòng khoá mất số đã nhập; U5 số tiền 0 được, −1 và số lẻ bị chặn (qua V1); U6 chỉ nhập giá / chỉ nhập số lượng lấy phần còn lại từ mốc hiện tại, 6/7 chữ số thập phân, làm tròn half-up; U7, U8 chuyển trạng thái; U9 không lưu khi n = 0 hoặc có lỗi; U10 dòng không đổi chép đủ ba số, mốc cùng ngày bị thay; U11 % làm tròn một chữ số, mốc hiện tại 0 không có %, biên 20% không cảnh báo / 20,01% có; U12 tổng trước / sau / thay đổi |
| DAO | Room in-memory trên Robolectric | Lưu một lượt: một `quick_update` + đúng số mốc, cùng `quick_update_id`; lỗi giữa chừng không để lại gì (kể cả mốc cũ cùng ngày vẫn còn); mốc cùng ngày bị thay, số mốc của tài sản không đổi |
| Migration | `room3-testing` | DB version 2 có nền tảng, tài sản, mốc → migrate lên 3: dữ liệu còn nguyên, mốc cũ có `quick_update_id = null`, schema đúng `3.json` |
| ViewModel | coroutines-test, Turbine | Bộ đếm n/N; "Không đổi" và "Các khoản còn lại không đổi"; lỗi đúng dòng; bản nháp khôi phục từ `SavedStateHandle`; lưu xong sang trạng thái kết quả; hỏi "Bỏ thay đổi?" |
| UI | Compose UI Test trên Robolectric | Trống; thẻ theo nền tảng đúng thứ tự; dòng `TOTAL_VALUE` và `QUANTITY_PRICE`; dòng khoá; dòng thay đổi và màu cảnh báo; nút Lưu tắt / bật; phím "Tiếp" sang ô kế tiếp; S9 |
| Luồng (Hilt) | `@HiltAndroidTest` + `createAndroidComposeRule<MainActivity>` | Từ tab Tài sản mở Cập nhật nhanh → sửa một khoản, đánh dấu một khoản không đổi, bỏ trống một khoản → Lưu → S9 đúng số → S4 và S7 hiện giá trị mới, khoản bỏ trống không có mốc mới |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain` và `data`: ≥ 90% dòng, ≥ 80% nhánh.
- Mock chỉ ở ranh giới (`Clock`, `IdGenerator`).
- Mục tiêu 20 khoản ≤ 3 phút kiểm bằng một lần bấm giờ thủ công trên máy thật, không phải test tự động.

## Boundaries

- **Always:** như F-002 · mọi phép tính tiền, số lượng và % có unit test · một lượt cập nhật ghi trong một transaction · chỉ thay mốc cùng ngày theo V2, không đụng mốc ngày khác · dùng lại quy tắc ghi mốc của F-006, không viết bản thứ hai.
- **Ask first:** đổi cấu trúc database ngoài bảng `quick_update` và cột `quick_update_id` · thêm thư viện · thêm quyền Android · thêm bất cứ thứ gì thuộc F-021, F-022, F-017 vào màn này.
- **Never:** như F-002 · dùng `Double`/`Float` cho tiền, số lượng hoặc % · ghi mốc cho dòng chưa động tới hoặc dòng khoá · ghi số tiền, số lượng, tên tài sản vào log.

## Success Criteria

**Dữ liệu**
- [x] DB version 3 có bảng `quick_update` và cột `valuation.quick_update_id`; `app/schemas/.../3.json` được commit.
- [x] Test migration 2 → 3 xanh: nền tảng, tài sản, mốc có sẵn còn nguyên.

**Mở màn và hiển thị**
- [x] Tab Tài sản có nút "Cập nhật nhanh" ở cả hai mục; chạm mở S8.
- [x] Không có tài sản đang theo dõi → S8 hiện trạng thái trống, nút "Thêm tài sản" mở S5.
- [x] S8 nhóm tài sản theo nền tảng, thẻ xếp như S1; mỗi dòng có "Lần trước: {giá trị} · dd/MM/yyyy"; tài sản đã ngừng không có mặt.
- [x] Tài sản có mốc sau ngày cập nhật hiện dòng khoá với ghi chú đúng, không tính vào N.

**Nhập và đánh dấu**
- [x] Sổ tiết kiệm 200.000.000 ₫: gõ 201.000.000 → dòng hiện "▲ +1.000.000 ₫ · +0,5%".
- [x] FPT 1.000 × 85.000 ₫: chỉ gõ giá 90.000 → giá trị mới 90.000.000 ₫, số lượng giữ 1.000.
- [x] Gõ số làm giá trị đổi hơn 20% → dòng thay đổi ở màu cảnh báo, vẫn lưu được; đổi đúng 20% thì không cảnh báo.
- [x] Ví tiền mặt gõ 0 → lưu được; số lượng 0 hoặc giá 0 bị chặn với lỗi đúng.
- [x] "Không đổi" xoá số đang gõ và bật trạng thái; chạm lại thì tắt; gõ vào dòng không đổi thì thành đã sửa.
- [x] "Các khoản còn lại không đổi" chỉ đánh dấu dòng chưa động tới; bộ đếm thành N/N.
- [x] Phím "Tiếp" đi qua mọi ô theo thứ tự trên màn, bỏ qua dòng khoá và dòng không đổi.
- [x] Chuyển sang app khác rồi quay lại (và khi Android tắt tiến trình, test bằng khôi phục `SavedStateHandle`) → ngày, số đã gõ, trạng thái dòng còn nguyên.
- [x] Thoát khi có thay đổi → hỏi "Bỏ thay đổi?".

**Lưu**
- [x] Nút "Lưu (n)" tắt khi n = 0.
- [x] Ba tài sản: một sửa, một không đổi, một bỏ trống → lưu tạo một `quick_update` (1 đã sửa, 1 không đổi) và đúng hai mốc với ngày và nguồn "nhập tay"; tài sản bỏ trống không có mốc mới.
- [x] Mốc của dòng không đổi có cùng số lượng, giá, giá trị với mốc trước.
- [x] Tài sản đã có mốc hôm nay (ví dụ vừa tạo) → lưu xong vẫn chỉ có một mốc hôm nay, mang giá trị mới.
- [x] Ngày cập nhật hôm qua → mốc ghi ngày hôm qua; ngày mai không chọn được.
- [x] S9 hiện "Đã cập nhật 2 tài sản", tổng trước → sau và thay đổi đúng; "Xong" về tab Tài sản; S4 và S7 hiện giá trị mới.
- [x] Lưu 100 dòng trong ≤ 1 s trên máy tầm trung (NFR Performance), không chạy trên luồng giao diện.

**Chung**
- [x] Cổng (spotless, test, Kover, lint, build) xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.
- [x] Không log số tiền, số lượng, tên tài sản; manifest vẫn không có `INTERNET`.
- [x] Đã kiểm trên máy thật ở chế độ sáng và tối (chưa có artboard, bố cục dựng từ theme).
- [ ] Bấm giờ một lượt 20 khoản trên máy thật, ghi kết quả vào plan (mục tiêu ≤ 3 phút, Assumed).

## Open Questions

**Tự điền, chủ sản phẩm đã duyệt 2026-12-06:**
1. Tab Tài sản hiện chưa có thanh trên (chỉ có hàng chọn Tài sản | Nền tảng). Spec thêm thanh trên có tiêu đề "Tài sản" và nút "Cập nhật nhanh".
2. Đổi ngày cập nhật làm một dòng thành dòng khoá thì bỏ số đã gõ ở dòng đó, không hỏi.
3. S9 là trạng thái cuối của S8 (không phải route riêng); "Xong" và back đều quay về nơi đã mở S8.
4. Câu chữ mới (không có trong bản mẫu): "Lần trước: …", "Đã xong n/N", "Đã có mốc ngày … sau ngày cập nhật", "Đã cập nhật n tài sản", lỗi "Số tiền phải là số nguyên từ 0 trở lên." và "Giá phải lớn hơn 0.", câu ở trạng thái trống.
5. Tổng trước / sau ở S9 tính tại thời điểm lưu, không lưu vào DB (truy ngược được từ các mốc và `quick_update`).

**Thiết kế:**
- Bản mẫu chưa có artboard Cập nhật nhanh. Nếu thêm artboard vào canvas sau, chép lại vào `docs/design/prototype/` và đối chiếu với spec này.

**Thứ tự làm (chốt 2026-12-06):** F-006 → F-005 → F-004. F-005 cần phần ghi mốc (V1, V2, V5) của F-006 đã có trong code.

**Từ brief, chưa chặn spec này:**
- Q-001 (nợ): nếu có, khoản nợ sẽ có mốc dư nợ và cập nhật cùng màn này.
- Q-002 (ngoại tệ): spec chỉ VND; mọi số tiền lưu kèm `currency = "VND"`.
- Q-004 (quy mô): mục tiêu tốc độ và NFR Capacity đang giả định ~30 tài sản / ~10 nền tảng.
