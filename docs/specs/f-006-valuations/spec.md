# Spec: F-006 — Định giá từng tài sản và lịch sử định giá

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-06 | Bản đầu, từ brief `docs/requirements/aha-wealth/brief.md` (rev 1), spec F-002 (phần lõi F-006 đã làm), bản mẫu `AssetDetail.dc.html` và hai vòng hỏi đáp (13 câu, chủ sản phẩm chấp nhận cả 13 khuyến nghị). Chủ sản phẩm đã duyệt 2026-12-06, kèm bốn điểm tự điền |
| 2 | 2026-12-06 | Thống nhất với spec F-005 (chủ sản phẩm chốt): tài sản `TOTAL_VALUE` nhận số tiền ≥ 0 (V1), lỗi số tiền đổi câu chữ. F-006 làm trước F-005 |
| 3 | 2026-12-10 | CR F-027: ô số tiền và ô giá dùng bàn phím tính toán của F-027 thay cho bàn phím số |

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất của app (brief §3).

**Vì sao:** theo D-1, giá trị hiện tại của một tài sản là mốc định giá gần nhất. F-002 mới ghi được mốc đầu tiên lúc tạo tài sản, nên sau đó giá trị đứng yên. F-006 cho thêm mốc mới vào một tài sản, sửa hoặc xoá mốc nhập sai, và xem các mốc trên biểu đồ. Cập nhật nhanh (F-005) sẽ dùng lại các quy tắc ghi mốc ở đây cho nhiều tài sản cùng lúc.

**Đã có từ F-002, không làm lại:** bảng `valuation`; mốc đầu tiên khi tạo tài sản; A8 (giá trị hiện tại = mốc gần nhất); danh sách "Lịch sử định giá" ở S7 hiện mọi mốc, mới nhất trước; A4 khoá đơn vị khi có từ 2 mốc; A7 chỉ xoá tài sản có đúng 1 mốc.

**User stories:**
- Là chủ sở hữu, tôi mở "FPT", chạm "Cập nhật giá", gõ giá mới 90.000 (và số lượng mới nếu vừa mua thêm), lưu → giá trị hiện tại đổi theo.
- Là chủ sở hữu, tôi cập nhật "Sổ tiết kiệm 12 tháng" thành 206.000.000 sau khi nhận lãi.
- Là chủ sở hữu, tôi bổ sung một mốc của tháng trước mà tôi quên ghi.
- Là chủ sở hữu, tôi sửa một mốc gõ thừa số 0, hoặc xoá một mốc ghi nhầm.
- Là chủ sở hữu, tôi nhìn biểu đồ để thấy giá của tài sản đi lên hay đi xuống.

**Ngoài phạm vi spec này:**

| Phần | Để ở |
|---|---|
| Cập nhật nhiều tài sản trong một màn | F-005 |
| Dấu "Giá đã cũ N ngày" ở S7 | F-008 |
| Nút "Ghi giao dịch", mua / bán gợi ý tạo mốc | F-013 |
| Biểu đồ tổng tài sản | F-010 (có thể dùng lại cách vẽ ở đây) |
| Che số tiền trên biểu đồ và trong sheet | F-009 (mọi số tiền vẫn đi qua `MoneyText` hoặc cùng một hàm định dạng) |
| Mốc nguồn "nhập file" / "API" | F-016, giai đoạn sau |

## Dữ liệu

**Không đổi cấu trúc database**: vẫn version 2, bảng `valuation` như spec F-002. Quy tắc "một mốc mỗi ngày" (V2) nằm ở domain, không thêm unique index; dữ liệu hiện có không có hai mốc cùng ngày vì F-002 chỉ ghi mốc đầu tiên.

