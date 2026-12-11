# Spec: F-011 — Mục tiêu tài chính (kèm F-012 phân bổ tài sản và tiến độ)

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-06 | Bản đầu, từ brief `docs/requirements/aha-wealth/brief.md` (rev 1, F-011, F-012, luồng §4.5, glossary "Mục tiêu", "Phân bổ"), PRD (§5.4, §5.5, FR-06), bản mẫu `Goals.dc.html` (+ `GoalsDetail`, `GoalsCreate`), `AssetDetail.dc.html`, `Main.dc.html`, `AddAsset.dc.html` bước 3, và vòng hỏi đáp đợt C (G1–G13, chủ sản phẩm chấp nhận cả 13 khuyến nghị). Chủ sản phẩm đã duyệt 2026-12-06, kèm các điểm tự điền |
| 2 | 2026-12-06 | Cập nhật theo code sau F-007 → F-010: database version 6 → 7; M10 dùng `AssetTimeline` của F-010; tab S0 thêm vào `AllocationTab`; ô số tiền dùng `AmountVisualTransformation`; cách mở G-S3 từ G-S6 theo `assetsSection` của `AhaNavHost`; ghi rõ số tiền nào bị che theo H4–H6 của F-009; tiêu chí "hạn 11/2026" chuyển xuống domain vì bộ chọn tháng không cho chọn tháng đã qua. Không đổi quy tắc nghiệp vụ |
| 3 | 2026-12-10 | CR F-027: ô "Số tiền mục tiêu" dùng bàn phím tính toán của F-027 thay cho bàn phím số |
| 4 | 2026-12-11 | CR (không có ticket, chủ sản phẩm duyệt 2026-12-11): luồng thêm tài sản và ghi giao dịch đi đủ các bước như bản mẫu. Bỏ G11: thêm G-S7, bước "Phân bổ vào mục tiêu" trong luồng thêm tài sản, nhập theo % như G-S6 (bản mẫu nhập số tiền), có "Bỏ qua"; thêm 3 tiêu chí G-S7 vào Success Criteria |

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất của app (brief §3).

**Vì sao:** chủ sở hữu giữ cả tài sản của con và người nhà như tài sản của mình (brief §3), và tách chúng theo mục đích bằng **Mục tiêu**. Brief F-011 (Must): tạo / sửa / tạm dừng / hoàn thành mục tiêu. Brief F-012 (Must): gán một % của tài sản vào một hay nhiều mục tiêu, tổng % của một tài sản ≤ 100%; mục tiêu hiện số đã có = Σ(% × giá trị hiện tại) và % hoàn thành; phân bổ không làm đổi tổng tài sản.

**User stories** (brief §4.5):
- Là chủ sở hữu, tôi tạo "Quỹ khẩn cấp" đích 200 triệu, gán 60% sổ tiết kiệm A và 100% quỹ mở B, rồi thấy đã có bao nhiêu và được mấy phần trăm.
- Là chủ sở hữu, giá quỹ B tăng thì tiến độ "Quỹ khẩn cấp" tăng theo mà tôi không phải làm gì.
- Là chủ sở hữu, ở chi tiết sổ tiết kiệm A tôi thấy 60% thuộc "Quỹ khẩn cấp", 40% còn trống.
- Là chủ sở hữu, tôi tạm dừng "Mua xe" một thời gian, hoặc đánh dấu "Học phí cho con" đã xong.
- Là chủ sở hữu, ở Tổng quan tôi xem tổng tài sản chia theo mục tiêu.

**Ngoài phạm vi spec này:**

| Phần | Để ở / lý do |
|---|---|
| Lọc tài sản theo mục tiêu ở S4 | F-015 |
| "Tổng tài sản theo mục tiêu" trong tab Báo cáo | F-014 |
| Thông báo về tiến độ mục tiêu | Không có trong brief |
| Mục tiêu bằng ngoại tệ | Chỉ VND (vòng 1 Q5) |

## Dữ liệu

Database lên version 7 (`AHA_DATABASE_VERSION` đang là 6, sau F-009), có `Migration6To7`, file `app/schemas/.../7.json` và test migration. Nếu F-019 hay F-013 đổi schema trước khi F-011 merge thì lấy version kế tiếp lúc đó. Hai bảng mới tự nằm trong file backup (F-017).

### `goal`

| Cột | Kiểu | Quy tắc |
|---|---|---|
| `id` | TEXT PK | UUID |
| `name` | TEXT | `NameNormalizer.displayName`, 1–50 ký tự |
| `name_key` | TEXT | `NameNormalizer.key(name)`, index thường; chặn trùng ở domain (M1) |
| `target_amount` | TEXT | Số nguyên > 0, chuỗi thập phân như các số tiền khác |
| `currency` | TEXT | `"VND"` |
| `target_month` | TEXT? | `yyyy-MM`, `null` là không đặt hạn |
| `description` | TEXT? | ≤ 500 ký tự, rỗng thì `null` |
| `status` | TEXT | `ACTIVE` · `PAUSED` · `COMPLETED` |
| `status_changed_at` | INTEGER? | Epoch ms lúc tạm dừng / hoàn thành; `null` khi `ACTIVE` |
| `created_at`, `updated_at` | INTEGER | Epoch ms |

