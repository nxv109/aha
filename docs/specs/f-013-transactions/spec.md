# Spec: F-013 — Ghi giao dịch (kèm F-022 hỏi nạp/rút khi biến động lớn)

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-06 | Bản đầu, từ brief `docs/requirements/aha-wealth/brief.md` (rev 1, F-013, F-022, luồng §4.4, D-1, glossary "Giao dịch", "Nạp / rút", "Giá vốn"), PRD (FR-04, §5.6, NFR-03), bản mẫu `RecordTransaction.dc.html` (+ bước 2–4), `History.dc.html`, `AssetDetail.dc.html`, `Main.dc.html`, và vòng hỏi đáp đợt D (X1–X10, chủ sản phẩm chấp nhận cả 10 khuyến nghị; vòng 1 Q8c xác nhận giá vốn bình quân, Q8d giữ F-022). Chủ sản phẩm đã duyệt 2026-12-06, kèm các điểm tự điền |
| 2 | 2026-12-10 | T7 thêm nhánh ghi bù: giao dịch có ngày trước mốc hiện tại vẫn được hỏi "đã nằm trong số hiện tại chưa?"; "Chưa, cộng thêm" thay mốc hiện tại (cùng ngày, cùng giá, V2). Áp cho cả `BUY` / `SELL` và `DEPOSIT` / `WITHDRAW`. Chủ sản phẩm duyệt 2026-12-10 |
| 3 | 2026-12-11 | CR (không có ticket, chủ sản phẩm duyệt 2026-12-11): luồng thêm tài sản và ghi giao dịch đi đủ các bước như bản mẫu. Ghi mới đi 4 bước: "Chọn tài sản" (toàn màn) → "Chi tiết giao dịch" → "Xem trước tác động" → "Đã ghi giao dịch"; bỏ X8. D-1 giữ nguyên: bước xem trước không hiện số lượng, số dư hay tổng tài sản mới. T7 thành công tắc ở bước xem trước, mặc định tắt; bỏ hộp thoại T7 và snackbar "Đã ghi …". Sửa giao dịch vẫn một màn |

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất của app (brief §3).

**Vì sao:** theo D-1, số chép về (mốc định giá) là gốc của giá trị hiện tại. Giao dịch là **nhật ký tuỳ chọn**, phục vụ ba việc mà mốc định giá không làm được:
1. Ghi tiền vào / ra phần đầu tư, cho báo cáo dòng tiền (F-014) và cho Phase 2 tính hiệu suất.
2. Giữ giá vốn đúng khi mua thêm hay bán bớt.
3. Có lịch sử mua, bán, lãi, cổ tức, phí để tra lại.

Mua / bán gợi ý cập nhật số lượng bằng một chạm, nên ghi giao dịch không bắt nhập hai lần.

**User stories:**
- Là chủ sở hữu, tôi ghi "Mua 100 FPT giá 90.000, phí 13.500"; app hỏi "Cập nhật số lượng thành 1.100 cổ phiếu?", tôi chạm "Cập nhật" và giá vốn cộng thêm 9.013.500 ₫.
- Là chủ sở hữu, tôi chuyển 50 triệu từ tài khoản ngân hàng sang quỹ mở và ghi "Chuyển nội bộ"; báo cáo tính đó là nạp vào đầu tư.
- Là chủ sở hữu, tôi ghi cổ tức, lãi, phí lưu ký để tra lại sau.
- Là chủ sở hữu, tôi huỷ một giao dịch ghi nhầm; nó vẫn hiện trong lịch sử với nhãn "Đã huỷ".
- Là chủ sở hữu, cập nhật nhanh thấy quỹ B tăng 40%, app hỏi có phải tôi nạp tiền không, tôi chạm "Ghi nạp" là xong.

**Ngoài phạm vi spec này:**

| Phần | Để ở / lý do |
|---|---|
| Tab "Báo cáo" (dòng tiền, giá vốn và giá trị) | F-014 |
| Loại "Điều chỉnh" (bản mẫu) | Bỏ (X1): lệch số thì thêm mốc định giá (F-006) |
| Giao dịch tự đổi số lượng / số dư (bản mẫu) | Trái D-1 |
| Số lượng, số dư sau giao dịch và "Tổng tài sản mới" ở bước "Xem trước tác động" và màn "Đã ghi giao dịch" (bản mẫu) | Trái D-1: giao dịch không đổi giá trị hiện tại |
| Xuất giao dịch ra CSV | F-020 (spec F-016) |
| FIFO, lãi/lỗ đã thực hiện | Phase 2 |

## Dữ liệu

Database lên version kế tiếp lúc làm, có migration, file schema và test migration (gộp với các thay đổi cùng đợt nếu có). Bảng mới tự nằm trong file backup (F-017).

### Cột mới ở `asset_category`

| Cột | Kiểu | Quy tắc |
|---|---|---|
| `counts_as_investment` | INTEGER (Boolean) NOT NULL | `cash` là `false`; tám nhóm mặc định khác là `true`; nhóm tự tạo mặc định `true`, sửa được ở S9 của F-004 (công tắc "Tính vào phần đầu tư"). Migration ghi theo quy tắc này cho nhóm đã có |

### Bảng `asset_transaction`

