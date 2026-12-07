# Spec: F-004 — Nhóm tài sản tự tạo

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-06 | Bản đầu, từ brief `docs/requirements/aha-wealth/brief.md` (rev 1), spec F-002 và vòng hỏi đáp F-004 (11 câu, chủ sản phẩm chấp nhận cả 11 khuyến nghị). Chủ sản phẩm đã duyệt 2026-12-06, kèm năm điểm tự điền |
| 2 | 2026-12-06 | Thứ tự làm chốt F-006 → F-005 → F-004: F-005 lấy DB version 3, F-004 lên version 4 (migration 3 → 4) |
| 3 | 2026-12-07 | F-013: S9 thêm công tắc "Tính vào phần đầu tư" (cột `counts_as_investment`, xem spec F-013) |

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất của app (brief §3).

**Vì sao:** 9 nhóm mặc định (F-003) không phủ hết tài sản của chủ sở hữu, ví dụ tiền điện tử, bảo hiểm có tích luỹ, khoản cho người quen vay. Hiện những khoản này phải dồn vào "Tài sản khác", nên phân bổ theo nhóm (F-007) mất ý nghĩa. Brief F-004 (Should): "Thêm, đổi tên, lưu trữ nhóm riêng".

**Phạm vi spec này:**
- Tạo, đổi tên (và đổi cách định giá mặc định), lưu trữ, khôi phục, xoá nhóm tạo nhầm.
- Nhóm tự tạo dùng được ở mọi nơi nhóm mặc định đang dùng: chọn nhóm khi thêm tài sản (S5), đổi nhóm khi sửa (S6), thẻ nhóm ở danh sách tài sản (S4), chi tiết tài sản (S7), dòng nền tảng (S1, S3).
- 9 nhóm mặc định giữ nguyên: không đổi tên, không lưu trữ, không xoá.

**User stories:**
- Là chủ sở hữu, đang thêm tài sản mà không có nhóm hợp, tôi chạm "+ Nhóm mới", tạo "Tiền điện tử" rồi nhập tiếp tài sản ngay trong nhóm đó.
- Là chủ sở hữu, tôi đổi tên "Crypto" thành "Tiền điện tử"; mọi màn hiện tên mới.
- Là chủ sở hữu, tôi lưu trữ một nhóm không còn tài sản đang theo dõi để danh sách chọn gọn lại, mà tài sản đã ngừng trong nhóm vẫn giữ tên nhóm.
- Là chủ sở hữu, tôi khôi phục nhóm đã lưu trữ, hoặc xoá nhóm vừa tạo nhầm khi nó chưa từng có tài sản.

**Màn hình** (không có bản mẫu, xem Open Questions):

| Màn | Thiết kế | Đi từ → đến |
|---|---|---|
| S5 — Chọn loại tài sản (sửa) | `AddAsset.dc.html` bước 1, phần thêm vào chưa có thiết kế | S4 → S6; "+ Nhóm mới" → S9; "Quản lý nhóm" → S8 |
| S8 — Nhóm tài sản (mới) | Chưa có, dựng theo bố cục S1 (danh sách nền tảng) | S5 → S9 |
| S9 — Thêm / sửa nhóm (mới) | Chưa có, dựng theo bố cục S2 (form nền tảng) | S5 → S6 · S8 → S8 |

**Ngoài phạm vi spec này:**

| Phần | Để ở |
|---|---|
| Ngưỡng số liệu cũ của nhóm tự tạo (mặc định 35 ngày như nhóm thường) | F-008 |
| Mục "Nhóm tài sản" trong Cài đặt, mở S8 | F-019 |
| Khớp nhóm theo tên khi nhập CSV | F-016 |
| Backup / restore các cột mới | F-017 |
| Chip nhóm tự tạo khi lọc | F-015 |
| Sắp xếp lại thứ tự nhóm, chọn màu riêng, đơn vị gõ tự do (ví dụ "BTC") | Chưa có chức năng nào; hỏi lại khi cần |
| Đổi tên / ẩn nhóm mặc định | Không làm (Q2) |

## Dữ liệu

Database lên **version 4**, có migration 3 → 4 (version 3 là của F-005, làm trước). Chỉ đổi bảng `asset_category`; các bảng khác giữ nguyên.

### `AssetCategory` sau F-004