### `goal_allocation`

| Cột | Kiểu | Quy tắc |
|---|---|---|
| `goal_id` | TEXT | FK → `goal.id`, `ON DELETE CASCADE` |
| `asset_id` | TEXT | FK → `asset.id`, `ON DELETE CASCADE` (xoá tài sản theo A7 của F-002 là `DELETE FROM asset`, nên xoá luôn phân bổ, như `valuation` đang làm) |
| `percent` | INTEGER | 1–100 |
| `created_at`, `updated_at` | INTEGER | Epoch ms |

Khoá chính `(goal_id, asset_id)`; index trên `asset_id`. Không lưu số tiền phân bổ: số tiền luôn tính từ giá trị hiện tại (M7).

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| M1 | **Tạo / sửa mục tiêu:** tên 1–50 ký tự sau khi chuẩn hoá, không trùng `name_key` của mục tiêu khác (mọi trạng thái); số tiền đích là số nguyên > 0; mô tả ≤ 500 ký tự. |
| M2 | **Hạn:** tuỳ chọn, theo tháng. Khi tạo, hoặc khi sửa mà **đổi** hạn, hạn phải ≥ tháng hiện tại. Sửa các trường khác mà giữ nguyên hạn đã qua thì được. |
| M3 | **Trạng thái:** `ACTIVE` → `PAUSED` (Tạm dừng) hoặc `COMPLETED` (Đánh dấu hoàn thành, bấm được ở bất kỳ tiến độ nào). `PAUSED` / `COMPLETED` → `ACTIVE` (Tiếp tục theo đuổi). Đổi trạng thái ghi `status_changed_at` (về `ACTIVE` thì `null`). Phân bổ giữ nguyên ở mọi trạng thái. |
| M4 | **Xoá mục tiêu:** luôn hỏi xác nhận; xoá mục tiêu và mọi phân bổ của nó trong một transaction. Không ảnh hưởng tài sản hay tổng tài sản. |
| M5 | **Phân bổ:** `percent` là số nguyên 1–100. Với mỗi tài sản, Σ `percent` trên **mọi** mục tiêu (kể cả tạm dừng, đã xong) ≤ 100. Vượt → không lưu, báo "Tài sản này chỉ còn {p}% chưa phân bổ." |
| M6 | **Ai nhận phân bổ mới:** chỉ tài sản `TRACKED` được thêm phân bổ hoặc **tăng** %; tài sản `STOPPED` chỉ được giảm hoặc gỡ. Chỉ mục tiêu `ACTIVE` nhận phân bổ mới từ màn mục tiêu (G-S4); phân bổ đã có sửa / gỡ được ở mọi trạng thái của mục tiêu. |
| M7 | **Số tiền của một phân bổ** = `percent` / 100 × giá trị hiện tại (A8) nếu tài sản `TRACKED`, 0 nếu `STOPPED`. **Đã có** của mục tiêu = Σ số tiền các phân bổ, làm tròn half-up đến đồng **sau khi cộng**. |
| M8 | **% hoàn thành** = ⌊đã có ÷ đích × 100⌋, được vượt 100. **Còn thiếu** = đích − đã có khi dương; không dương thì "Đã đủ số tiền". |
| M9 | **Gợi ý nhịp** (chỉ `ACTIVE`, có hạn, chưa đủ): số tháng còn lại = (tháng hạn − tháng hiện tại) + 1, tính cả tháng hạn. Hạn ≥ tháng hiện tại → "Cần thêm khoảng {x} mỗi tháng để kịp hạn.", x = còn thiếu ÷ số tháng còn lại, làm tròn **lên** đến nghìn đồng. Hạn < tháng hiện tại → "Đã quá hạn. Cân nhắc dời hạn hoặc giảm số tiền mục tiêu." |
| M10 | **Lịch sử tiến độ:** 6 tháng gần nhất (tháng hiện tại và 5 tháng trước), mỗi tháng một điểm = Σ(`percent` **hiện tại** / 100 × giá trị của tài sản tại cuối tháng theo W2–W4 của F-010), làm tròn như M7. Giá trị và việc có tính tài sản hay không lấy từ `AssetTimeline.valueAt` / `countedAt` (`domain/asset`), không viết lại. Tháng hiện tại là hôm nay, nên điểm cuối = đã có (M7). Tháng trước mốc định giá sớm nhất của các tài sản đã phân bổ thì không có cột. |
| M11 | **Phân bổ không đổi tổng tài sản:** không phép tính nào của F-007, F-010 đọc `goal_allocation`. **Chưa phân bổ** (S0, G-S1) = tổng tài sản − Σ đã có của mọi mục tiêu, không âm (chặn ở 0 nếu làm tròn làm lệch vài đồng). |
| M12 | **Thứ tự:** mục tiêu `ACTIVE` theo hạn tăng dần, không có hạn xuống cuối, cùng hạn theo tên (`Collator` tiếng Việt). `PAUSED` / `COMPLETED` theo `status_changed_at` mới nhất trước. Tab Mục tiêu ở S0: theo đã có giảm dần, bằng nhau theo tên. |
| M13 | Mọi tổng hợp chạy trong `domain`, trên dispatcher nền (`@DefaultDispatcher`), là `Flow`: giá trị tài sản đổi, ngừng / mở lại / xoá tài sản, sửa phân bổ thì mọi màn liên quan tự cập nhật. |