| Cột | Kiểu | Quy tắc |
|---|---|---|
| `id` | TEXT PK | UUID |
| `asset_id` | TEXT | FK → `asset.id`, `ON DELETE RESTRICT` |
| `counter_asset_id` | TEXT? | Tài sản đích của `TRANSFER`, FK → `asset.id`, `ON DELETE RESTRICT`; `null` với loại khác |
| `type` | TEXT | `BUY` · `SELL` · `DEPOSIT` · `WITHDRAW` · `TRANSFER` · `INTEREST` · `DIVIDEND` · `FEE` · `OTHER` |
| `transaction_date` | cùng kiểu với `valuation.valuation_date` | Không sau hôm nay |
| `quantity`, `unit_price`, `fee` | TEXT? | Chỉ `BUY` / `SELL`; `fee` mặc định 0 |
| `amount` | TEXT | `BUY`: q × p + phí · `SELL`: q × p − phí (≥ 0) · loại khác: số tiền nhập |
| `external_money` | INTEGER (Boolean) | `BUY`: "Tiền mới từ ngoài vào" · `SELL`: "Rút tiền ra ngoài" · loại khác `false` |
| `cost_delta` | TEXT? | Phần giá vốn giao dịch này đã cộng / trừ vào tài sản (T6); `null` khi tài sản chưa có giá vốn lúc ghi |
| `currency` | TEXT | `"VND"` |
| `note` | TEXT? | ≤ 500 ký tự |
| `status` | TEXT | `ACTIVE` · `CANCELED` |
| `canceled_at` | INTEGER? | Epoch ms |
| `created_at`, `updated_at` | INTEGER | Epoch ms |

Index `(asset_id, transaction_date)`, `(counter_asset_id)`, `(transaction_date)`. A7 của F-002 ("chưa có giao dịch") được kiểm bằng bảng này, cả ở vai trò nguồn lẫn đích; FK `RESTRICT` là lớp chặn cuối.

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| T1 | **D-1:** lưu, sửa, huỷ giao dịch không bao giờ tự tạo, sửa hay xoá mốc định giá, và không đổi giá trị hiện tại hay tổng tài sản. Mốc chỉ được tạo khi chủ sở hữu chạm "Cập nhật" ở T7. |
| T2 | **Loại theo tài sản:** `BUY`, `SELL` chỉ cho tài sản `QUANTITY_PRICE`. `DEPOSIT`, `WITHDRAW` chỉ cho tài sản `TOTAL_VALUE` thuộc nhóm `counts_as_investment`. `TRANSFER` chỉ từ một tài sản `TOTAL_VALUE` sang một tài sản `TOTAL_VALUE` **khác**. `INTEREST`, `DIVIDEND`, `FEE`, `OTHER` cho mọi tài sản. |
| T3 | **Ghi mới** chỉ cho tài sản `TRACKED` (cả đích của `TRANSFER`). Giao dịch của tài sản đã ngừng theo dõi vẫn sửa và huỷ được. |
| T4 | **Kiểm khi lưu:** ngày không sau hôm nay. `BUY` / `SELL`: số lượng > 0, tối đa 6 chữ số thập phân; giá là số nguyên > 0; phí là số nguyên ≥ 0; `SELL` có q × p − phí ≥ 0. Loại khác: số tiền là số nguyên > 0. `TRANSFER`: có tài sản đích. Ghi chú ≤ 500 ký tự. `SELL` có số lượng lớn hơn số lượng của mốc hiện tại → **cảnh báo, không chặn** (D-1: số lượng thật nằm ở mốc). |
| T5 | **Phân loại dòng tiền** (dùng ở lịch sử và F-014), tính lúc đọc: `DEPOSIT` → nạp · `WITHDRAW` → rút · `BUY` có `external_money` → nạp `amount` · `SELL` có `external_money` → rút `amount` · `TRANSFER`: nguồn không đầu tư → đích đầu tư là **nạp**, nguồn đầu tư → đích không đầu tư là **rút**, còn lại không tính · mọi loại khác và mọi giao dịch `CANCELED` → không tính. "Đầu tư" theo `counts_as_investment` **hiện tại** của nhóm. |
| T6 | **Giá vốn** (chỉ khi `asset.costBasis` khác `null` lúc lưu; ngược lại `cost_delta = null` và không đổi gì): `BUY` +`amount` · `SELL` −(giá vốn × q ÷ số lượng của mốc hiện tại), số lượng mốc bằng 0 thì 0 · `DEPOSIT` +`amount` · `WITHDRAW` −(`amount` × giá vốn ÷ giá trị hiện tại), giá trị hiện tại bằng 0 thì −`amount` · loại khác 0. Mọi phần trừ chặn để giá vốn không âm; làm tròn half-up đến đồng. Ghi `cost_delta` và cập nhật `asset.costBasis` trong **một transaction**. `TRANSFER` không đổi giá vốn của bên nào. |
| T7 | **Gợi ý một chạm** cho giao dịch **mới** (không áp cho sửa), hiện thành công tắc ở TX-S2 (rev 3). Khi ngày giao dịch ≥ ngày của mốc hiện tại: `BUY` / `SELL` → "Cập nhật số lượng thành {X}?", X = số lượng mốc hiện tại ± q, chỉ khi X > 0; "Cập nhật" thêm mốc (`AddValuationUseCase` của F-006, V1, V2): ngày = ngày giao dịch, số lượng X, giá = giá giao dịch, nguồn `MANUAL`. `DEPOSIT` / `WITHDRAW` → "Cập nhật giá trị thành {Y}?", Y = giá trị hiện tại ± số tiền, chỉ khi Y ≥ 0; "Cập nhật" thêm mốc giá trị Y cùng ngày. Loại khác không hỏi. **Ghi bù** (ngày giao dịch **trước** ngày của mốc hiện tại): app không biết mốc đã gồm giao dịch này chưa nên hỏi "đã nằm trong số hiện tại chưa?". X, Y tính như trên, cùng điều kiện X > 0, Y ≥ 0; "Chưa, cộng thêm" thêm mốc với **ngày của mốc hiện tại** và (`BUY` / `SELL`) **giá của mốc hiện tại**, nên thay chính mốc đó (V2), nguồn `MANUAL`; "Đã có" không làm gì. |
| T8 | **Sửa** được mọi trường trừ tài sản nguồn. Sửa thì trả lại `cost_delta` cũ rồi tính lại theo T6 trên giá vốn đã trả lại, ghi `cost_delta` mới; tất cả trong một transaction. Không đụng mốc định giá (T1). Giao dịch `CANCELED` không sửa được. |
| T9 | **Huỷ:** hỏi xác nhận; `status = CANCELED`, `canceled_at = now`, trả lại `cost_delta` (giá vốn chặn ở 0). Giao dịch vẫn hiện trong lịch sử với nhãn "Đã huỷ" và không tính vào T5, F-014. Không có "bỏ huỷ" và không xoá hẳn. |
| T10 | **F-022 — Hỏi nạp/rút:** ở S9 (kết quả cập nhật nhanh, F-005), với mỗi dòng **đã sửa** của tài sản `TOTAL_VALUE` thuộc nhóm `counts_as_investment` mà \|thay đổi\| > 20% (U11): hỏi một lần. Tăng → "Ghi nạp {Δ}"; giảm → "Ghi rút {\|Δ\|}"; và "Không phải". Chạm "Ghi …" tạo `DEPOSIT` / `WITHDRAW` với số tiền \|Δ\|, ngày = ngày của lượt cập nhật, ghi chú "Từ cập nhật nhanh", giá vốn theo T6, **không** hỏi T7 (mốc đã có từ lượt cập nhật). Có "Hoàn tác" ngay tại dòng (huỷ theo T9, không hỏi lại). |
| T11 | Không log số tiền, số lượng, giá, ghi chú. Mọi lọc và tổng hợp trong `domain`, ngoài luồng giao diện, là `Flow`. |

