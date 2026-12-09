# Implementation Plan: F-009 — Ẩn số tiền

**Trạng thái:** Đã duyệt 2026-12-06, chọn theo đề xuất ở cả hai Open Questions. Đã làm xong T1–T7, phần tự động; còn kiểm trên máy với tài sản thật (mặt nạ, TalkBack) và người dùng duyệt trước khi mở PR.

Spec: [`docs/specs/f-009-hide-amounts/spec.md`](../../specs/f-009-hide-amounts/spec.md) (rev 1, đã duyệt 2026-12-06) · Spec liên quan: [`f-019`](../../specs/f-019-settings/spec.md) (bảng `app_setting`, nhóm "Hiển thị" của S-S1) · Brief: [`docs/requirements/aha-wealth/brief.md`](../../requirements/aha-wealth/brief.md) (rev 2) · Plan trước: [`f-008`](../f-008-stale-data/plan.md)

## Overview

Chạm nút mắt ở S0 thì mọi số tiền chỉ để đọc trên mọi màn thành `•••••• ₫`. Trạng thái này được nhớ giữa các lần mở app.
- Không che: %, số lượng, ngày, hình dạng biểu đồ, ô đang nhập (H5, H6).
- Cùng trạng thái có công tắc "Ẩn số tiền" trong Cài đặt, nhóm **Hiển thị**.

Database lên **version 6**: F-009 tạo bảng `app_setting` theo đúng định nghĩa của spec F-019, vì F-019 chưa làm.

Thứ tự làm:
1. Dữ liệu trước.
2. Chuẩn bị test cho mặc định "ẩn" (H2).
3. Sau đó mỗi task là một vùng màn người dùng thấy được.
4. Cuối cùng là Cài đặt, test kiến trúc H7 và luồng nghiệm thu.

## Hiện trạng repo (đã kiểm 2026-12-06 trên `upstream/main` 0565cda)

**Database**
- `AHA_DATABASE_VERSION = 5`; schema `1.json`–`5.json`. `withAhaSetup()` gắn `Migration1To2` … `Migration4To5` và `DefaultCategorySeed`.
- Chưa có bảng `app_setting`, chưa có DataStore hay `SharedPreferences`. Spec F-019 định nghĩa bảng: `key TEXT` khoá chính, `value TEXT NOT NULL`. Migration chỉ tạo bảng, không chèn dòng; thiếu dòng thì dùng mặc định trong code.
- Mẫu test migration: `Migration4To5Test`. DAO được cung cấp ở module của từng gói (`AssetDataModule.provideCategoryDao`).

**Định dạng số tiền**
- `MoneyFormatter.formatVnd` (`core/designsystem`) đã dùng khoảng trắng không ngắt trước "₫". `MoneyText` gọi hàm này.
- **20 chỗ gọi `formatVnd` ngoài `core/designsystem`, trong 10 file** (`grep -rn "formatVnd" app/src/main`):

| File | Chỗ | Theo spec |
|---|---|---|
| `dashboard/TotalCard.kt` | `changeAmountText` (D7) | Che, chỉ còn % (H5) |
| `asset/detail/AssetDetailHeader.kt` | giá một đơn vị trong dòng định giá | Che |
| `asset/detail/ValuationHistory.kt` | giá một đơn vị của mốc; mô tả biểu đồ (2 chỗ) | Che; mô tả bỏ phần số tiền |
| `asset/detail/AssetDetailScreen.kt` | snackbar "Đã lưu giá trị … ngày …" | Che (H4) |
| `asset/detail/ValuationSheetFields.kt` | "thay mốc {giá trị}" (`replacedValue`) | Che: số của mốc đã có, không phải số đang nhập |
| `asset/detail/ValuationSheetFields.kt` | công thức, "Giá trị mới", mức chênh (4 chỗ) | Không che (H6) |
| `asset/form/AssetQuantityFields.kt` | công thức trong form | Không che (H6) |
| `quickupdate/QuickUpdateCards.kt` | "Lần trước: …", giá, dòng "Không đổi" (4 chỗ) | Che |
| `quickupdate/QuickUpdateRowFields.kt` | "= {giá trị mới}" tính từ ô nhập | Không che (H6) |
| `quickupdate/QuickUpdateChange.kt` | mức chênh của dòng (dùng cả ở dòng đang nhập và ở màn "Đã lưu") | Dòng đang nhập: không che. Màn "Đã lưu": che, chỉ còn % |
| `quickupdate/QuickUpdateSaved.kt` | tổng trước / sau | Che |

