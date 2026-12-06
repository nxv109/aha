# Spec: F-015 — Tìm kiếm, lọc, sắp xếp tài sản

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-06 | Bản đầu, từ brief `docs/requirements/aha-wealth/brief.md` (rev 1, F-015), PRD (FR-08), bản mẫu `AssetList.dc.html` và vòng hỏi đáp đợt D (X12, X13, chủ sản phẩm chấp nhận cả 2 khuyến nghị). Chủ sản phẩm đã duyệt 2026-12-06, kèm các điểm tự điền |

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất của app (brief §3).

**Vì sao:** với khoảng 30 tài sản (100 ở mức NFR), cuộn danh sách để tìm một khoản là chậm. Brief F-015 (Should): tìm theo tên / nền tảng / ghi chú; lọc theo nhóm, nền tảng, mục tiêu, trạng thái; sắp xếp theo tên, giá trị, ngày cập nhật.

**User stories:**
- Là chủ sở hữu, tôi gõ "tiet kiem" (không dấu) và thấy mọi sổ tiết kiệm.
- Là chủ sở hữu, tôi gõ "tcbs" để thấy mọi tài sản ở TCBS.
- Là chủ sở hữu, tôi lọc các khoản thuộc "Quỹ khẩn cấp", hoặc các khoản chưa phân bổ vào mục tiêu nào.
- Là chủ sở hữu, tôi sắp xếp theo "Cập nhật lâu nhất" để biết khoản nào cần cập nhật trước.
- Là chủ sở hữu, tôi xem riêng các tài sản đã ngừng theo dõi.

**Ngoài phạm vi spec này:**

| Phần | Lý do |
|---|---|
| Sắp xếp "Lãi/lỗ %" (bản mẫu) | Brief không có (X13); xem ở báo cáo F-014 |
| Tìm / lọc ở mục "Nền tảng" của tab Tài sản | Bản mẫu không có; brief chỉ nói tài sản |
| Tìm giao dịch | F-013 (H-S1), dùng chung `TextSearch.fold` |
| Nhớ bộ lọc qua lần mở app | Không làm (X13) |

## Dữ liệu

