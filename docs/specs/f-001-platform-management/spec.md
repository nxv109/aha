# Spec: F-001 — Quản lý nền tảng (kèm Phần 0: Nền móng dự án)

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-05 | Bản đầu, từ brief `docs/requirements/aha-wealth/brief.md` (rev 1) và vòng hỏi đáp F-001. Chủ sản phẩm đã duyệt |

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất của app (brief §3).

**Vì sao:** mọi tài sản đều nằm ở một nền tảng (ngân hàng, công ty chứng khoán, nền tảng quỹ...). Muốn có phân bổ theo nền tảng và màn cập nhật nhanh nhóm theo nền tảng (F-005, F-007) thì trước hết phải có danh sách nền tảng.

**Phạm vi spec này:**
- **Phần 0 — Nền móng:** project Android, cấu trúc thư mục, database phiên bản 1, khung điều hướng 4 tab, theme thương hiệu, cách hiển thị tiền. Các spec sau trỏ về phần này.
- **F-001:** tạo, sửa, lưu trữ, khôi phục, xoá nền tảng; danh sách và màn chi tiết.

**User stories:**
- Là chủ sở hữu, tôi thêm "Vietcombank" loại Ngân hàng để sau này gắn sổ tiết kiệm vào đó.
- Là chủ sở hữu, tôi sửa tên hoặc ghi chú của một nền tảng.
- Là chủ sở hữu, tôi lưu trữ một nền tảng không còn dùng để danh sách gọn lại, mà lịch sử vẫn còn.
- Là chủ sở hữu, tôi xoá một nền tảng tạo nhầm khi nó chưa có tài sản nào.

**Ngoài phạm vi spec này:** tài sản (F-002), định giá (F-006), số liệu thật cho tổng giá trị và danh sách tài sản trong màn chi tiết (nghiệm thu ở spec F-002), ẩn số tiền (F-009, nhưng Phần 0 chuẩn bị chỗ cắm), khoá app (F-018).

## Phần 0 — Nền móng dự án

| Hạng mục | Quyết định |
|---|---|
| Module | Một module `:app`; package chia theo tầng như README: `presentation`, `domain`, `data`, `core` |
| applicationId / namespace | `com.aha.wealth` |
| SDK | `minSdk = 26`; `compileSdk` / `targetSdk` = bản ổn định mới nhất khi tạo project |
| Phiên bản thư viện | Bản ổn định mới nhất khi tạo project, ghim trong `gradle/libs.versions.toml` (tra thật lúc lập kế hoạch, không đoán) |
| Database | Room 3 (`androidx.room3`, qua KSP) trên SQLite với `BundledSQLiteDriver`, `AhaDatabase` version 1, `exportSchema = true`, schema xuất ra `app/schemas/` và commit vào git. Chọn Room 3 để để ngỏ đường làm app iOS (Kotlin Multiplatform) |
| DI | Hilt |
| Điều hướng | Navigation Compose; thanh điều hướng dưới 4 tab: **Tổng quan**, **Tài sản**, **Mục tiêu**, **Lịch sử**. Tổng quan / Mục tiêu / Lịch sử hiện màn trống "Sắp có" cho đến khi spec của chúng được làm; mục "Tài sản" của tab Tài sản cũng hiện "Sắp có" cho tới F-002 |
| Theme | Material 3, **sáng và tối**, mặc định theo cài đặt hệ thống (chốt 2026-12-05); người dùng đổi được ở Cài đặt (F-019, CR 2026-12-11). Màu theo vai trò lấy từ bộ token thiết kế (`docs/design/aha-design-tokens.md`), dựa trên 4 màu thương hiệu PRD §1.0: Deep Forest `#202C28`, Warm Ivory `#EAE7DC`, Sage `#A9B6A9`, Muted Gold `#B89A70`. Chế độ tối là bảng màu riêng, không đảo màu tự động; không dùng màu động (Material You). Font Manrope (đóng gói trong app, không tải qua mạng); mọi số tiền dùng chữ số đều độ rộng (`tnum`) |
| Tiền | Mọi số tiền là `BigDecimal` trong domain, lưu dạng chuỗi thập phân trong DB. Hiển thị qua **một** composable `MoneyText` dùng `vi-VN` (`1.234.567 ₫`). F-009 sẽ che số tại đúng chỗ này |
| Thời gian | Lưu epoch millis UTC; lấy giờ qua interface `Clock` (inject được trong test) |
| ID | UUID dạng chuỗi, sinh qua interface `IdGenerator` |
| Chuỗi giao diện | Mọi chuỗi trong `res/values/strings.xml` (tiếng Việt); không gắn chết trong code |
| Quyền Android | Không xin quyền nào. **Không có `INTERNET`** |
| Log | Không ghi tên nền tảng, ghi chú hay số tiền vào log |

