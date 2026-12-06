# Spec: F-009 — Ẩn số tiền

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-06 | Bản đầu, từ brief `docs/requirements/aha-wealth/brief.md` (rev 1, F-009, luồng §4.3), PRD (FR-01, FR-10), bản mẫu `Main.dc.html`, `Settings.dc.html` và vòng hỏi đáp đợt B (H1–H3, chủ sản phẩm chấp nhận cả 3 khuyến nghị). Chủ sản phẩm đã duyệt 2026-12-06, kèm các điểm tự điền |

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất của app (brief §3).

**Vì sao:** brief §4.3: "Đang ở nơi đông người thì chạm 'ẩn số tiền'." Khoá app (F-018) giữ người khác khỏi app, nhưng không giúp được khi chính chủ sở hữu mở app giữa chỗ đông người. Brief F-009 (Must): một chạm che mọi số tiền trên mọi màn hình; trạng thái được nhớ giữa các lần mở.

**User stories:**
- Là chủ sở hữu, ngồi quán cà phê tôi chạm nút mắt ở Tổng quan, mọi số tiền thành "•••••• ₫" trên mọi màn tôi mở.
- Là chủ sở hữu, lần sau mở app số tiền vẫn đang ẩn cho tới khi tôi chạm lại.
- Là chủ sở hữu, khi đang ẩn tôi vẫn xem được phân bổ theo %, số lượng cổ phiếu, ngày cập nhật và hình dạng biểu đồ.

**Ngoài phạm vi spec này:**

| Phần | Lý do / để ở |
|---|---|
| Ẩn trong thông báo | Thông báo không có số tiền (F-019 R8) |
| Ẩn trong file backup, file CSV | Không áp dụng: file là dữ liệu, không phải màn hình |
| Mục "Ẩn số dư khi mở ứng dụng" của bản mẫu | Bỏ (H1): chỉ có một trạng thái, được nhớ |

## Dữ liệu

- Khoá `hide_amounts` trong bảng `app_setting` (F-019): `"true"` / `"false"`, thiếu khoá là `false`. Đi theo file backup.
- Nếu F-009 làm trước F-019, F-009 tạo bảng `app_setting` theo đúng định nghĩa của spec F-019 (version DB kế tiếp, migration, schema, test migration). Nếu F-008 làm cùng đợt, gộp vào một lần đổi version.

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| H1 | **Một trạng thái cho cả app.** Chạm nút mắt ở S0 hoặc gạt công tắc trong Cài đặt đều đổi cùng `hide_amounts`. Mọi màn đang mở đổi ngay (`Flow`). |
| H2 | **Chưa đọc xong cài đặt thì coi như đang ẩn.** Không bao giờ loé số thật lúc khởi động hay sau khi khôi phục. |
| H3 | **Hình dạng che:** mọi số tiền chỉ để đọc hiện đúng chuỗi `•••••• ₫` (6 ký tự U+2022, khoảng trắng không ngắt, "₫"), không phụ thuộc độ lớn, không có dấu +/−. Trình đọc màn hình đọc "Số tiền đã ẩn". |
| H4 | **Che:** mọi số tiền chỉ để đọc ở mọi màn: tổng tài sản, giá trị, tổng nhóm / nền tảng / mục tiêu, giá một đơn vị, giá vốn, giá vốn trung bình, mức thay đổi bằng đồng, số tiền mục tiêu và đã có, số tiền giao dịch, số tiền trong báo cáo, số tiền trong snackbar và hộp thoại (ví dụ "Đã lưu giá trị •••••• ₫ ngày …"), "Thấp nhất / Cao nhất" của biểu đồ, số tiền trong mô tả cho trình đọc màn hình. |
| H5 | **Không che:** %, số lượng và đơn vị, ngày, số tài sản, tên, hình dạng đường biểu đồ và màu tăng / giảm. Mức thay đổi "+5.000.000 ₫ (+5,9%)" khi ẩn còn "+5,9%". |
| H6 | **Không che ô đang nhập** trong form và sheet (thêm / sửa tài sản, cập nhật giá, sửa mốc, cập nhật nhanh, giao dịch, mục tiêu), kể cả số điền sẵn trong ô và ô chỉ đọc tính trực tiếp từ các ô nhập trong cùng sheet (ví dụ "Giá trị mới", mức chênh). Mở một form là hành động chủ ý; che ở đó làm nhập sai. |
| H7 | **Một chỗ định dạng.** Mọi số tiền ra màn hình đi qua `MoneyText` hoặc `rememberMoneyFormatter()` (cùng đọc trạng thái ẩn). Không màn nào gọi `MoneyFormatter.formatVnd` trực tiếp. Chuỗi có số tiền (snackbar, hộp thoại) được ghép ở tầng giao diện từ `BigDecimal`, không ghép sẵn trong ViewModel. |