- `MoneyText` có 13 chỗ dùng trong 11 file. Hai chỗ thuộc ô nhập: giá trị trong form (`AssetQuantityFields.kt:138`) và "Giá trị mới" của sheet (`ValuationSheetFields.kt:153`).
- Không ViewModel nào ghép sẵn chuỗi có số tiền: H7 phần ViewModel đã đúng.
- Biểu đồ S7 (`ValuationChart`) chỉ có ngày ở hai đầu, chưa có "Thấp nhất / Cao nhất". F-010 chưa làm.

**Giao diện**
- `MainActivity` → `AhaTheme { AhaApp() }`. `AhaApp` (47 dòng) chỉ có `Scaffold` và `AhaNavHost` (184 dòng).
- S0: `Wordmark(onOpenSettings)` trong `DashboardScreen` (161 dòng); bên phải là nút bánh răng của F-008. Có `Icons.Filled.Settings`, nhưng `material-icons-core` **không có** icon con mắt (`Visibility` / `VisibilityOff` thuộc `material-icons-extended`).
- S-S1: `SettingsScreen.kt` (183 dòng) có nhóm Dữ liệu và Giới thiệu, chưa có ViewModel. `SettingsRoute` nhận `onBack`, `onOpenStaleThresholds`, `onOpenCategories`.

**Test**
- 24 file test so khớp chuỗi có "₫" (100 chỗ). Tổng có 31 lần `setContent`. Các test flow (`createAndroidComposeRule<MainActivity>`) chạy với DB mới, nên `hide_amounts` thiếu khoá, tức là hiện.
- Kover chỉ tính `com.aha.wealth.domain` và `com.aha.wealth.data`.
- Chưa có test nào đọc mã nguồn để kiểm kiến trúc. `DesignTokenFile.kt` là mẫu đọc file trong test.

**Chưa có trên `main`, ảnh hưởng tới Success Criteria của spec**
- F-017 (backup / khôi phục): tiêu chí "khôi phục file có `hide_amounts = true` → mở lên đang ẩn" chưa kiểm được. Bảng `app_setting` sẽ đi theo backup khi F-017 làm.
- F-018 (màn khoá): tiêu chí "mở lại qua màn khoá" kiểm bằng cách tạo lại activity, không có bước khoá.

## Architecture Decisions