## Màn hình

Câu chữ lấy từ bản mẫu khi có, đổi theo các quyết định ở Open Questions; "Tài khoản" của bản mẫu đổi thành "Nền tảng". Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Thẻ truyền `AhaRadius.card`, ô nhập truyền `AhaRadius.input`, sheet là `ModalBottomSheet` màu `surface`. Mọi số tiền qua `MoneyText` / `rememberMoneyFormatter()` (F-009).

**Ẩn số tiền (H4–H6 của F-009):** khi đang ẩn, che đã có, đích, còn thiếu, số tiền trong gợi ý nhịp, "Chưa phân bổ {y} trên tổng {z}", số tiền từng phân bổ (G-S2, S7, S0), "≈ {x}" trong dòng tài sản của G-S4. Không che: mọi %, tên, ngày, số tài sản, chiều cao cột lịch sử. Không che ô đang nhập và số tính thẳng từ ô nhập trong cùng sheet: ô "Số tiền mục tiêu" (G-S3), "≈ {số tiền}" dưới ô % (G-S4, G-S5).

**Thanh tiến độ** (dùng ở G-S1, G-S2): `LinearProgressIndicator` rộng hết hàng, phần đã có màu `primary` (đủ đích thì `gain`), phần còn lại `surfaceVariant`, đầy ở 100% kể cả khi vượt. Trình đọc màn hình đọc "{x}% hoàn thành".

**Dòng hạn** (dùng ở G-S1, G-S2): "Hạn MM/yyyy · còn {a} năm {b} tháng" (bỏ phần bằng 0; "còn {b} tháng"), "Hạn MM/yyyy · tháng này", "Hạn MM/yyyy · đã quá hạn", hoặc "Không đặt hạn".

**G-S1 — Mục tiêu** (tab Mục tiêu, thay "Sắp có"). Bản mẫu: `Goals.dc.html` (`view=list`).
- Thanh trên: "Mục tiêu".
- **Thẻ tóm tắt** (khi tổng tài sản > 0): nhãn "Đã phân bổ cho mục tiêu", số "{x,x}% tổng tài sản", dòng "Chưa phân bổ {y} trên tổng {z}. Phân bổ không làm tăng tổng tài sản."
- **Thẻ mỗi mục tiêu `ACTIVE`** (M12): tên; dòng hạn; % hoàn thành (chữ lớn, bên phải); thanh tiến độ; "{đã có} / {đích}"; "Còn thiếu {x}" hoặc "Đã đủ số tiền"; gợi ý nhịp (M9) nếu có. Chạm → G-S2.
- **"Tạm dừng · {n}"**, **"Đã hoàn thành · {n}"**: chỉ khi n > 0, thu gọn sẵn, chạm tiêu đề để mở. Mỗi dòng: tên, "Tạm dừng từ dd/MM/yyyy" / "Hoàn thành dd/MM/yyyy", % hoàn thành. Chạm → G-S2.
- **Nút nổi** "Tạo mục tiêu" (biểu tượng +) → G-S3.
- **Trống:** "Chưa có mục tiêu nào" / "Tạo mục tiêu như quỹ khẩn cấp hay học phí cho con, rồi gán một phần tài sản vào để theo dõi tiến độ." / nút "Tạo mục tiêu đầu tiên". Không có nút nổi.

**G-S2 — Chi tiết mục tiêu** (route `goals/{goalId}`). Bản mẫu: `GoalsDetail.dc.html`.
- Thanh trên: quay lại (mô tả "Quay lại danh sách mục tiêu"), menu "Thêm thao tác": "Sửa mục tiêu" (→ G-S3) · khi `ACTIVE`: "Tạm dừng", "Đánh dấu hoàn thành" · khi không `ACTIVE`: "Tiếp tục theo đuổi" · "Xoá mục tiêu" (màu `error`).
- **Dải trạng thái** khi không `ACTIVE`:
  - Tạm dừng: "Đang tạm dừng." / "Không hiện gợi ý tiến độ cho mục tiêu này." / nút "Tiếp tục".
  - Đã xong: "Đã hoàn thành." / "Phần phân bổ vẫn giữ. Gỡ phân bổ nếu muốn dùng cho mục tiêu khác." / nút "Tiếp tục".