## F-001 — Hành vi chi tiết

### Dữ liệu: `Platform`

| Trường | Kiểu | Quy tắc |
|---|---|---|
| `id` | String (UUID) | Sinh khi tạo, không đổi |
| `name` | String | Bắt buộc. Cắt khoảng trắng hai đầu, gộp nhiều khoảng trắng liền thành một. 1–50 ký tự sau khi chuẩn hoá |
| `nameKey` | String | `name` chuẩn hoá Unicode NFC + `lowercase(Locale.ROOT)`. **Unique index** — dùng để chặn trùng tên không phân biệt hoa thường, đúng cả với chữ có dấu ("VÍ MOMO" = "ví momo") |
| `type` | Enum `PlatformType` | `BANK` Ngân hàng · `SECURITIES` Công ty chứng khoán · `FUND` Nền tảng quỹ · `E_WALLET` Ví điện tử · `CASH` Tiền mặt/Két · `GOLD_VAULT` Nơi giữ vàng · `OTHER` Khác. Lưu bằng tên enum |
| `note` | String? | Tuỳ chọn, tối đa 500 ký tự; chuỗi rỗng sau khi cắt khoảng trắng lưu thành `null` |
| `status` | Enum | `ACTIVE` · `ARCHIVED` |
| `archivedAt` | Long? | Thời điểm lưu trữ; `null` khi `ACTIVE` |
| `createdAt`, `updatedAt` | Long | Epoch millis UTC |

### Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| R1 | Tên trùng (theo `nameKey`) với một nền tảng **đang hoạt động** → không lưu, báo "Đã có nền tảng tên này". |
| R2 | Tên trùng với một nền tảng **đã lưu trữ** → không lưu, báo "Nền tảng «X» đang được lưu trữ" kèm nút "Khôi phục"; chạm nút → khôi phục nền tảng đó và mở màn chi tiết của nó. |
| R3 | Sửa nền tảng: cùng quy tắc tên như khi tạo, trừ việc trùng với chính nó (đổi hoa thường của chính tên mình là hợp lệ). Đổi loại luôn được phép. |
| R4 | Lưu trữ chỉ được khi nền tảng có **0 tài sản đang theo dõi**. Nếu không: báo "Còn N tài sản đang theo dõi. Hãy ngừng theo dõi chúng trước." |
| R5 | Khôi phục: `ARCHIVED` → `ACTIVE`, `archivedAt = null`. Luôn được phép (tên đã đảm bảo không trùng nhờ R1–R2). |
| R6 | Xoá hẳn chỉ được khi nền tảng **chưa từng có tài sản nào** (kể cả tài sản đã ngừng theo dõi). Nếu không: không hiện lựa chọn Xoá. Xoá luôn hỏi xác nhận. |
| R7 | Lưu trữ / khôi phục / sửa không bao giờ làm đổi tổng tài sản. |

**Về R4 và R6 trước khi có F-002:** use case đọc số tài sản qua interface `PlatformUsageReader` (`activeAssetCount(platformId)`, `hasAnyAsset(platformId)`). Ở F-001 chưa có bảng tài sản nên bản cài đặt trả về `0` / `false` — đó là sự thật của dữ liệu lúc này, không phải giả lập. F-002 thay bằng truy vấn thật và thêm test cho trường hợp có tài sản.

### Màn hình