| Trường | Kiểu | Quy tắc |
|---|---|---|
| `id` | String | Nhóm mặc định: id cố định (spec F-002). Nhóm tự tạo: UUID |
| `isDefault` | Boolean | `true` cho 9 nhóm có sẵn |
| `name` | String? | `null` với nhóm mặc định (tên lấy từ `strings.xml`). Nhóm tự tạo: tên đã chuẩn hoá bằng `NameNormalizer.displayName`, 1–30 ký tự |
| `nameKey` | String | **Mới.** `NameNormalizer.key(tên)`. Nhóm mặc định: khoá của tên tiếng Việt (migration ghi sẵn), để tên tự tạo không trùng tên mặc định. Index thường (không unique); chặn trùng nằm ở domain (G2) |
| `defaultMethod` | Enum `ValuationMethod` | Nhóm tự tạo: người dùng chọn, mặc định `TOTAL_VALUE`, sửa được |
| `sortOrder` | Int | Nhóm mặc định 1–9. Nhóm tự tạo: `max(sortOrder) + 1`, bắt đầu từ 100 |
| `status` | Enum | **Mới.** `ACTIVE` · `ARCHIVED`. Nhóm mặc định luôn `ACTIVE` |
| `archivedAt` | Long? | **Mới.** Thời điểm lưu trữ; `null` khi `ACTIVE` |
| `createdAt`, `updatedAt` | Long | **Mới.** Epoch millis UTC. Migration ghi thời điểm chạy migration cho 9 nhóm mặc định |

**Đơn vị và cách định giá của nhóm tự tạo:** cho cả hai cách định giá; danh sách đơn vị là `[AssetUnit.UNIT]` ("đơn vị"), như "Tài sản khác". Không lưu cột nào cho việc này: domain suy ra từ `isDefault = false`.

**Màu:** nhóm tự tạo dùng `chart.other` (token §3 "Nhóm tùy chỉnh gộp vào `chart.other`, không sinh màu mới"), phân biệt bằng tên.

**Migration 3 → 4:** thêm 5 cột (`name_key`, `status` mặc định `'ACTIVE'`, `archived_at`, `created_at`, `updated_at`), ghi `name_key` cho 9 nhóm mặc định, tạo index trên `name_key`. `DefaultCategorySeed` (DB tạo mới) ghi đủ các cột mới.

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| G1 | Kiểm khi lưu nhóm: tên 1–30 ký tự sau khi chuẩn hoá; cách định giá mặc định là `TOTAL_VALUE` hoặc `QUANTITY_PRICE`. |
| G2 | Tên trùng (theo `nameKey`) với một nhóm mặc định hoặc nhóm tự tạo **đang hoạt động** → không lưu, báo "Đã có nhóm tên này". |
| G3 | Tên trùng với một nhóm **đã lưu trữ** → không lưu, báo "Nhóm «X» đang được lưu trữ" kèm nút "Khôi phục"; chạm nút → khôi phục nhóm đó (G6) rồi đi tiếp như vừa lưu nhóm đó (xem S9). |
| G4 | Sửa nhóm: đổi được tên và cách định giá mặc định; G1–G3 áp dụng, trừ trùng với chính nó. Đổi cách định giá mặc định chỉ ảnh hưởng tài sản tạo sau, không đổi tài sản đã có. Nhóm mặc định không sửa được. |
| G5 | Lưu trữ chỉ được khi nhóm có **0 tài sản đang theo dõi**. Nếu không: báo "Còn N tài sản đang theo dõi. Hãy chuyển chúng sang nhóm khác hoặc ngừng theo dõi trước." Lưu trữ đặt `status = ARCHIVED`, `archivedAt = now`. |
| G6 | Khôi phục: `ARCHIVED` → `ACTIVE`, `archivedAt = null`. Luôn được (G2–G3 đảm bảo tên không trùng). |
| G7 | Xoá hẳn chỉ được khi nhóm **chưa từng có tài sản nào** (kể cả tài sản đã ngừng theo dõi). Nếu không: không hiện lựa chọn Xoá. Luôn hỏi xác nhận. |
| G8 | Nhóm đã lưu trữ không hiện ở S5 và không có trong danh sách đổi nhóm ở S6, trừ khi đó là nhóm hiện tại của tài sản đang sửa. Tạo tài sản hoặc đổi sang nhóm đã lưu trữ bị chặn ở domain (lỗi `CategoryUnavailable`, phòng trường hợp màn cũ còn mở). |
| G9 | Mở lại theo dõi một tài sản (A6) bị chặn thêm khi nhóm của nó đang lưu trữ: "Nhóm «X» đang được lưu trữ. Hãy khôi phục nhóm trước." Thứ tự kiểm: nền tảng, nhóm, tên trùng. |
| G10 | A1 và A4 của F-002 dùng nhóm tự tạo như nhóm có đơn vị `UNIT`: tài sản `QUANTITY_PRICE` chuyển sang nhóm tự tạo phải đổi đơn vị sang "đơn vị", nên chỉ được khi A4 cho đổi đơn vị (tài sản có đúng một mốc). |
| G11 | Tạo, sửa, lưu trữ, khôi phục, xoá nhóm không bao giờ làm đổi tổng tài sản. |