| Quyết định | Lý do |
|---|---|
| `domain/settings/AppSettingsRepository` có `observeHideAmounts(): Flow<Boolean>` và `setHideAmounts(Boolean)`. `data/settings`: `AppSettingEntity`, `AppSettingDao` (`observe(key)`, `upsert`), `RoomAppSettingsRepository`. Khoá `hide_amounts`, giá trị `"true"` / `"false"`; thiếu khoá hoặc giá trị lạ thì `false` | Đúng spec F-009 và F-019. F-019 sau này thêm `update_reminder_days` vào cùng repository |
| `Migration5To6` chỉ `CREATE TABLE app_setting`. DB lên 6 qua hằng `AHA_DATABASE_VERSION` | Spec F-019: migration không chèn dòng |
| `enum class AmountVisibility { VISIBLE, HIDDEN }` và `LocalAmountVisibility = staticCompositionLocalOf { HIDDEN }` ở `core/designsystem` | Đúng code style của spec; H2 nằm ngay ở giá trị mặc định |
| `MaskedAmount.TEXT = "•••••• ₫"` (6 × U+2022, U+00A0, "₫"). `MoneyText` khi ẩn hiện chuỗi này kèm `contentDescription` "Số tiền đã ẩn" | H3 |
| `MoneyText(…, entered: Boolean = false)`: `true` luôn hiện số thật. Thêm `rememberMoneyFormatter()` (theo trạng thái ẩn) và `rememberEnteredMoneyFormatter()` (luôn thật, chỉ dùng cho số đang nhập hoặc tính từ ô nhập) | Test H7 cấm `formatVnd` ngoài `core/designsystem`, nên ô nhập (H6) cũng phải có lối định dạng nằm trong `core/designsystem`. Tên hàm nói rõ chỗ được dùng |
| `AmountVisibilityViewModel` (Hilt) đọc `observeHideAmounts()` rồi `stateIn(…, initialValue = HIDDEN)`. `AhaApp` lấy ViewModel này và bọc `AhaNavHost` bằng `CompositionLocalProvider(LocalAmountVisibility provides …)` | H2: chưa đọc xong thì ẩn. Một chỗ cung cấp cho mọi màn |
| Đổi trạng thái: nút mắt gọi `DashboardViewModel.setHideAmounts`; công tắc gọi `SettingsViewModel.setHideAmounts` (ViewModel mới, nhỏ). Cả hai ghi vào repository; giá trị đang hiện đọc từ `LocalAmountVisibility` | Không phải truyền lambda qua `AhaNavHost` (184 dòng). Một nguồn dữ liệu, `Flow` phát lại cho mọi màn (H1) |
| Mức chênh khi ẩn chỉ còn mũi tên và % có dấu: S0 "▲ +1,6%", màn "Đã lưu" của cập nhật nhanh "▲ +0,5%". Không có % (tổng trước bằng 0) thì chỉ còn mũi tên | H5 và điểm tự điền 2 của spec. Trường hợp không có % xem Open Questions |
| Mô tả biểu đồ S7 khi ẩn dùng chuỗi mới, bỏ phần "từ … đến …" của số tiền: "Biểu đồ giá 1 {đơn vị} từ {ngày} đến {ngày}" | Ví dụ trong spec |
| Icon con mắt: 2 vector `ic_visibility` / `ic_visibility_off` trong `res/drawable` (path Material, Apache 2.0), không thêm `material-icons-extended` | Chỉ cần 2 icon; không thêm thư viện (chốt 2026-12-06) |
| Test màn hình: thêm helper `AmountsVisible { … }` trong `testing/` (bọc `CompositionLocalProvider` với `VISIBLE`). Test nào so khớp số tiền thì bọc nội dung bằng helper này | Giữ mặc định ẩn (H2) mà 24 file test cũ không đỏ. Test mới về trạng thái ẩn thì không bọc |
| Tách các dòng của S-S1 ra `SettingsRows.kt` (`Section`, `NavRow`, `InfoRow`, `SwitchRow`) | `SettingsScreen.kt` đang 183 dòng, thêm nhóm Hiển thị thì vượt 200 |
| Test kiến trúc `MoneyFormattingArchitectureTest`: quét `app/src/main/java`, chỉ file trong `core/designsystem` được chứa `formatVnd` | H7 |

## Dependency Graph

```
T1 DB v6 + AppSettingsRepository ──┐
T2 Prefactor: AmountVisibility + helper test ──┴── T3 Nút mắt S0 + MoneyText che ──┬── T4 S7 + sheet cập nhật giá ──┐
                                                                                 ├── T5 Cập nhật nhanh ────────────┼── T7 H7 + luồng nghiệm thu
                                                                                 └── T6 Công tắc trong Cài đặt ────┘
```

T1 và T2 chạy song song được. T4, T5, T6 cũng song song được sau T3, vì không sửa chung file. Lần build này vẫn làm tuần tự theo số task.

## Task List

### Phase 1: Nền

#### Task 1: Database version 6, bảng `app_setting` và `AppSettingsRepository`

**Description:**
- `AppSettingEntity` (`app_setting`: `key` khoá chính, `value` NOT NULL) và `AppSettingDao` (`observe(key): Flow<String?>`, `upsert`).
- `Migration5To6`, `AhaDatabase` version 6 có thêm entity và `appSettingDao()`, schema `6.json`, gắn vào `withAhaSetup()`.
- `AppSettingsRepository` (domain) và `RoomAppSettingsRepository` (data), cùng module Hilt `SettingsDataModule`.

**Acceptance criteria:**
- [x] Test migration 5 → 6: có bảng `app_setting` rỗng; mọi bảng và dòng cũ giữ nguyên; các test migration cũ vẫn xanh.
- [x] Repository: thiếu khoá → `false`; `setHideAmounts(true)` → `Flow` phát `true`; đặt lại `false` → phát `false`; giá trị lạ (`"abc"`) → `false`.
- [x] "Cấu trúc dữ liệu" trong Cài đặt hiện 6 (đọc từ hằng, test có sẵn đổi số).

