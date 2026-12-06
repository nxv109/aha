# Spec: F-010 — Biểu đồ lịch sử tổng tài sản

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-06 | Bản đầu, từ brief `docs/requirements/aha-wealth/brief.md` (rev 1, F-010, NFR Performance / Capacity / Accuracy), PRD (FR-01, FR-07), bản mẫu `Main.dc.html` (thẻ "Biến động") và vòng hỏi đáp đợt B (T1–T4, chủ sản phẩm chấp nhận cả 4 khuyến nghị; vòng 1 Q4 giữ nhãn "Tổng tài sản"). Chủ sản phẩm đã duyệt 2026-12-06, kèm các điểm tự điền |

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất của app (brief §3).

**Vì sao:** một mục tiêu của brief là "giữ lịch sử thay đổi giá trị theo thời gian". Excel hiện tại của chủ sở hữu không cho nhìn xu hướng. Các mốc định giá đã lưu đủ để vẽ tổng tài sản theo tháng. Brief F-010 (Must): hiển thị theo tháng; giá trị tại một thời điểm = tổng mốc định giá gần nhất (tính đến thời điểm đó) của các tài sản đang theo dõi tại thời điểm đó.

**User stories:**
- Là chủ sở hữu, ở Tổng quan tôi thấy tổng tài sản 12 tháng qua đi lên hay đi xuống, và tăng bao nhiêu.
- Là chủ sở hữu, tôi xem "Tất cả" để thấy từ lúc bắt đầu dùng app.
- Là chủ sở hữu, mới dùng app được một tháng thì biết cần thêm dữ liệu.

**Ngoài phạm vi spec này:**

| Phần | Để ở |
|---|---|
| Biểu đồ trong tab Lịch sử / Báo cáo | F-014 quyết (có thể dùng lại `WealthHistory` ở đây) |
| Chạm / kéo để xem từng tháng | Không làm (T4) |
| Kỳ 1T, 3T của bản mẫu | Bỏ (T3) |
| TWR, XIRR, hiệu suất | Brief §8: Phase 2 |
| "Tài sản ròng" | F-025 Won't (vòng 1 Q4) |

## Dữ liệu

**Không đổi database.** Thêm một truy vấn đọc: mọi mốc `(asset_id, valuation_date, value)` sắp theo `asset_id, valuation_date, created_at`, cùng `(id, status, stopped_at)` của mọi tài sản. Ở mức NFR Capacity (100 tài sản × 120 mốc) là khoảng 12.000 dòng.

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| W1 | **Các điểm:** mỗi tháng lịch một điểm, từ tháng của mốc định giá sớm nhất (của bất kỳ tài sản nào) đến tháng hiện tại. Không có mốc nào thì không có điểm. |
| W2 | **Thời điểm của điểm:** tháng đã qua là **ngày cuối tháng**; tháng hiện tại là **hôm nay** (múi giờ máy). |
| W3 | **Giá trị tại ngày `t`** = Σ, trên các tài sản được tính tại `t`, của `value` của mốc có `valuation_date` lớn nhất ≤ `t`. Hai mốc cùng ngày (không xảy ra theo V2 của F-006) thì lấy mốc `created_at` lớn hơn, như A8. |
| W4 | **Tài sản được tính tại `t`** khi: có ít nhất một mốc ≤ `t`, **và** không phải (`status = STOPPED` và ngày của `stopped_at` ≤ `t`). Tài sản ngừng rồi mở lại được tính như chưa từng ngừng, vì DB chỉ lưu một `stopped_at` (brief F-002: "không còn tính vào tổng từ ngày ngừng"). |
| W5 | **Điểm cuối = tổng tài sản hiện tại** (D1 của F-007). Có test kiểm hai số luôn bằng nhau. |
| W6 | **Kỳ:** "6 tháng" là 6 điểm cuối (tháng hiện tại và 5 tháng trước), "1 năm" là 12 điểm cuối, "Tất cả" là mọi điểm. Có ít điểm hơn kỳ thì hiện những điểm đang có. Mặc định "1 năm". |
| W7 | **Thay đổi trong kỳ** = điểm cuối − điểm đầu của kỳ đang xem. % = thay đổi ÷ điểm đầu, 1 chữ số thập phân, half-up. Điểm đầu bằng 0 thì không có %. Thay đổi bằng 0 thì "Không đổi". |
| W8 | **Ít hơn 2 điểm** (toàn bộ, không phải trong kỳ) thì không vẽ, hiện câu nhắc (xem Màn hình). |
| W9 | Tính trong `domain`, trên dispatcher nền (`@DefaultDispatcher` của F-007), là `Flow`: thêm / sửa / xoá mốc, ngừng / mở lại / xoá tài sản thì biểu đồ tự cập nhật. Tiền là `BigDecimal` tới hết phép tính; đổi sang `Float` chỉ khi tính toạ độ vẽ. |