## Màn hình

Câu chữ lấy từ bản mẫu khi có, đổi theo các quyết định ở Open Questions; "Tài khoản" của bản mẫu đổi thành "Nền tảng". Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Thẻ truyền `AhaRadius.card`, ô nhập truyền `AhaRadius.input`. Mọi số tiền qua `MoneyText` / `rememberMoneyFormatter()` (F-009); ô nhập hiện số thật (H6).

**Tên loại hiển thị:** Mua · Bán · Nạp tiền · Rút tiền · Chuyển nội bộ · Nhận lãi · Nhận cổ tức · Phí · Khác.

**Luồng ghi mới** (bản mẫu `RecordTransaction.dc.html`, rev 3): TX-S0 (bước 1) → TX-S1 (bước 2) → TX-S2 (bước 3) → TX-S3. Mở từ S0: bắt đầu ở bước 1. Mở từ S7: bắt đầu ở bước 2, tài sản chọn sẵn và khoá.
- Thanh trên của bước 1–3: dòng nhỏ "Ghi giao dịch · Bước {n}/3" (`onSurfaceVariant`) trên tiêu đề bước ("Chọn tài sản", "Chi tiết giao dịch", "Xem trước tác động"); bước đầu tiên của luồng có nút đóng, các bước sau có nút quay lại. Dưới là thanh tiến độ 3 đoạn như luồng thêm tài sản (F-002).
- Nút của mỗi bước nằm ở thanh dưới cố định, không cuộn theo nội dung. Quay lại giữa các bước giữ dữ liệu.

**TX-S0 — Chọn tài sản** (bước 1/3, toàn màn). Bản mẫu: bước 1.
- Ô tìm bo tròn hẳn, có biểu tượng kính lúp, gợi ý "Tìm theo tên hoặc nền tảng" (không phân biệt dấu, như F-015).
- Danh sách tài sản `TRACKED` trong một thẻ, các dòng cách nhau bằng đường kẻ `outlineVariant`: chấm màu nhóm, tên, nền tảng; bên phải giá trị và dòng phụ "{số lượng} {đơn vị}" (`QUANTITY_PRICE`) hoặc "Số dư" (`TOTAL_VALUE`). Trống: "Không tìm thấy tài sản phù hợp."
- Thanh dưới: "Chọn tài sản có giao dịch" (`onSurfaceVariant`). Chạm dòng → TX-S1.