## Màn hình

Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`).

**Nút mắt ở S0** (thanh trên của Tổng quan, F-007). Bản mẫu: `Main.dc.html`.
- Biểu tượng con mắt, bên trái nút bánh răng (F-019). Đang hiện số: mắt mở, mô tả "Ẩn số tiền". Đang ẩn: mắt gạch, mô tả "Hiện số tiền". Có `toggleable` với trạng thái để trình đọc màn hình đọc đúng.
- Chạm → đổi H1. Không có snackbar.
- Chỉ có ở S0. Các màn khác đổi theo trạng thái nhưng không có nút.

**Dòng trong Cài đặt** (S-S1 của F-019, nhóm "Hiển thị"):
- Công tắc "Ẩn số tiền", dòng phụ "Che mọi số tiền bằng ••••••. Đổi nhanh bằng nút con mắt ở Tổng quan."

**Khi đang ẩn, ví dụ trên các màn đã có:**
- S0: "Tổng tài sản / •••••• ₫ / Cập nhật 05/12/2026"; dòng phân bổ "Tiền gửi · 1 tài sản · •••••• ₫ · 63,5%".
- S4 / S8: dòng tài sản "FPT · TCBS · 1.000 cổ phiếu · •••••• ₫".
- S7: giá trị "•••••• ₫", dòng định giá "Định giá •••••• ₫ / cổ phiếu · 05/12/2026 · nhập tay", giá vốn "•••••• ₫".
- Biểu đồ (F-006, F-010): đường vẫn vẽ, "Thấp nhất •••••• ₫ · Cao nhất •••••• ₫". Mô tả cho trình đọc màn hình bỏ phần số tiền, ví dụ "Biểu đồ giá 1 cổ phiếu từ 01/12/2026 đến 05/12/2026".
- Sheet "Cập nhật giá" (F-006): các ô và "Giá trị mới" hiện số thật (H6); snackbar sau khi lưu "Đã lưu giá trị •••••• ₫ ngày …" (H4).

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
  domain/settings/               → AppSettingsRepository thêm observeHideAmounts / setHideAmounts
  core/designsystem/             → LocalAmountVisibility (CompositionLocal), MoneyText đọc nó,
                                   rememberMoneyFormatter() cho chuỗi có số tiền, MaskedAmount (H3)
  presentation/                  → AhaApp cung cấp LocalAmountVisibility từ AmountVisibilityViewModel (H2: mặc định ẩn khi chưa có dữ liệu)
  presentation/dashboard/        → nút mắt trên thanh trên của S0
  presentation/settings/         → công tắc "Ẩn số tiền"
  presentation/asset/...         → ba chỗ đang tự gọi formatVnd (AssetQuantityFields, AssetDetailSections, AssetDetailScreen)
                                   chuyển sang rememberMoneyFormatter() hoặc giữ thật nếu là ô nhập (H6)
app/src/test/.../MoneyFormattingArchitectureTest.kt → H7: quét app/src/main, chỉ core/designsystem được gọi formatVnd
```

Mỗi file code dưới 200 dòng.

## Code Style

Như spec F-001. Trạng thái ẩn đi xuống bằng `CompositionLocal`, không truyền qua từng tham số.

```kotlin
val LocalAmountVisibility = staticCompositionLocalOf { AmountVisibility.HIDDEN }

@Composable
fun rememberMoneyFormatter(): (BigDecimal) -> String {
    val visibility = LocalAmountVisibility.current
    return remember(visibility) {
        { amount -> if (visibility == AmountVisibility.HIDDEN) MaskedAmount.TEXT else MoneyFormatter.formatVnd(amount) }
    }
}
```