## Màn hình

Câu chữ lấy từ bản mẫu `Main.dc.html` khi có, đổi "tài sản ròng" thành "tổng tài sản". Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Thẻ truyền `AhaRadius.card`, biểu đồ vẽ trên `surface` (token §3).

**Thẻ "Biến động tổng tài sản" trên S0** (F-007), giữa thẻ Tổng tài sản (và dải số liệu cũ của F-008) và thẻ Phân bổ. Bản mẫu: thẻ "Biến động tài sản ròng" trong `Main.dc.html`.
- Tiêu đề "Biến động tổng tài sản".
- Dòng phụ: "{nhãn kỳ} · {thay đổi}", trong đó:
  - Nhãn kỳ: "6 tháng qua" / "12 tháng qua" / "Từ MM/yyyy" (tháng của điểm đầu).
  - Thay đổi: "▲ +12.000.000 ₫ (+4,0%)" màu `gain`, "▼ −8.000.000 ₫ (−2,1%)" màu `loss`, "Không đổi" màu `onSurfaceVariant`. Mũi tên có kèm dấu nên không chỉ dựa vào màu.
- Nút chọn kỳ (nhóm "Chọn kỳ", chọn một): "6 tháng" | "1 năm" | "Tất cả".
- Biểu đồ đường, cao khoảng 140 dp:
  - Trục ngang chia đều theo tháng (điểm cũ nhất ở trái). Trục dọc từ nhỏ nhất đến lớn nhất của kỳ; bằng nhau thì đường nằm giữa.
  - Ba đường lưới ngang mờ, chấm tròn ở điểm cuối. Không có nhãn số trên trục, không bấm hay kéo được.
  - Màu đường `colorScheme.primary`, lưới `colorScheme.outlineVariant`.
  - Dùng chung cách vẽ với biểu đồ của F-006: đưa phần vẽ đường vào một `LineChart` trong `core/designsystem`, cho cả hai cùng dùng.
- Dưới biểu đồ: tháng của điểm đầu ở trái, tháng của điểm cuối ở phải (MM/yyyy).
- Dòng "Thấp nhất {min} · Cao nhất {max}" (`MoneyText`).
- Mô tả cho trình đọc màn hình: "Biểu đồ tổng tài sản {nhãn kỳ}, từ {giá trị đầu} đến {giá trị cuối}". Đang ẩn số tiền (F-009) thì chỉ còn "Biểu đồ tổng tài sản {nhãn kỳ}".
- **Ít hơn 2 điểm (W8):** giữ tiêu đề, bỏ nút chọn kỳ và biểu đồ, hiện "Cần ít nhất 2 tháng dữ liệu để vẽ biểu đồ." (`onSurfaceVariant`).
- **S0 trống** (không có tài sản đang theo dõi, F-007): không có thẻ này.
- Kỳ đang chọn lưu trong `SavedStateHandle` của `DashboardViewModel`: đi sang màn khác rồi quay lại vẫn giữ, mở lại app thì về "1 năm".

## Tech Stack