Khi sửa một mốc: giữ `id` và `createdAt`, đổi `valuationDate`, `quantity`, `unitPrice`, `value`, `source = MANUAL`.

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| V1 | **Thêm mốc** chỉ cho tài sản `TRACKED`. `QUANTITY_PRICE`: số lượng > 0, tối đa 6 chữ số thập phân; giá là số nguyên > 0; `value = ValuationMath.value(quantity, unitPrice)`; đơn vị là đơn vị của tài sản. `TOTAL_VALUE`: số tiền là số nguyên ≥ 0 (0: tài khoản trống nhưng vẫn theo dõi; tạo tài sản theo A1 vẫn cần > 0); `quantity`, `unitPrice` để `null`. Ngày không sau hôm nay, được chọn bất kỳ ngày nào trước đó, kể cả trước mốc đầu tiên. `source = MANUAL`, `currency = "VND"`. |
| V2 | **Mỗi tài sản tối đa một mốc mỗi ngày.** Thêm mốc vào ngày đã có mốc thì mốc mới **thay** mốc cũ (xoá mốc cũ và ghi mốc mới trong **một transaction**); số mốc không đổi. Sửa một mốc sang ngày đã có mốc **khác** thì không lưu, báo "Ngày này đã có mốc định giá". |
| V3 | **Sửa mốc** được cả khi tài sản `TRACKED` lẫn `STOPPED`. Sửa được ngày và các số; kiểm như V1. Sửa xong nguồn thành "nhập tay" (`MANUAL`). |
| V4 | **Xoá mốc** được cả khi tài sản `TRACKED` lẫn `STOPPED`, chỉ khi tài sản có **từ 2 mốc trở lên**. Mốc duy nhất không xoá được (muốn bỏ hẳn tài sản thì dùng A7). Luôn hỏi xác nhận. |
| V5 | **Cảnh báo chênh lớn** (không chặn lưu): khi \|giá trị mới ÷ giá trị so sánh − 1\| > 20%. Thêm mốc: so với giá trị hiện tại (A8). Sửa mốc: so với giá trị cũ của chính mốc đó. Áp cho cả hai cách định giá. |
| V6 | Sau mỗi lần thêm / sửa / xoá, giá trị hiện tại, tổng ở S4, S1, S3 và việc hiện "Xoá" tài sản (A7) tính lại từ các mốc còn lại; mốc cũ hơn mốc gần nhất chỉ vào lịch sử, không đổi giá trị hiện tại (A8). |
| V7 | Mốc hoặc tài sản không còn tồn tại khi lưu (ví dụ đã bị xoá ở màn khác) → không ghi gì, sheet đóng, S7 hiện dữ liệu mới nhất. |

## Màn hình