## Màn hình

Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Thẻ và ô nhập truyền `AhaRadius.card` / `AhaRadius.input`. Mọi số tiền đi qua `MoneyText`.

**Tên nhóm ở mọi màn:** một hàm hiển thị duy nhất: nhóm mặc định lấy chuỗi theo `id`, nhóm tự tạo lấy `name`. Thay mọi chỗ đang gọi `categoryLabelRes(categoryId)` (S4, S5, S6, S7, S1, S3). Màu chấm qua `categoryColor`, nhóm tự tạo rơi vào `chart.other`.

**S5 — Chọn loại tài sản (sửa).**
- Thanh trên thêm nút chữ "Quản lý nhóm" bên phải → S8.
- Sau 9 thẻ mặc định: các nhóm tự tạo đang hoạt động theo `sortOrder`, cùng lưới 2 cột; dòng gợi ý "Nhóm của bạn".
- Cuối lưới: thẻ viền nét đứt "+ Nhóm mới" → S9 ở chế độ chọn.
- Thẻ "Tài sản khác" vẫn ở vị trí 9.

**S6 — Thêm / sửa tài sản (sửa).**
- Với nhóm tự tạo: gợi ý tên "Ví dụ: tên khoản", nhãn ô số tiền "Giá trị hiện tại", lựa chọn cách định giá mặc định theo `defaultMethod` của nhóm, đơn vị "đơn vị" (chỉ hiện chữ).
- Danh sách đổi nhóm khi sửa: theo G8 và G10.

**S7 — Chi tiết tài sản (sửa).** Mở lại bị G9 chặn → hộp thoại có nút "Đã hiểu", như A6.

**S8 — Nhóm tài sản (mới, màn toàn trang).**
- Thanh trên: quay lại, tiêu đề "Nhóm tài sản".
- Câu dẫn: "9 nhóm mặc định luôn có sẵn và không đổi được. Nhóm bạn tạo nằm ở đây."
- Danh sách nhóm tự tạo đang hoạt động theo `sortOrder`. Mỗi dòng: chấm màu, tên; dòng phụ "{N} tài sản · {Tổng giá trị | Số lượng × giá}" (N là số tài sản đang theo dõi). Chạm → S9 sửa.
- Nút viền nét đứt "+ Nhóm mới" ngay dưới nhóm đang hoạt động → S9 thêm.
- Nhóm "Đã lưu trữ (n)" ở cuối, mặc định thu gọn, chỉ hiện khi n > 0.
- Trống (chưa có nhóm tự tạo nào, kể cả đã lưu trữ): "Chưa có nhóm nào của bạn" / "Tạo nhóm cho những tài sản không thuộc 9 nhóm có sẵn, như tiền điện tử hay bảo hiểm có tích luỹ." + nút "Tạo nhóm" → S9 thêm.

**S9 — Thêm / sửa nhóm (mới, màn toàn trang).**
- Thanh trên: nút đóng, tiêu đề "Nhóm mới" hoặc "Sửa nhóm"; khi sửa có menu "Thêm lựa chọn".
- Trường: **Tên nhóm** (bộ đếm `x/30`, gợi ý "Ví dụ: Tiền điện tử"); **Cách định giá mặc định**: "Tổng giá trị" | "Số lượng × giá", mặc định "Tổng giá trị", dòng phụ "Áp dụng khi thêm tài sản mới vào nhóm."
- Công tắc **Tính vào phần đầu tư**, dòng phụ "Tắt cho tiền mặt, tài khoản thanh toán, ví. Dùng để phân loại nạp / rút.", mặc định bật; khi sửa hiện giá trị đã lưu. Đổi công tắc thì phân loại nạp / rút của mọi giao dịch cũ trong nhóm đổi theo (F-013 T5). Đổi công tắc cũng tính là có thay đổi khi đóng form.
- Nhóm đã lưu trữ: dải "Đã lưu trữ." ở đầu form.
- Nút "Lưu": kiểm tra khi bấm; sau lần bấm đầu, lỗi cập nhật ngay khi sửa. Lỗi dưới ô tên:
  - Tên trống → "Nhập tên nhóm"
  - Tên > 30 → "Tên tối đa 30 ký tự"
  - G2 → "Đã có nhóm tên này"
  - G3 → "Nhóm «X» đang được lưu trữ" + nút "Khôi phục"
