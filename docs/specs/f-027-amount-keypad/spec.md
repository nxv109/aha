# Spec: F-027 — Bàn phím tính toán cho ô tiền

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-10 | Bản đầu, từ yêu cầu của chủ sản phẩm "custom bàn phím sao cho user có thể cộng - trừ - nhân - chia được" (không có ticket) và hai vòng hỏi đáp (Q1–Q13, chủ sản phẩm chấp nhận cả 13 khuyến nghị). Không có mockup. Là CR: đổi "bàn phím số" ở spec F-002 và F-005 thành bàn phím này |

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất của app (brief §3).

**Vì sao:** khi nhập tiền, người dùng hay phải cộng / trừ / nhân / chia ở app máy tính rồi chép số sang, ví dụ "số dư cũ + tiền vừa nạp" hay "tổng 3 khoản". Bàn phím số của hệ thống không có phím phép tính, và không loại bàn phím Android nào có đủ + − × ÷ (vòng 1, Q3). App tự vẽ một bàn phím có phép tính cho mọi ô tiền.

**User stories:**
- Là chủ sở hữu, khi cập nhật nhanh số dư tôi chạm ô có sẵn `5.000.000`, gõ `+ 200.000` và thấy ngay "= 5.200.000 ₫" dưới ô; bấm "Tiếp" thì ô thành `5.200.000` và chuyển sang ô sau.
- Là chủ sở hữu, khi ghi giao dịch tôi gõ `1.200.000 + 350.000 + 80.000` thay vì tự cộng.
- Là chủ sở hữu, tôi gõ `100.000 ÷ 3`, bấm "=" và ô thành `33.333`.

**Phạm vi:** mọi ô tiền (`NumericInput.AMOUNT`) ở:

| Tính năng | Ô |
|---|---|
| F-002 thêm / sửa tài sản | Giá trị hiện tại (`TOTAL_VALUE`), Giá hiện tại 1 {đơn vị}, Giá vốn |
| F-005 cập nhật nhanh | Số tiền, Giá 1 {đơn vị} |
| F-006 sheet cập nhật giá / sửa mốc | Số tiền, Giá 1 {đơn vị} |
| F-011 mục tiêu | Số tiền đích |
| F-013 ghi giao dịch | Số tiền, Đơn giá, Phí |

**Ngoài phạm vi:**

| Phần | Lý do |
|---|---|
| Ô số lượng (`NumericInput.QUANTITY`), ô % phân bổ (F-012) | Vòng 1 Q3 trước: giữ bàn phím hệ thống, quy tắc số lẻ / 3 chữ số giữ nguyên |
| Lưu biểu thức, xem lại biểu thức đã gõ | Chỉ lưu con số cuối; không đổi cơ sở dữ liệu |
| Dán (paste), đặt con trỏ vào giữa ô, bàn phím vật lý | Q13 |
| Số âm, số lẻ trong ô tiền | Ô tiền là số nguyên ≥ 0 (F-002 A1, F-005 U5, F-013) |
| Phím dấu phẩy | Ô tiền không nhận số lẻ |

## Dữ liệu