Câu chữ lấy từ bản mẫu khi có, đổi theo các quyết định ở Open Questions. Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`); sheet dùng `ModalBottomSheet` của Material 3 với màu `surface` như các hộp thoại hiện có; ô nhập truyền `AhaRadius.input`.

**S7 — Chi tiết tài sản (thêm vào màn của F-002).** Bản mẫu: `AssetDetail.dc.html`.
- **Nút chính** rộng hết hàng, ngay dưới dòng định giá, chỉ khi `TRACKED`: `QUANTITY_PRICE` "Cập nhật giá", `TOTAL_VALUE` "Cập nhật giá trị". Menu "Thêm lựa chọn" có thêm mục cùng tên, đặt sau "Sửa" (cũng chỉ khi `TRACKED`).
- **Biểu đồ** đầu thẻ "Lịch sử định giá", chỉ khi có từ 2 mốc:
  - Bên phải tiêu đề thẻ: `QUANTITY_PRICE` "Giá 1 {đơn vị}", `TOTAL_VALUE` "Giá trị".
  - Một đường qua mọi mốc: `QUANTITY_PRICE` vẽ `unitPrice`, `TOTAL_VALUE` vẽ `value`. Trục ngang theo tỉ lệ ngày thật (mốc cũ nhất ở trái), trục dọc từ nhỏ nhất đến lớn nhất (bằng nhau thì đường nằm giữa). Ba đường lưới ngang mờ, chấm tròn ở mỗi mốc. Không có nhãn số, không bấm được.
  - Dưới biểu đồ: ngày mốc đầu ở trái, ngày mốc cuối ở phải (dd/MM/yyyy).
  - Mô tả cho trình đọc màn hình: "Biểu đồ giá 1 {đơn vị} từ {ngày đầu} đến {ngày cuối}, từ {giá đầu} đến {giá cuối}" (`TOTAL_VALUE`: "Biểu đồ giá trị từ …").
  - Màu đường và chấm `colorScheme.primary`, lưới `colorScheme.outlineVariant`. Vẽ bằng Compose `Canvas`, không thêm thư viện.
- **Dòng lịch sử** chạm được → sheet "Sửa mốc định giá" của mốc đó (cả khi `STOPPED`).

**S8 — Sheet "Cập nhật giá" / "Cập nhật giá trị"** (thêm mốc). Bản mẫu: sheet `price` trong `AssetDetail.dc.html`.
- Tiêu đề: `QUANTITY_PRICE` "Cập nhật giá", `TOTAL_VALUE` "Cập nhật giá trị".
- Trường, theo thứ tự:
  1. `QUANTITY_PRICE`: **Số lượng** ("," là phân cách thập phân, đơn vị ghi bên phải ô) và **Giá 1 {đơn vị}** (quỹ mở: "NAV / CCQ"), điền sẵn số của mốc hiện tại. `TOTAL_VALUE`: một ô số tiền, nhãn theo nhóm như S6 (Tiền mặt "Số dư", Tiền gửi "Số dư gốc", Bất động sản "Giá trị ước tính", nhóm khác "Giá trị hiện tại"), điền sẵn giá trị hiện tại.
  2. **Ngày định giá**: mặc định hôm nay, `DatePickerDialog` không cho chọn ngày sau hôm nay. Dòng phụ "Nguồn định giá: nhập tay". Ngày đã có mốc → dưới ô ngày: "Ngày này đã có mốc {giá trị}, lưu sẽ thay mốc đó."
  3. Ô **Giá trị mới** (chỉ đọc): `QUANTITY_PRICE` "{số lượng} × {giá} = {giá trị}", `TOTAL_VALUE` "{giá trị}"; dòng dưới là mức chênh so với giá trị hiện tại, có dấu: tăng màu `gain`, giảm màu `loss`, bằng nhau "Không đổi". Thiếu số thì "Nhập số lượng và giá để tính" / "Nhập số tiền".
  4. V5 → dưới ô Giá trị mới, màu `warning`: "Giá trị mới chênh {x}% so với hiện tại. Kiểm tra lại số 0 trước khi lưu." (`x` làm tròn đến số nguyên, có dấu).
- Ô số tiền hiện dấu chấm phân cách hàng nghìn khi gõ, dùng bàn phím tính toán (F-027) như S6.
- Nút: `QUANTITY_PRICE` "Lưu giá mới", `TOTAL_VALUE` "Lưu giá trị mới". Kiểm khi bấm; sau lần bấm đầu, lỗi cập nhật ngay khi sửa. Lỗi dưới trường, câu chữ như S6:
  - Số lượng trống hoặc ≤ 0 → "Số lượng phải lớn hơn 0." · quá 6 chữ số thập phân → "Số lượng tối đa 6 chữ số thập phân"
  - Giá trống hoặc ≤ 0 → "Nhập giá để tính giá trị hiện tại."
  - Số tiền trống hoặc < 0 → "Số tiền phải là số nguyên từ 0 trở lên."
  - Ngày sau hôm nay → "Ngày định giá không được sau hôm nay"
- Lưu xong: sheet đóng, snackbar "Đã lưu giá trị {giá trị} ngày dd/MM/yyyy".
- Vuốt xuống hoặc chạm ra ngoài khi đã sửa số → hỏi "Bỏ thay đổi?" (Bỏ / Tiếp tục sửa), như S6.

**S9 — Sheet "Sửa mốc định giá".**
- Cùng trường và cùng lỗi như S8, điền sẵn số và ngày của mốc được chạm. Không có dòng "lưu sẽ thay mốc đó"; đổi sang ngày của mốc khác thì lỗi dưới ô ngày: "Ngày này đã có mốc định giá" (V2).
- V5 so với giá trị cũ của mốc: "Giá trị mới chênh {x}% so với giá trị cũ của mốc. Kiểm tra lại số 0 trước khi lưu."; dòng chênh lệch ở ô Giá trị mới cũng so với giá trị cũ của mốc ("so với trước khi sửa").
- Nút "Lưu" và nút chữ "Xoá mốc" màu `error`. "Xoá mốc" chỉ hiện khi tài sản có từ 2 mốc (V4).
- Xoá: hộp thoại "Xoá mốc ngày dd/MM/yyyy?" / "Giá trị hiện tại sẽ tính lại từ các mốc còn lại." · "Huỷ" / "Xoá". Xoá xong: sheet đóng, snackbar "Đã xoá mốc ngày dd/MM/yyyy".
- Lưu xong: sheet đóng, snackbar "Đã lưu mốc ngày dd/MM/yyyy".
- "Bỏ thay đổi?" như S8.

**Điều hướng:** không có route mới; S8 và S9 là sheet trên S7, trạng thái sheet nằm trong `AssetDetailViewModel` (hoặc ViewModel riêng của sheet) và sống qua xoay màn.

## Tech Stack

Như spec F-001 và F-002. Không thêm thư viện.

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
  domain/asset/                    → ValuationInput, ValuationRules (V1, V2, V5),
                                     AddValuationUseCase, UpdateValuationUseCase, DeleteValuationUseCase,
                                     ValuationResult / ValuationError; AssetRepository thêm các hàm ghi mốc
  data/asset/                      → AssetDao + RoomAssetRepository: thêm (thay mốc cùng ngày trong một transaction),
                                     sửa, xoá, tìm mốc theo ngày
  presentation/asset/detail/       → ValuationChart, ValuationSheet (S8/S9), ValuationSheetViewModel hoặc state trong
                                     AssetDetailViewModel, nút "Cập nhật giá" và dòng lịch sử chạm được
```