**Không đổi database.** Lọc và sắp xếp trong bộ nhớ trên danh sách S4 đang có (100 tài sản là nhỏ). Lọc theo mục tiêu đọc `goal_allocation` (F-011).

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| F1 | **Chuẩn hoá để tìm** (`TextSearch.fold`): NFD, bỏ dấu thanh và dấu mũ, "đ" / "Đ" → "d", chữ thường (`Locale.ROOT`), gộp khoảng trắng, bỏ khoảng trắng đầu cuối. |
| F2 | **Khớp:** chuỗi tìm tách thành các từ; tài sản khớp khi **mọi** từ đều là chuỗi con của ít nhất một trong: tên tài sản, tên nền tảng, ghi chú (đã chuẩn hoá theo F1). Ví dụ "fpt tcbs" khớp "FPT" ở TCBS. Chuỗi tìm rỗng thì không lọc. |
| F3 | **Lọc khi gõ**, sau 300 ms kể từ lần gõ cuối. |
| F4 | **Bộ lọc** (kết hợp AND với nhau và với F2): nhóm (chip, một hoặc "Tất cả") · nền tảng (một hoặc "Tất cả") · mục tiêu (một mục tiêu, "Chưa phân bổ" = tài sản không có phân bổ nào, hoặc "Tất cả") · trạng thái ("Đang theo dõi" mặc định / "Đã ngừng theo dõi" / "Tất cả"). |
| F5 | **Sắp xếp trong nhóm:** "Giá trị cao nhất" (mặc định; giá trị hiện tại giảm dần, bằng nhau theo tên) · "Tên A–Z" (`Collator` tiếng Việt) · "Cập nhật lâu nhất" (`valuationDate` của mốc hiện tại tăng dần, bằng nhau theo tên). Thứ tự các nhóm vẫn theo tổng giảm dần như S4, tính trên các tài sản còn lại sau khi lọc. |
| F6 | **Trạng thái và bố cục:** "Đang theo dõi" → các nhóm tài sản `TRACKED` như S4. "Đã ngừng theo dõi" → chỉ tài sản `STOPPED`, gom theo nhóm. "Tất cả" → các nhóm `TRACKED` rồi phần "Đã ngừng theo dõi" ở cuối như S4 hiện có. Bộ lọc trạng thái thay cho nút mở / thu phần đã ngừng của S4. |
| F7 | **Dòng đếm:** "{N} tài sản" và tổng giá trị (chỉ tài sản `TRACKED` khớp). Trạng thái "Đã ngừng theo dõi": "{N} tài sản đã ngừng theo dõi", không có tổng (không tính vào tổng tài sản, A5). |
| F8 | **Chip nhóm** chỉ có các nhóm có ít nhất một tài sản trong trạng thái đang chọn (kể cả nhóm tự tạo, nhóm đã lưu trữ nếu còn tài sản). Đổi trạng thái làm nhóm đang chọn không còn tài sản → về "Tất cả". |
| F9 | **Lựa chọn nền tảng:** mọi nền tảng có ít nhất một tài sản (kể cả nền tảng đã lưu trữ), theo tên. **Lựa chọn mục tiêu:** chỉ khi F-011 đã có; mọi mục tiêu theo M12 của F-011 (không `ACTIVE` thì có hậu tố " · Tạm dừng" / " · Đã xong"), rồi "Chưa phân bổ". |
| F10 | **Số bộ lọc** trên nút "Lọc · {N}": đếm nền tảng ≠ "Tất cả", mục tiêu ≠ "Tất cả", trạng thái ≠ "Đang theo dõi", sắp xếp ≠ "Giá trị cao nhất". Chip nhóm và ô tìm không tính. |
| F11 | Trạng thái tìm / lọc / sắp xếp nằm trong `SavedStateHandle`: đi sang S7 rồi quay lại vẫn giữ, xoay màn vẫn giữ; mở lại app thì về mặc định. Chạm tổng tài sản ở S0 (F-007) mở tab Tài sản **giữ nguyên** bộ lọc đang có. |
| F12 | Lọc và sắp xếp chạy trong `domain`, ngoài luồng giao diện, trên `Flow` của S4: dữ liệu đổi thì kết quả lọc tự cập nhật. |

## Màn hình

Câu chữ lấy từ bản mẫu `AssetList.dc.html`; "Tài khoản" đổi thành "Nền tảng", "Đã đóng" thành "Đã ngừng theo dõi", "Xóa" thành "Xoá". Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Ô tìm truyền `AhaRadius.input`.

**S4 — Danh sách tài sản (thêm vào màn của F-002), mục "Tài sản" của tab Tài sản.**
- **Ô tìm** dưới nút chuyển "Tài sản" | "Nền tảng": nhãn cho trình đọc màn hình "Tìm tài sản", gợi ý "Tên, nền tảng, ghi chú", biểu tượng kính lúp; có nút xoá chữ (mô tả "Xoá tìm kiếm") khi có chữ. Bàn phím chữ, nút Enter là "Tìm" (đóng bàn phím).
- **Nút "Lọc"** bên phải ô tìm: "Lọc" hoặc "Lọc · {N}" (F10), mô tả "Lọc và sắp xếp, đang bật {N}".
- **Chip nhóm** cuộn ngang dưới ô tìm: "Tất cả" + tên các nhóm theo F8, chọn một.
- **Dòng đếm** (F7) trên danh sách.
- Danh sách nhóm như S4 (F-002), theo F5, F6. Dòng tài sản giữ nguyên (kể cả dấu số liệu cũ của F-008).
- **Không có kết quả** (có tìm hoặc lọc): "Không có tài sản phù hợp" / "Thử từ khoá khác hoặc bỏ bớt bộ lọc." / nút "Xoá tìm kiếm và bộ lọc" (về mặc định cả tìm, chip, bộ lọc, sắp xếp).
- Trạng thái trống của S4 (chưa có tài sản nào) giữ như F-002, không hiện ô tìm, nút lọc, chip.

