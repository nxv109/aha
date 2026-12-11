# Spec: F-109 — Mức độ tập trung

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-11 | Bản đầu. Nguồn: brief `docs/requirements/aha-portfolio-analytics/brief.md` (rev 1; F-109 Could, §1 "dồn vào vài tài sản hay một nền tảng"); PRD Phase 2.0 (FR-08); spec F-101 (audit: account = nền tảng, mỗi tài sản luôn có mốc), F-102, F-007 (D4, D5); bản mẫu S-213 trên canvas. Chủ sản phẩm đã duyệt 2026-12-11, kèm các điểm tự điền |

## Objective

**Người dùng:** chủ sở hữu (brief §3).

**Vì sao:** brief §1 ghi câu hỏi "có thì tốt": danh mục có đang dồn vào vài tài sản hay vào một nền tảng không. Thẻ này trả lời bằng ba con số dễ đọc: 5 tài sản lớn nhất chiếm bao nhiêu % danh mục, đó là những tài sản nào, và mỗi nền tảng giữ bao nhiêu %. Thẻ chỉ mô tả cấu trúc danh mục, không dự báo rủi ro (PRD FR-08).

**User stories:**
- Là chủ sở hữu, tôi thấy 5 tài sản lớn nhất chiếm 96,5% danh mục, riêng Sổ tiết kiệm A đã chiếm 51,5%.
- Là chủ sở hữu, tôi thấy Ngân hàng A giữ 63,8% danh mục, và cân nhắc có nên để quá nửa danh mục ở một ngân hàng không.