Không đổi. Mỗi ô vẫn lưu một số nguyên dạng `BigDecimal` như hiện nay (số tiền được lưu dạng chuỗi trong Room, không tràn số).

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| K1 | **Bàn phím thay hẳn bàn phím hệ thống** khi một ô tiền được chọn; bàn phím hệ thống không mở (Q3). Ô số lượng / % vẫn mở bàn phím hệ thống. |
| K2 | **Thứ tự tính:** nhân, chia trước; cộng, trừ sau; cùng mức thì từ trái sang phải. `100.000 + 50.000 × 2 = 200.000` (Q4). |
| K3 | **Làm tròn:** tính chính xác (`BigDecimal`, phép chia giữ đủ chữ số), chỉ làm tròn kết quả cuối half-up đến đồng. `100.000 ÷ 3 = 33.333`; `5 ÷ 2 = 3` (Q5). |
| K4 | **Quy tắc gõ** (Q12): không bắt đầu bằng dấu phép tính; gõ dấu khi ký tự cuối đã là dấu → dấu mới thay dấu cũ; số đang gõ là `0` mà gõ chữ số → thay `0`; `000` vào một số đang là `0` hoặc khi chưa có số nào thì không làm gì; mỗi số tối đa 15 chữ số, gõ thêm bị bỏ qua. |
| K5 | **Luôn gõ vào cuối ô** (Q13). Ô có sẵn số (khi sửa, số điền sẵn) thì phím gõ tiếp vào sau số đó, không xoá. ⌫ xoá một ký tự cuối (dấu phép tính tính là một ký tự); giữ lâu ⌫ xoá hết ô. |
| K6 | **Chốt** = thay biểu thức trong ô bằng kết quả của K2–K3 (Q10). Chốt khi: bấm "="; bấm "Xong" / "Tiếp"; ô mất chọn (chạm ô khác, chạm ra ngoài); bấm phím Back (K8); bấm nút lưu của màn (chốt trước, rồi kiểm tra như hiện nay). Ô chỉ có một số thì chốt không đổi gì. |
| K7 | **Lỗi phép tính** (Q6): biểu thức dở dang (kết thúc bằng dấu) khi chốt → bỏ dấu cuối rồi tính. Chia cho 0 → giữ nguyên biểu thức, lỗi dưới ô "Không chia được cho 0." Kết quả quá 15 chữ số → giữ nguyên biểu thức, lỗi "Số tiền quá lớn." Lỗi về giá trị (âm, bằng 0 ở ô không cho phép 0) dùng kiểm tra và câu chữ hiện có của từng ô. Ô còn lỗi K7 thì nút lưu báo lỗi đó, không lưu. |
| K8 | **Phím Back** (Q11): khi bàn phím đang mở, lần bấm thứ nhất chốt và đóng bàn phím (ô mất chọn); lần sau theo hành vi hiện có của màn / sheet. |
| K9 | **Không ảnh hưởng F-009 H6:** ô đang nhập và dòng xem trước luôn hiện số thật, kể cả khi đang ẩn số tiền. |

## Màn hình

Màu, chữ, khoảng cách, bo góc, kích thước lấy từ theme (`CLAUDE.md`). Không có mockup (Q2); bố cục dưới đây là bản chữ, cần xem trên máy thật.

**Ô tiền khi đang gõ** (Q7):
- Ô hiện biểu thức, mỗi số có dấu chấm nghìn, dấu phép tính có khoảng trắng hai bên: `1.200.000 + 350.000`. Dấu trừ là "−" (U+2212), nhân "×", chia "÷".
- Ngay dưới ô một dòng xem trước `= 1.550.000 ₫` (định dạng tiền của ô nhập, F-009 H6), chỉ hiện khi ô có ít nhất một dấu phép tính và tính được. Biểu thức dở dang thì xem trước bỏ dấu cuối. Chia cho 0 hoặc quá lớn thì không hiện dòng xem trước (lỗi chỉ hiện khi chốt, K7).
- Không có con trỏ để kéo, không có menu dán.

**Bàn phím** (Q8, Q9):
- Nằm ở đáy màn / sheet, đúng chỗ bàn phím hệ thống. Nội dung cuộn để ô đang chọn nằm trên bàn phím; nút cố định ở đáy (ví dụ "Lưu (n)" của F-005) được đẩy lên trên bàn phím, như hiện nay.
- 4 cột, 5 hàng:
  ```
   7    8    9    ÷
   4    5    6    ×
   1    2    3    −
   000  0    ⌫    +
   =         Xong / Tiếp
  ```
  "=" chiếm 2 cột trái, phím hành động chiếm 2 cột phải.