**S1 — Danh sách nền tảng** (tab Tài sản → mục chuyển "Tài sản | Nền tảng" → "Nền tảng"). Bố cục theo chế độ xem "Tài khoản" của bản mẫu (`docs/design/prototype/AssetList.dc.html`); app giữ tên "Nền tảng" (chốt 2026-12-05).
- Trên danh sách: dòng giới thiệu "Nơi bạn đang giữ tài sản. Aha không lưu tên đăng nhập hay mật khẩu của các nền tảng này."
- Mỗi dòng: biểu tượng loại, tên, tổng giá trị (`MoneyText`), số tài sản ("3 tài sản"). Các dòng nằm trong một khung bo góc, có đường kẻ ngăn giữa các dòng.
- Sắp xếp: tổng giá trị giảm dần, cùng giá trị thì theo tên (so sánh theo `Collator` tiếng Việt). Ở F-001 mọi tổng là 0 nên thực chất là theo tên.
- Nhóm "Đã lưu trữ (n)" ở cuối, mặc định thu gọn; chỉ hiện khi n > 0.
- Nút viền nét đứt "+ Thêm nền tảng" ngay dưới nhóm đang hoạt động, trước nhóm "Đã lưu trữ" → S2 (thêm). Mục này không có nút nổi: nút nổi của tab Tài sản dành cho "Thêm tài sản" (F-002).
- Trống: "Chưa có nền tảng nào. Nền tảng là nơi giữ tài sản của bạn: ngân hàng, công ty chứng khoán, ví..." + nút "Thêm nền tảng".
- Chạm một dòng → S3.

**S2 — Thêm / sửa nền tảng** (màn toàn trang)
- Trường: Tên (ô chữ, bộ đếm `x/50`), Loại (danh sách chọn, mặc định Ngân hàng khi thêm), Ghi chú (ô nhiều dòng, bộ đếm `x/500`).
- Nút "Lưu": kiểm tra khi bấm; lỗi hiện ngay dưới trường tương ứng:
  - Tên trống → "Nhập tên nền tảng"
  - Tên > 50 → "Tên tối đa 50 ký tự"
  - R1 / R2 như trên
  - Ghi chú > 500 → "Ghi chú tối đa 500 ký tự"
- Lưu thành công: thêm → mở S3 của nền tảng mới; sửa → quay lại S3.
- Bấm quay lại khi có thay đổi chưa lưu → hỏi "Bỏ thay đổi?" (Bỏ / Tiếp tục sửa).

**S3 — Chi tiết nền tảng**
- Đầu trang: tên, loại, ghi chú (nếu có). Nền tảng đã lưu trữ có dải "Đã lưu trữ".
- Vùng tổng giá trị (`MoneyText`) và vùng danh sách tài sản. Ở F-001 hiện "0 ₫" và "Chưa có tài sản" (số liệu thật nghiệm thu ở F-002).
- Menu: **Sửa** · **Lưu trữ** (khi `ACTIVE`) hoặc **Khôi phục** (khi `ARCHIVED`) · **Xoá** (chỉ khi R6 cho phép).
- Lưu trữ: hỏi xác nhận "Lưu trữ «X»? Nền tảng sẽ ẩn khỏi danh sách, lịch sử vẫn giữ nguyên." → nếu R4 chặn thì báo lỗi thay vì hỏi.
- Xoá: hỏi xác nhận "Xoá vĩnh viễn «X»?" → xoá → quay về S1.

## Tech Stack

Kotlin 2.x · Jetpack Compose (Material 3, theo Compose BOM) · Room 3 + KSP · Hilt · Navigation Compose · Kotlin Coroutines + Flow · JUnit4 · kotlinx-coroutines-test · Turbine · Robolectric · Compose UI Test · Kover · Spotless + ktlint. Phiên bản cụ thể: bản ổn định mới nhất khi tạo project, ghim trong `gradle/libs.versions.toml`.

## Commands

```
Build debug:     ./gradlew assembleDebug
Install debug:   ./gradlew installDebug
Test (tất cả):   ./gradlew testDebugUnitTest
Coverage:        ./gradlew koverHtmlReportDebug koverVerifyDebug
Format check:    ./gradlew spotlessCheck
Format fix:      ./gradlew spotlessApply
Android lint:    ./gradlew lintDebug
Cổng trước commit: ./gradlew spotlessCheck testDebugUnitTest
```

## Project Structure

