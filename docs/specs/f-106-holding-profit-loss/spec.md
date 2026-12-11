# Spec: F-106 — Lãi / lỗ theo tài sản

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-11 | Bản đầu. Nguồn: brief `docs/requirements/aha-portfolio-analytics/brief.md` (rev 1; F-106, D-201, luồng §4.4, glossary "Giá vốn bình quân", "Lãi/lỗ chưa thực hiện", "Lãi/lỗ đã thực hiện"); PRD Phase 2.0 (FR-09, §7.8, §7.12); spec F-101 (PS1, PS5), F-013 (T6), F-014 (P4); bản mẫu S-208, S-209 trên canvas. Chủ sản phẩm đã duyệt 2026-12-11, kèm các điểm tự điền |

## Objective

**Người dùng:** chủ sở hữu (brief §3).

**Vì sao:** khi số "kiếm được" của kỳ xấu, chủ sở hữu muốn biết tài sản nào đang lãi, tài sản nào đang lỗ, tính từ lúc mua (brief §1, luồng §4.4). Phase 1 đã có giá vốn (`asset.cost_basis`, `cost_delta` theo T6) nhưng mới so giá vốn với giá trị trên một bảng của F-014. Phase 1 chưa có giá vốn bình quân / đơn vị và chưa có phần lãi đã chốt khi bán.

**User stories:**
- Là chủ sở hữu, tôi mở Cổ phiếu XYZ và thấy: đang giữ lãi +12.000.000 ₫ (+14,0%), giá vốn bình quân 43.000 ₫ / cp, đã chốt lãi +3.500.000 ₫ từ lệnh bán 500 cp ngày 15/08/2026.
- Là chủ sở hữu, tôi xem Báo cáo và thấy nhóm Cổ phiếu lãi bao nhiêu, từng mã ra sao, rồi chạm vào mã đang lỗ.
- Là chủ sở hữu, với tài sản chưa có giá vốn, app nói rõ "chưa có giá vốn" và đưa lối tắt đi thêm. App không hiện lãi / lỗ bằng 0.