**Sheet "Lọc và sắp xếp"** (mở từ nút "Lọc"). Bản mẫu: sheet lọc trong `AssetList.dc.html`.
- Tiêu đề "Lọc và sắp xếp", nút đóng (mô tả "Đóng bộ lọc").
- Các nhóm chip chọn một, theo thứ tự: "Nền tảng" (F9) · "Mục tiêu" (F9, chỉ khi F-011 có) · "Trạng thái": "Đang theo dõi" / "Đã ngừng theo dõi" / "Tất cả" · "Sắp xếp trong nhóm": "Giá trị cao nhất" / "Tên A–Z" / "Cập nhật lâu nhất".
- Chọn chip là áp ngay vào danh sách phía sau.
- Nút "Đặt lại" (về mặc định mọi thứ trong sheet, không đụng ô tìm và chip nhóm) và nút "Xem {N} tài sản" (số đếm sống, đóng sheet).

## Tech Stack

Như spec F-001. Không thêm thư viện: bỏ dấu bằng `java.text.Normalizer`.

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
  core/common/                   → TextSearch (F1, F2), dùng chung với F-013
  domain/asset/                  → AssetQuery (tìm, nhóm, nền tảng, mục tiêu, trạng thái, sắp xếp), AssetSort,
                                   FilterAssetsUseCase (F2–F9, F12) nhận AssetOverview và phân bổ
  presentation/asset/list/       → AssetSearchBar, CategoryChips, AssetFilterSheet, AssetListViewModel thêm query trong SavedStateHandle
```

Hàng tài sản và thẻ nhóm của S4 dùng lại, không chép. Mỗi file code dưới 200 dòng.

## Code Style

Như spec F-001 và F-002.

```kotlin
object TextSearch {
    private val marks = "\\p{Mn}+".toRegex()

    /** F1: lower case, no diacritics, đ → d, single spaces. */
    fun fold(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD).replace(marks, "")
            .replace('đ', 'd').replace('Đ', 'D')
            .lowercase(Locale.ROOT).trim().replace("\\s+".toRegex(), " ")

    /** F2: every word of [query] appears in at least one of [fields]. */
    fun matches(query: String, fields: List<String?>): Boolean {
        val words = fold(query).split(' ').filter { it.isNotEmpty() }
        val haystack = fields.filterNotNull().map(::fold)
        return words.all { word -> haystack.any { it.contains(word) } }
    }
}
```

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (core) | JUnit4 | F1: "Tiết Kiệm" → "tiet kiem", "Đồng" → "dong", NFC và NFD cho cùng kết quả, khoảng trắng thừa; F2: nhiều từ khớp ở các trường khác nhau, ghi chú `null`, chuỗi rỗng |
| Unit (domain) | JUnit4, coroutines-test | F4 từng bộ lọc và kết hợp; "Chưa phân bổ"; F5 ba cách sắp xếp và thứ tự nhóm sau khi lọc; F6 ba trạng thái; F7 tổng chỉ `TRACKED`; F8 chip theo trạng thái, về "Tất cả"; F10 đếm |
| ViewModel | coroutines-test, Turbine, dispatcher test | F3 chờ 300 ms (gõ liên tiếp chỉ lọc một lần); F11 giữ qua `SavedStateHandle` |
| UI | Compose UI Test trên Robolectric | Ô tìm và nút xoá chữ; chip nhóm; nút "Lọc · N"; sheet đủ nhóm chip, "Đặt lại", "Xem N tài sản"; không có kết quả; S4 trống không có ô tìm |
| Luồng (Hilt) | `@HiltAndroidTest` + `createAndroidComposeRule<MainActivity>` | Gõ "tiet kiem" → chỉ còn sổ tiết kiệm → chạm → S7 → quay lại vẫn còn chữ tìm |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain`: ≥ 90% dòng, ≥ 80% nhánh.

## Boundaries