- Lưu thành công (hoặc "Khôi phục" ở G3):
  - Chế độ chọn (mở từ S5) → mở S6 với nhóm đó; S9 rời khỏi back stack, quay lại từ S6 về S5.
  - Mở từ S8 → quay lại S8.
- Menu khi sửa: **Lưu trữ** (khi `ACTIVE`) hoặc **Khôi phục** (khi `ARCHIVED`) · **Xoá** (chỉ khi G7 cho phép).
  - Lưu trữ: hỏi "Lưu trữ «X»? Nhóm sẽ ẩn khỏi danh sách chọn, tài sản đã ngừng trong nhóm vẫn giữ tên nhóm." (Huỷ / Lưu trữ). G5 chặn thì báo lỗi bằng hộp thoại có nút "Đã hiểu" thay vì hỏi. Xong → quay lại S8.
  - Khôi phục: không hỏi, ở lại form, dải "Đã lưu trữ." biến mất.
  - Xoá: hỏi "Xoá vĩnh viễn «X»?" (Huỷ / Xoá) → xoá → quay lại S8.
- Bấm quay lại khi có thay đổi chưa lưu → hỏi "Bỏ thay đổi?" (Bỏ / Tiếp tục sửa).

**Điều hướng:** `category/manage` (S8), `category/new` (S9 thêm, từ S8), `category/new?pick=true` (S9 chọn, từ S5), `category/{id}/edit` (S9 sửa). Route trong `core/navigation/CategoryRoutes.kt`.

## Tech Stack

Như spec F-001 và F-002 (Kotlin, Jetpack Compose, Room 3.0.3, Hilt, Coroutines/Flow; `room3-testing` cho migration). Không thêm thư viện.

## Commands

```
Build debug:       ./gradlew assembleDebug
Install debug:     ./gradlew installDebug
Format fix:        ./gradlew spotlessApply
Cổng trước commit: ./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug
```

Đọc độ phủ sau khi chạy `koverXmlReportDebug` (`koverVerifyDebug` không sinh lại file XML).

## Project Structure

Thêm và sửa so với spec F-002:

```
app/src/main/java/com/aha/wealth/
  core/database/                   → AhaDatabase version 4, Migration3To4, DefaultCategorySeed ghi cột mới
  core/navigation/CategoryRoutes.kt→ Route của S8, S9
  domain/asset/                    → AssetCategory (thêm isDefault, name, status, sortOrder, units suy ra),
                                     AssetCategoryRepository, CategoryValidation, CategoryResult/CategoryError,
                                     Create/Update/Archive/Restore/DeleteCategoryUseCase, ObserveCategoriesUseCase;
                                     DefaultAssetCategories chỉ còn giữ định nghĩa 9 nhóm mặc định (đơn vị, cách định giá),
                                     mọi chỗ tra nhóm đi qua repository
  data/asset/                      → AssetCategoryEntity (cột mới), CategoryDao, RoomAssetCategoryRepository
  presentation/asset/
    CategoryLabel.kt               → Hàm hiển thị tên nhóm duy nhất
    category/                      → CategoryPickerScreen (sửa) + CategoryPickerViewModel
    category/manage/               → CategoryListScreen, CategoryListViewModel (S8)
    category/form/                 → CategoryFormScreen, CategoryFormViewModel, CategoryFormDialogs (S9)
app/schemas/.../4.json             → Schema version 4 (commit)
```

Mỗi file code dưới 200 dòng.

## Code Style

Như spec F-001 / F-002: quy tắc nghiệp vụ trong `domain`, lỗi là kiểu `sealed`, ViewModel phát một `StateFlow<UiState>`, màn hình không giữ trạng thái. Tên nhóm hiển thị qua một hàm duy nhất:

```kotlin
@Composable
fun AssetCategory.label(): String =
    if (isDefault) stringResource(categoryLabelRes(id)) else name.orEmpty()
```

