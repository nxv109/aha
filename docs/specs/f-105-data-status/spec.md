# Spec: F-105 — Trạng thái dữ liệu

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-11 | Bản đầu. Nguồn: brief `docs/requirements/aha-portfolio-analytics/brief.md` (rev 1; F-105, D-205, anti-goal §2, NFR Explainability); PRD Phase 2.0 (FR-11, FR-12, §5.2); spec F-101 (PS1–PS8), F-102 (PD2, GS2, GS3), F-008 (S1, S2); bản mẫu S-201, S-202, S-203 trên canvas. Chủ sản phẩm đã duyệt 2026-12-11, kèm các điểm tự điền |

## Objective

**Người dùng:** chủ sở hữu (brief §3).

**Vì sao:** anti-goal lớn nhất của Phase 2 là một con số sai mà trông chắc chắn (brief §2). Ví dụ:
- Vàng chưa cập nhật giá hai tháng, nên "kiếm được" thiếu phần vàng lên giá.
- Một sổ mới mở bị tính là tiền bỏ thêm mà chủ sở hữu không biết.

Mỗi chỉ số Phase 2 cần đi kèm lời nói rõ: dữ liệu thiếu gì, cũ ở đâu, và chỉ số nào bị ảnh hưởng. Khối "Độ tin cậy của số liệu" thay cho dòng lưu ý chung chung "không phải báo cáo hiệu suất đầu tư" của F-014.

**User stories:**
- Là chủ sở hữu, tôi thấy "14,7% giá trị đang là số liệu cũ" ngay dưới số "kiếm được" ở Tổng quan, nên biết con số này chưa tính phần vàng lên giá.
- Là chủ sở hữu, tôi mở "Cách tính" và thấy chính xác tài sản nào cũ, cũ bao nhiêu ngày, và nhóm nào không được tính.