```
app/
  schemas/                                   → Schema Room xuất ra (commit vào git)
  src/main/java/com/aha/wealth/
    AhaApplication.kt                        → @HiltAndroidApp
    MainActivity.kt                          → setContent { AhaApp() }
    core/
      common/                                → Clock, IdGenerator, NameNormalizer
      database/                              → AhaDatabase, DatabaseModule, TypeConverters
      designsystem/                          → Theme, Color, Type, MoneyText, các component dùng chung
      navigation/                            → AhaNavHost, TopLevelDestination (4 tab)
    domain/
      platform/                              → Platform, PlatformType, PlatformRepository,
                                               PlatformUsageReader, PlatformValidation,
                                               các use case (Create/Update/Archive/Restore/Delete/Observe)
    data/
      platform/                              → PlatformEntity, PlatformDao, RoomPlatformRepository,
                                               PlatformDataModule (Hilt bindings)
    presentation/
      assets/                                → Màn tab "Tài sản" với mục chuyển Tài sản | Nền tảng
      platform/
        list/                                → PlatformListScreen, PlatformListViewModel
        form/                                → PlatformFormScreen, PlatformFormViewModel
        detail/                              → PlatformDetailScreen, PlatformDetailViewModel
  src/main/res/values/strings.xml            → Toàn bộ chuỗi tiếng Việt
  src/test/java/com/aha/wealth/              → Mọi test (JVM + Robolectric), cùng cấu trúc package
gradle/libs.versions.toml                    → Version catalog
docs/requirements/                           → Brief
docs/specs/                                  → Spec theo chức năng
```

Mỗi file code dưới 200 dòng; tên file Kotlin theo PascalCase của kiểu chính.

## Code Style

```kotlin
class CreatePlatformUseCase @Inject constructor(
    private val repository: PlatformRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock,
) {
    suspend operator fun invoke(input: PlatformInput): PlatformResult {
        val name = NameNormalizer.displayName(input.name)
        PlatformValidation.validate(name, input.note)?.let { return PlatformResult.Invalid(it) }

        repository.findByNameKey(NameNormalizer.key(name))?.let { existing ->
            return PlatformResult.Invalid(
                if (existing.status == PlatformStatus.ARCHIVED) {
                    PlatformError.NameTakenByArchived(existing.id, existing.name)
                } else {
                    PlatformError.NameTaken
                },
            )
        }

        val now = clock.nowMillis()
        val platform = Platform(
            id = idGenerator.newId(),
            name = name,
            type = input.type,
            note = input.note?.trim()?.ifEmpty { null },
            status = PlatformStatus.ACTIVE,
            archivedAt = null,
            createdAt = now,
            updatedAt = now,
        )
        repository.insert(platform)
        return PlatformResult.Saved(platform.id)
    }
}
```

- Quy tắc nghiệp vụ nằm trong `domain`, không nằm trong ViewModel hay DAO. Domain không import `android.*` hay Compose.
- Lỗi nghiệp vụ là kiểu `sealed` (`PlatformError`), không ném exception; ViewModel đổi lỗi thành chuỗi `strings.xml`.
- ViewModel phát một `StateFlow<UiState>` duy nhất; màn hình là hàm Compose không trạng thái nhận `UiState` và callback.
- Định dạng theo ktlint (Spotless). Không comment giải thích code làm gì.

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, coroutines-test, repository giả trong bộ nhớ | `NameNormalizer` (khoảng trắng, NFC, hoa thường có dấu); `PlatformValidation` (biên 0/1/50/51 ký tự tên, 500/501 ký tự ghi chú); R1–R7 cho từng use case, kể cả trùng với bản đã lưu trữ, sửa trùng chính mình, lưu trữ khi `activeAssetCount > 0` bị chặn, xoá khi `hasAnyAsset` bị chặn |
| DAO | Room in-memory trên Robolectric | Unique index `nameKey` chặn trùng; truy vấn danh sách tách đang hoạt động / đã lưu trữ; Flow phát lại khi dữ liệu đổi |
| ViewModel | coroutines-test, Turbine | Trạng thái trống → có dữ liệu; lỗi hiện đúng trường; luồng R2 "Khôi phục" |
| UI | Compose UI Test trên Robolectric | Thêm nền tảng từ màn trống đến S3; lỗi tên trống / trùng hiện dưới ô; lưu trữ → biến khỏi danh sách, xuất hiện trong "Đã lưu trữ"; khôi phục; hỏi "Bỏ thay đổi?" |
| Database schema | Kiểm `app/schemas/.../1.json` được sinh và commit | Nền cho migration từ F-002 trở đi |