**Màn hình** (canvas: <https://claude.ai/artifact/6ZQA7qLJ3UfUSeh2BEPgC1#page-phase-2>):

| Mã | Màn | Bản mẫu | Từ đâu → đi đâu |
|---|---|---|---|
| S-213 | Lịch sử › Báo cáo, thẻ "Mức độ tập trung" | `S213Concentration.dc.html` | Chạm một tài sản → S7 · chạm một nền tảng → màn chi tiết nền tảng (F-001) |

**Ngoài phạm vi:**

| Phần | Để ở đâu / lý do |
|---|---|
| Tỷ trọng theo nhóm | Đã có ở S-211 (F-108) và phân bổ theo nhóm ở S0 (F-007 D3); thẻ này không lặp lại |
| Theo ngành, tổ chức phát hành, quốc gia, tiền tệ | PRD FR-08, brief §8: không có dữ liệu, Phase 2.1 |
| Chỉ số HHI, ngưỡng cảnh báo tập trung | PRD FR-08: chỉ mô tả, không dự báo |
| Tập trung theo kỳ | Thẻ dùng giá trị hiện tại |

## Dữ liệu

Không đổi database. Đọc `PortfolioLedger` của F-101 (PS10) và bảng `platform` (tên nền tảng).

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| CN1 | **Tập tài sản:** các tài sản thuộc danh mục (PS1 của F-101) được tính hôm nay (PS2). Giá trị mỗi tài sản là mốc gần nhất ≤ hôm nay, cũng là giá trị hiện tại; tổng của chúng là giá trị danh mục hôm nay (PS3). Mỗi tài sản luôn có ít nhất một mốc (audit F-101), nên không có trường hợp "chưa định giá". Tài sản có giá trị 0 vẫn được tính, với tỷ trọng 0%. |
| CN2 | **Tài sản lớn nhất:** xếp tài sản theo giá trị giảm dần; bằng nhau thì theo tên (`Collator` tiếng Việt). Lấy k = min(5, số tài sản). Tỷ trọng của mỗi tài sản = giá trị ÷ giá trị danh mục. |
| CN3 | **Tỷ trọng của k tài sản lớn nhất** = tổng giá trị của k tài sản ÷ giá trị danh mục. Tính trên tổng giá trị, **không** cộng các % đã làm tròn. |
| CN4 | **Theo nền tảng:** gom tài sản ở CN1 theo `platformId`. Mỗi nền tảng có tổng giá trị và tỷ trọng. Xếp theo tổng giảm dần; bằng nhau thì theo tên (`Collator` tiếng Việt), như F-007 D4. Nền tảng đã lưu trữ vẫn hiện nếu còn giữ tài sản thuộc CN1. |
| CN5 | Mọi % là `BigDecimal`, hiển thị 1 chữ số thập phân half-up (`SharePercent`). Các % làm tròn riêng nên tổng có thể lệch 100,0% (F-007 D5). |
| CN6 | Giá trị danh mục bằng 0, hoặc danh mục không có tài sản nào ở CN1: thẻ hiện trạng thái CN-E1, không hiện %. |
| CN7 | Tính trong `domain`, Kotlin thuần, trên dispatcher nền, là `Flow`. Không theo kỳ đang chọn ở S-202 (PD7 của F-102 không áp dụng). Không log số tiền hay tên tài sản. |

## Màn hình

Câu chữ lấy từ bản mẫu. Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Thẻ truyền `AhaRadius.card`. Số tiền qua `MoneyText`. Khi ẩn số tiền (F-009), số tiền hiện "•••" còn % vẫn hiện.

**S-213 — Thẻ "Mức độ tập trung"** (vị trí 7 trong thứ tự thẻ của S-202, F-102).
- Đầu thẻ: tiêu đề "Mức độ tập trung"; dòng phụ "Dùng giá trị hiện tại, không theo kỳ đang chọn."
- **Số chính:** dòng nhãn "{k} tài sản lớn nhất chiếm" (k = 5 khi có ≥ 5 tài sản), số "{x,x}% danh mục" kiểu `AmountLarge`. Dưới số là một thanh ngang thể hiện phần {x,x}%, màu `primary` trên nền `surfaceVariant`.
- **Mục "Tài sản lớn nhất"** (tiêu đề nhỏ): k dòng, mỗi dòng gồm:
  - Số thứ tự 1…k.
  - Tên tài sản; dòng phụ "{nền tảng} · {nhóm}".
  - Bên phải: "{y,y}%" và dòng dưới là giá trị.
  - Chạm → S7 của tài sản.
- **Mục "Theo nền tảng"** (tiêu đề nhỏ): mỗi nền tảng một dòng gồm tên, "{z,z}%", giá trị, và một thanh ngang tỷ lệ với %. Chạm → màn chi tiết nền tảng (F-001).
- Dòng `onSurfaceVariant`: "Theo nhóm: xem thẻ "Tỷ trọng mục tiêu" hoặc Phân bổ ở Tổng quan."
- Chân thẻ (`onSurfaceVariant`): "Mô tả cấu trúc danh mục, không phải dự báo rủi ro."
- **CN-E1:** "Danh mục chưa có giá trị để xem mức độ tập trung." Không có hai mục danh sách.
- Mô tả cho trình đọc màn hình của số chính: "{k} tài sản lớn nhất chiếm {x} phần trăm danh mục". Mỗi dòng danh sách đọc tên, nền tảng, nhóm, %, rồi số tiền (bỏ số tiền khi ẩn số tiền).

## Tech Stack

Như F-101. Không thêm thư viện; thanh ngang vẽ bằng `Box` hoặc `LinearProgressIndicator` theo theme.

## Commands

```
Test một package:  ./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.analytics.concentration.*"
Cổng trước PR:     ./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug :app:minifyReleaseWithR8
```

## Project Structure

```
app/src/main/java/com/aha/wealth/
  domain/analytics/concentration/ → Concentration (CN1–CN6), ObserveConcentrationUseCase (CN7)
  presentation/history/report/    → ConcentrationCard (S-213)
```

## Code Style

Như F-101.

```kotlin
/** CN2, CN3: the k largest holdings and their share of the portfolio, summed before rounding. */
fun topHoldings(holdings: List<Holding>, total: BigDecimal, collator: Collator): TopHoldings {
    val top = holdings.sortedWith(compareByDescending<Holding> { it.value }.thenBy(collator) { it.name }).take(TOP)
    val share = top.sumOf { it.value }.divide(total, MathContext.DECIMAL128)
    return TopHoldings(top, share)
}
```

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, `PortfolioFixtureA` | CN1 bỏ tài sản ngoài danh mục và tài sản đã ngừng, tính tài sản giá trị 0 · CN2 bằng giá trị thì theo tên, ít hơn 5 tài sản · CN3 tính trên tổng, khác tổng các % đã làm tròn · CN4 gom nền tảng, bằng nhau theo tên, nền tảng đã lưu trữ · CN5 half-up · CN6 danh mục trống |
| ViewModel | coroutines-test, Turbine | Đổi giá trị một tài sản hoặc tắt công tắc nhóm → thẻ đổi; không đổi khi đổi kỳ S-202 |
| UI | Compose UI Test trên Robolectric | Số chính và nhãn k; danh sách tài sản và nền tảng; dòng trỏ sang theo nhóm; chân thẻ; CN-E1; ẩn số tiền vẫn có %; mô tả cho trình đọc màn hình |
| Luồng (Hilt) | `@HiltAndroidTest` | Chạm tài sản trong S-213 → S7 của tài sản đó |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain/analytics/concentration`: ≥ 90% dòng, ≥ 80% nhánh.

## Boundaries

- **Always:** phạm vi và giá trị lấy qua `domain/portfolio` (F-101) · luôn có câu "Mô tả cấu trúc danh mục, không phải dự báo rủi ro."
- **Ask first:** thêm ngưỡng cảnh báo hay chỉ số HHI · thêm chiều theo ngành / tổ chức phát hành.
- **Never:** suy ra dữ liệu không có (ngành, quốc gia) · gọi đây là mức rủi ro · tô màu lãi / lỗ cho %.

## Success Criteria

Dùng bộ dữ liệu mẫu A của F-101, hôm nay 10/12/2026, với nền tảng gán như sau (bộ A chưa ghi nền tảng):

| Tài sản | Nền tảng | Nhóm | Giá trị |
|---|---|---|---|
| Sổ tiết kiệm A | Ngân hàng A | Tiền gửi | 210.000.000 |
| Sổ tiết kiệm D | Ngân hàng A | Tiền gửi | 50.000.000 |
| Quỹ mở C | Ứng dụng quỹ C | Quỹ mở | 58.000.000 |
| Cổ phiếu ABC | Công ty CK B | Cổ phiếu | 14.250.000 |
| Tiền chờ đầu tư – Công ty CK B | Công ty CK B | Tài sản khác | 15.250.000 |
| Vàng miếng | Cất giữ tại nhà | Vàng | 60.000.000 |
| Tài khoản Vietcombank | Vietcombank | Tiền mặt (ngoài danh mục) | 40.000.000 |
| Căn hộ | Cất giữ tại nhà | Bất động sản (ngoài danh mục) | 2.500.000.000 |

Giá trị danh mục 407.500.000 ₫.

- [ ] Số chính: "5 tài sản lớn nhất chiếm 96,5% danh mục" (393.250.000 ÷ 407.500.000 = 96,503…%). Cộng các % đã làm tròn chỉ ra 96,4%, nên test bắt được nếu code cộng sai cách.
- [ ] "Tài sản lớn nhất":
  1. Sổ tiết kiệm A · Ngân hàng A · Tiền gửi · 51,5% · 210.000.000 ₫
  2. Vàng miếng · Cất giữ tại nhà · Vàng · 14,7% · 60.000.000 ₫
  3. Quỹ mở C · Ứng dụng quỹ C · Quỹ mở · 14,2% · 58.000.000 ₫
  4. Sổ tiết kiệm D · Ngân hàng A · Tiền gửi · 12,3% · 50.000.000 ₫
  5. Tiền chờ đầu tư – Công ty CK B · Công ty CK B · Tài sản khác · 3,7% · 15.250.000 ₫
  - Cổ phiếu ABC (3,5%) không nằm trong danh sách.
- [ ] "Theo nền tảng":
  - Ngân hàng A 63,8% · 260.000.000 ₫
  - Cất giữ tại nhà 14,7% · 60.000.000 ₫ (không gồm Căn hộ, vì Căn hộ ngoài danh mục)
  - Ứng dụng quỹ C 14,2% · 58.000.000 ₫
  - Công ty CK B 7,2% · 29.500.000 ₫
  - Không có Vietcombank.
- [ ] Ngừng theo dõi Sổ tiết kiệm D, Tiền chờ đầu tư và Cổ phiếu ABC → còn 3 tài sản (328.000.000 ₫): "3 tài sản lớn nhất chiếm 100,0% danh mục".
- [ ] Đổi kỳ ở S-202 → thẻ không đổi.
- [ ] Đang ẩn số tiền: % vẫn hiện, số tiền là "•••".
- [ ] Cổng xanh; không log số tiền hay tên tài sản.
- [ ] Đã kiểm S-213 trên máy thật, chế độ sáng và tối (bản mẫu là HTML).

## Open Questions

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-11:**
1. **Bỏ dòng "1 tài sản chưa có định giá … không coi là 0" của bản mẫu.** Phase 1 luôn tạo mốc đầu tiên cùng tài sản và không xoá được mốc cuối, nên trường hợp này không xảy ra. Tài sản giá trị 0 tính là 0%. Đây là lệch so với brief F-109 ("tài sản chưa có định giá hiện riêng") vì brief viết theo PRD, chưa đối chiếu dữ liệu Phase 1.
2. **Không lặp lại tỷ trọng theo nhóm**, chỉ trỏ sang S-211 và Phân bổ ở S0. Brief F-109 có nêu "theo nhóm"; con số đó đã có ở hai nơi kia.
3. **Ít hơn 5 tài sản** thì nhãn là "{k} tài sản lớn nhất", và có thể ra 100,0%.
4. **Chạm nền tảng mở màn chi tiết nền tảng** của F-001; bản mẫu không nói chạm để làm gì.
5. **Thêm trạng thái CN-E1** và mô tả cho trình đọc màn hình (bản mẫu không có).

**Phụ thuộc:** F-101 (PS1–PS3, audit), F-102 (S-202 và thứ tự thẻ), F-001 (nền tảng, màn chi tiết), F-007 (D4, D5, `SharePercent`), F-108 (S-211 để trỏ sang).