Như spec F-001. Không thêm thư viện: vẽ bằng Compose `Canvas`.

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
  domain/history/                → MonthlyPoint, WealthHistory (W1–W4), HistoryPeriod (W6), PeriodChange (W7),
                                   ObserveWealthHistoryUseCase (W9)
  domain/asset/                  → AssetRepository thêm observeValuationTimeline()
  data/asset/                    → AssetDao thêm truy vấn mốc + trạng thái tài sản; RoomAssetRepository
  core/designsystem/             → LineChart (tách từ ValuationChart của F-006)
  presentation/dashboard/        → WealthHistoryCard, chọn kỳ trong DashboardViewModel
  presentation/asset/detail/     → ValuationChart dùng LineChart
```

Mỗi file code dưới 200 dòng.

## Code Style

Như spec F-001 và F-007: tổng hợp trong use case, không trong ViewModel hay DAO.

```kotlin
object WealthHistory {
    /** W1–W4: one point per calendar month, the last one at [today]. */
    fun monthly(assets: List<AssetTimeline>, today: LocalDate): List<MonthlyPoint> {
        val first = assets.flatMap { it.valuations }.minOfOrNull { it.date } ?: return emptyList()
        return generateSequence(YearMonth.from(first)) { it.plusMonths(1) }
            .takeWhile { it <= YearMonth.from(today) }
            .map { month ->
                val at = if (month == YearMonth.from(today)) today else month.atEndOfMonth()
                MonthlyPoint(month, assets.filter { it.countedAt(at) }.sumOf { it.valueAt(at) })
            }
            .toList()
    }
}
```

`valueAt` dùng tìm kiếm nhị phân trên danh sách mốc đã sắp, để 100 tài sản × 120 tháng không thành bình phương số mốc.

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, đồng hồ giả | W1 tháng đầu từ mốc sớm nhất, không mốc → rỗng; W2 cuối tháng / hôm nay (tháng 2 năm nhuận, tháng 31 ngày); W3 lấy mốc gần nhất ≤ t, mốc sau t không tính; W4 tài sản tạo giữa chừng chỉ tính từ mốc đầu, tài sản ngừng ngày 15 thì không tính từ cuối tháng đó, mốc ghi lùi trước ngày tạo vẫn tính; W5 điểm cuối = D1; W6 cắt đúng 6 / 12 / tất cả, ít điểm hơn kỳ; W7 %, điểm đầu 0, không đổi; W8 |
| DAO | Room in-memory trên Robolectric | Truy vấn trả đủ mốc theo thứ tự; bộ 100 tài sản × 120 mốc chạy được và cho cùng kết quả như phép tính thuần |
| ViewModel | coroutines-test, Turbine | Đổi kỳ cập nhật dòng phụ; kỳ giữ qua `SavedStateHandle`; thêm mốc → điểm cuối đổi |
| UI | Compose UI Test trên Robolectric | Tiêu đề, ba nút kỳ, dòng phụ đúng chữ và màu; "Thấp nhất · Cao nhất"; mô tả cho trình đọc màn hình (cả khi ẩn số tiền); trạng thái "Cần ít nhất 2 tháng dữ liệu…" |
| Luồng (Hilt) | `@HiltAndroidTest` + `createAndroidComposeRule<MainActivity>` | S0 có thẻ khi đủ dữ liệu; thêm mốc ở S7 rồi quay lại → dòng thay đổi đổi theo |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain` và `data`: ≥ 90% dòng, ≥ 80% nhánh.
- Thời gian mở dashboard trên máy thật (≤ 2 s, NFR Performance) đo cùng mốc nghiệm thu các chức năng Must, với dữ liệu 100 × 120.

## Boundaries