- Tên, mô tả (nếu có, `onSurfaceVariant`), dòng hạn; đã có (`AmountLarge`); "trên mục tiêu {đích} · {x}%"; thanh tiến độ; "Còn thiếu …" / "Đã đủ số tiền"; gợi ý nhịp.
- **"Lịch sử tiến độ"**, dòng phụ "6 tháng gần nhất": biểu đồ cột, mỗi tháng một cột cao theo đã có ÷ đích (trần 100%), nhãn "MM/yy" dưới cột, đường kẻ mờ ở mức 100%. Ghi chú dưới: "Tính theo phân bổ hiện tại." Không bấm được. Mô tả cho trình đọc màn hình: "Lịch sử tiến độ 6 tháng, từ {x}% đến {y}%". Vẽ bằng `Canvas`, cột màu `primary`.
- **"Tài sản đã phân bổ"**, dòng phụ "{N} tài sản": mỗi dòng tên tài sản; dòng phụ "{p}% giá trị tài sản" (tài sản đã ngừng: "{p}% · Đã ngừng theo dõi"); bên phải số tiền (M7). Xếp theo số tiền giảm dần. Chạm → G-S5.
  - Trống: "Chưa có tài sản nào được phân bổ cho mục tiêu này."
  - Nút "Phân bổ thêm tài sản" (chỉ `ACTIVE`) → G-S4.
- Chân trang: "Mỗi phần giá trị của một tài sản chỉ được tính cho một mục tiêu, nên tổng các mục tiêu không bao giờ vượt tổng tài sản."
- Snackbar sau đổi trạng thái: "Đã tạm dừng {tên}" · "Chúc mừng! Đã hoàn thành {tên}" · "Đã tiếp tục {tên}".
- Xoá: hộp thoại "Xoá mục tiêu {tên}?" / "Các phân bổ của mục tiêu này cũng bị xoá. Tài sản và tổng tài sản không đổi." · "Huỷ" / "Xoá" → về G-S1, snackbar "Đã xoá mục tiêu {tên}".
- Mục tiêu không còn (đã xoá ở nơi khác) → quay về G-S1.

**G-S3 — Sheet "Tạo mục tiêu" / "Sửa mục tiêu".** Bản mẫu: `GoalsCreate.dc.html`.
- Chỉ khi tạo: chip gợi ý "Quỹ khẩn cấp", "Nghỉ hưu", "Tích luỹ dài hạn", "Mua xe" (chạm điền vào ô tên).
- "Tên mục tiêu" (gợi ý "Ví dụ: Nghỉ hưu sớm") · "Số tiền mục tiêu" (ô số tiền như S6: `AmountVisualTransformation` ở `presentation/asset/form`, dấu chấm hàng nghìn, bàn phím tính toán F-027) · "Hạn (tuỳ chọn)": chạm mở hộp thoại chọn tháng và năm (hai danh sách cuộn, không cho chọn tháng đã qua theo M2), có nút "Bỏ hạn" · "Mô tả (tuỳ chọn)", nhiều dòng.
- Lỗi (kiểm khi bấm, sau lần đầu cập nhật khi sửa): "Đặt tên cho mục tiêu." · "Tên mục tiêu tối đa 50 ký tự." · "Đã có mục tiêu tên này." · "Nhập số tiền mục tiêu lớn hơn 0." · "Hạn phải từ tháng này trở đi." · "Mô tả tối đa 500 ký tự."
- Nút "Tạo mục tiêu" / "Lưu". Tạo xong: sheet đóng, mở G-S2 của mục tiêu mới, snackbar "Đã tạo mục tiêu {tên}". Sửa xong: snackbar "Đã lưu mục tiêu".
- Đóng khi đã sửa → "Bỏ thay đổi?" (Bỏ / Tiếp tục sửa), như S6.

**G-S4 — Sheet "Phân bổ vào {tên mục tiêu}".** Bản mẫu: sheet `allocate` trong `Goals.dc.html` (đổi số tiền thành %).
- Dòng giải thích: "Chỉ phần còn trống của mỗi tài sản mới chọn được."
- Danh sách chọn một: tài sản `TRACKED` còn trống > 0% và **chưa** phân bổ vào mục tiêu này, theo giá trị giảm dần. Mỗi dòng: tên; "{nền tảng} · Còn trống {p}% · ≈ {x}". Không có tài sản nào → "Không còn tài sản nào có phần chưa phân bổ."
- Ô "Phần trăm phân bổ" (bàn phím số, hậu tố "%"), dòng dưới "≈ {số tiền}". Chọn tài sản thì điền sẵn min(phần còn trống, ⌈còn thiếu ÷ giá trị × 100⌉); mục tiêu đã đủ thì để trống.
- Lỗi: "Chọn một tài sản." · "Nhập số nguyên từ 1 đến 100." · "Tài sản này chỉ còn {p}% chưa phân bổ."
- Nút "Phân bổ" → sheet đóng, snackbar "Đã phân bổ {p}% {tên tài sản} vào {tên mục tiêu}".