Ô nhập không dùng hàm này; nó định dạng bằng `MoneyFormatter` của ô nhập như hiện nay (H6).

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain / data) | JUnit4, Room in-memory | `hide_amounts` thiếu khoá → `false`; ghi / đọc / `Flow` phát lại |
| Unit (designsystem) | Compose UI Test trên Robolectric | `MoneyText` hiện `•••••• ₫` khi ẩn, mô tả "Số tiền đã ẩn"; mặc định của `LocalAmountVisibility` là ẩn (H2) |
| Kiến trúc | JUnit4 đọc file nguồn | H7: không file nào ngoài `core/designsystem` gọi `formatVnd` |
| UI | Compose UI Test trên Robolectric | Nút mắt đổi mô tả "Ẩn số tiền" / "Hiện số tiền"; S0, S4, S7 khi ẩn không còn chuỗi số tiền nào khớp `\d{1,3}(\.\d{3})+ ₫`; % và số lượng vẫn hiện; sheet F-006 khi ẩn vẫn hiện số trong ô |
| Luồng (Hilt) | `@HiltAndroidTest` + `createAndroidComposeRule<MainActivity>` | Chạm mắt ở S0 → mở S7 thấy ẩn → khởi động lại activity → vẫn ẩn; gạt công tắc trong Cài đặt → S0 hiện lại số |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain` và `data`: ≥ 90% dòng, ≥ 80% nhánh.

## Boundaries

- **Always:** như F-001 · mọi số tiền chỉ để đọc qua `MoneyText` / `rememberMoneyFormatter()` · mỗi màn mới có số tiền thêm một kiểm tra "khi ẩn không còn số tiền" vào UI test của nó.
- **Ask first:** che thêm loại số khác (%, số lượng) · thêm nút mắt ở màn khác ngoài S0 · thêm thư viện.
- **Never:** như F-001 · gọi `formatVnd` ngoài `core/designsystem` · hiện số thật trước khi đọc xong cài đặt · che ô đang nhập.

## Success Criteria

- [ ] S0 có nút mắt bên trái bánh răng, mô tả "Ẩn số tiền"; chạm → mọi số tiền ở S0 thành "•••••• ₫", % phân bổ vẫn hiện, mô tả nút thành "Hiện số tiền".
- [ ] Khi đang ẩn: S4, S8, S3, S7, biểu đồ của S7 và S0, màn cập nhật nhanh, Cài đặt (nếu có số tiền) đều không còn số tiền thật; số lượng, ngày, % vẫn hiện.
- [ ] Sheet "Cập nhật giá" khi đang ẩn: ô điền sẵn số thật; lưu xong snackbar "Đã lưu giá trị •••••• ₫ ngày …".
- [ ] Đóng hẳn app, mở lại qua màn khoá → vẫn ẩn; không có khoảnh khắc nào hiện số thật.
- [ ] Công tắc "Ẩn số tiền" trong Cài đặt cùng trạng thái với nút mắt.
- [ ] Khôi phục một file backup có `hide_amounts = true` → app mở lên đang ẩn.
- [ ] Trình đọc màn hình đọc "Số tiền đã ẩn" thay cho số.
- [ ] Test kiến trúc H7 xanh.
- [ ] Cổng (spotless, test, Kover, lint, build) xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.
- [ ] Đã kiểm trên máy thật ở chế độ sáng và tối (bản mẫu là HTML).

## Open Questions

**Đã chốt trong vòng hỏi đáp (2026-12-06), lệch bản mẫu:**
1. Trạng thái được nhớ giữa các lần mở; bỏ "Ẩn số dư khi mở ứng dụng" (bản mẫu chỉ nhớ trong phiên).
2. Chuỗi che cố định `•••••• ₫` (bản mẫu 8 dấu chấm ở Tổng quan, 4 ở câu chữ Cài đặt).
3. Không che %, số lượng, ngày, hình dạng biểu đồ, ô đang nhập.
4. Che trên **mọi** màn (bản mẫu chỉ che ở Tổng quan).

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-06:**
1. H2: chưa đọc xong cài đặt thì coi như ẩn.
2. Mức thay đổi khi ẩn bỏ cả dấu +/− của phần tiền, chỉ còn % có dấu.
3. Nút mắt chỉ ở S0; các màn khác không có nút.
4. Test kiến trúc quét mã nguồn để giữ H7.
5. Câu chữ: "Số tiền đã ẩn", dòng phụ của công tắc trong Cài đặt.

**Phụ thuộc:** S0 của F-007 (chỗ đặt nút mắt); bảng `app_setting` (F-019, hoặc F-009 tạo nếu làm trước); công tắc trong Cài đặt cần S-S1 (F-019).