**TX-S1 — Chi tiết giao dịch (bước 2/3) / Sửa giao dịch** (route `transaction/new?assetId={id}` và `transaction/{id}/edit`, màn toàn trang). Bản mẫu: bước 2 của `RecordTransaction.dc.html`.
- Sửa: thanh trên chỉ có nút đóng và tiêu đề "Sửa giao dịch", không có dòng bước, thanh tiến độ và TX-S0, TX-S2, TX-S3.
- **Tài sản:** thẻ (`surface`, `AhaRadius.card`) có chấm màu nhóm, tên, dòng phụ "{số đang có} · {giá trị}". Đến từ TX-S0 thì thẻ có nút chữ "Đổi" (`accentText`) → về TX-S0. Mở từ S7 hoặc khi sửa thì khoá, không có "Đổi".
- **Loại giao dịch:** các chip theo T2, chọn một. Chưa chọn tài sản thì chưa có chip.
- **Ngày giao dịch:** mặc định hôm nay, `DatePickerDialog` không cho chọn ngày sau hôm nay.
- **Trường theo loại:**
  - Mua / Bán: "Số lượng ({đơn vị})" · "Giá 1 {đơn vị}" (quỹ mở: "NAV / CCQ") · "Phí và thuế" (mặc định 0). Dòng tính chỉ đọc: "{q} × {p} + phí {f} = {tổng}" (Bán: "− phí"). Công tắc Mua "Tiền mới từ ngoài vào", dòng phụ "Bật nếu bạn chuyển tiền từ ngoài phần đầu tư để mua. Tính là nạp trong báo cáo dòng tiền." · Bán "Rút tiền ra ngoài", dòng phụ "Bật nếu tiền bán được rút khỏi phần đầu tư. Tính là rút trong báo cáo dòng tiền."
  - Nạp tiền / Rút tiền / Nhận lãi / Nhận cổ tức / Khác: "Số tiền". Phí: "Số tiền phí".
  - Chuyển nội bộ: "Chuyển đến" (sheet chọn tài sản `TOTAL_VALUE` đang theo dõi, trừ tài sản nguồn) · "Số tiền". Dòng phân loại theo T5: "Chuyển nội bộ, không tính là nạp/rút." · "Tính là nạp vào phần đầu tư." · "Tính là rút khỏi phần đầu tư."
- **Dòng giá vốn** (loại có T6 khác 0): tài sản có giá vốn → "Giá vốn: {cũ} → {mới}"; chưa có → "Tài sản chưa có giá vốn nên giao dịch này không đổi giá vốn."
- Bán vượt số đang có (T4) → dòng màu `warning` dưới ô số lượng: "Số lượng bán lớn hơn số đang có ({q} {đơn vị})."
- **"Ghi chú (tuỳ chọn)"**, gợi ý "Ví dụ: mua thêm theo kế hoạch tháng 12".
- Chân trang (`onSurfaceVariant`): "Giao dịch là nhật ký, không tự đổi giá trị hiện tại của tài sản."
- **Lỗi** (kiểm khi bấm, sau lần đầu cập nhật khi sửa): "Chọn một tài sản." · "Chọn loại giao dịch." · "Nhập số lượng lớn hơn 0." · "Số lượng tối đa 6 chữ số thập phân" · "Nhập giá lớn hơn 0." · "Phí phải là số nguyên từ 0 trở lên." · "Phí lớn hơn tiền bán." · "Nhập số tiền lớn hơn 0." · "Chọn tài sản nhận." · "Ngày giao dịch không được sau hôm nay" · "Ghi chú tối đa 500 ký tự."
- Ghi mới: nút "Xem trước tác động" kiểm tra lỗi như trên rồi sang TX-S2. Sửa: nút "Lưu giao dịch", lưu xong đóng màn, snackbar "Đã lưu giao dịch" (không có T7).
- Đóng khi đã nhập → "Bỏ thay đổi?" (Bỏ / Tiếp tục sửa).

**TX-S2 — Xem trước tác động** (bước 3/3). Bản mẫu: bước 3, bỏ phần trái D-1.
- Đầu màn: ngày giao dịch (dd/MM/yyyy) và dòng "{loại} · {tài sản}" (chuyển nội bộ: "Chuyển nội bộ · {nguồn} → {đích}").
- Thẻ giao dịch (`surface`, `AhaRadius.card`): Mua / Bán "{q} {đơn vị} × {giá}", "Phí và thuế", "Tổng" (như dòng tính ở TX-S1); loại khác "Số tiền"; "Ghi chú" nếu có.
- Ô viền `outline` có biểu tượng thông tin: phân loại theo T5 "Tính là nạp vào phần đầu tư." / "Tính là rút khỏi phần đầu tư." / "Chuyển nội bộ, không tính là nạp/rút." / "Không tính là nạp/rút."; dưới là dòng giá vốn như TX-S1 (khi T6 khác 0).
- **Công tắc T7** (chỉ khi T7 có gợi ý), mặc định **tắt**:
  - "Cập nhật số lượng thành {X} {đơn vị}" / dòng phụ "Aha sẽ thêm mốc định giá ngày dd/MM/yyyy: {X} × {giá} = {giá trị}."
  - "Cập nhật giá trị thành {Y}" / "Aha sẽ thêm mốc định giá ngày dd/MM/yyyy."
  - Ghi bù `BUY` / `SELL`: "Cộng vào số lượng hiện tại" / "Mốc ngày dd/MM/yyyy đang ghi {số lượng mốc} {đơn vị}, mới hơn ngày giao dịch. Bật nếu mốc đó chưa gồm giao dịch này: Aha sẽ sửa mốc thành {X} × {giá mốc} = {giá trị}."
  - Ghi bù `DEPOSIT` / `WITHDRAW`: "Cộng vào giá trị hiện tại" / "Mốc ngày dd/MM/yyyy đang ghi {giá trị mốc}, mới hơn ngày giao dịch. Bật nếu mốc đó chưa gồm giao dịch này: Aha sẽ sửa mốc thành {Y}."