**G-S5 — Sheet "Sửa phân bổ"** (từ dòng ở G-S2), tiêu đề là tên tài sản.
- Ô "Phần trăm phân bổ", "≈ {số tiền}", dòng phụ "Còn trống thêm {p}%".
- Tài sản đã ngừng theo dõi: dòng phụ "Tài sản đã ngừng theo dõi, chỉ giảm hoặc gỡ được." (M6).
- Nút "Lưu" và nút chữ "Gỡ phân bổ" (màu `error`). Gỡ không hỏi lại (làm lại được dễ dàng); snackbar "Đã gỡ phân bổ".

**S7 — Chi tiết tài sản (thêm vào màn của F-002).** Bản mẫu: mục "Phân bổ vào mục tiêu" trong `AssetDetail.dc.html`.
- Thẻ "Phân bổ vào mục tiêu", nút chữ "Sửa" ở góc phải (→ G-S6).
- Thanh hai phần: đã phân bổ màu `primary`, còn trống `surfaceVariant`; chỉ trang trí (trình đọc màn hình bỏ qua).
- Mỗi mục tiêu đang có phân bổ một dòng: tên (kèm "· Tạm dừng" / "· Đã xong" nếu không `ACTIVE`), "{p}%", số tiền. Dòng cuối "Chưa phân bổ" "{p}%", số tiền. Chạm dòng mục tiêu → G-S2.
- Tài sản `TRACKED` chưa phân bổ: "Chưa phân bổ vào mục tiêu nào." và nút "Phân bổ" (→ G-S6).
- Tài sản `STOPPED` không có phân bổ: không có thẻ.

**G-S6 — Sheet "Phân bổ {tên tài sản}"** (từ S7).
- Mỗi dòng một mục tiêu: các mục tiêu `ACTIVE`, cộng mọi mục tiêu đang có phân bổ từ tài sản này. Dòng gồm tên (kèm trạng thái nếu không `ACTIVE`) và ô % (trống = 0).
- Dòng tổng cập nhật khi gõ: "Đã phân bổ {Σ}% · Còn trống {100 − Σ}%"; Σ > 100 → màu `error` "Tổng phân bổ vượt 100%. Giảm ở một mục tiêu." và nút "Lưu" mờ.
- Tài sản `STOPPED`: ô không nhận số lớn hơn số đang có (M6).
- Chưa có mục tiêu nào: "Chưa có mục tiêu nào." và nút "Tạo mục tiêu" (→ tab Mục tiêu, mở G-S3).
- "Lưu" ghi mọi thay đổi trong một transaction (0 = gỡ) → snackbar "Đã lưu phân bổ".

**G-S7 — Bước "Phân bổ vào mục tiêu"** (bước 3/4 của luồng thêm tài sản, F-002). Bản mẫu: `AddAsset.dc.html` bước 3, đổi số tiền thành % như G-S4.
- Câu dẫn: "Gắn một phần giá trị tài sản vào mục tiêu. Phân bổ không làm tăng tổng tài sản. Có thể bỏ qua và làm sau."
- Mỗi mục tiêu `ACTIVE` một dòng (thứ tự M12): ô đánh dấu, tên, dòng phụ "Đang có {đã có} / {đích}". Đánh dấu → hiện ô "Phần trăm phân bổ" (số nguyên 1–100, hậu tố "%") và dòng "≈ {số tiền}" tính từ giá trị nhập ở S6 (M7). Bỏ đánh dấu → bỏ phân bổ đó.
- Thẻ tổng: "Giá trị tài sản" · "Đã phân bổ {Σ}% · ≈ {số tiền}" · "Chưa phân bổ {100 − Σ}%". Σ > 100 → màu `error` "Tổng phân bổ vượt 100%. Giảm ở một mục tiêu." và nút "Tiếp tục" mờ. Ô đánh dấu mà để trống → "Nhập số nguyên từ 1 đến 100." khi bấm "Tiếp tục".
- Thanh dưới: nút viền "Bỏ qua" (bỏ mọi phân bổ đã chọn, sang S6c) và "Tiếp tục" (→ S6c).
- Không ghi gì cho đến "Lưu tài sản" ở S6c: tài sản và phân bổ lưu cùng một transaction, theo M5.
- Ẩn số tiền (F-009): che "Đang có …", "≈ {số tiền}", "Giá trị tài sản"; không che %.