**Màn hình** (canvas: <https://claude.ai/artifact/6ZQA7qLJ3UfUSeh2BEPgC1#page-phase-2>):

| Mã | Phần thuộc F-105 | Bản mẫu |
|---|---|---|
| S-201 | Dòng số liệu cũ trong thẻ "Phần đầu tư" | `S201Dashboard.dc.html` |
| S-202 | Thẻ "Độ tin cậy của số liệu"; bỏ dòng lưu ý của F-014 | `S202Analytics.dc.html` |
| S-203 | Thẻ "Số liệu cũ ở cuối kỳ", "Số liệu cũ ở đầu kỳ", "Không tính vào danh mục" | `S203CalcDetail.dc.html` |

**Ngoài phạm vi:**

| Phần | Để ở đâu / lý do |
|---|---|
| Lý do "chưa tính được" của "kiếm được" | F-102 GS2 (F-105 chỉ không lặp lại) |
| Lý do "chưa tính được" của XIRR | F-107 |
| Nhãn "giá vốn chưa chính xác do có chuyển nội bộ" | F-106 |
| Trạng thái "ước tính", "người dùng xác nhận" của PRD FR-11 | Phase 1 chỉ có nguồn `MANUAL` / `CSV_IMPORT`, không có cờ ước tính. Không thêm |
| Cảnh báo giới hạn L1–L3 của F-101 | F-101: đã biết, không cảnh báo |
| Ngưỡng số liệu cũ, màn chỉnh ngưỡng | F-008, giữ nguyên |

## Dữ liệu

Không đổi database. Spec này đọc `PortfolioLedger` (PS10) và `asset_category.stale_after_days` (F-008).

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| DS1 | **Trạng thái dữ liệu** là một phần của kết quả mỗi chỉ số (GS3 của F-102). Nó được tính bằng một hàm riêng `DataStatus.of(ledger, period)`, không phụ thuộc phép tính tiền (PRD FR-11: kiểm được chất lượng dữ liệu độc lập với phép tính). Nó gồm các mục DS2–DS6, mỗi mục kèm danh sách chỉ số bị ảnh hưởng. |
| DS2 | **Số liệu cũ tại một mốc x** (x là s hoặc e của kỳ). Với mỗi tài sản tạo nên PS3(x), tuổi = x − ngày của mốc được dùng, tính bằng ngày lịch. Tài sản là **cũ** khi tuổi > `stale_after_days` của nhóm, cùng phép so sánh với S2 của F-008 nhưng tính theo ngày x thay vì hôm nay. % cũ = tổng giá trị tài sản cũ ÷ PS3(x), làm tròn một chữ số thập phân, half-up (`SharePercent`). PS3(x) = 0 thì không có %. Ảnh hưởng: Kiếm được, Lợi nhuận bình quân năm (F-107), Danh mục và tiền đã bỏ vào (F-110). |
| DS3 | **Tài sản bắt đầu / ngừng theo dõi trong kỳ:** các tài sản sinh ra dòng PS6 / PS7 trong (s, e]. Đây là thông tin, không phải lỗi. Ảnh hưởng: Kiếm được, Lợi nhuận bình quân năm. |
| DS4 | **Tài sản chưa có giá vốn:** tài sản `TRACKED` thuộc danh mục có `cost_basis = null`, tính tại hôm nay, không theo kỳ. Ảnh hưởng: Lãi / lỗ theo tài sản (F-106); trước khi có F-106 là bảng giá vốn của F-014. **Không** ảnh hưởng Kiếm được. |
| DS5 | **Nhóm không tính vào danh mục:** các nhóm có `counts_as_investment = 0` và có ít nhất một tài sản được tính tại e (PS2). Mỗi nhóm kèm số tài sản đó. Tổng giá trị nằm ngoài danh mục = tổng giá trị mốc gần nhất ≤ e của các tài sản này. Đây là thông tin. |
| DS6 | **Kỳ bị cắt (PD2)** và **kỳ chưa tính được (GS2)** nằm trong trạng thái dữ liệu để mọi chỉ số đọc chung. Trên màn hình, hai mục này hiện ở khối Kỳ và thẻ "Đầu tư kiếm được" của F-102, không lặp lại trong thẻ "Độ tin cậy của số liệu". Khi GS2, thẻ này bỏ các mục theo kỳ (DS2, DS3), chỉ còn DS4 và DS5. |
| DS7 | **Mức:** DS2 là **cảnh báo** (màu `warning`). DS3, DS4, DS5 là **thông tin** (màu `onSurfaceVariant`). Thứ tự hiện: DS2, DS3, DS4, DS5. Không có mục nào thì hiện "Không thấy vấn đề nào với số liệu của kỳ này." |
| DS8 | **Bỏ mục của brief** "tài sản mới có giao dịch nạp / mua cùng ngày với mốc đầu tiên (có thể bị tính hai lần)". PS6 của F-101 đã trừ các giao dịch đó khỏi khoản nạp ngầm, nên không còn tính hai lần. |
| DS9 | **"Ảnh hưởng"** chỉ liệt kê chỉ số đã có trong app; chức năng chưa làm thì không nêu tên. Tính chung một lượt với F-102 trên dispatcher nền; là `Flow`, tự cập nhật như GS5. |

## Màn hình

Câu chữ lấy từ bản mẫu. Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Cảnh báo dùng `AhaTheme.extendedColors.warning`; thông tin dùng `colorScheme.onSurfaceVariant`. Mỗi mục có biểu tượng, nên không chỉ dựa vào màu. Thẻ truyền `AhaRadius.card`. Khi đang ẩn số tiền (F-009), số tiền hiện "•••", còn %, số ngày và số tài sản vẫn hiện.

**S-201 — dòng số liệu cũ** (trong thẻ "Phần đầu tư" của F-102, dưới hai dòng nhãn – số).
- Chỉ hiện khi % cũ tại e > 0 (DS2, kỳ "Lần trước").
- Nội dung: biểu tượng cảnh báo, "**{x}% giá trị** đang là số liệu cũ".

**S-202 — thẻ "Độ tin cậy của số liệu"** (vị trí 4 theo F-102). Mỗi mục gồm biểu tượng, dòng chính đậm và dòng phụ:
- **DS2** (khi có tài sản cũ tại e):
  - Dòng chính: "{x}% giá trị đang là số liệu cũ".
  - Dòng phụ: "{n} tài sản quá ngưỡng của nhóm. Số cuối kỳ có thể lệch giá thật. Ảnh hưởng: {danh sách}."
  - Nếu đầu kỳ cũng có tài sản cũ, thêm vào dòng phụ: "Đầu kỳ: {y}% ({m} tài sản)."
  - Chỉ đầu kỳ có tài sản cũ: dòng chính là "{y}% giá trị đầu kỳ là số liệu cũ", dòng phụ là "{m} tài sản quá ngưỡng của nhóm. Số đầu kỳ có thể lệch giá thật. Ảnh hưởng: {danh sách}."
  - Chạm → S-203.
- **DS3:**
  - Dòng chính: "{a} tài sản mới, {b} tài sản ngừng theo dõi trong kỳ". Vế bằng 0 thì bỏ.
  - Dòng phụ: "Giá trị ban đầu tính là nạp, giá trị lúc ngừng tính là rút. Xem trong "Xem cách tính"."
  - Chạm → S-203.
- **DS4:**
  - Dòng chính: "{n} tài sản chưa có giá vốn".
  - Dòng phụ: "Không ảnh hưởng Kiếm được. Ảnh hưởng: bảng giá vốn bên dưới." Khi có F-106: "… Ảnh hưởng: Lãi / lỗ theo tài sản."
- **DS5:**
  - Dòng chính: "Không tính: {nhóm 1}, {nhóm 2}…" (theo `sortOrder`).
  - Dòng phụ: "Nhóm tắt "Tính vào phần đầu tư". {tổng} nằm ngoài danh mục."
  - Chạm → S8 của F-004 (Nhóm tài sản).
- Danh sách ảnh hưởng ghép bằng ", ", theo tên chỉ số trên màn: "Kiếm được", "Lợi nhuận bình quân năm", "Biểu đồ danh mục".
- **Bỏ dòng lưu ý** ở đầu H-S2 của F-014 ("Đây là số liệu quản lý để bạn tự theo dõi, không phải báo cáo hiệu suất đầu tư…"). Thẻ này thay cho dòng đó.

**S-203 — ba thẻ cuối màn "Cách tính"** (sau thẻ "Rút ra" của F-102):
- **"Số liệu cũ ở cuối kỳ"** (chỉ khi DS2 tại e có tài sản):
  - Mỗi tài sản một dòng, xếp theo giá trị giảm dần: "{tài sản} · {tuổi} ngày", dòng phụ "Mốc dd/MM/yyyy · ngưỡng {n} ngày", bên phải là giá trị.
  - Chạm → S7.
- **"Số liệu cũ ở đầu kỳ"** (chỉ khi DS2 tại s có tài sản): cùng cách trình bày.
- **"Không tính vào danh mục"** (chỉ khi DS5 có nhóm): "{Nhóm} ({n} tài sản), {Nhóm} ({n} tài sản). Đổi ở Cài đặt › Nhóm tài sản › "Tính vào phần đầu tư"." Chạm → S8 của F-004.
- Dòng "Cuối kỳ" của thẻ "Giá trị danh mục" (F-102) thêm "· {m} tài sản là số liệu cũ (xem dưới)" khi m > 0. Dòng "Đầu kỳ" cũng thêm như vậy khi đầu kỳ có tài sản cũ.

## Tech Stack

Như F-101. Không thêm thư viện.

## Commands

```
Test một package:  ./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.analytics.*"
Cổng trước PR:     ./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug :app:minifyReleaseWithR8
```

## Project Structure

```
app/src/main/java/com/aha/wealth/
  domain/analytics/                   → DataStatus (DS1), DataStatusRules (DS2–DS6), StaleAt (DS2), AffectedMetric
  domain/stale/                       → StaleRule dùng lại cho DS2 (thêm tham số ngày mốc thay cho hôm nay nếu cần)
  presentation/dashboard/             → dòng số liệu cũ trong InvestmentCard (S-201)
  presentation/history/report/        → DataStatusCard (S-202); bỏ dòng lưu ý của F-014 trong ReportsSection
  presentation/analytics/calculation/ → StaleSection, ExcludedGroupsSection (S-203)
```

Mỗi file code dưới 200 dòng.

## Code Style

Như F-101.

```kotlin
/** DS2: the stale share of the portfolio value on [day], measured against [day] rather than today. */
fun staleAt(value: PortfolioValueOn, day: LocalDate): StaleAt? {
    val stale = value.assets.filter { ChronoUnit.DAYS.between(it.valuationDate, day) > it.staleAfterDays }
    if (stale.isEmpty()) return null
    return StaleAt(day, stale, percent = SharePercent.of(stale.sumOf { it.value }, value.total))
}
```

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, `PortfolioFixtureA` | DS2 tuổi đúng bằng ngưỡng (không cũ), hơn một ngày (cũ), ngưỡng 365 của `bond` / `real_estate`, theo ngày mốc chứ không theo hôm nay, PS3(x) = 0 · DS3 đếm tài sản mới / ngừng · DS4 chỉ `TRACKED` trong danh mục, không theo kỳ · DS5 nhóm không có tài sản được tính tại e thì không hiện, tổng giá trị · DS6 khi GS2 chỉ còn DS4, DS5 · DS7 thứ tự và mức · DS9 danh sách ảnh hưởng theo chức năng đang có |
| ViewModel | coroutines-test, Turbine | Đổi kỳ đổi DS2 / DS3; thêm mốc mới cho tài sản cũ → mục DS2 biến mất |
| UI | Compose UI Test trên Robolectric | S-201 có / không có dòng cũ · S-202 từng mục, câu "Đầu kỳ: …", trường hợp chỉ đầu kỳ cũ, không có mục nào, không còn dòng lưu ý F-014, ẩn số tiền · S-203 ba thẻ hiện / ẩn đúng, thứ tự theo giá trị |
| Luồng (Hilt) | `@HiltAndroidTest` + `createAndroidComposeRule<MainActivity>` | Chạm mục DS5 → S8 Nhóm tài sản; chạm mục DS2 → S-203 |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain/analytics`: ≥ 90% dòng, ≥ 80% nhánh.

## Boundaries

- **Always:** mỗi mục nói rõ chỉ số bị ảnh hưởng · tính trạng thái độc lập với phép tính tiền (DS1) · tuổi tính theo ngày mốc của kỳ.
- **Ask first:** thêm mục mới (ví dụ chuyển nội bộ, nguồn `CSV_IMPORT`) · đổi ngưỡng số liệu cũ (thuộc F-008) · ẩn chỉ số chỉ vì có số liệu cũ.
- **Never:** hiện số khi chỉ số chưa tính được (GS2) · thay giá trị cũ bằng giá đoán · log số tiền hay tên tài sản.

## Success Criteria

Dùng bộ dữ liệu mẫu A của F-101 (kèm cột giá vốn), hôm nay là 15/12/2026, kỳ "Lần trước" (10/11 → 10/12/2026).

Số tính tay:
- Vàng miếng có mốc duy nhất ngày 02/10/2026; nhóm Vàng có ngưỡng 35 ngày.
- Tại e = 10/12, tuổi là 69 ngày > 35, nên cũ: 60.000.000 ÷ 407.500.000 = 14,72%, hiển thị **14,7%**.
- Tại s = 10/11, tuổi là 39 ngày > 35, nên cũ: 60.000.000 ÷ 389.000.000 = 15,42%, hiển thị **15,4%**.
- Các tài sản khác có mốc 10/11, 01/12 hoặc 10/12, đều trong ngưỡng.

- [ ] S-201 có dòng "**14,7% giá trị** đang là số liệu cũ".
- [ ] Thẻ "Độ tin cậy của số liệu" ở S-202 có đúng bốn mục, theo thứ tự:
  1. "14,7% giá trị đang là số liệu cũ" / "1 tài sản quá ngưỡng của nhóm. Số cuối kỳ có thể lệch giá thật. Ảnh hưởng: Kiếm được. Đầu kỳ: 15,4% (1 tài sản)."
  2. "1 tài sản mới, 1 tài sản ngừng theo dõi trong kỳ" (Sổ tiết kiệm D, Sổ tiết kiệm B).
  3. "3 tài sản chưa có giá vốn" (Vàng miếng, Sổ tiết kiệm D, Tiền chờ đầu tư – Công ty CK B) / "Không ảnh hưởng Kiếm được. Ảnh hưởng: bảng giá vốn bên dưới."
  4. "Không tính: Tiền mặt, Bất động sản" / "Nhóm tắt "Tính vào phần đầu tư". 2.540.000.000 ₫ nằm ngoài danh mục." (40.000.000 + 2.500.000.000)
- [ ] Dòng lưu ý "không phải báo cáo hiệu suất đầu tư" của F-014 không còn trên S-202.
- [ ] S-203:
  - Dòng "Cuối kỳ · 10/12/2026 · 6 tài sản · 1 tài sản là số liệu cũ (xem dưới)".
  - Thẻ "Số liệu cũ ở cuối kỳ" có "Vàng miếng · 69 ngày" / "Mốc 02/10/2026 · ngưỡng 35 ngày" / 60.000.000 ₫.
  - Thẻ "Số liệu cũ ở đầu kỳ" có "Vàng miếng · 39 ngày".
  - Thẻ "Không tính vào danh mục": "Tiền mặt (1 tài sản), Bất động sản (1 tài sản). Đổi ở Cài đặt › Nhóm tài sản › "Tính vào phần đầu tư"."
- [ ] Kỳ "Toàn bộ" (10/10 → 10/12): tại 10/10, Vàng miếng mới 8 ngày tuổi, nên không có "Đầu kỳ: …" và không có thẻ "Số liệu cũ ở đầu kỳ".
- [ ] Thêm mốc Vàng miếng ngày 10/12/2026 → không còn mục số liệu cũ ở cuối kỳ, và dòng ở S-201 biến mất.
- [ ] Cài mới, mới có một lượt cập nhật (GS2): thẻ chỉ còn mục giá vốn và mục nhóm không tính, nếu có.
- [ ] Không có mục nào → "Không thấy vấn đề nào với số liệu của kỳ này."
- [ ] Đang ẩn số tiền: "14,7%" vẫn hiện; "2.540.000.000 ₫" thành "•••".
- [ ] Cổng xanh. Không log số tiền hay tên tài sản.
- [ ] Đã kiểm S-201, S-202, S-203 trên máy thật, chế độ sáng và tối (bản mẫu là HTML).

## Open Questions

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-11:**
1. **Tuổi của số liệu tính theo ngày mốc của kỳ (s, e),** không theo hôm nay như F-008. Vì vậy "14,7% đang là số liệu cũ" ở S-201 có thể khác % số liệu cũ ở màn F-008 khi hôm nay đã qua ngày cập nhật vài ngày.
2. **Đo cả đầu kỳ.** Số liệu cũ ở đầu kỳ cũng làm lệch "kiếm được". Trên S-202 nó thành vế "Đầu kỳ: …" của cùng mục; trên S-203 nó có thẻ riêng, chỉ hiện khi có tài sản cũ.
3. **Bỏ mục "có thể bị tính hai lần" của brief** (DS8), vì PS6 đã xử lý.
4. **Kỳ bị cắt và chưa đủ lượt cập nhật** không lặp lại trong thẻ, vì khối Kỳ và thẻ "kiếm được" của F-102 đã nói.
5. **% hiển thị một chữ số thập phân** ("14,7%"), như `SharePercent` của F-008. Bản mẫu ghi số tròn ("18%").
6. **Câu chữ không có trong bản mẫu:** trạng thái không có mục nào, câu "Đầu kỳ: …", thẻ "Số liệu cũ ở đầu kỳ", dòng phụ "Mốc … · ngưỡng … ngày".
7. **Chạm mục** DS2 / DS3 mở S-203; chạm mục DS5 mở S8 của F-004.

**Phụ thuộc:** F-101 (PS1–PS8), F-102 (PD2, GS2, GS3, S-201–S-203), F-008 (`stale_after_days`, S2, `SharePercent`), F-004 (S8), F-014 (H-S2).