- Domain không đọc `strings.xml`: khoá tên của nhóm mặc định nằm sẵn trong DB (`name_key`), nên G2 là một truy vấn `findByNameKey`.
- Đơn vị của nhóm: `AssetCategory.units` = định nghĩa mặc định khi `isDefault`, `[AssetUnit.UNIT]` khi tự tạo.

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, coroutines-test, repository giả | G1 ở biên (tên 30/31, trống, chỉ khoảng trắng); G2 trùng nhóm mặc định ("tiền gửi") và nhóm tự tạo, hoa thường; G3 trùng nhóm lưu trữ; G4 trùng chính nó hợp lệ, nhóm mặc định không sửa được; G5 có / không tài sản đang theo dõi; G6; G7 có tài sản đã ngừng thì chặn; G8 tạo / đổi sang nhóm lưu trữ bị chặn; G9 thứ tự kiểm; G10 đổi nhóm của tài sản `QUANTITY_PRICE` có 1 / 2 mốc |
| DAO | Room in-memory trên Robolectric | `findByNameKey` gồm nhóm mặc định; đếm tài sản đang theo dõi / mọi tài sản theo nhóm; xoá nhóm có tài sản bị FK chặn; thứ tự theo `sortOrder` |
| Migration | `room3-testing` | DB version 3 có nền tảng, tài sản, mốc, lượt cập nhật nhanh → migrate lên 4: dữ liệu còn nguyên, 9 nhóm có `name_key` đúng và `ACTIVE`, schema khớp `4.json`. DB tạo mới cũng có đủ cột |
| ViewModel | coroutines-test, Turbine | S9: lỗi đúng ô, nút Khôi phục ở G3, chế độ chọn trả id nhóm, menu theo trạng thái, G5 báo lỗi. S8: nhóm theo trạng thái, số tài sản. S5: nhóm tự tạo sau 9 nhóm mặc định, không có nhóm lưu trữ |
| UI | Compose UI Test trên Robolectric | S8 trống và có nhóm, "Đã lưu trữ (n)" thu gọn; S9 lỗi, bộ đếm `x/30`, "Bỏ thay đổi?", hộp thoại lưu trữ / xoá; S5 có "+ Nhóm mới" và "Quản lý nhóm" |
| Luồng (Hilt) | `@HiltAndroidTest` + `createAndroidComposeRule<MainActivity>` | S5 → "+ Nhóm mới" → lưu → S6 với nhóm đã chọn → lưu tài sản → S4 có thẻ nhóm tự tạo; đổi tên ở S8 → S4 và S7 hiện tên mới; lưu trữ → nhóm biến khỏi S5 |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain` và `data`: ≥ 90% dòng, ≥ 80% nhánh.
- Mock chỉ ở ranh giới (`Clock`, `IdGenerator`).

## Boundaries

- **Always:** như F-001 / F-002 · mọi đổi cấu trúc DB có migration và test migration · tên nhóm hiển thị qua một hàm duy nhất · chặn trùng tên ở domain.
- **Ask first:** đổi cấu trúc database ngoài 5 cột của spec này · thêm thư viện · cho sửa / ẩn nhóm mặc định · thêm màu biểu đồ mới.
- **Never:** như F-001 / F-002 · xoá nhóm từng có tài sản · lưu trữ nhóm còn tài sản đang theo dõi · đổi `categoryId` của tài sản một cách ngầm (mọi đổi nhóm đi qua A4) · ghi tên nhóm hay tên tài sản vào log.

## Success Criteria

**Dữ liệu**
- [x] DB version 4; `app/schemas/.../4.json` được commit.
- [x] Test migration 3 → 4 xanh: nền tảng, tài sản, mốc có sẵn còn nguyên; 9 nhóm mặc định `ACTIVE` với `name_key` đúng.

**Tạo nhóm**
- [x] Từ S4, chạm "Thêm tài sản" → S5 → "+ Nhóm mới" → nhập "Tiền điện tử", chọn "Số lượng × giá" → Lưu → mở S6 với "Loại: Tiền điện tử", cách định giá "Số lượng × giá", đơn vị "đơn vị".
- [x] Từ S6 đó bấm quay lại → về S5 (không qua S9); S5 có thẻ "Tiền điện tử" sau "Tài sản khác".
- [x] Thêm "Bitcoin" ở nhóm đó → S4 có thẻ "Tiền điện tử · 1" với chấm màu `chart.other`, tổng và %.
- [x] Tạo nhóm "tiền gửi" → "Đã có nhóm tên này". Tên 31 ký tự bị chặn với "Tên tối đa 30 ký tự".

**Đổi tên, lưu trữ, khôi phục, xoá**
- [x] S5 → "Quản lý nhóm" → S8 liệt kê "Tiền điện tử", dòng phụ "1 tài sản · Số lượng × giá".
- [x] Đổi tên thành "Crypto" → S4, S7 của Bitcoin và dòng nền tảng ở S1 hiện "Crypto".
- [x] Lưu trữ "Crypto" khi Bitcoin còn theo dõi → hộp thoại "Còn 1 tài sản đang theo dõi...".
- [x] Ngừng theo dõi Bitcoin rồi lưu trữ "Crypto" → nhóm vào "Đã lưu trữ (1)" ở S8, biến khỏi S5; S7 của Bitcoin vẫn hiện "Crypto"; tổng tài sản không đổi so với trước khi lưu trữ.
- [x] Mở lại Bitcoin khi "Crypto" đang lưu trữ → "Nhóm «Crypto» đang được lưu trữ. Hãy khôi phục nhóm trước."
- [x] Tạo nhóm mới tên "crypto" → "Nhóm «Crypto» đang được lưu trữ" + "Khôi phục"; chạm → nhóm trở lại S5.
- [x] Nhóm "Bảo hiểm" chưa từng có tài sản có "Xoá"; xoá xong biến khỏi S8 và S5. "Crypto" (từng có Bitcoin) không có "Xoá".

**Sửa tài sản**
- [x] Sửa "Sổ tiết kiệm 12 tháng" (Tiền gửi, Tổng giá trị) → danh sách đổi nhóm có các nhóm tự tạo đang hoạt động.
- [x] Tài sản vàng (chỉ) có 2 mốc → không chuyển được sang nhóm tự tạo; có 1 mốc → chuyển được và đơn vị thành "đơn vị".

**Chung**
- [x] Cổng (spotless, test, Kover, lint, build) xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.
- [x] Không log tên nhóm, tên tài sản, số tiền; manifest vẫn không có `INTERNET`.
- [x] Đã kiểm S5, S8, S9 trên máy thật ở chế độ sáng và tối (không có bản mẫu, và bản mẫu HTML không phải ảnh).

## Open Questions

**Tự điền, chủ sản phẩm đã duyệt 2026-12-06:**
1. **Tên nhóm mặc định chiếm chỗ bằng khoá tiếng Việt lưu trong DB** (`name_key`), để domain không phải đọc `strings.xml`. Khi thêm tiếng Anh, tên tự tạo vẫn chỉ bị chặn trùng với tên tiếng Việt của nhóm mặc định.
2. **S8 chỉ liệt kê nhóm tự tạo**; 9 nhóm mặc định chỉ được nhắc ở câu dẫn, không có dòng riêng.
3. **Sửa tài sản đang ở nhóm đã lưu trữ:** danh sách đổi nhóm vẫn có nhóm hiện tại của nó (G8), để sửa tên hay ghi chú không bắt phải đổi nhóm.
4. **Khôi phục từ lỗi G3 ở chế độ chọn** đi thẳng tới S6 với nhóm vừa khôi phục, như vừa tạo nhóm đó.
5. **Câu chữ mới** (S8, S9, các lỗi và hộp thoại) do Claude viết theo giọng của F-001 / F-002, vì không có bản mẫu.

**Thiết kế:**
- S8, S9 và hai phần thêm vào S5 ("Quản lý nhóm", thẻ "+ Nhóm mới") chưa có trên canvas. Spec dựng theo bố cục S1 / S2 / S5. Khi vẽ lên canvas thì chép file vào `docs/design/prototype/`, cập nhật README và đối chiếu lại câu chữ.

**Cho các chức năng sau (ghi chú, không chặn spec này):**
- F-008: nhóm tự tạo dùng ngưỡng mặc định 35 ngày, chỉnh được trong Cài đặt như nhóm khác.
- F-016: cột nhóm trong CSV khớp theo `nameKey`; nhóm tự tạo chưa có thì báo lỗi dòng hay tạo mới — quyết ở spec F-016.
- F-017: backup gồm các cột mới; backup từ DB version cũ hơn restore được lên version 4.
- F-019: mục "Nhóm tài sản" trong Cài đặt mở S8.