**S0 — Tab "Mục tiêu" trong thẻ Phân bổ tài sản (F-007).** Bản mẫu: tab "Mục tiêu" trong `Main.dc.html`.
- Nút chuyển thành ba tab "Nhóm" | "Nền tảng" | "Mục tiêu": thêm `AllocationTab.GOAL` vào `SingleChoiceSegmentedButtonRow` đang có của `AllocationCard`.
- Không có thanh chia phần (như tab Nền tảng).
- Mỗi mục tiêu có đã có > 0 (mọi trạng thái), theo M12: tên; dòng phụ "Đạt {x}% · mục tiêu {đích}"; bên phải đã có và "{x,x}%" trên tổng tài sản; mũi tên. Chạm → G-S2.
- Dòng cuối "Chưa phân bổ", dòng phụ "Chưa gắn với mục tiêu nào", số tiền (M11) và %; không chạm được, không có mũi tên.
- Chưa mục tiêu nào có phân bổ: chỉ có dòng "Chưa phân bổ" (100,0%) và dòng gợi ý "Gán tài sản vào mục tiêu ở tab Mục tiêu."

**Điều hướng:** tab Mục tiêu (`goals`) hiện G-S1. G-S2: `goals/{goalId}`, mở từ G-S1, S7 và S0. Nút "Tạo mục tiêu" của G-S6 chuyển sang tab Mục tiêu kèm yêu cầu mở G-S3, cùng cách F-007 mở mục "Tài sản": một biến `rememberSaveable` trong `AhaNavHost` (như `assetsSection`) rồi `navigateToTopLevel(GOALS)`; G-S1 mở sheet và báo đã xử lý.

## Tech Stack

Như spec F-001. Không thêm thư viện: biểu đồ cột vẽ bằng `Canvas`, hộp thoại chọn tháng dựng bằng Compose.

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
  domain/goal/                   → Goal, GoalStatus, GoalInput, GoalValidation (M1, M2), GoalResult / GoalError,
                                   CreateGoalUseCase, UpdateGoalUseCase, ChangeGoalStatusUseCase, DeleteGoalUseCase,
                                   GoalRepository
  domain/goal/allocation/        → Allocation, AllocationRules (M5, M6), AllocateUseCase, UpdateAllocationUseCase,
                                   SetAssetAllocationsUseCase (G-S6), GoalProgress (M7, M8), PaceHint (M9),
                                   GoalHistory (M10, dùng AssetTimeline của F-010)
  domain/goal/                   → ObserveGoalsUseCase (G-S1), ObserveGoalDetailUseCase (G-S2), ObserveAssetAllocationsUseCase (S7),
                                   ObserveGoalSharesUseCase (tab S0, M11)
  data/goal/                     → GoalEntity, GoalAllocationEntity, GoalDao, RoomGoalRepository, GoalDataModule
  core/database/                 → AhaDatabase thêm hai entity, Migration6To7, schema 7.json
  core/navigation/               → route goals/{goalId}; GOALS cắm G-S1 thay ComingSoonScreen
  presentation/goal/             → GoalsScreen (G-S1), GoalDetailScreen (G-S2), GoalFormSheet (G-S3), AllocateSheet (G-S4),
                                   EditAllocationSheet (G-S5), GoalProgressBar, GoalHistoryChart, MonthYearPickerDialog, ViewModel
  presentation/asset/detail/     → AssetAllocationCard (S7), AssetAllocationsSheet (G-S6)
  presentation/dashboard/        → tab "Mục tiêu" của AllocationCard
```

Mỗi file code dưới 200 dòng.

## Code Style

Như spec F-001, F-002, F-007: quy tắc trong `domain`, lỗi là kiểu `sealed`, ViewModel phát một `StateFlow<UiState>`, tiền là `BigDecimal`.

```kotlin
object GoalProgress {
    /** M7 + M8: what a goal holds now and how far along it is. */
    fun of(target: BigDecimal, allocations: List<AllocatedAsset>): Progress {
        val held = allocations
            .filter { it.status == AssetStatus.TRACKED }
            .sumOf { it.currentValue * it.percent.toBigDecimal().movePointLeft(2) }
            .setScale(0, RoundingMode.HALF_UP)
        val percent = held.multiply(HUNDRED).divide(target, 0, RoundingMode.FLOOR).toInt()
        return Progress(held = held, percent = percent, missing = (target - held).takeIf { it.signum() > 0 })
    }
}
```

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, coroutines-test, repository giả, đồng hồ giả | M1 ở biên (50/51 ký tự, trùng tên khác hoa thường, số tiền 0/1); M2 hạn tháng trước bị chặn khi tạo, giữ hạn đã qua khi sửa tên; M3 từng chuyển trạng thái; M5 tổng 100 được, 101 bị chặn, tính cả mục tiêu tạm dừng / đã xong; M6 tài sản đã ngừng không tăng được, giảm được; M7 làm tròn sau khi cộng (ba phân bổ 33% của 100 đồng), tài sản đã ngừng góp 0; M8 ⌊⌋ và vượt 100; M9 số tháng tính cả tháng hạn, làm tròn lên nghìn, quá hạn; M10 dùng % hiện tại, điểm cuối = đã có; M11 chưa phân bổ không âm; M12 thứ tự |
| DAO / Migration | Room trên Robolectric, `MigrationTestHelper` | Khoá chính `(goal_id, asset_id)`; xoá tài sản xoá phân bổ (CASCADE); xoá mục tiêu xoá phân bổ; G-S6 ghi nhiều phân bổ trong một transaction; migration tạo hai bảng, dữ liệu cũ còn nguyên |
| ViewModel | coroutines-test, Turbine | G-S1 các nhóm và thứ tự; G-S2 dải trạng thái, menu theo trạng thái; G-S3 lỗi; G-S4 danh sách và giá trị điền sẵn; G-S6 tổng và lỗi vượt 100% |
| UI | Compose UI Test trên Robolectric | G-S1 trống / có dữ liệu / nhóm thu gọn; G-S2 đủ mục, trống phân bổ, gợi ý nhịp, quá hạn; G-S3–G-S6 câu chữ và lỗi; thẻ S7; tab "Mục tiêu" ở S0 có dòng "Chưa phân bổ" |
| Luồng (Hilt) | `@HiltAndroidTest` + `createAndroidComposeRule<MainActivity>` | Theo bộ dữ liệu ở Success Criteria: tạo mục tiêu → phân bổ hai tài sản → tiến độ đúng → cập nhật giá trị tài sản ở S7 → tiến độ đổi; ngừng theo dõi tài sản → tiến độ giảm; tab Mục tiêu ở S0 cộng đủ 100% |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain` và `data`: ≥ 90% dòng, ≥ 80% nhánh.