**Màn hình** (canvas: <https://claude.ai/artifact/6ZQA7qLJ3UfUSeh2BEPgC1#page-phase-2>):

| Mã | Màn | Bản mẫu | Từ đâu → đi đâu |
|---|---|---|---|
| S-208 | Chi tiết tài sản, phần "Lãi / lỗ" (thêm vào S7 của F-002 / F-006 / F-013) | `S208AssetProfitLoss.dc.html` | "Thêm giá vốn" / "Sửa giá vốn" → S6 (sửa tài sản, F-002) |
| S-209 | Lịch sử › Báo cáo, thẻ "Lãi / lỗ theo tài sản" (thay thẻ giá vốn P4 của F-014) | `S209HoldingsProfitLoss.dc.html` | Chạm tài sản → S7 |

**Ngoài phạm vi:**

| Phần | Để ở đâu / lý do |
|---|---|
| FIFO, chọn lô, thuế theo luật | Brief §8, PRD FR-09 |
| Lãi / lỗ trong một kỳ, đóng góp của từng tài sản vào kỳ | Brief §8: Phase 2.1 |
| Đổi T6 để chuyển nội bộ mang giá vốn theo | Brief F-106: giữ nguyên T6 |
| Luồng riêng cho chia tách cổ phiếu | Brief §8: dùng "Không phải mua" ở F-103, giá vốn giữ nguyên |
| Lãi / lỗ của tài sản ngoài danh mục | PS1 |

## Dữ liệu

Không đổi database. Spec này đọc `asset` (`cost_basis`, `status`), mốc hiện tại (A8 của F-002) và `asset_transaction` (`type`, `status`, `amount`, `quantity`, `cost_delta`, `transaction_date`, `counter_asset_id`).

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| HP1 | **Phạm vi:** tài sản thuộc danh mục (PS1). Tài sản ngoài danh mục không có phần "Lãi / lỗ" ở S-208 và không xuất hiện ở S-209. |
| HP2 | **Lãi / lỗ chưa thực hiện** chỉ tính cho tài sản `TRACKED` có `cost_basis` khác `null`: = giá trị hiện tại − `cost_basis`. % = lãi / lỗ ÷ `cost_basis`, làm tròn 1 chữ số thập phân, half-up. Khi `cost_basis` = 0 thì không có %. Đây là cùng công thức P4 của F-014. |
| HP3 | **Giá vốn bình quân / đơn vị** chỉ có ở tài sản `QUANTITY_PRICE` có `cost_basis` và số lượng của mốc hiện tại > 0: = `cost_basis` ÷ số lượng, làm tròn đến đồng, half-up. Tài sản `TOTAL_VALUE` không có dòng này. |
| HP4 | **Lãi / lỗ đã thực hiện** của một tài sản = Σ (`amount` − \|`cost_delta`\|) trên các giao dịch `SELL` `ACTIVE` của nó có `cost_delta` khác `null`. `amount` của `SELL` là tiền bán thực nhận, đã trừ phí và thuế (T4 của F-013). Không có lệnh bán nào thoả điều kiện thì hiện "—", không hiện 0. `WITHDRAW` không tính vào đã thực hiện. |
| HP5 | **Lệnh bán chưa có giá vốn:** `SELL` `ACTIVE` có `cost_delta = null` (lúc bán tài sản chưa có giá vốn) thì không tính được phần đã thực hiện của lệnh đó. HP4 bỏ lệnh này ra, và S-208 ghi "{n} lệnh bán chưa tính được vì lúc bán chưa có giá vốn". |
| HP6 | **Nhãn chuyển nội bộ:** tài sản có ít nhất một `TRANSFER` `ACTIVE`, ở vai trò nguồn (`asset_id`) hoặc đích (`counter_asset_id`), mang nhãn chuyển nội bộ. Nhãn kèm ngày của giao dịch chuyển mới nhất và lối tắt "Sửa giá vốn". Nhãn tồn tại chừng nào giao dịch đó còn `ACTIVE`, vì app không lưu lúc giá vốn được sửa lần cuối (xem Open Questions 1). T6 giữ nguyên: chuyển nội bộ không đổi giá vốn của bên nào. |
| HP7 | **Gom nhóm ở S-209:** chỉ lấy tài sản `TRACKED` thuộc danh mục có `cost_basis`. Mỗi nhóm có tổng giá vốn, tổng giá trị, lãi / lỗ chưa thực hiện và % tính trên tổng của nhóm, cùng tổng đã thực hiện của các tài sản trong nhóm. Nhóm xếp theo tổng giá trị giảm dần. Tài sản trong nhóm xếp theo giá trị giảm dần, bằng nhau thì theo tên (`Collator` tiếng Việt). |
| HP8 | **Tổng ở đầu thẻ S-209:** "Chưa thực hiện" là tổng HP2 của mọi tài sản trong HP7. "Đã thực hiện" là tổng HP4 của mọi tài sản thuộc danh mục, **kể cả tài sản đã ngừng theo dõi**, vì bán hết rồi ngừng là cách chốt lãi thường gặp. Phần của tài sản đã ngừng hiện thành dòng riêng "Tài sản đã ngừng theo dõi" ở cuối thẻ (xem Open Questions 2). |
| HP9 | Không theo kỳ đang chọn ở S-202: mọi số tính trên giá trị hiện tại và toàn bộ lịch sử giao dịch (dòng phụ của thẻ ghi rõ điều này). |
| HP10 | Tính trong `domain`, ngoài luồng giao diện, là `Flow`: ghi / sửa / huỷ giao dịch, đổi giá trị hay giá vốn, ngừng / mở lại tài sản, đổi công tắc nhóm → số tự cập nhật. Tiền là `BigDecimal`, chỉ làm tròn khi hiển thị. Không log số tiền. |

## Màn hình

Câu chữ lấy từ bản mẫu khi có. Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Thẻ truyền `AhaRadius.card`. Mọi số tiền qua `MoneyText`. Khi ẩn số tiền (F-009), % vẫn hiện. Lãi / lỗ có dấu "+" hoặc "−", có ▲ / ▼ khi là số chính, màu `gain` / `loss` (0 thì `onSurfaceVariant`), nên ý nghĩa không chỉ dựa vào màu.

**S-208 — Chi tiết tài sản, phần "Lãi / lỗ"** (dưới khối giá trị hiện tại của S7, trên lịch sử định giá và giao dịch).
- Dòng nguồn định giá dưới giá trị hiện tại (PRD FR-09):
  - `QUANTITY_PRICE`: "{q} {đơn vị} × {giá} · định giá dd/MM/yyyy · {nguồn}".
  - `TOTAL_VALUE`: "Định giá dd/MM/yyyy · {nguồn}".
  - Nguồn: `MANUAL` "nhập tay", `CSV_IMPORT` "nhập từ CSV". S7 đã có dòng này thì chỉ thêm phần nguồn.
- Tiêu đề "Lãi / lỗ".
- **Có giá vốn** (tài sản `TRACKED`):
  - "Chưa thực hiện (đang giữ)", số HP2 kiểu `AmountLarge` kèm "({±x,x}%)".
  - "Giá vốn còn lại {cost_basis}".
  - "Giá vốn bình quân {HP3} / {đơn vị}" (chỉ `QUANTITY_PRICE`).
  - "Đã thực hiện (từ lệnh bán) {HP4}".
  - Dòng giải thích (`onSurfaceVariant`): "Đã thực hiện = tiền bán thực nhận − giá vốn của số {đơn vị} đã bán. {n} lệnh bán: {q} {đơn vị} ngày dd/MM/yyyy." Có nhiều lệnh thì chỉ ghi lệnh mới nhất và thêm "…". Không có lệnh bán thì ẩn dòng này.
  - Dòng HP5 khi có.
- **Có chuyển nội bộ** (HP6): dải `warning` gồm biểu tượng cảnh báo, câu "Có chuyển nội bộ ngày dd/MM/yyyy. Chuyển nội bộ không mang giá vốn theo, nên giá vốn có thể chưa chính xác." và nút chữ "Sửa giá vốn" (→ S6). Dải hiện cùng phần "Có giá vốn" hoặc phần "Chưa có giá vốn".
- **Chưa có giá vốn:** "Chưa có giá vốn. Thêm giá vốn để thấy lãi / lỗ của tài sản này." kèm nút chữ "Thêm giá vốn" (→ S6). Nếu tài sản có lệnh bán HP4 (có giá vốn lúc bán, sau đó giá vốn bị xoá) thì vẫn hiện dòng "Đã thực hiện".
- **Tài sản đã ngừng theo dõi:** chỉ hiện "Đã thực hiện (từ lệnh bán)" và dòng giải thích. Không có lệnh bán nào thì ẩn cả phần.
- Tài sản ngoài danh mục: không có phần này (HP1).

**S-209 — Thẻ "Lãi / lỗ theo tài sản"** (S-202, vị trí 5 theo F-102; thay thẻ "Giá vốn và giá trị hiện tại" của F-014).
- Dòng phụ: "Tính từ lúc mua, theo giá vốn bình quân. Không theo kỳ đang chọn. {n} / {m} tài sản trong danh mục có giá vốn." Trong đó m là số tài sản `TRACKED` thuộc danh mục.
- Hai số tổng (HP8): "Chưa thực hiện {±x}" và "Đã thực hiện {±y}" (hoặc "—").
- Mỗi nhóm một dòng:
  - Chấm màu nhóm, tên nhóm; dòng phụ "Vốn {giá vốn} · Giá trị {giá trị}".
  - Bên phải: "{±x} ({±x,x}%)" và dưới đó "Đã TH {±y}" (hoặc "Đã TH —").
  - Chạm → mở / thu các tài sản của nhóm, thụt vào. Mặc định thu hết.
- Dòng tài sản:
  - Tên. Dòng phụ là một trong: "Bình quân {HP3} / {đơn vị}" (`QUANTITY_PRICE`); "Vốn {cost_basis}" (`TOTAL_VALUE`); "Có chuyển nội bộ, kiểm lại giá vốn" (khi có HP6, thay dòng phụ thường, màu `warning`).
  - Bên phải giống dòng nhóm.
  - Chạm → S7.
- Dòng cuối "Tài sản đã ngừng theo dõi · Đã TH {±z}" chỉ khi phần này khác 0 hoặc có lệnh bán. Chạm → mở danh sách các tài sản đó, chạm tài sản → S7.
- Trống (không tài sản nào có giá vốn): "Chưa có tài sản nào trong danh mục có giá vốn. Thêm giá vốn khi sửa tài sản để thấy lãi / lỗ."

## Tech Stack

Như F-101. Không thêm thư viện.

## Commands

```
Test một package:  ./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.analytics.holding.*"
Cổng trước PR:     ./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug :app:minifyReleaseWithR8
```

## Project Structure

```
app/src/main/java/com/aha/wealth/
  domain/analytics/holding/      → HoldingProfitLoss (HP2–HP6), HoldingsReport (HP7, HP8),
                                   ObserveHoldingProfitLossUseCase (S-208), ObserveHoldingsReportUseCase (S-209)
  presentation/asset/detail/     → ProfitLossSection (S-208), dòng nguồn định giá
  presentation/history/report/   → HoldingsProfitLossCard (S-209), thay CostValueCard
  domain/report/                 → bỏ CostValueReport, ObserveCostValueReportUseCase khi S-209 thay thẻ F-014
```

Phạm vi danh mục lấy từ `domain/portfolio` (F-101 PS1), không đọc cờ nhóm trực tiếp. Mỗi file code dưới 200 dòng.

## Code Style

Như F-101.

```kotlin
/** HP4, HP5: profit locked in by recorded sales; a sale made before the asset had a cost basis cannot count. */
fun realizedOf(sales: List<AssetTransaction>): Realized {
    val active = sales.filter { it.type == TransactionType.SELL && it.status == TransactionStatus.ACTIVE }
    val known = active.filter { it.costDelta != null }
    val amount = known.takeIf { it.isNotEmpty() }?.sumOf { it.amount - it.costDelta!!.abs() }
    return Realized(amount = amount, unknownSales = active.size - known.size)
}
```

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, dữ liệu dựng tay, `PortfolioFixtureA` | HP1 tài sản ngoài danh mục · HP2 lãi, lỗ, giá vốn 0, % half-up ở biên ,x5 · HP3 `QUANTITY_PRICE` số lượng thập phân, `TOTAL_VALUE` không có · HP4 một và nhiều lệnh bán, lệnh đã huỷ, phí bán, `WITHDRAW` không tính · HP5 lệnh `cost_delta = null` · HP6 chuyển ở vai trò nguồn và đích, chuyển đã huỷ · HP7 thứ tự nhóm và tài sản · HP8 tổng gồm tài sản đã ngừng |
| ViewModel | coroutines-test, Turbine | Huỷ lệnh bán → đã thực hiện đổi; sửa giá vốn → chưa thực hiện đổi; ngừng theo dõi → tài sản chuyển xuống dòng "đã ngừng" |
| UI | Compose UI Test trên Robolectric | S-208 ba trạng thái (có giá vốn, có chuyển nội bộ, chưa có giá vốn), tài sản đã ngừng, tài sản ngoài danh mục không có phần; S-209 tổng, mở / thu nhóm, dòng phụ từng loại, dòng "đã ngừng", trống; ẩn số tiền vẫn có % |
| Luồng (Hilt) | `@HiltAndroidTest` + `createAndroidComposeRule<MainActivity>` | S-209 chạm tài sản → S7 có phần "Lãi / lỗ"; "Thêm giá vốn" → S6 → lưu giá vốn → S-208 hiện số |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain/analytics/holding`: ≥ 90% dòng, ≥ 80% nhánh.

## Boundaries

- **Always:** giá vốn chỉ đi theo T6 · mọi số tra lại được từ giao dịch và mốc trên S7 · tài sản chưa có giá vốn hiện "chưa có giá vốn", không hiện 0.
- **Ask first:** đổi T6 (chuyển nội bộ mang giá vốn); thêm cột lưu lúc sửa giá vốn; tính `WITHDRAW` vào đã thực hiện.
- **Never:** tự sửa giá vốn · bịa giá mua lịch sử (PRD §7.9) · hiện lãi / lỗ cho tài sản ngoài danh mục.

## Success Criteria

**Ví dụ S-208 (Cổ phiếu XYZ, nhóm Cổ phiếu, trong danh mục):**

| Bước | Số lượng | Giá vốn | Ghi chú |
|---|---|---|---|
| Trước khi bán | 2.500 cp | 107.500.000 | Bình quân 43.000 |
| 15/08/2026 Bán 500 × 50.000, phí 0 | | −21.500.000 (`cost_delta` = −107.500.000 × 500 ÷ 2.500) | `amount` 25.000.000 |
| Mốc 10/12/2026, nhập tay | 2.000 × 49.000 = 98.000.000 | 86.000.000 | |

- [ ] S-208 hiện:
  - "2.000 cp × 49.000 ₫ · định giá 10/12/2026 · nhập tay"
  - "Chưa thực hiện (đang giữ) ▲ +12.000.000 ₫ (+14,0%)" (12.000.000 ÷ 86.000.000 = 13,95%)
  - "Giá vốn còn lại 86.000.000 ₫" · "Giá vốn bình quân 43.000 ₫ / cp"
  - "Đã thực hiện (từ lệnh bán) ▲ +3.500.000 ₫" (25.000.000 − 21.500.000)
  - "… 1 lệnh bán: 500 cp ngày 15/08/2026."
- [ ] Ghi `TRANSFER` vào XYZ không được (T2), nên kiểm HP6 trên Sổ tiết kiệm D: ghi "Chuyển nội bộ 10.000.000 ₫ từ Tiền chờ đầu tư sang Sổ tiết kiệm D ngày 05/12/2026" → S-208 của Sổ D có dải "Có chuyển nội bộ ngày 05/12/2026…" và nút "Sửa giá vốn". Huỷ giao dịch đó → dải biến mất.
- [ ] Huỷ lệnh bán 15/08 → "Đã thực hiện" hiện "—", và giá vốn trở về 107.500.000 theo T9.

**Bộ dữ liệu mẫu A (F-101), xem ngày 15/12/2026:**

- [ ] S-208 Cổ phiếu ABC: "Chưa thực hiện ▲ +1.500.000 ₫ (+11,8%)" (14.250.000 − 12.750.000; 1,5 ÷ 12,75 = 11,76%), "Giá vốn bình quân 85.000 ₫ / cp", "Đã thực hiện —".
- [ ] S-208 Quỹ mở C: "▲ +8.000.000 ₫ (+16,0%)". Sổ tiết kiệm A: "▲ +2.000.000 ₫ (+1,0%)" (2 ÷ 208 = 0,96%). Cả hai không có dòng giá vốn bình quân.
- [ ] S-208 Vàng miếng, Sổ tiết kiệm D, Tiền chờ đầu tư: "Chưa có giá vốn…" kèm "Thêm giá vốn".
- [ ] S-208 Tài khoản Vietcombank, Căn hộ: không có phần "Lãi / lỗ".
- [ ] S-209:
  - Dòng phụ "… 3 / 6 tài sản trong danh mục có giá vốn."
  - Tổng "Chưa thực hiện +11.500.000 ₫" · "Đã thực hiện —".
  - Thứ tự nhóm và số:
    1. Tiền gửi: "Vốn 208.000.000 · Giá trị 210.000.000", "+2.000.000 (+1,0%)"
    2. Quỹ mở: "Vốn 50.000.000 · Giá trị 58.000.000", "+8.000.000 (+16,0%)"
    3. Cổ phiếu: "Vốn 12.750.000 · Giá trị 14.250.000", "+1.500.000 (+11,8%)"
  - Không có dòng "Tài sản đã ngừng theo dõi" (Sổ B không có lệnh bán).
- [ ] Đang ẩn số tiền: "+11,8%" vẫn hiện, số tiền là "•••".
- [ ] Thẻ "Giá vốn và giá trị hiện tại" của F-014 không còn trên S-202.
- [ ] Cổng xanh. Độ phủ đạt ngưỡng. Không log số tiền.
- [ ] Đã kiểm S-208, S-209 trên máy thật, chế độ sáng và tối (bản mẫu là HTML).

## Open Questions

**Đã chốt với chủ sản phẩm (2026-12-11):**
1. **Nhãn chuyển nội bộ (HP6).** Brief ghi nhãn "giá vốn chưa chính xác do có chuyển nội bộ". App không lưu lúc giá vốn được sửa, nên nhãn còn mãi kể cả sau khi đã sửa đúng giá vốn. Chủ sản phẩm chọn câu mềm "Có chuyển nội bộ ngày dd/MM/yyyy. Chuyển nội bộ không mang giá vốn theo, nên giá vốn có thể chưa chính xác." Không thêm cột lưu ngày sửa giá vốn.

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-11:**
2. **Tổng "Đã thực hiện" ở S-209 gồm cả tài sản đã ngừng theo dõi**, hiện thành dòng riêng ở cuối thẻ. Các tài sản này không có trong nhóm, vì nhóm chỉ gồm tài sản đang giữ.
3. **`WITHDRAW` không tính vào đã thực hiện.** Brief chỉ nói đến lệnh bán. Rút tiền khỏi sổ tiết kiệm chỉ giảm giá vốn theo tỉ lệ (T6).
4. **Lệnh bán chưa có giá vốn lúc bán** được bỏ khỏi tổng và ghi rõ số lệnh bị bỏ (HP5). Không có lệnh nào tính được thì hiện "—", không hiện 0.
5. **Bản mẫu chỉ cho "Sửa giá vốn" ở tài sản có chuyển nội bộ.** Các tài sản khác sửa giá vốn qua S6 như Phase 1.
6. **Dòng nguồn định giá** ghi "nhập tay" / "nhập từ CSV".

**Phụ thuộc:** F-101 (PS1), F-102 (S-202, thứ tự thẻ), F-002 (S6, S7), F-013 (T2, T4, T6, T9), F-014 (thẻ giá vốn bị thay).