- **Always:** như F-001 và F-002 · mọi chỗ tìm trong app dùng `TextSearch` · lọc trong `domain`.
- **Ask first:** thêm tiêu chí lọc / sắp xếp ngoài danh sách · nhớ bộ lọc qua lần mở app · tìm ở mục "Nền tảng" · thêm thư viện.
- **Never:** như F-001 và F-002 · lọc trên luồng giao diện · ghi chuỗi tìm vào log.

## Success Criteria

Dữ liệu mẫu: "Sổ tiết kiệm 12 tháng" (Tiền gửi, Vietcombank, ghi chú "đáo hạn tháng 6"), "Sổ tiết kiệm online" (Tiền gửi, Techcombank), "FPT" (Cổ phiếu, TCBS, mốc 05/12/2026), "E1VFVN30" (ETF, TCBS, mốc 03/11/2026), "Vàng nhẫn" (Vàng, Két nhà, đã ngừng theo dõi).

- [ ] Gõ "tiet kiem" → hai sổ tiết kiệm, dòng đếm "2 tài sản".
- [ ] Gõ "tcbs" → FPT và E1VFVN30; gõ "fpt tcbs" → chỉ FPT; gõ "dao han" → "Sổ tiết kiệm 12 tháng" (khớp ghi chú).
- [ ] Gõ "xyz" → "Không có tài sản phù hợp"; "Xoá tìm kiếm và bộ lọc" → danh sách đầy đủ.
- [ ] Chip "Cổ phiếu" → chỉ FPT; chip nhóm không làm "Lọc" đổi số.
- [ ] Sheet: Nền tảng "TCBS" → chỉ FPT và E1VFVN30, nút "Lọc · 1"; "Đặt lại" → về đủ danh sách.
- [ ] Sắp xếp "Cập nhật lâu nhất" → nút "Lọc · 1", trong nhóm Tiền gửi "Sổ tiết kiệm online" (mốc 15/10/2026) đứng trước "Sổ tiết kiệm 12 tháng" (mốc 01/12/2026); "Tên A–Z" → "Sổ tiết kiệm 12 tháng" đứng trước.
- [ ] Trạng thái "Đã ngừng theo dõi" → chỉ "Vàng nhẫn", dòng "1 tài sản đã ngừng theo dõi", chip chỉ có "Tất cả" và "Vàng".
- [ ] Mục tiêu "Chưa phân bổ" (khi F-011 có) → chỉ các tài sản không có phân bổ.
- [ ] Vào S7 rồi quay lại → chữ tìm và bộ lọc còn nguyên; khởi động lại app → về mặc định.
- [ ] Cổng (spotless, test, Kover, lint, build) xanh; độ phủ `domain` ≥ 90% dòng, ≥ 80% nhánh.
- [ ] Database không đổi version.
- [ ] Đã kiểm trên máy thật ở chế độ sáng và tối (bản mẫu là HTML).

## Open Questions

**Đã chốt trong vòng hỏi đáp (2026-12-06), lệch bản mẫu:**
1. Tìm không phân biệt dấu và lọc khi gõ (bản mẫu phân biệt dấu, lọc khi gõ xong).
2. Bỏ sắp xếp "Lãi/lỗ %".
3. Trạng thái gọi "Đã ngừng theo dõi" (bản mẫu "Đã đóng").
4. Không nhớ bộ lọc qua lần mở app.

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-06:**
1. Tìm theo từng từ (mọi từ phải khớp ở một trong ba trường).
2. Bộ lọc trạng thái thay cho nút mở / thu phần "Đã ngừng theo dõi" hiện có ở S4.
3. Chạm tổng tài sản ở S0 giữ nguyên bộ lọc đang có.
4. Chọn chip trong sheet là áp ngay; "Xem {N} tài sản" chỉ đóng sheet.
5. Chip nhóm chỉ hiện nhóm có tài sản trong trạng thái đang chọn.

**Phụ thuộc:** lọc theo mục tiêu cần F-011; `TextSearch` dùng chung với F-013 (bên nào làm trước tạo).