**Verification:** cổng đầy đủ (`./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`).

**Blocked by:** None.

**Files likely touched:** `data/settings/AppSettingEntity.kt` (mới), `data/settings/AppSettingDao.kt` (mới), `data/settings/RoomAppSettingsRepository.kt` (mới), `data/settings/SettingsDataModule.kt` (mới), `domain/settings/AppSettingsRepository.kt` (mới), `core/database/AhaDatabase.kt`, `core/database/Migration5To6.kt` (mới), `core/database/AhaDatabaseSetup.kt`, `app/schemas/.../6.json` (sinh ra). Test: `Migration5To6Test`, `RoomAppSettingsRepositoryTest` (mới).

**Estimated scope:** M (chủ yếu là file mới nhỏ).

**Kết quả (2026-12-06):** Xong. Cổng xanh: 706 test; độ phủ `domain` + `data` 1277/1293 dòng (98,8%), 540/574 nhánh (94,1%); lint 0 lỗi, 7 cảnh báo có sẵn.
- `AppSettingDao.upsert` dùng `@Insert(onConflict = REPLACE)` thay cho `@Upsert`: nhánh xung đột của `@Upsert` dựng `android.database.SQLException`, không chạy được trong test JVM. Bảng khoá–giá trị nên hai cách như nhau.
- `DashboardFlowTest` đổi "v5" thành "v6" (đọc hằng `AHA_DATABASE_VERSION`). `SettingsScreenTest` truyền số cố định nên không đổi.


#### Task 2: Prefactor — `AmountVisibility` và helper cho test cũ

**Description:** Thêm `AmountVisibility`, `LocalAmountVisibility` (mặc định `HIDDEN`) và `MaskedAmount.TEXT` ở `core/designsystem`; **chưa** có màn nào đọc chúng. Thêm `AmountsVisible { }` ở `app/src/test/.../testing/`. Bọc nội dung `setContent` của những test màn hình có so khớp số tiền bằng helper này. Không đổi hành vi; mục đích là để T3 bật che mà test cũ không đỏ.

**Acceptance criteria:**
- [x] Test: giá trị mặc định của `LocalAmountVisibility` là `HIDDEN`; `MaskedAmount.TEXT` đúng 6 × U+2022, U+00A0, "₫".
- [x] Mọi test màn hình có so khớp "₫" đã bọc `AmountsVisible`. Danh sách lấy bằng `grep -rl '₫' app/src/test`, bỏ các test flow chạy `MainActivity` và test thuần không có Compose.
- [x] Toàn bộ test cũ xanh, không đổi assertion nào.

**Verification:** cổng đầy đủ.

**Blocked by:** None.

**Files likely touched:** `core/designsystem/AmountVisibility.kt` (mới), `testing/AmountsVisible.kt` (mới), khoảng 15–20 file test màn hình (chỉ thêm một dòng bọc). Đây là thay đổi cơ học rộng, cố ý tách riêng (expand trước contract).

**Estimated scope:** M (nhiều file nhưng mỗi file một dòng).

**Kết quả (2026-12-06):** Xong, cổng xanh (708 test).
- `AmountsVisible { }` gồm luôn `AhaTheme`, nên mỗi test chỉ đổi `AhaTheme {` thành `AmountsVisible {`.
- Có 12 file test màn hình đã đổi. 10 test flow chạy `MainActivity` và 2 test thuần (`MoneyFormatterTest`, `QuickUpdateChangeTest`) không cần bọc.

### Checkpoint: Nền
- [x] Cổng xanh, DB lên 6, chưa có thay đổi nào người dùng thấy.

### Phase 2: Che số tiền

#### Task 3: Nút mắt ở S0, `MoneyText` che theo trạng thái

