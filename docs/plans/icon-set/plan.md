# Implementation Plan: Đổi bộ icon theo prototype

**Trạng thái:** Đã duyệt 2026-12-10; nhóm B và cả hai Open Questions chọn theo đề xuất. T1–T4 xong 2026-12-10. T5: đã chụp trên máy các màn Mở khoá, Tổng quan, Tài sản, Nền tảng, Thêm nền tảng, Chi tiết tài sản, Lọc, Mục tiêu, Lịch sử, Báo cáo, Cài đặt; vẽ lại `ic_platform_gold_vault` và `ic_platform_other` sau khi xem. Còn chờ người duyệt xem icon nhóm B và theme tối.

Nguồn: prototype trong [`docs/design/prototype/`](../../design/prototype/). Bản trong repo trùng với canvas thiết kế; đã so `Main`, `AssetList`, `Settings` ngày 2026-12-10.

## Overview

Code hiện dùng **Material Icons Core, kiểu Filled** (`androidx.compose.material:material-icons-core`) và 7 drawable tự vẽ. Gói core thiếu icon nên nhiều chỗ mượn icon sai nghĩa: tab Mục tiêu dùng `Star`, tab Lịch sử dùng `DateRange`, loại nền tảng dùng `Build`, `Favorite`, `ShoppingCart`…

Prototype không dùng thư viện. Icon là SVG vẽ tay, chỉ có nét viền: viewBox 24, `stroke-width` 1.75 (vài icon 2), đầu nét và góc nối bo tròn.

Việc cần làm:
- chuyển các SVG đó thành vector drawable;
- vẽ thêm theo cùng kiểu những icon code cần mà prototype chưa có;
- thay mọi `Icons.*` trong `app/src/main`;
- gỡ dependency `material-icons-core`.

Không đổi hành vi, câu chữ hay `contentDescription`.

## Hiện trạng (đọc lại repo 2026-12-10)

- `Icons.*` nằm trong 33 file của `app/src/main`, gồm 23 icon khác nhau.
- Drawable đang có:
  - `ic_warning`, `ic_filter_list`, `ic_visibility`, `ic_visibility_off`: hình Material đặc, cần vẽ lại theo prototype;
  - `ic_fingerprint`, `ic_backspace`: hình đặc, cần chỉnh lại thành nét viền;
  - `ic_notification`: giữ nguyên.
- Hai API nhận `ImageVector`:
  - `AhaTopAppBar(navigationIcon: ImageVector = ArrowBack)`, ở [AhaTopAppBar.kt:25](../../../app/src/main/java/com/aha/wealth/core/designsystem/AhaTopAppBar.kt);
  - `TopLevelDestination(…, icon: ImageVector)`, ở [TopLevelDestination.kt:17-20](../../../app/src/main/java/com/aha/wealth/core/navigation/TopLevelDestination.kt).
- `PlatformTypeIcon` ánh xạ `PlatformType` sang `ImageVector`.
- Kích thước: `AhaSize.icon` 24dp, `AhaSize.iconSm` 16dp.
- Test UI tìm icon theo `contentDescription`, không theo hình. Đổi hình không làm vỡ test.

## Architecture Decisions

| Quyết định | Lý do |
|---|---|
| Icon là vector drawable XML trong `res/drawable/ic_*.xml`. Nơi gọi dùng `Icon(painterResource(R.drawable.ic_x), …)` | Đây là cách dự án đang dùng với `ic_warning`, `ic_filter_list`. Không cần thêm lớp bọc (`AhaIcons`) hay thư viện. |
| Hai API trên và `PlatformTypeIcon` đổi từ `ImageVector` sang `@DrawableRes Int` | Một kiểu dữ liệu cho mọi icon. Không phải chuyển `ImageVector.vectorResource` ở từng chỗ. |
| Quy cách XML: `fillColor="@android:color/transparent"`, `strokeColor="@android:color/black"`, `strokeWidth` theo SVG, `strokeLineCap="round"`, `strokeLineJoin="round"`. `pathData` chép nguyên từ SVG (`<circle>`/`<rect>` đổi thành path). Icon có chiều (`ic_back`, `ic_chevron_right`) thêm `autoMirrored="true"`. | Màu do `Icon(tint)` của theme quyết định, không ghi cứng màu. Hình giữ đúng prototype. |
| `ic_more_vert` dùng `fillColor`, không có nét | Trong prototype, ba chấm là hình tô đặc. |
| Chevron lên và xuống là hai drawable riêng, không xoay bằng `Modifier.rotate` | Nơi gọi đổi icon theo `expanded`, nên chỉ cần thay tên icon. |
| Gỡ `material-icons-core` khỏi `app/build.gradle.kts` và `libs.versions.toml` | Nếu còn sót `Icons.*` thì build báo lỗi ngay. Đây là chốt chặn, không cần test quét mã nguồn. |