## Boundaries

- **Always:** như F-001, F-002 · mọi phép tính tiến độ trong `domain`, có unit test · số tiền phân bổ luôn tính từ giá trị hiện tại · ghi nhiều phân bổ trong một transaction.
- **Ask first:** lưu lịch sử phân bổ · cho phân bổ theo số tiền cố định · thêm bước phân bổ vào luồng thêm tài sản · thêm thư viện.
- **Never:** như F-001, F-002 · để phân bổ làm đổi tổng tài sản · cho Σ % của một tài sản vượt 100 · lưu số tiền phân bổ cố định · ghi số tiền vào log.

## Success Criteria

Dữ liệu mẫu (hôm nay 05/12/2026, dựng trong test): Sổ tiết kiệm A 200.000.000 ₫ (Tiền gửi), Quỹ mở B 50.000.000 ₫, FPT 85.000.000 ₫. Tổng tài sản 335.000.000 ₫.

**Mục tiêu**
- [ ] Tab Mục tiêu khi chưa có mục tiêu → "Chưa có mục tiêu nào" và "Tạo mục tiêu đầu tiên".
- [ ] Tạo "Quỹ khẩn cấp", 200.000.000 ₫, hạn 06/2027 → mở G-S2, snackbar "Đã tạo mục tiêu Quỹ khẩn cấp", dòng hạn "Hạn 06/2027 · còn 6 tháng".
- [ ] Tạo mục tiêu tên "quỹ khẩn cấp" → "Đã có mục tiêu tên này.".
- [ ] Hộp thoại chọn tháng không có 11/2026 trở về trước. `CreateGoalUseCase` với hạn 11/2026 → lỗi hạn, màn hiện "Hạn phải từ tháng này trở đi." (test domain + ViewModel, vì bộ chọn không cho chọn tháng đã qua).

**Phân bổ và tiến độ**
- [ ] Phân bổ 60% Sổ tiết kiệm A và 100% Quỹ mở B → G-S2 hiện đã có 170.000.000 ₫, "trên mục tiêu 200.000.000 ₫ · 85%", "Còn thiếu 30.000.000 ₫", "Cần thêm khoảng 4.286.000 ₫ mỗi tháng để kịp hạn."
- [ ] Cập nhật giá trị Sổ tiết kiệm A thành 210.000.000 ₫ (F-006) → đã có 176.000.000 ₫, 88%.
- [ ] Tạo "Mua xe", phân bổ 50% Sổ tiết kiệm A → "Tài sản này chỉ còn 40% chưa phân bổ."
- [ ] S7 của Sổ tiết kiệm A: "Quỹ khẩn cấp 60%", "Chưa phân bổ 40%"; "Sửa" → G-S6, gõ 70 vào "Mua xe" → "Tổng phân bổ vượt 100%…", "Lưu" mờ.
- [ ] Ngừng theo dõi Quỹ mở B → G-S2 hiện dòng "100% · Đã ngừng theo dõi" góp 0 ₫, đã có giảm tương ứng; tổng tài sản không đổi vì phân bổ.
- [ ] Xoá một tài sản có phân bổ (A7) → phân bổ biến mất khỏi G-S2.