**Description:**
- `MoneyText` đọc `LocalAmountVisibility`: khi ẩn thì hiện `MaskedAmount.TEXT` với mô tả "Số tiền đã ẩn"; tham số `entered` luôn hiện số thật.
- `rememberMoneyFormatter()` và `rememberEnteredMoneyFormatter()`.
- `AmountVisibilityViewModel` và `AhaApp` cung cấp `LocalAmountVisibility`.
- Nút mắt bên trái bánh răng ở `Wordmark`: `toggleable`, mô tả "Ẩn số tiền" / "Hiện số tiền", gọi `DashboardViewModel.setHideAmounts`.
- Dòng D7 (`changeAmountText`) dùng formatter; khi ẩn chỉ còn mũi tên và %.
- Hai chỗ `MoneyText` của ô nhập (`AssetQuantityFields.kt:138`, `ValuationSheetFields.kt:153`) chuyển sang `entered = true`.

Từ task này, mọi chỗ dùng `MoneyText` (S0, S4, S8, S3, tổng nhóm, giá vốn ở S7, giá trị mốc) tự che theo trạng thái.

**Acceptance criteria:**
- [x] `MoneyText` khi ẩn: hiện "•••••• ₫", mô tả "Số tiền đã ẩn"; khi hiện: số thật; `entered = true`: luôn số thật.
- [x] ViewModel: giá trị đầu là `HIDDEN` trước khi repository phát (H2); repository phát `false` → `VISIBLE`.
- [x] S0 khi ẩn: không còn chuỗi khớp `\d{1,3}(\.\d{3})+ ₫`; % phân bổ vẫn hiện; dòng D7 thành "▲ +1,6% …"; nút mắt mô tả "Hiện số tiền", trạng thái `toggleable` đúng.
- [x] S4, S8, S3 khi ẩn: dòng tài sản "… · 1.000 cổ phiếu · •••••• ₫" (số lượng còn, tiền ẩn).
- [x] Form thêm tài sản khi ẩn: giá trị tính từ ô nhập vẫn là số thật.

**Verification:** cổng đầy đủ.

**Blocked by:** T1, T2.

**Files likely touched:** `core/designsystem/MoneyText.kt`, `core/designsystem/MoneyFormatting.kt` (mới, hai hàm `remember…`), `presentation/AmountVisibilityViewModel.kt` (mới), `presentation/AhaApp.kt`, `presentation/dashboard/DashboardScreen.kt`, `presentation/dashboard/DashboardViewModel.kt`, `presentation/dashboard/TotalCard.kt`, `presentation/asset/form/AssetQuantityFields.kt`, `presentation/asset/detail/ValuationSheetFields.kt`, `res/values/strings.xml`, `res/drawable/ic_visibility.xml` và `ic_visibility_off.xml` (mới). Test: `MoneyTextTest` (mới), `AmountVisibilityViewModelTest` (mới), `DashboardScreenTest`, `DashboardViewModelTest`, `AssetListScreenTest`.

**Estimated scope:** L. Giữ được trong một phiên vì phần lớn là file nhỏ. Nếu dài thì tách phần icon và nút ra task riêng.

**Kết quả (2026-12-06):** Xong, cổng xanh (723 test); lint không thêm cảnh báo. Các test flow chạy `MainActivity` vẫn xanh, không phải sửa.
- Test mới: `MoneyTextTest`, `AmountVisibilityViewModelTest`, `DashboardHideAmountsTest` (S0 khi ẩn, nút mắt, vị trí bên trái bánh răng), một ca trong `DashboardViewModelTest`, `AssetListScreenTest` và `AssetFormScreenTest`.
- `assertNoAmountShown()` (`testing/AmountTextAssertions.kt`) quét mọi chữ và mô tả trên màn theo mẫu `\d{1,3}(\.\d{3})+ ₫`. Các task sau dùng lại.
- S8 và S3 dùng chung `AssetRow` và `MoneyText` với S4, nên ca S4 phủ cả hai.
- `changeAmountText(change, money)`: `money` là `null` khi ẩn. Kết quả là "▲ +1,6%", hoặc chỉ "▲" khi không có % (Open Question 2).
- Nút mắt là `IconToggleButton`, nên trình đọc màn hình đọc được trạng thái bật/tắt.

#### Task 4: S7 và sheet "Cập nhật giá" khi ẩn

**Description:** Chuyển các chỗ `formatVnd` của S7 sang `rememberMoneyFormatter()`: giá một đơn vị trong dòng định giá, giá một đơn vị của mốc, snackbar "Đã lưu giá trị … ngày …", "thay mốc {giá trị}". Mô tả biểu đồ khi ẩn dùng chuỗi không có số tiền. Công thức, "Giá trị mới" và mức chênh trong sheet, cùng công thức trong form, chuyển sang `rememberEnteredMoneyFormatter()` (H6).