- Chân trang (`onSurfaceVariant`): "Giao dịch là nhật ký, không tự đổi giá trị hiện tại của tài sản."
- Nút "Ghi giao dịch": lưu giao dịch, giá vốn và (khi công tắc bật) mốc định giá của T7 trong **một transaction** → TX-S3; TX-S0 → TX-S2 rời khỏi back stack.

**TX-S3 — Đã ghi giao dịch.** Bản mẫu: bước 4, bỏ "Tổng tài sản mới" (D-1).
- Không có thanh trên và thanh tiến độ. Giữa màn: dấu tích trong vòng tròn `primaryContainer`, tiêu đề "Đã ghi giao dịch", dòng "{loại} · {tài sản}".
- Thẻ: khi công tắc T7 bật, dòng "Đã lưu giá trị {giá trị} ngày dd/MM/yyyy"; luôn có dòng "Có thể sửa hoặc huỷ giao dịch này trong Lịch sử." (`onSurfaceVariant`).
- Thanh dưới: nút `primary` "Về Tổng quan" (mở từ S0) hoặc "Về chi tiết tài sản" (mở từ S7); nút viền "Ghi giao dịch khác" → TX-S0 (mở từ S0) hoặc TX-S1 với cùng tài sản (mở từ S7). Quay lại (nút hệ thống) → màn đã mở luồng.

**H-S1 — Lịch sử, phần "Giao dịch"** (tab Lịch sử, thay "Sắp có"). Bản mẫu: `History.dc.html`.
- Thanh trên: "Lịch sử". Nút chuyển "Giao dịch" | "Báo cáo" chỉ có khi F-014 đã có.
- Ô tìm "Tìm giao dịch", gợi ý "Tài sản, ghi chú" (không phân biệt hoa thường và dấu, lọc khi gõ, trễ 300 ms). Nút "Lọc" / "Lọc · {N}" → sheet "Lọc giao dịch": "Loại giao dịch" (Tất cả + 9 loại) · "Nền tảng" (Tất cả + nền tảng có giao dịch); nút "Đặt lại" / "Xem {N} giao dịch".
- Mở từ S7 ("Xem tất cả") thì có chip "Tài sản: {tên}" với nút bỏ.
- Chip kỳ: "Tháng này" (từ ngày 1 tháng này) · "3 tháng" (mặc định, từ ngày 1 của tháng cách đây hai tháng) · "Năm nay" (từ 01/01) · "Tất cả".
- Danh sách nhóm theo tháng, mới nhất trước; trong tháng theo ngày rồi `created_at` mới nhất trước. Đầu nhóm: "Tháng MM/yyyy", bên phải "Nạp +{x} · Rút −{y}" theo T5 (bỏ vế bằng 0, cả hai bằng 0 thì không có).
- Dòng: biểu tượng loại; "{loại} · {tài sản}" (chuyển nội bộ: "Chuyển nội bộ · {nguồn} → {đích}"); dòng phụ "dd/MM · {ghi chú}"; bên phải số tiền, có "+" khi T5 là nạp, "−" khi là rút, không dấu khi không tính; nhãn "Đã huỷ" và số tiền gạch ngang khi `CANCELED`.
- Trống hẳn: "Chưa có giao dịch nào" / "Giao dịch là tuỳ chọn. Ghi từ chi tiết tài sản hoặc nút + ở Tổng quan." Trống vì lọc: "Không có giao dịch phù hợp" / nút "Xoá tìm kiếm và bộ lọc" (bỏ tìm, lọc, chip tài sản; kỳ về "3 tháng").
- Chạm dòng → **sheet chi tiết**: Ngày, Tài sản, Nền tảng, Loại, (Số lượng, Giá, Phí khi mua / bán), Số tiền, Phân loại ("Nạp vào phần đầu tư" / "Rút khỏi phần đầu tư" / "Không tính là nạp/rút"), Giá vốn ("+{x}" / "−{x}" / "Không đổi"), Ghi chú. Nút "Sửa" (→ TX-S1) và "Huỷ giao dịch" (màu `error`).
  - Huỷ: hộp thoại "Huỷ giao dịch này?" / "Báo cáo dòng tiền và giá vốn sẽ tính lại. Giá trị hiện tại của tài sản không đổi. Giao dịch vẫn hiện trong lịch sử với nhãn "Đã huỷ"." · "Giữ lại" / "Huỷ giao dịch" → snackbar "Đã huỷ giao dịch".
  - Giao dịch đã huỷ: dải "Giao dịch đã huỷ, không còn tính vào báo cáo và giá vốn.", không có nút.