**Bước "Phân bổ vào mục tiêu" (G-S7, rev 4)**
- [x] Có "Quỹ khẩn cấp" (`ACTIVE`) và "Mua xe" (`PAUSED`): G-S7 chỉ có "Quỹ khẩn cấp". Thêm tài sản 200.000.000 ₫, đánh dấu, gõ 60 → "≈ 120.000.000 ₫", "Chưa phân bổ 40%"; lưu → G-S2 của Quỹ khẩn cấp có tài sản đó 60%.
- [x] Hai mục tiêu 60 + 50 → "Tổng phân bổ vượt 100%. Giảm ở một mục tiêu.", "Tiếp tục" mờ. Đánh dấu mà để trống → "Nhập số nguyên từ 1 đến 100.".
- [x] "Bỏ qua" sau khi đã đánh dấu → S6c "Chưa phân bổ", không có phân bổ nào được lưu. Không có mục tiêu `ACTIVE` → "Tiếp tục" ở S6 đi thẳng S6c.

**Trạng thái**
- [ ] "Tạm dừng" → dải "Đang tạm dừng.", không có gợi ý nhịp, không có "Phân bổ thêm tài sản"; G-S1 có nhóm "Tạm dừng · 1". "Tiếp tục" → về `ACTIVE`.
- [ ] "Đánh dấu hoàn thành" khi mới 85% → snackbar "Chúc mừng! Đã hoàn thành Quỹ khẩn cấp", phân bổ giữ nguyên, Sổ tiết kiệm A vẫn chỉ còn 40% trống.
- [ ] Xoá mục tiêu (sau khi xác nhận) → về G-S1, phân bổ của nó được giải phóng.

**Tổng quan**
- [ ] Tab "Mục tiêu" ở S0: "Quỹ khẩn cấp · Đạt 85% · mục tiêu 200.000.000 ₫ · 170.000.000 ₫ · 50,7%" và "Chưa phân bổ 165.000.000 ₫ · 49,3%".
- [ ] G-S1 thẻ tóm tắt "Đã phân bổ cho mục tiêu 50,7% tổng tài sản", "Chưa phân bổ 165.000.000 ₫ trên tổng 335.000.000 ₫…".

**Chung**
- [ ] Bật ẩn số tiền → G-S2 hiện "•••••• ₫" ở đã có, đích, còn thiếu, gợi ý nhịp và từng phân bổ; % hoàn thành vẫn hiện; ô "Số tiền mục tiêu" khi sửa vẫn hiện số thật.
- [ ] Lịch sử tiến độ có tối đa 6 cột, cột cuối khớp % hiện tại, ghi chú "Tính theo phân bổ hiện tại."
- [ ] Database lên version 7, có migration, schema và test migration; file backup (F-017) mang theo mục tiêu và phân bổ.
- [ ] Cổng (spotless, test, Kover, lint, build) xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.
- [ ] Đã kiểm trên máy thật ở chế độ sáng và tối (bản mẫu là HTML; G-S5, G-S6, hộp thoại chọn tháng không có bản mẫu).

## Open Questions

**Đã chốt trong vòng hỏi đáp (2026-12-06), lệch PRD và bản mẫu:**
1. Phân bổ theo **%** số nguyên (brief), không theo số tiền cố định (PRD §5.5, §9.1 và bản mẫu); tiến độ đổi theo giá trị tài sản.
2. Mục tiêu tạm dừng / đã xong vẫn giữ phân bổ; câu trên dải "Đã hoàn thành" viết lại.
3. Hoàn thành bất cứ lúc nào; tiếp tục được từ tạm dừng và đã xong.
4. Có xoá mục tiêu (brief không có).
5. Có trường mô tả (bản mẫu thiếu); hạn theo tháng, không chọn tháng đã qua.
6. Lịch sử tiến độ tính theo phân bổ hiện tại.
7. Không có bước phân bổ trong luồng thêm tài sản.
8. Tab Mục tiêu ở S0 gồm mọi mục tiêu có phân bổ và dòng "Chưa phân bổ" không chạm được.

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-06:**
1. Tạo mục tiêu xong mở thẳng G-S2 để phân bổ ngay (bản mẫu ở lại danh sách).
2. Ở G-S4 chỉ hiện tài sản **chưa** phân bổ vào mục tiêu này; phân bổ đã có sửa ở G-S5.
3. "Gỡ phân bổ" không hỏi lại.
4. Thanh ở S7 chỉ có hai phần (đã phân bổ / còn trống) vì mục tiêu không có màu riêng trong bộ token.
5. Gợi ý nhịp làm tròn lên đến nghìn đồng; dòng hạn "còn {a} năm {b} tháng".
6. Câu chữ không có trong bản mẫu: trạng thái trống của G-S1, G-S5, G-S6, hộp thoại xoá, "Không hiện gợi ý tiến độ cho mục tiêu này.", "Tính theo phân bổ hiện tại.", các lỗi của G-S3 ngoài hai lỗi bản mẫu có.
7. Hộp thoại chọn tháng / năm tự dựng (Material 3 không có bộ chọn tháng).

**Phụ thuộc:** S0 của F-007 (tab Mục tiêu); W2–W4 của F-010 cho lịch sử tiến độ; F-009 cho ẩn số tiền.