**Acceptance criteria:**
- [x] S7 khi ẩn: giá trị "•••••• ₫"; dòng "Định giá •••••• ₫ / cổ phiếu · 05/12/2026 · nhập tay"; giá vốn, giá vốn trung bình, giá trị từng mốc đều ẩn; số lượng và ngày còn.
- [x] Mô tả biểu đồ khi ẩn: "Biểu đồ giá 1 cổ phiếu từ 01/12/2026 đến 05/12/2026", không có số tiền.
- [x] Sheet khi ẩn: ô điền sẵn, công thức, "Giá trị mới", mức chênh là số thật; "thay mốc" thì ẩn.
- [x] Lưu khi đang ẩn: snackbar "Đã lưu giá trị •••••• ₫ ngày …".

**Verification:** cổng đầy đủ.

**Blocked by:** T3.

**Files likely touched:** `presentation/asset/detail/AssetDetailHeader.kt`, `ValuationHistory.kt`, `AssetDetailScreen.kt`, `ValuationSheetFields.kt`, `presentation/asset/form/AssetQuantityFields.kt`, `res/values/strings.xml`. Test: `AssetDetailScreenTest`, `ValuationSheetContentTest` (thêm ca khi ẩn).

**Estimated scope:** M.

**Kết quả (2026-12-06):** Xong, cổng xanh; lint không thêm cảnh báo.
- Test mới: `AssetDetailHideAmountsTest` (S7, mô tả biểu đồ, snackbar) và một ca trong `ValuationSheetContentTest` (sheet khi ẩn).
- Thêm 2 chuỗi mô tả biểu đồ khi ẩn: `valuation_chart_description_unit_hidden`, `valuation_chart_description_value_hidden`.
- Ngoài `core/designsystem` chỉ còn 4 file cập nhật nhanh gọi `formatVnd` (T5).

#### Task 5: Màn cập nhật nhanh khi ẩn

**Description:** "Lần trước: …", giá một đơn vị và dòng "Không đổi" trong `QuickUpdateCards` chuyển sang `rememberMoneyFormatter()`. Tổng trước / sau ở `QuickUpdateSaved` cũng vậy. `RowChange.text()` nhận thêm hàm định dạng: dòng đang nhập truyền formatter "thật", màn "Đã lưu" truyền formatter theo trạng thái; khi ẩn chỉ còn mũi tên và %. "= {giá trị mới}" ở `QuickUpdateRowFields` giữ số thật.

**Acceptance criteria:**
- [x] Khi ẩn: "Lần trước: •••••• ₫ · 05/12/2026", dòng "Không đổi" ẩn tiền; số lượng và ngày còn.
- [x] Khi ẩn, dòng đang sửa: ô nhập, "= …" và mức chênh là số thật (H6).
- [x] Màn "Đã lưu" khi ẩn: tổng trước / sau ẩn, mức chênh "▲ +0,5%".

**Verification:** cổng đầy đủ.

**Blocked by:** T3.

**Files likely touched:** `presentation/quickupdate/QuickUpdateCards.kt`, `QuickUpdateChange.kt`, `QuickUpdateRowFields.kt`, `QuickUpdateSaved.kt`. Test: `QuickUpdateScreenTest`, `QuickUpdateChangeTest`.

**Estimated scope:** M.

**Kết quả (2026-12-06):** Xong, cổng xanh; lint không thêm cảnh báo. Ngoài `core/designsystem` không còn chỗ gọi `formatVnd`.
- `RowChange.text(format)`: `format` là `null` khi ẩn. `ChangeLine(change, entered = true)` dùng ở dòng đang sửa; màn "Đã lưu" truyền `entered = false`.
- Test mới: `QuickUpdateHideAmountsTest` và một ca trong `QuickUpdateChangeTest`.

#### Task 6: Công tắc "Ẩn số tiền" trong Cài đặt