- Phím hành động: "Xong" ở mọi form (chốt, đóng bàn phím, ô mất chọn). Riêng F-005: "Tiếp" (chốt, chuyển sang ô kế tiếp theo thứ tự của F-005), ô cuối cùng "Xong" — giữ đúng [f-005 spec](../f-005-quick-update/spec.md) dòng phím "Tiếp".
- Mỗi phím cao ít nhất `AhaSize.touchTarget` (48dp).
- Trình đọc màn hình: phím chữ số đọc số; `000` "ba số không"; "+" "cộng"; "−" "trừ"; "×" "nhân"; "÷" "chia"; ⌫ "xoá"; "=" "bằng"; "Xong" / "Tiếp" như chữ trên phím.

## Tech Stack

Như spec F-001. Không thêm thư viện; phần tính biểu thức tự viết.

## Commands

```
Build debug:       ./gradlew assembleDebug
Install debug:     ./gradlew installDebug
Format fix:        ./gradlew spotlessApply
Cổng trước PR:     ./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug :app:minifyReleaseWithR8
```

## Project Structure

Hướng dự kiến; plan chốt chi tiết.

```
app/src/main/java/com/aha/wealth/
  domain/amount/                 → AmountExpression: quy tắc gõ (K4, K5), tính (K2, K3), lỗi (K7). Thuần Kotlin, không phụ thuộc Android
  core/designsystem/             → AmountKeypad (bàn phím, K1, Q9) và cách nó gắn vào đáy màn / sheet (Q8, K8)
  presentation/asset/form/       → AssetTextField: NumericInput.AMOUNT dùng AmountKeypad thay KeyboardType.Number;
                                   AmountVisualTransformation nhóm nghìn cho từng số trong biểu thức; dòng xem trước
  presentation/{asset,quickupdate,transaction,goal}/
                                 → ViewModel: bộ lọc ô tiền nhận biểu thức thay cho digits(); chốt khi lưu (K6)
  presentation/quickupdate/      → QuickUpdateFocus: "Tiếp" / "Xong" đi qua phím hành động của bàn phím
```

Mỗi file code dưới 200 dòng.

## Code Style

Như spec F-001. Quy tắc nằm ở `domain`, giao diện chỉ gọi.