- Test viết trước, thấy đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain` và `data`: ≥ 90% dòng, ≥ 80% nhánh. Giao diện không đặt ngưỡng.
- Mock chỉ ở ranh giới (`Clock`, `IdGenerator`, `PlatformUsageReader`); không `sleep`.

## Boundaries

- **Always:** chạy `./gradlew spotlessCheck testDebugUnitTest` trước khi commit · tiền và số lượng dùng `BigDecimal` · mọi chuỗi giao diện trong `strings.xml` · mọi số tiền hiển thị qua `MoneyText` · quy tắc nghiệp vụ trong `domain` kèm test.
- **Ask first:** đổi cấu trúc database (từ version 2 trở đi phải có migration và test migration) · thêm thư viện ngoài danh sách Tech Stack · thêm bất kỳ quyền Android nào.
- **Never:** thêm quyền `INTERNET` · ghi tên, ghi chú, số tiền vào log · xoá cứng dữ liệu đã có lịch sử · commit secret, keystore hay file `local.properties` · tải font hoặc tài nguyên qua mạng.

## Success Criteria

**Phần 0**
- [x] `./gradlew assembleDebug` build thành công; app mở được trên Android 8.0 (API 26) và bản mới nhất. *Mới chạy trên máy thật Android 15 (API 35); người dùng chấp nhận bỏ qua API 26 và API 37 ở F-001 (2026-12-05), kiểm khi có máy ảo.*
- [x] Thanh điều hướng dưới có đúng 4 tab Tổng quan / Tài sản / Mục tiêu / Lịch sử; 3 tab chưa làm hiện "Sắp có".
- [x] Theme sáng và tối dùng đúng bảng màu theo vai trò của bộ token, đổi theo cài đặt hệ thống; font Manrope đóng gói trong app.
- [x] Manifest đã merge không xin quyền nào ngoài quyền chữ ký của chính app (`com.aha.wealth.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, do `androidx.core` tự thêm), đặc biệt không có `android.permission.INTERNET` (kiểm bằng `aapt dump permissions` hoặc test đọc manifest đã merge).
- [x] `app/schemas/com.aha.wealth.core.database.AhaDatabase/1.json` tồn tại và được commit.
- [x] `./gradlew spotlessCheck testDebugUnitTest koverVerifyDebug` xanh.

**F-001**
- [x] Từ màn trống, thêm "Vietcombank" loại Ngân hàng → mở S3 của nó; quay lại S1 thấy một dòng "Vietcombank · 0 ₫ · 0 tài sản".
- [x] Thêm "  vietcombank  " → bị chặn với "Đã có nền tảng tên này". Thêm "VÍ MOMO" khi đã có "Ví MoMo" → bị chặn.
- [x] Tên 50 ký tự lưu được; 51 ký tự bị chặn. Ghi chú 500 ký tự lưu được; 501 bị chặn.
- [x] Sửa "Ví MoMo" thành "VÍ MOMO" (chính nó) lưu được.
- [x] Lưu trữ nền tảng → biến khỏi danh sách chính, hiện trong "Đã lưu trữ (1)"; khôi phục → trở lại danh sách chính.
- [x] Thêm tên trùng với một nền tảng đã lưu trữ → thấy thông báo kèm nút "Khôi phục"; chạm → nền tảng đó trở lại và mở S3 của nó.
- [x] Lưu trữ khi `activeAssetCount > 0` bị chặn với thông báo đúng số N (test domain).
- [x] Xoá chỉ hiện khi `hasAnyAsset = false`; xoá xong nền tảng biến mất hoàn toàn.
- [x] Danh sách sắp xếp theo tên tiếng Việt đúng thứ tự (ví dụ "Ă..." sau "A...", "Đ..." sau "D...").
- [x] Bấm quay lại ở S2 khi có thay đổi chưa lưu → hỏi "Bỏ thay đổi?".

## Open Questions

Không có. (Q-001 nợ và Q-002 ngoại tệ của brief không ảnh hưởng F-001: nền tảng không có tiền tệ, và khoản nợ nếu có sẽ được quyết định ở spec riêng.)