**Description:** Thêm nhóm **Hiển thị** lên đầu S-S1 (thứ tự nhóm theo F-019: Hiển thị, …, Dữ liệu, Giới thiệu), gồm một dòng công tắc "Ẩn số tiền" với dòng phụ "Che mọi số tiền bằng ••••••. Đổi nhanh bằng nút con mắt ở Tổng quan." Thêm `SettingsViewModel` (`setHideAmounts`). Tách các dòng ra `SettingsRows.kt` để mỗi file dưới 200 dòng.

**Acceptance criteria:**
- [x] Nhóm Hiển thị nằm trên nhóm Dữ liệu; công tắc bật đúng khi `LocalAmountVisibility` là `HIDDEN`.
- [x] Gạt công tắc → repository nhận `setHideAmounts` đúng giá trị; dòng có vai trò `Switch` cho trình đọc màn hình.
- [x] Test S-S1 cũ (thứ tự nhóm, phiên bản, chân trang) vẫn xanh sau khi tách file.

**Verification:** cổng đầy đủ.

**Blocked by:** T1, T3.

**Files likely touched:** `presentation/settings/SettingsScreen.kt`, `presentation/settings/SettingsRows.kt` (mới), `presentation/settings/SettingsViewModel.kt` (mới), `res/values/strings.xml`. Test: `SettingsScreenTest`, `SettingsViewModelTest` (mới).

**Estimated scope:** M.

**Kết quả (2026-12-06):** Xong, cổng xanh; lint không thêm cảnh báo. `SettingsScreen.kt` 144 dòng, `SettingsRows.kt` 94 dòng.
- Công tắc đọc `LocalAmountVisibility`, giống nút mắt; `SettingsRoute` lấy `SettingsViewModel` qua `hiltViewModel()`.
- `SwitchRow` dùng `Modifier.toggleable(role = Role.Switch)` cho cả dòng; `Switch` bên trong không nhận chạm riêng.
- `SettingsScreenTest`: thêm nhóm Hiển thị vào thứ tự; bỏ "Hiển thị" và "Ẩn số tiền" khỏi danh sách "chưa có".

### Checkpoint: Che số tiền
- [x] Cổng xanh. Người dùng xem S0, S7, cập nhật nhanh và Cài đặt khi ẩn trước khi sang T7. — Đã qua: cổng xanh và PR được duyệt lúc merge (MVP release, 09/12/2026).

### Phase 3: Giữ quy tắc và nghiệm thu

#### Task 7: Test kiến trúc H7 và luồng nghiệm thu

**Description:**
- `MoneyFormattingArchitectureTest`: quét `app/src/main/java`, chỉ `core/designsystem` được chứa `formatVnd`.
- Luồng Hilt trên `MainActivity`:
  1. Chạm mắt ở S0, mở S7: thấy ẩn.
  2. Tạo lại activity (`ActivityScenario.recreate()`): vẫn ẩn.
  3. Mở Cài đặt, gạt công tắc, quay về S0: số hiện lại.
- Kiểm trên máy thật ở chế độ sáng và tối.

**Acceptance criteria:**
- [x] Test H7 xanh; thêm một `formatVnd` ngoài `core/designsystem` thì test đỏ (kiểm một lần bằng tay rồi bỏ).
- [x] Luồng trên xanh, kể cả bước tạo lại activity.
- [ ] Trên máy: đóng hẳn app khi đang ẩn, mở lại không thấy số thật loé lên (H2); TalkBack đọc "Số tiền đã ẩn"; nút mắt đúng màu theme ở hai chế độ. → Phần không loé số và màu nút mắt: đạt ở A2 của MVP release (09/12/2026). Phần TalkBack: M4, chủ sở hữu làm.
- [x] Độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.

**Verification:** cổng đầy đủ; kiểm tay trên máy (bật `stay awake` khi test, tắt khi xong).

**Blocked by:** T4, T5, T6.

**Files likely touched:** `app/src/test/.../core/designsystem/MoneyFormattingArchitectureTest.kt` (mới), `app/src/test/.../presentation/HideAmountsFlowTest.kt` (mới), `docs/plans/f-009-hide-amounts/plan.md`.

**Estimated scope:** S.