```kotlin
sealed interface AmountResult {
    data class Value(val amount: BigDecimal) : AmountResult
    data object DivideByZero : AmountResult
    data object TooLarge : AmountResult
}

object AmountExpression {
    fun type(current: String, key: AmountKey): String = TODO("K4, K5")
    fun evaluate(expression: String): AmountResult = TODO("K2, K3, K7")
}
```

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4 | K2 thứ tự tính; K3 làm tròn (`100.000 ÷ 3`, `5 ÷ 2`, nhiều phép chia liên tiếp); K4 từng quy tắc gõ; K5 ⌫ và xoá hết; K7 dở dang, chia cho 0, quá 15 chữ số |
| Unit (presentation) | JUnit4 | `AmountVisualTransformation` nhóm nghìn từng số và giữ đúng vị trí; ViewModel mỗi tính năng: lưu khi ô còn biểu thức → lưu kết quả đã chốt; còn lỗi K7 → không lưu |
| UI | Compose UI Test trên Robolectric | Chạm ô tiền → bàn phím hiện, có đủ phím Q9; gõ → ô và dòng xem trước đúng Q7; "=" chốt và bàn phím còn mở; "Xong" chốt và đóng; Back chốt và đóng (K8); ô số lượng không hiện bàn phím này; F-005 "Tiếp" sang ô sau, ô cuối "Xong" |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain`: ≥ 90% dòng, ≥ 80% nhánh.

## Boundaries

- **Always:** như F-001 · tính tiền bằng `BigDecimal`, không dùng `Double` · mọi đường lưu đều chốt trước (K6) · giữ nguyên câu chữ lỗi hiện có của từng ô.
- **Ask first:** áp dụng bàn phím cho ô số lượng / % · thêm phím (ngoặc, %, dấu phẩy) · lưu biểu thức · thêm thư viện tính biểu thức.
- **Never:** như F-001 · để bàn phím hệ thống mở trên ô tiền · lưu một biểu thức chưa tính · đổi kiểu lưu số tiền.

## Success Criteria

- [ ] Chạm bất kỳ ô tiền nào ở F-002, F-005, F-006, F-011, F-013 → bàn phím F-027 hiện, bàn phím hệ thống không mở. Ô số lượng và ô % vẫn mở bàn phím hệ thống.
- [ ] Gõ `1200000 + 350000` → ô hiện `1.200.000 + 350.000`, dưới ô `= 1.550.000 ₫`.
- [ ] `100000 + 50000 × 2` "=" → `200.000`; `100000 ÷ 3` "=" → `33.333`.
- [ ] Ô có sẵn `5.000.000`, gõ `+ 200000`, bấm nút lưu của màn → giá trị lưu là 5.200.000.
- [ ] `100000 ÷ 0` rồi "Xong" → ô giữ biểu thức, lỗi "Không chia được cho 0.", nút lưu không lưu.
- [ ] Back khi bàn phím mở → chốt và đóng bàn phím; Back lần nữa → như hiện nay.
- [ ] F-005: "Tiếp" chốt và sang ô kế tiếp, ô cuối "Xong" đóng bàn phím; "Lưu (n)" nằm trên bàn phím.
- [ ] Đang bật "Ẩn số tiền" (F-009) → ô và dòng xem trước vẫn hiện số thật.
- [ ] Trình đọc màn hình đọc đúng tên các phím.
- [ ] Cổng (spotless, test, Kover, lint, build, R8) xanh; độ phủ `domain` ≥ 90% dòng, ≥ 80% nhánh.
- [ ] Đã xem trên máy thật Z2461 (Android 15, ~423dp ngang) ở chế độ sáng và tối, ở cả màn đầy đủ và sheet: bàn phím không che ô đang nhập, không che nút lưu.

## Open Questions

**Đã chốt trong vòng hỏi đáp (2026-12-10):**
1. Là tính năng mới (CR), không phải bug; mã F-027, thêm vào brief (Q1, Q2 vòng phân tích).
2. Chỉ ô tiền, áp dụng cho cả 5 tính năng qua ô dùng chung `AssetTextField` (Q3, Q4 vòng phân tích).
3. Bàn phím tự vẽ thay hẳn bàn phím hệ thống (Q3); thứ tự tính chuẩn (Q4); làm tròn một lần ở cuối (Q5); lỗi phép tính và lỗi giá trị (Q6); hiện biểu thức và dòng xem trước (Q7).
4. Vị trí (Q8), bố cục phím (Q9), lúc chốt (Q10), phím Back (Q11), quy tắc gõ (Q12), con trỏ / dán / số có sẵn (Q13).

**Tự điền, cần chủ sản phẩm duyệt cùng spec:**
1. Câu chữ lỗi mới: "Không chia được cho 0.", "Số tiền quá lớn."
2. Dòng xem trước không hiện khi đang chia cho 0 hoặc quá lớn; lỗi chỉ hiện khi chốt.
3. `000` không làm gì khi chưa có số hoặc số đang là `0`.
4. Tên đọc cho trình đọc màn hình của các phím.

**Thiết kế:** chưa có mockup (Q2). Bố cục ở mục Màn hình là bản chữ; cần xem trên máy thật, chưa cập nhật bản mẫu `docs/design/prototype/`.

**CR so với spec đã duyệt:** F-002 ("Ô số tiền … bàn phím số") và F-005 ("… bàn phím số …") đổi sang bàn phím F-027; F-005 phím "Tiếp" / "Xong" giữ hành vi, chuyển sang phím của bàn phím F-027.