## Danh sách icon

### A. Chuyển từ prototype

| Drawable | Hình | Thay cho | Nơi gọi |
|---|---|---|---|
| `ic_tab_overview` | Ngôi nhà | `Filled.Home` | `TopLevelDestination.OVERVIEW` |
| `ic_tab_assets` | Ví | `AutoMirrored.Filled.List` | `TopLevelDestination.ASSETS` |
| `ic_tab_goals` | Hồng tâm | `Filled.Star` | `TopLevelDestination.GOALS` |
| `ic_tab_history` | Đồng hồ | `Filled.DateRange` | `TopLevelDestination.HISTORY` |
| `ic_add` (nét 2) | Dấu + | `Filled.Add` | `DashboardScreen`, `AssetsTabScreen`, `GoalsScreen`, `AssetFormFields`, `PlatformListGroup` |
| `ic_back` | Chevron trái | `AutoMirrored.Filled.ArrowBack` | `AhaTopAppBar` (mặc định) |
| `ic_chevron_right` | Chevron phải | `AutoMirrored.Filled.KeyboardArrowRight` | `ShareListItem`, `SettingsRows`, `StaleThresholdsScreen`, `AssetDetailSections`, `StaleSummaryBanner` |
| `ic_close` | Dấu X | `Filled.Close`, `Filled.Clear` | `RecordTransactionScreen`, `CategoryFormScreen`, `CategoryPickerScreen`, `QuickUpdateScreen`, `AssetFilterSheet`, `HistoryControls`, `AssetSearchBar` |
| `ic_more_vert` (đặc) | 3 chấm dọc | `Filled.MoreVert` | `CategoryFormDialogs`, `AssetDetailMenu`, `PlatformDetailMenu`, `AssetsTabScreen`, `GoalDetailMenu` |
| `ic_search` | Kính lúp | `Filled.Search` | `AssetSearchBar`, `HistoryControls` |
| `ic_filter_list` | 3 vạch ngắn dần | vẽ lại file đã có | `AssetSearchBar` |
| `ic_warning` (nét 2) | Tam giác | `Filled.Warning` và vẽ lại file đã có | `StaleBadge`, `StaleBanner`, `StaleSummaryBanner`, `BackupScreen` |
| `ic_visibility` / `ic_visibility_off` | Mắt / mắt gạch chéo | vẽ lại file đã có | `DashboardScreen`, `PasswordField` |
| `ic_settings` | Thanh trượt | `Filled.Settings` | `DashboardScreen` |
| `ic_info` | Chữ i trong vòng tròn | `Outlined.Info` | `ReportsSection` |

### B. Vẽ thêm theo cùng kiểu (prototype không có)

Mỗi icon trong nhóm này là đề xuất của mình. Cần xem lại hình trên máy.

| Drawable | Hình | Thay cho | Nơi gọi |
|---|---|---|---|
| `ic_chevron_down` / `ic_chevron_up` | Chevron xuống / lên | `Filled.KeyboardArrowDown/Up`, `Filled.ArrowDropDown` | `AssetFormSections`, `AssetGroupCard`, `PlatformRow`, `FoldedGoals`, `AssetEditFields` |
| `ic_calendar` | Lịch | `Filled.DateRange` | `AssetFormFields`, `GoalFormFields` |
| `ic_edit` | Bút chì | `Filled.Edit` | `AssetsTabScreen` |
| `ic_platform_bank` | Toà nhà có cột | `Filled.AccountBox` | `PlatformTypeIcon` |
| `ic_platform_securities` | Đường xu hướng đi lên | `Filled.Build` | `PlatformTypeIcon` |
| `ic_platform_fund` | Biểu đồ tròn | `Filled.Favorite` | `PlatformTypeIcon` |
| `ic_platform_e_wallet` | Điện thoại | `Filled.ShoppingCart` | `PlatformTypeIcon` |
| `ic_platform_cash` | Tờ tiền | `Filled.Lock` | `PlatformTypeIcon` |
| `ic_platform_gold_vault` | Thỏi vàng | `Filled.Place` | `PlatformTypeIcon` |
| `ic_platform_other` | 3 chấm ngang | `Filled.MoreVert` | `PlatformTypeIcon` |
| `ic_fingerprint`, `ic_backspace` | Giữ hình, đổi sang nét viền 1.75 | file đã có | `UnlockScreen`, `PinPad` |