**Kết quả (2026-12-06):** Phần tự động xong. Cổng xanh: 736 test; độ phủ `domain` + `data` 1278/1293 dòng (98,8%), 540/574 nhánh (94,1%); lint 0 lỗi, 7 cảnh báo có sẵn.
- Thêm tạm một file gọi `formatVnd` ở `presentation/` thì `MoneyFormattingArchitectureTest` đỏ; đã xoá file đó.
- `HideAmountsFlowTest` kiểm luôn `hide_amounts` đã lưu trong DB trước khi tạo lại activity, vì ViewModel sống qua `recreate()`.
- **Kiểm trên máy (Z2461), mới được một phần:**
  - Cài đè lên DB thật: migration 5 → 6 chạy không lỗi, Cài đặt hiện "v6".
  - Nút mắt đổi icon, công tắc trong Cài đặt cùng trạng thái. Sau khi đóng hẳn app và mở lại thì vẫn ẩn. Chế độ sáng và tối đều dùng màu theme.
  - Máy chưa có tài sản nào, nên chưa xem được mặt nạ trên số tiền thật, và chưa thử TalkBack. Còn chờ người dùng kiểm.
  - Đã trả máy về trạng thái cũ: tắt ẩn, chế độ tối, `stayon false`.

### Checkpoint: Xong
- [x] Mọi Success Criteria của spec đã có test, trừ hai mục chờ F-017 / F-018 ghi ở dưới. — Đã qua: mục "chờ F-017" có `BackupRoundTripTest` (bảng `app_setting` khôi phục nguyên vẹn); mục chờ F-018 xong cùng F-018 (MVP release, 09/12/2026).
- [x] Người dùng duyệt trước khi mở PR. — Đã qua: PR đã được duyệt và merge (MVP release, 09/12/2026).

## Đối chiếu Success Criteria của spec

| Tiêu chí | Task |
|---|---|
| Nút mắt ở S0, chạm → ẩn, % còn, mô tả đổi | T3 |
| S4, S8, S3, S7, biểu đồ S7, cập nhật nhanh, Cài đặt khi ẩn | T3, T4, T5 (Cài đặt hiện không có số tiền) |
| Sheet "Cập nhật giá": ô thật, snackbar ẩn | T4 |
| Mở lại vẫn ẩn, không loé số thật | T3 (H2 ở ViewModel), T7 |
| Công tắc cùng trạng thái với nút mắt | T6, T7 |
| Khôi phục backup có `hide_amounts = true` | **Chờ F-017** (bảng đã có ở T1) |
| Trình đọc màn hình đọc "Số tiền đã ẩn" | T3, T7 |
| Test kiến trúc H7 | T7 |
| Cổng xanh, độ phủ | Mọi task |
| Kiểm trên máy sáng / tối | T7 |

Biểu đồ của S0 thuộc F-010, chưa có. Khi làm F-010, phần "Thấp nhất / Cao nhất" dùng `rememberMoneyFormatter()` và có kiểm tra "khi ẩn" (Boundaries của spec).

## Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Mặc định ẩn (H2) làm đỏ hàng loạt test cũ | Cao | T2 bọc trước bằng `AmountsVisible`, chưa đổi hành vi |
| Test flow chạy `MainActivity` đọc số tiền trước khi repository phát giá trị đầu, nên vẫn thấy mặt nạ | Trung bình | Các test này đã chờ dữ liệu bằng `waitUntil`; nếu vẫn đỏ thì chờ thêm đến khi số thật hiện ra, không đổi mặc định |
| Bỏ sót một chỗ hiện số tiền không qua `formatVnd` | Trung bình | Đã quét: ngoài `MoneyFormatter` không có `DecimalFormat` nào định dạng tiền. Test H7 chặn chỗ mới |
| Chuỗi ghép có số tiền ẩn (snackbar) bị trình đọc màn hình đọc thành "chấm chấm…" | Thấp | Chấp nhận ở lần này; kiểm trên máy ở T7, nếu khó nghe thì hỏi |

## Open Questions

**Đã chốt 2026-12-06 (chủ sản phẩm chọn theo đề xuất):**
1. Icon con mắt: vẽ 2 vector `ic_visibility` / `ic_visibility_off` trong `res/drawable` (path Material, Apache 2.0), không thêm `material-icons-extended`.
2. Mức chênh khi ẩn mà không có % (tổng trước bằng 0): chỉ còn mũi tên, ví dụ "▲ so với trước lần cập nhật nhanh 05/12/2026".