**S7 — Chi tiết tài sản (thêm vào màn của F-002 / F-006).** Bản mẫu: `AssetDetail.dc.html`.
- Hàng nút dưới dòng định giá (chỉ `TRACKED`): "Cập nhật giá" / "Cập nhật giá trị" (F-006) và "Ghi giao dịch" (viền), chia đôi hàng. Menu "Thêm lựa chọn" thêm "Ghi giao dịch".
- Thẻ "Giao dịch": 5 giao dịch mới nhất của tài sản (kể cả ở vai trò đích), dòng như H-S1; nút "Xem tất cả" → H-S1 với chip tài sản. Chưa có → "Chưa có giao dịch nào." (thẻ vẫn hiện để biết chỗ).
- Hộp thoại ngừng theo dõi (A5) của tài sản `QUANTITY_PRICE` có số lượng > 0 thêm dòng: "Nếu đã bán, hãy ghi giao dịch Bán trước để giá vốn và dòng tiền được tính đúng."
- "Xoá" tài sản (A7) không hiện khi tài sản có giao dịch.

**S0 — Nút nổi (F-007).** Bản mẫu: sheet "+" trong `Main.dc.html`.
- Nút nổi mở sheet "Thêm mới": "Thêm tài sản" / "Sổ tiết kiệm, vàng, cổ phiếu…" (→ S5) và "Ghi giao dịch" / "Mua, bán, nạp, rút cho tài sản đã có" (→ TX-S1, chưa chọn tài sản). Nhãn nút nổi đổi thành "Thêm mới".

**S9 — Kết quả cập nhật nhanh (thêm vào F-005), F-022.**
- Khi có dòng theo T10: thẻ "Giá trị thay đổi lớn", dòng giải thích "Có phải bạn nạp hoặc rút tiền? Ghi lại để báo cáo dòng tiền đúng."
- Mỗi tài sản: tên; "{trước} → {sau} ({±x,x}%)"; nút "Ghi nạp {Δ}" hoặc "Ghi rút {|Δ|}" và nút chữ "Không phải".
- Sau khi chạm: dòng thành "Đã ghi nạp {Δ}" / "Đã ghi rút {Δ}" kèm "Hoàn tác", hoặc biến mất nếu "Không phải".

**S9 của F-004 (Thêm / sửa nhóm):** thêm công tắc "Tính vào phần đầu tư", dòng phụ "Tắt cho tiền mặt, tài khoản thanh toán, ví. Dùng để phân loại nạp / rút.", mặc định bật.

**Điều hướng:** tab Lịch sử (`history`) hiện H-S1. `transaction/new?assetId=`, `transaction/{id}/edit` là màn toàn trang, ẩn thanh điều hướng dưới. "Xem tất cả" ở S7 chuyển sang tab Lịch sử kèm bộ lọc tài sản (cùng cách F-007 mở mục "Tài sản").

## Tech Stack

Như spec F-001. Không thêm thư viện.

## Commands

```
Build debug:       ./gradlew assembleDebug
Install debug:     ./gradlew installDebug
Format fix:        ./gradlew spotlessApply
Cổng trước commit: ./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug
```

## Project Structure

```
app/src/main/java/com/aha/wealth/
  domain/transaction/            → Transaction, TransactionType, TransactionInput, TransactionRules (T2, T4),
                                   CashFlowClassifier (T5), CostBasisEffect (T6), FollowUpValuation (T7),
                                   RecordTransactionUseCase, UpdateTransactionUseCase, CancelTransactionUseCase,
                                   ObserveTransactionsUseCase (H-S1: tìm, lọc, kỳ, nhóm theo tháng), TransactionRepository
  domain/quickupdate/            → BigSwingPrompt (T10), RecordSwingAsCashFlowUseCase
  domain/asset/                  → AssetCategory thêm countsAsInvestment; DeleteAssetUseCase kiểm có giao dịch (A7)
  data/transaction/              → TransactionEntity, TransactionDao, RoomTransactionRepository, TransactionDataModule
  core/database/                 → AhaDatabase thêm entity và cột, migration, schema
  core/common/                   → TextSearch.fold (bỏ dấu, chữ thường) dùng chung với F-015
  presentation/transaction/      → ChooseAssetStep (TX-S0), RecordTransactionScreen (TX-S1), PreviewStep + FollowUpSwitch (TX-S2), RecordedStep (TX-S3), AssetPickerSheet, TransactionTypeChips, ViewModel
  presentation/history/          → HistoryScreen (H-S1), TransactionRow, TransactionFilterSheet, TransactionDetailSheet, ViewModel
  presentation/asset/detail/     → nút "Ghi giao dịch", thẻ "Giao dịch"
  presentation/dashboard/        → sheet "Thêm mới" của nút nổi
  presentation/quickupdate/      → thẻ "Giá trị thay đổi lớn" ở S9
  presentation/category/         → công tắc "Tính vào phần đầu tư" ở S9 của F-004
```

Mỗi file code dưới 200 dòng.

## Code Style

Như spec F-001, F-002, F-006: quy tắc trong `domain`, lỗi là kiểu `sealed`, tiền là `BigDecimal`, parse số qua `DecimalInput.parse`.