Mỗi file code dưới 200 dòng. `AssetDetailScreen.kt` hiện đã 293 dòng: phần thêm của F-006 nằm ở file riêng, và tách bớt `AssetDetailScreen.kt` khi phải sửa nó.

## Code Style

Như spec F-001 và F-002: quy tắc nghiệp vụ trong `domain`, lỗi là kiểu `sealed`, ViewModel phát một `StateFlow<UiState>`, màn hình không giữ trạng thái, tiền và số lượng là `BigDecimal`, parse số qua `DecimalInput.parse`, "hôm nay" qua `Clock` và múi giờ máy.

```kotlin
object ValuationRules {
    /** V5: warn, never block, when the new value moves more than 20% from the one it is compared with. */
    fun bigJump(newValue: BigDecimal, compared: BigDecimal): Int? {
        if (compared.signum() == 0) return null
        val change = newValue.divide(compared, 4, RoundingMode.HALF_UP) - BigDecimal.ONE
        return if (change.abs() > BigDecimal("0.20")) change.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toInt() else null
    }
}
```

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, coroutines-test, repository giả | V1 ở các biên (số lượng 6/7 chữ số thập phân, giá 0/1, số tiền −1/0, ngày hôm nay/ngày mai), tài sản `STOPPED` không thêm được; V2 thêm cùng ngày thay mốc cũ và số mốc không đổi, sửa sang ngày của mốc khác bị chặn, sửa giữ nguyên ngày thì được; V3 sửa đổi nguồn thành `MANUAL`, giữ `id` và `createdAt`; V4 mốc duy nhất không xoá được, xoá được khi `STOPPED`; V5 ở biên 20% (20% không cảnh báo, 20,01% có), giá trị so sánh 0; V7 mốc / tài sản không còn |
| DAO | Room in-memory trên Robolectric | Thay mốc cùng ngày trong một transaction (không bao giờ có 2 mốc cùng ngày, không mất mốc khi lỗi); sửa và xoá mốc; giá trị hiện tại đổi sau khi thêm mốc mới hơn, không đổi khi thêm mốc cũ hơn |
| ViewModel | coroutines-test, Turbine | Sheet điền sẵn số hiện tại; giá trị mới và mức chênh; dòng "lưu sẽ thay mốc đó"; cảnh báo V5; lỗi hiện sau lần bấm đầu; "Xoá mốc" chỉ khi từ 2 mốc; snackbar sau lưu / xoá |
| UI | Compose UI Test trên Robolectric | Nút "Cập nhật giá" / "Cập nhật giá trị" theo cách định giá, ẩn khi `STOPPED`; sheet S8 hai cách định giá; S9 có / không có "Xoá mốc"; hộp thoại xoá; biểu đồ hiện khi từ 2 mốc, ẩn khi 1 mốc, mô tả cho trình đọc màn hình đúng |
| Luồng (Hilt) | `@HiltAndroidTest` + `createAndroidComposeRule<MainActivity>` | Thêm mốc mới → giá trị ở S7, S4, S1 đổi và "Xoá" tài sản biến mất; sửa mốc gần nhất → giá trị đổi; xoá mốc gần nhất → giá trị về mốc trước đó |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain` và `data`: ≥ 90% dòng, ≥ 80% nhánh.
- Mock chỉ ở ranh giới (`Clock`, `IdGenerator`).

## Boundaries

- **Always:** như F-001 và F-002 · thay mốc cùng ngày trong một transaction · mọi phép tính tiền (giá trị mới, mức chênh, % V5) có unit test.
- **Ask first:** đổi cấu trúc database (spec này không cần) · thêm thư viện (kể cả thư viện biểu đồ) · thêm quyền Android.
- **Never:** như F-001 và F-002 · dùng `Double`/`Float` cho tiền, số lượng hoặc % V5 (toạ độ vẽ biểu đồ thì được dùng `Float`, chỉ sau khi đã tính xong số) · để tài sản còn 0 mốc · ghi số tiền, số lượng, giá hay ngày định giá vào log.

## Success Criteria

**Thêm mốc**
- [x] Ở S7 của "FPT" (1.000 cổ phiếu × 85.000, ngày 01/12/2026), chạm "Cập nhật giá" → sheet điền sẵn 1.000 và 85.000; đổi giá thành 90.000 → "1.000 × 90.000 ₫ = 90.000.000 ₫" và "+5.000.000 ₫"; lưu → S7 hiện "90.000.000 ₫", dòng định giá "Định giá 90.000 ₫ / cổ phiếu · {hôm nay} · nhập tay", lịch sử có 2 mốc, snackbar "Đã lưu giá trị 90.000.000 ₫ ngày {hôm nay}".
- [x] Tài sản Tiền gửi có nút "Cập nhật giá trị", sheet có một ô "Số dư gốc".
- [x] Đổi số lượng thành 1.500 trong sheet → mốc mới lưu số lượng 1.500; ô "Số lượng" ở S7 và giá vốn trung bình tính theo 1.500.
- [x] Thêm mốc ngày hôm qua khi mốc gần nhất là hôm nay → vào lịch sử, giá trị hiện tại không đổi.
- [x] Thêm mốc vào ngày đã có mốc → sheet báo "Ngày này đã có mốc …"; lưu xong vẫn đúng số mốc cũ, giá trị là số mới.
- [x] Ngày mai bị chặn; số lượng 7 chữ số thập phân, giá 0, số tiền trống bị chặn với đúng câu lỗi.
- [x] Giá 850.000 (gõ thừa số 0) → cảnh báo "Giá trị mới chênh +900% so với hiện tại…", vẫn lưu được.
- [x] Tài sản đã ngừng theo dõi không có nút và mục menu "Cập nhật giá".

**Sửa, xoá mốc**
- [x] Chạm một dòng lịch sử → "Sửa mốc định giá" điền sẵn số của mốc đó; sửa và lưu → dòng đổi, nguồn "nhập tay", snackbar "Đã lưu mốc ngày …".
- [x] Sửa ngày của một mốc sang ngày của mốc khác → "Ngày này đã có mốc định giá", không lưu.
- [x] Xoá mốc gần nhất (sau khi xác nhận) → giá trị hiện tại về mốc trước đó ở S7, S4, S1.
- [x] Tài sản chỉ có 1 mốc: sheet sửa không có "Xoá mốc"; sau khi thêm mốc thứ hai thì có, và "Xoá" tài sản trong menu S7 biến mất.
- [x] Tài sản đã ngừng theo dõi vẫn sửa và xoá được mốc.

**Biểu đồ**
- [x] Tài sản có 1 mốc không có biểu đồ; có từ 2 mốc thì có, kèm ngày đầu và ngày cuối.
- [x] "FPT" ghi "Giá 1 cổ phiếu" và mô tả "Biểu đồ giá 1 cổ phiếu từ … đến …, từ 85.000 ₫ đến 90.000 ₫"; tài sản Tiền gửi ghi "Giá trị".

**Chung**
- [x] Cổng (spotless, test, Kover, lint, build) xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.
- [x] Database vẫn version 2, không có file schema mới.
- [x] Không log số tiền, số lượng, giá, ngày; manifest vẫn không có `INTERNET`.
- [x] Đã kiểm trên máy thật ở chế độ sáng và tối (bản mẫu là HTML, không phải ảnh); dữ liệu test được dọn.

## Open Questions

**Đã chốt trong vòng hỏi đáp (2026-12-06), lệch bản mẫu:**
1. Sheet của tài sản "Số lượng × giá" có cả ô Số lượng và ô Giá (bản mẫu chỉ có giá), theo D-1.
2. Bỏ chip nguồn "Thủ công / Khác"; mốc thêm / sửa tay luôn là "nhập tay".
3. Cảnh báo V5 so **giá trị** (bản mẫu so giá), áp cho cả hai cách định giá.
4. Nút chiếm cả hàng vì chưa có "Ghi giao dịch"; tài sản "Tổng giá trị" dùng chữ "Cập nhật giá trị".
5. Sửa / xoá mốc (S9) không có trong bản mẫu.

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-06:**
1. Câu chữ không có trong bản mẫu: "Sửa mốc định giá", "Xoá mốc", hộp thoại "Xoá mốc ngày dd/MM/yyyy?" / "Giá trị hiện tại sẽ tính lại từ các mốc còn lại.", snackbar "Đã lưu mốc ngày …" / "Đã xoá mốc ngày …", "Nhập số tiền", "so với trước khi sửa".
2. Snackbar sau khi thêm mốc ghi **giá trị** cho cả hai cách định giá ("Đã lưu giá trị 90.000.000 ₫ ngày …"); bản mẫu ghi giá ("Đã lưu giá 85.000 ₫ ngày …").
3. Sheet hỏi "Bỏ thay đổi?" khi đóng lúc đã sửa số, như S6.
4. Mục "Cập nhật giá" trong menu S7 đặt sau "Sửa".

**Từ brief, chưa chặn spec này:**
- Q-002 (ngoại tệ): mốc vẫn ghi `currency = "VND"`.
- F-005 sẽ dùng V1, V2 (ghi mốc hôm nay, thay mốc cùng ngày) cho nhiều tài sản trong một lần lưu.