Giữ nguyên `ic_notification`: Android cần hình đặc một màu cho icon trên thanh trạng thái.

### C. Có trong prototype nhưng chưa có chỗ dùng (xem Open Questions)

`ic_add_asset`, `ic_record_transaction` (hai dòng trong `AddNewSheet`), `ic_export`, `ic_restore` (hai dòng trong `BackupScreen`), `ic_lock` (chân trang Cài đặt), `ic_check` (màn "Đã lưu").

## Tasks

### T1. Icon nhóm A + thanh điều hướng + `AhaTopAppBar`
- Tạo hoặc vẽ lại các drawable ở bảng A.
- Đổi `TopLevelDestination.icon` và `AhaTopAppBar.navigationIcon` sang `@DrawableRes Int`, rồi cập nhật mọi nơi gọi.
- Thay mọi nơi gọi trong bảng A.
- **Xong khi:** test mới `IconResourcesTest` (Robolectric) nạp được từng drawable trong danh sách A bằng `ImageVector.vectorResource`, không lỗi. Mọi test hiện có vẫn qua.

### T2. Icon nhóm B (trừ loại nền tảng)
- Vẽ `ic_chevron_down/up`, `ic_calendar`, `ic_edit`; vẽ lại `ic_fingerprint`, `ic_backspace`.
- Thay mọi nơi gọi.
- **Xong khi:** `IconResourcesTest` có thêm các icon này và qua.

### T3. Icon loại nền tảng
- Vẽ 7 icon `ic_platform_*`.
- `PlatformTypeIcon` trả `@DrawableRes Int`.
- **Xong khi:** test của `PlatformTypeIcon` kiểm mỗi `PlatformType` ứng với một drawable riêng và đủ mọi giá trị enum. Thêm 7 icon vào `IconResourcesTest`.

### T4. Gỡ `material-icons-core`
- Xoá dòng trong `app/build.gradle.kts` và `gradle/libs.versions.toml`.
- **Xong khi:** `assembleDebug` qua, tức là không còn `Icons.*`; cả gate trước PR qua.

### T5. Kiểm trên máy
- Chụp các màn: Tổng quan, Tài sản, Mục tiêu, Lịch sử, Cài đặt, Sao lưu, Thêm tài sản, Ghi giao dịch, Mở khoá, Nền tảng. Kiểm cả theme sáng và tối.
- So từng icon với prototype về nét, kích thước, căn giữa, và chiều khi đặt ngôn ngữ RTL.
- Ghi kết quả vào PR.

Gate trước PR: `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug :app:minifyReleaseWithR8`.

Nhánh `refactor/icon-set` tạo từ `main`. Mỗi task một commit, ví dụ `refactor(designsystem): replace material icons with prototype drawables`.

## Rủi ro

- **Nét 1.75 ở 16dp** (`AhaSize.iconSm`, ví dụ `StaleBadge`): nét có thể mảnh và mờ. Xem ở T5; nếu cần, dùng bản nét 2 như prototype làm ở badge giá cũ.
- **Icon nhóm B là thiết kế mới**, chưa có trên prototype. Người duyệt có thể muốn sửa hình. Mỗi icon chỉ là một file XML, nên sửa không ảnh hưởng code.
- **`lintDebug`** có thể cảnh báo `VectorPath` nếu path quá dài. Các path ở đây đều ngắn, nên khả năng thấp.

## Open Questions

1. **Nhóm C:** gắn 6 icon này vào các màn đã có (`AddNewSheet`, `BackupScreen`, chân trang Cài đặt) ngay trong plan này, hay để sau? Đề xuất: **để sau.** Gắn thêm là thay đổi giao diện, không chỉ đổi icon, nên nên làm ở một PR riêng.
2. **Icon nhóm B** do mình vẽ theo kiểu của prototype rồi bạn duyệt trên máy, hay cần thêm vào canvas thiết kế để duyệt trước? Đề xuất: **vẽ trong code, duyệt ở T5.**