```kotlin
object CostBasisEffect {
    /** T6: how much this transaction moves the asset's cost basis; null when the asset has none. */
    fun delta(tx: TransactionDraft, asset: AssetSnapshot): BigDecimal? {
        val cost = asset.costBasis ?: return null
        val raw = when (tx.type) {
            BUY, DEPOSIT -> tx.amount
            SELL -> if (asset.quantity.signum() == 0) ZERO else -(cost * tx.quantity!! / asset.quantity)
            WITHDRAW -> if (asset.value.signum() == 0) -tx.amount else -(tx.amount * cost / asset.value)
            else -> ZERO
        }
        return raw.max(-cost).setScale(0, RoundingMode.HALF_UP)
    }
}
```

(Phép chia dùng `divide(…, MathContext.DECIMAL128)` trong code thật.)

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, coroutines-test, repository giả, đồng hồ giả | T2 bảng loại × cách định giá × đầu tư; T3 tài sản đã ngừng không ghi mới, sửa được; T4 ở biên (6/7 chữ số thập phân, giá 0, phí > tiền bán, ngày mai), bán vượt chỉ cảnh báo; T5 mọi nhánh, gồm chuyển tiền mặt ↔ đầu tư và giao dịch đã huỷ; T6 mua / bán bình quân / nạp / rút tỉ lệ, chưa có giá vốn, chặn không âm, làm tròn; T7 ngày ≥ mốc và ghi bù (ngày, giá của mốc), X > 0, Y ≥ 0; T8 sửa trả lại và tính lại `cost_delta`; T9 huỷ trả lại giá vốn; T10 chỉ `TOTAL_VALUE` đầu tư, đã sửa, > 20% (20% không hỏi) |
| DAO / Migration | Room trên Robolectric, `MigrationTestHelper` | Ghi giao dịch và đổi giá vốn trong một transaction; FK `RESTRICT` chặn xoá tài sản có giao dịch (cả vai trò đích); migration thêm bảng và cột `counts_as_investment` đúng giá trị; truy vấn lịch sử theo kỳ dùng index |
| ViewModel | coroutines-test, Turbine | TX-S1 chip theo tài sản, dòng tính, dòng giá vốn, cảnh báo bán vượt, lỗi sau lần bấm đầu, các bước TX-S0 → TX-S2 và công tắc T7; H-S1 nhóm tháng, tổng nạp / rút, lọc, kỳ, tìm không dấu |
| UI | Compose UI Test trên Robolectric | TX-S1 từng loại; H-S1 trống / lọc trống / có dữ liệu, nhãn "Đã huỷ"; sheet chi tiết và hộp thoại huỷ; S7 hàng nút và thẻ Giao dịch; sheet "Thêm mới" ở S0; thẻ "Giá trị thay đổi lớn" ở S9 |
| Luồng (Hilt) | `@HiltAndroidTest` + `createAndroidComposeRule<MainActivity>` | Theo Success Criteria: mua FPT → cập nhật số lượng → giá vốn và giá trị đúng; huỷ → giá vốn về như cũ, giá trị không đổi; cập nhật nhanh quỹ +40% → "Ghi nạp" → H-S1 có dòng "+" |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain` và `data`: ≥ 90% dòng, ≥ 80% nhánh.

## Boundaries

- **Always:** như F-001, F-002, F-006 · đổi giá vốn và ghi giao dịch trong một transaction · mọi phép tính tiền (tổng tiền, giá vốn, phân loại) có unit test · gợi ý T7 luôn cần một chạm xác nhận.
- **Ask first:** thêm loại giao dịch · cho giao dịch tự đổi mốc định giá · đổi cách tính giá vốn (FIFO…) · thêm thư viện.
- **Never:** như F-001, F-002 · đổi giá trị hiện tại hay tổng tài sản từ giao dịch mà không có chạm xác nhận · xoá hẳn giao dịch · tính giao dịch đã huỷ vào báo cáo hay giá vốn · ghi số tiền, số lượng, ghi chú vào log.

## Success Criteria

Dữ liệu mẫu (hôm nay 05/12/2026): FPT (Cổ phiếu, TCBS) 1.000 cổ phiếu × 85.000 ngày 01/12/2026, giá vốn 80.000.000 ₫. Quỹ mở B (`TOTAL_VALUE`) 50.000.000 ₫, giá vốn 45.000.000 ₫. Tài khoản Vietcombank (Tiền mặt) 30.000.000 ₫.

**Ghi và gợi ý**
- [ ] Từ S7 của FPT chạm "Ghi giao dịch" → chip Mua, Bán, Nhận lãi, Nhận cổ tức, Phí, Khác (không có Nạp / Rút / Chuyển nội bộ).
- [ ] Mua 100 × 90.000, phí 13.500 → dòng "100 × 90.000 ₫ + phí 13.500 ₫ = 9.013.500 ₫", "Giá vốn: 80.000.000 ₫ → 89.013.500 ₫"; "Xem trước tác động" → bật "Cập nhật số lượng thành 1.100 cổ phiếu" → "Ghi giao dịch" → TX-S3 "Đã lưu giá trị … ngày …" → "Về chi tiết tài sản" → S7 hiện 99.000.000 ₫ (1.100 × 90.000), giá vốn 89.013.500 ₫.
- [ ] Để công tắc tắt → giá trị vẫn 85.000.000 ₫, giá vốn vẫn 89.013.500 ₫.
- [ ] Bán 200 cổ phiếu (sau khi đã cập nhật 1.100) → giá vốn giảm 89.013.500 × 200 ÷ 1.100 = 16.184.273 ₫.
- [ ] Bán 2.000 cổ phiếu → cảnh báo "Số lượng bán lớn hơn số đang có (1.100 cổ phiếu).", vẫn lưu được.
- [ ] Ghi giao dịch ngày 30/11/2026 (trước mốc 01/12) → TX-S2 có công tắc ghi bù "Cộng vào số lượng hiện tại", mặc định tắt.
- [ ] Chuyển nội bộ 20.000.000 ₫ từ Vietcombank sang Quỹ mở B → dòng "Tính là nạp vào phần đầu tư."; H-S1 hiện "+20.000.000 ₫"; giá trị hai tài sản không đổi.
- [ ] Nạp 10.000.000 ₫ vào Quỹ mở B → TX-S2 có công tắc "Cập nhật giá trị thành 60.000.000 ₫"; giá vốn 45.000.000 → 55.000.000 ₫.

**Sửa, huỷ**
- [ ] (Chỉ có giao dịch mua ở trên) sửa phí thành 0 → giá vốn thành 89.000.000 ₫; mốc định giá không đổi.
- [ ] Huỷ giao dịch mua (sau khi xác nhận) → nhãn "Đã huỷ", giá vốn trừ lại phần đã cộng, giá trị hiện tại không đổi, không tính vào "Nạp +…".
- [ ] FPT có giao dịch → menu S7 không có "Xoá".

**Lịch sử**
- [ ] H-S1 nhóm theo tháng, đầu nhóm "Tháng 12/2026 · Nạp +… · Rút −…"; tìm "fpt" và "quy mo" ra đúng dòng; lọc loại "Mua" → "Lọc · 1".
- [ ] Cài mới → "Chưa có giao dịch nào".

**F-022**
- [ ] Cập nhật nhanh Quỹ mở B từ 50.000.000 thành 70.000.000 ₫ → S9 có "Giá trị thay đổi lớn", dòng "50.000.000 ₫ → 70.000.000 ₫ (+40,0%)", nút "Ghi nạp 20.000.000 ₫" → dòng thành "Đã ghi nạp 20.000.000 ₫"; H-S1 có Nạp tiền ngày của lượt cập nhật, ghi chú "Từ cập nhật nhanh"; "Hoàn tác" → giao dịch thành "Đã huỷ".
- [ ] FPT đổi giá +25% trong cùng lượt → không bị hỏi (tài sản theo số lượng); Vietcombank đổi +50% → không bị hỏi (không phải đầu tư).

**Chung**
- [ ] Database lên version mới, có migration, schema và test migration; backup (F-017) mang theo giao dịch.
- [ ] Cổng (spotless, test, Kover, lint, build) xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.
- [ ] Đã kiểm trên máy thật ở chế độ sáng và tối (bản mẫu là HTML).

## Open Questions

**Đã chốt trong vòng hỏi đáp (2026-12-06), lệch PRD và bản mẫu:**
1. Bỏ loại "Điều chỉnh"; thêm "Khác".
2. Giao dịch không đổi số lượng / số dư (bản mẫu đổi thẳng); chỉ gợi ý tạo mốc bằng một chạm.
3. Cột `counts_as_investment` cho nhóm (tiền mặt là không đầu tư).
4. Mua / Bán có công tắc tính nạp / rút; chuyển nội bộ tự phân loại theo hai đầu.
5. Giá vốn bình quân: mua cộng tổng tiền + phí, bán trừ theo bình quân, rút trừ tỉ lệ.
6. Huỷ giữ lại với nhãn; tài sản có giao dịch không xoá được.
7. ~~Một màn ghi, không có bước xem trước và màn "Đã ghi".~~ Đổi ở rev 3 (2026-12-11): ghi mới đi 4 bước như bản mẫu; sửa vẫn một màn.
8. Lịch sử theo tháng, kỳ tính lùi từ hôm nay; F-022 hỏi ở màn kết quả sau khi lưu.

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-06:**
1. **F-022 chỉ hỏi cho tài sản `TOTAL_VALUE`** thuộc phần đầu tư; tài sản theo số lượng thay đổi chủ yếu vì giá, còn mua thêm thì ghi bằng Mua.
2. `TRANSFER` chỉ giữa hai tài sản `TOTAL_VALUE`, không đổi giá vốn, không có gợi ý T7.
3. `INTEREST`, `DIVIDEND`, `FEE`, `OTHER` không đổi giá vốn và không tính vào nạp / rút.
4. T5 dùng `counts_as_investment` hiện tại: đổi công tắc của một nhóm thì phân loại các giao dịch cũ đổi theo.
5. Thẻ "Giao dịch" ở S7 hiện 5 dòng mới nhất; nhãn nút nổi ở S0 đổi thành "Thêm mới".
6. Câu chữ không có trong bản mẫu: dòng phụ của hai công tắc, dòng giá vốn, cảnh báo bán vượt, bốn câu của công tắc T7, thẻ "Giá trị thay đổi lớn", công tắc ở S9 của F-004, các lỗi ngoài bốn lỗi bản mẫu có.

**Phụ thuộc:** S9 và U11 của F-005; `AddValuationUseCase` của F-006; S0 của F-007; S9 của F-004 (công tắc mới, sửa spec F-004 khi làm); `TextSearch.fold` dùng chung với F-015.