- **Always:** như F-001 và F-007 · mọi số tiền qua `MoneyText` · tính trong `domain` ngoài luồng giao diện · điểm cuối khớp D1.
- **Ask first:** thêm bảng chụp số liệu theo tháng (cache) nếu đo trên máy không đạt 2 s · thêm thư viện biểu đồ · thêm chạm / kéo trên biểu đồ.
- **Never:** như F-001 và F-007 · gọi là "tài sản ròng" hay gọi thay đổi là "lãi" · dùng `Double`/`Float` trước khi tính xong số · tính tài sản đã ngừng theo dõi vào các tháng sau ngày ngừng.

## Success Criteria

Dữ liệu mẫu (hôm nay 05/12/2026, dựng trong test):

| Tài sản | Mốc | Ghi chú |
|---|---|---|
| Sổ tiết kiệm | 15/09/2026 200.000.000 · 20/11/2026 204.000.000 | |
| FPT | 10/10/2026 80.000.000 · 05/12/2026 90.000.000 | |
| Vàng | 01/09/2026 15.000.000 | Ngừng theo dõi 15/11/2026 |

Điểm mong đợi: 09/2026 = 215.000.000 · 10/2026 = 295.000.000 · 11/2026 = 284.000.000 (vàng đã ngừng, sổ 204) · 12/2026 = 294.000.000.

- [ ] S0 có thẻ "Biến động tổng tài sản", kỳ "1 năm", dòng phụ "12 tháng qua · ▲ +79.000.000 ₫ (+36,7%)" (215 → 294 triệu, vì chỉ có 4 điểm).
- [ ] "Thấp nhất 215.000.000 ₫ · Cao nhất 295.000.000 ₫"; nhãn "09/2026" ở trái, "12/2026" ở phải.
- [ ] Điểm cuối 294.000.000 ₫ bằng "Tổng tài sản" ở thẻ trên.
- [ ] Chọn "Tất cả" → dòng phụ "Từ 09/2026 · ▲ +79.000.000 ₫ (+36,7%)".
- [ ] Cài mới, thêm một tài sản hôm nay → thẻ hiện "Cần ít nhất 2 tháng dữ liệu để vẽ biểu đồ.", không có nút kỳ.
- [ ] Sửa mốc 20/11 của sổ tiết kiệm thành 200.000.000 → điểm 11/2026 thành 280.000.000.
- [ ] Đang ẩn số tiền: dòng phụ còn "12 tháng qua · ▲ +36,7%", "Thấp nhất •••••• ₫ · Cao nhất •••••• ₫", đường vẫn vẽ.
- [ ] Biểu đồ của S7 (F-006) vẫn đúng sau khi tách `LineChart`.
- [ ] Cổng (spotless, test, Kover, lint, build) xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.
- [ ] Database không đổi version; không log số tiền.
- [ ] Đã kiểm trên máy thật ở chế độ sáng và tối (bản mẫu là HTML).

## Open Questions

**Đã chốt trong vòng hỏi đáp (2026-12-06), lệch bản mẫu:**
1. Kỳ "6 tháng" / "1 năm" / "Tất cả", mặc định 1 năm; bỏ 1T, 3T (bản mẫu có 1T, 3T, dữ liệu không theo tháng).
2. Một điểm mỗi tháng (cuối tháng, tháng hiện tại là hôm nay).
3. "Tổng tài sản" thay "tài sản ròng".
4. Không chạm / kéo trên biểu đồ.
5. Tài sản ngừng rồi mở lại được tính như chưa từng ngừng.

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-06:**
1. Tách `LineChart` dùng chung với biểu đồ F-006.
2. Nhãn kỳ "Từ MM/yyyy" cho "Tất cả"; mũi tên ▲ / ▼ kèm dấu.
3. Câu "Cần ít nhất 2 tháng dữ liệu để vẽ biểu đồ."
4. Kỳ đang chọn không nhớ qua lần mở app.
5. Không có bảng cache theo tháng; chỉ thêm khi đo trên máy không đạt (Ask first).

**Phụ thuộc:** S0 của F-007; `ValuationChart` của F-006 (đã merge vào `upstream/main` qua PR #5); ẩn số tiền (F-009) cho mô tả cho trình đọc màn hình.
