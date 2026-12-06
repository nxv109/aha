# Implementation Plan: F-008 — Cảnh báo số liệu cũ

**Trạng thái:** Đã duyệt 2026-12-06 (kèm phạm vi thêm: vỏ S-S1, và hai lựa chọn kỹ thuật ở Open Questions). Đã làm xong 10 task theo `/nxv:build auto`, chờ duyệt để push và mở PR.

Spec: [`docs/specs/f-008-stale-data/spec.md`](../../specs/f-008-stale-data/spec.md) (rev 1, đã duyệt 2026-12-06) · Spec liên quan: [`f-019`](../../specs/f-019-settings/spec.md) (vỏ S-S1) · Brief: [`docs/requirements/aha-wealth/brief.md`](../../requirements/aha-wealth/brief.md) (rev 2) · Plan trước: [`f-007`](../f-007-dashboard/plan.md)

## Overview

Đánh dấu tài sản đang theo dõi mà mốc định giá hiện tại đã cũ hơn ngưỡng của nhóm, và cho biết bao nhiêu phần tổng tài sản đang dựa vào số cũ:
- dấu "Số liệu cũ {N} ngày" trên dòng tài sản ở S4, S8, S3 và màn cập nhật nhanh;
- dải cảnh báo ở S7 (chi tiết tài sản) và ở S0 (Tổng quan, chạm mở cập nhật nhanh);
- màn S-T1 "Ngưỡng số liệu cũ" để chỉnh ngưỡng theo từng nhóm, có "Đặt lại mặc định".

Database lên **version 5** (cột `asset_category.stale_after_days`).

**Phạm vi thêm (chủ sản phẩm chốt 2026-12-06):** F-008 làm luôn **vỏ S-S1** của F-019 để S-T1 có lối vào:
- nút bánh răng ở S0;
- màn Cài đặt theo bố cục F-019, chỉ có các dòng đã có trên `main`: nhóm **Dữ liệu** (Ngưỡng số liệu cũ, Nhóm tài sản) và **Giới thiệu** (Phiên bản, Cấu trúc dữ liệu), kèm chân trang.

Bảng `app_setting`, nhắc cập nhật, quyền thông báo và các dòng của F-009, F-017, F-018 vẫn để cho spec của chúng.

Thứ tự làm:
1. Dữ liệu và quy tắc trước.
2. Sau đó mỗi task là một chỗ người dùng thấy được.
3. Cuối cùng là đổi ngưỡng, Cài đặt và luồng nghiệm thu.

## Hiện trạng repo (đã kiểm 2026-12-06 trên `upstream/main` 99f19df)

**Database**
- `AhaDatabase` version 4, `exportSchema = true`, schema `1.json`–`4.json` trong `app/schemas`. `withAhaSetup()` gắn `Migration1To2`, `Migration2To3`, `Migration3To4` và callback `DefaultCategorySeed`.
- `AssetCategoryEntity` chưa có cột ngưỡng. `Migration3To4` thêm cột bằng `ALTER TABLE … ADD COLUMN … DEFAULT …` và khai `defaultValue` ở entity để khớp schema check; F-008 làm theo cùng kiểu.
- `DefaultCategorySeed.insert` ghi đủ cột của version 4 cho DB tạo mới; `insertVersion2` chỉ dùng trong migration 1 → 2 và không đổi.
- Test migration mẫu: `Migration3To4Test` (`MigrationTestHelper` của `room3-testing`).

**Domain**
- `AssetCategory` (domain/asset) chưa có ngưỡng. Có 12 chỗ dựng `AssetCategory(...)` trong `main`: 9 nhóm mặc định, `unknown`, mapping của `RoomAssetCategoryRepository`, `CreateCategoryUseCase` (nhóm tự tạo).
- `AssetCategoryRepository` có `get`, `update`, `observeAll` (cả nhóm đã lưu trữ, theo `sortOrder`), đủ cho đổi ngưỡng. Chưa có cách ghi nhiều nhóm trong một transaction.
- "Hôm nay" đang tính tại chỗ ở 6 nơi theo cùng một kiểu: `Instant.ofEpochMilli(clock.nowMillis()).atZone(zoneId).toLocalDate()`. `Clock` và `ZoneId` có provider trong `CoreModule`.
- Các nguồn dữ liệu cần mang tuổi số liệu:
  - `ObserveAssetsUseCase` → `AssetListItem` (S4, S8, S3 và S0 của F-007). Dựng trực tiếp ở 9 chỗ trong test; `main` lấy qua Hilt.
  - `ObserveQuickUpdateRowsUseCase` → `QuickUpdateRow` (màn cập nhật nhanh). Chưa đọc nhóm tài sản. 2 chỗ dựng trong test.
  - `ObserveAssetDetailUseCase` → `AssetDetail` (S7). Đã đọc nhóm. 7 chỗ dựng trong test.
- `SharePercent.of` (1 chữ số, half-up) trả `null` khi tổng bằng 0; S4 của spec cần 0,0 trong trường hợp đó.

**Giao diện**
- `AssetRow` (`AssetGroupCard.kt:72`) dùng chung cho S4, S8 (`CategoryAssetsScreen`) và S3 (`PlatformDetailScreen`); dòng gộp nhãn (`mergeDescendants`).
- Dòng cập nhật nhanh: `RowHeader` trong `QuickUpdateCards.kt` (gộp nhãn).
- S7: `AssetDetailContent` xếp `StoppedBanner`, `AssetHeader`, `UpdateValueButton`, … Dải S7 nằm giữa `AssetHeader` và `UpdateValueButton`.
- S0: `DashboardContent` xếp `TotalCard`, `AllocationCard`. Thanh trên chỉ có wordmark (`Wordmark()`), chưa có nút nào.
- Màu `warning` có sẵn ở `AhaTheme.extendedColors` (sáng `#86570C`, tối `#E8B866` theo token). Token chưa có màu nền nhạt cho `warning`.
- Icon: chỉ có `material-icons-core`, trong đó có `Icons.Filled.Warning` và `Icons.Filled.Settings`.
- `versionName = "0.1.0"` trong `app/build.gradle.kts`; `buildConfig` chưa bật.
- `AhaNavHost.kt` dài 181 dòng; thêm route Cài đặt thì vượt 200 dòng.
- Route có sẵn: `quick-update` (`QuickUpdateRoutes.QUICK_UPDATE`), `category/manage` (S8 của F-004, `CategoryRoutes.MANAGE`).

**Bản mẫu**
- `AssetList.dc.html`: dấu là một dòng chữ nhỏ đậm màu `warn` có icon tam giác, dưới dòng phụ.
- `AssetDetail.dc.html` (`AssetDetailStale`): thẻ viền `warn`, icon, tiêu đề đậm màu `warn` và một câu màu phụ.
- `Main.dc.html`: dải là một nút cao tối thiểu 48, icon `warn`, "**2 tài sản** chưa cập nhật giá…", mũi tên. Nút "Cài đặt" bên phải thanh trên.
- `Settings.dc.html`: mỗi nhóm có tiêu đề nhỏ màu phụ và một thẻ chứa các dòng (dòng điều hướng: nhãn, giá trị, mũi tên; dòng thông tin: nhãn, giá trị).
- Spec đã chốt các chỗ lệch bản mẫu: ngưỡng theo nhóm, chữ "Số liệu cũ", dải S0 ghi thêm %, vị trí dải S0 nằm dưới thẻ tổng.

## Architecture Decisions

| Quyết định | Lý do |
|---|---|
| `AssetCategory.staleAfterDays: Int = DefaultStaleThresholds.of(id)` | Nhóm tự tạo và `AssetCategory.unknown` tự nhận 35; không phải sửa 12 chỗ dựng |
| `DefaultStaleThresholds.of(categoryId)` (domain/stale) là nguồn duy nhất của mặc định. `Migration4To5`, `DefaultCategorySeed` và "Đặt lại mặc định" đều gọi hàm này | Mặc định không bị lặp ở SQL |
| Cột `stale_after_days INTEGER NOT NULL DEFAULT 35`, migration cập nhật 365 cho `real_estate` và `bond` | Cùng kiểu `Migration3To4`; nhóm tự tạo có sẵn nhận 35 đúng spec |
| `StaleRule.staleDays(status, currentDate, thresholdDays, today): Int?` và `StaleSummary.of(items, total)` là hàm thuần trong domain | Spec: tuổi và tổng hợp tính trong domain; test ở biên không cần Room |
| Ba use case nguồn (`ObserveAssets…`, `ObserveQuickUpdateRows…`, `ObserveAssetDetail…`) nhận thêm `Clock` + `ZoneId` và tính `staleDays` ngay trong `combine` | "Hôm nay" lấy tại mỗi lần phát (S7). Màn hiển thị không tự tính tuổi |
| `staleDays: Int? = null` thêm vào `AssetListItem`, `QuickUpdateRow`, `AssetDetail` | Có giá trị mặc định nên test cũ dựng các lớp này vẫn chạy |
| `Dashboard.stale: StaleSummary?` tính từ `AssetOverview.tracked` trong `ObserveDashboardUseCase` | Số trên dải S0 dùng cùng nguồn với dấu ở S4 |
| Đổi một ngưỡng: `get` → `copy(staleAfterDays, updatedAt)` → `update`. Đặt lại: thêm `AssetCategoryRepository.updateAll(categories)` chạy trong một transaction (`@Transaction` ở DAO) | Đặt lại chỉ phát một lần `Flow`. `updated_at` đổi theo để F-017 hợp nhất backup đúng |
| Composable dùng chung ở `presentation/stale/`: `StaleBadge`, `StaleBanner` (S7), `StaleSummaryBanner` (S0) | Đúng cấu trúc spec |
| Nền dải S0: `warning.copy(alpha = 0.12f)` trên `surface`, chữ `onSurface`, phần "{n} tài sản" màu `warning` đậm | Token chưa có màu nền nhạt cho `warning`; dùng màu của theme, không chép hex. Kiểm tương phản trên máy (T10) |
| Route Cài đặt tách ra `core/navigation/SettingsNavigation.kt` (`NavGraphBuilder.settingsGraph(navController)` cùng `SettingsRoutes`) | Giữ `AhaNavHost.kt` dưới 200 dòng; F-017 và F-018 thêm route vào đây |
| "Phiên bản" đọc `packageManager.getPackageInfo(packageName, 0).versionName`; "Cấu trúc dữ liệu" đọc hằng `AHA_DATABASE_VERSION` dùng chung với `@Database(version = …)` | Không phải bật `buildConfig`. Số version DB không thể lệch |

## Dependency Graph

```
T1 DB v5 + DefaultStaleThresholds ──┬── T3 Dấu trên dòng S4 / S8 / S3 ──┬── T6 Dải S0 → cập nhật nhanh
T2 StaleRule + StaleSummary ────────┤                                   │
                                    ├── T4 Dấu trên dòng cập nhật nhanh │
                                    ├── T5 Dải S7                       │
                                    └── T7 Đổi / đặt lại ngưỡng ── T8 S-T1 ── T9 Vỏ S-S1 + bánh răng
T3–T9 ── T10 Luồng nghiệm thu và kiểm trên máy
```

T3, T4, T5, T7 có thể chạy song song sau T1–T2. Trong lần build này vẫn làm tuần tự theo số task.

## Task List

### Phase 1: Nền

#### Task 1: Database version 5 — cột `stale_after_days`

**Description:**
- Thêm `DefaultStaleThresholds.of(categoryId)` và `ALLOWED = listOf(14, 35, 60, 90, 180, 365)` ở `domain/stale`.
- `AssetCategory.staleAfterDays` (mặc định theo `DefaultStaleThresholds`).
- `AssetCategoryEntity.staleAfterDays` (`stale_after_days`, `defaultValue = "35"`) và mapping hai chiều.
- `Migration4To5`, `AhaDatabase` version 5 qua hằng `AHA_DATABASE_VERSION`, schema `5.json`.
- `DefaultCategorySeed` ghi cột này cho DB tạo mới.

**Acceptance criteria:**
- [x] Test migration 4 → 5:
  - `real_estate`, `bond` có 365;
  - 7 nhóm mặc định khác có 35;
  - một nhóm tự tạo có sẵn ở version 4 có 35;
  - mọi dòng và cột cũ giữ nguyên.
- [x] DB tạo mới (callback) có đủ 9 nhóm với ngưỡng đúng mặc định.
- [x] `RoomAssetCategoryRepository` đọc và ghi `staleAfterDays`; nhóm tạo qua `CreateCategoryUseCase` nhận 35.
- [x] Các test migration cũ (`1→2`, `2→3`, `3→4`) vẫn xanh.

**Verification:** cổng đầy đủ (`spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`).

**Blocked by:** None.

**Files likely touched:** `domain/stale/DefaultStaleThresholds.kt` (mới), `domain/asset/AssetCategory.kt`, `data/asset/AssetCategoryEntity.kt`, `data/asset/RoomAssetCategoryRepository.kt`, `core/database/AhaDatabase.kt`, `core/database/Migration4To5.kt` (mới), `core/database/AhaDatabaseSetup.kt`, `core/database/DefaultCategorySeed.kt`, `app/schemas/.../5.json` (sinh ra). Test: `Migration4To5Test` (mới), `RoomAssetCategoryRepositoryTest`.

**Estimated scope:** M

**Kết quả (2026-12-06):**
- `DefaultStaleThresholds` (domain/stale) là nguồn duy nhất của mặc định: 365 cho `real_estate`, `bond`; 35 cho mọi nhóm khác. Có thêm `ALLOWED`.
- `AssetCategory.staleAfterDays` mặc định theo `DefaultStaleThresholds.of(id)`, nên nhóm tự tạo và `unknown` tự nhận 35.
- Cột `stale_after_days INTEGER NOT NULL DEFAULT 35`; `Migration4To5` cập nhật từng nhóm mặc định theo `DefaultStaleThresholds`; `DefaultCategorySeed` ghi cột này cho DB tạo mới. Schema `5.json` đã sinh.
- Version DB đọc từ hằng `AHA_DATABASE_VERSION` (dùng lại ở dòng "Cấu trúc dữ liệu", Task 9).
- Hai test cũ dựng `AssetCategoryEntity` theo vị trí (`CategoryDaoTest`, `RoomPlatformUsageReaderTest`) được thêm giá trị cột mới.

Cổng xanh, 650 test, độ phủ dòng 99,1 %, nhánh 94,1 %, lint 6 cảnh báo như trước.

#### Task 2: Quy tắc tuổi và tổng hợp (S1, S2, S4)

**Description:** `StaleRule.staleDays(status, currentDate, thresholdDays, today)` và `StaleSummary(count, value, percent)` với `StaleSummary.of(items, total)`. Hàm `of` trả `null` khi `n = 0`, và % là 0,0 khi tổng bằng 0.

**Acceptance criteria:**
- [x] Unit test các trường hợp sau:
  - S2 ở biên: tuổi 35 / 36 với ngưỡng 35; 365 / 366 với ngưỡng 365;
  - `STOPPED` không bao giờ cũ;
  - mốc hôm nay có tuổi 0.
- [x] S4: 60.000.000 / 1.318.500.000 → 4,6%; tổng 0 → 0,0; không có tài sản cũ → `null`.

**Verification:** cổng đầy đủ.

**Blocked by:** None.

**Files likely touched:** `domain/stale/StaleRule.kt`, `domain/stale/StaleSummary.kt` (mới). Test: `StaleRuleTest`, `StaleSummaryTest` (mới).

**Estimated scope:** S

**Kết quả (2026-12-06):**
- `StaleRule.ageDays(currentDate, today)` (S1) và `StaleRule.staleDays(status, currentDate, thresholdDays, today)` (S2): chỉ tài sản `TRACKED` có tuổi lớn hơn ngưỡng mới cũ.
- `StaleSummary.of(staleValues, total)` (S4) nhận giá trị hiện tại của các tài sản cũ: không có thì `null`; % qua `SharePercent`, tổng bằng 0 thì 0,0.

Cổng xanh, 658 test, độ phủ dòng 99,1 %, nhánh 94,2 %, lint 6 cảnh báo như trước.

### Checkpoint: Nền (sau Task 1–2)
- [x] Cổng xanh, độ phủ `domain` + `data` đạt (sau Task 2: 658 test, dòng 99,1 %, nhánh 94,2 %).

### Phase 2: Dấu và dải

#### Task 3: Dấu "Số liệu cũ {N} ngày" trên dòng tài sản (S4, S8, S3)

**Description:**
- `ObserveAssetsUseCase` nhận `Clock`, `ZoneId` và điền `AssetListItem.staleDays` theo ngưỡng của nhóm.
- `StaleBadge` (icon `Warning` + chữ `labelSmall` màu `warning`) thêm vào phần dòng phụ của `AssetRow`.
- Cập nhật 9 chỗ dựng use case trong test (đồng hồ cố định ở `testToday`).

**Acceptance criteria:**
- [x] Use case trên dữ liệu mẫu của spec (hôm nay 05/12/2026): chỉ "Quỹ trái phiếu D" có `staleDays = 38`; "Trái phiếu E" (46 ngày, ngưỡng 365) và hai tài sản còn lại là `null`.
- [x] Đổi ngưỡng của nhóm trong repository giả thì lần phát kế tiếp tính lại (S5); thêm mốc mới hơn thì hết cũ, thêm mốc cũ hơn thì không đổi (S3).
- [x] UI: dòng S4 có "Số liệu cũ 38 ngày" nằm trong nhãn gộp của dòng; dòng không cũ không có. S8 và S3 dùng chung `AssetRow` (một test cho mỗi màn).
- [x] Test F-002 / F-007 hiện có vẫn xanh.

**Verification:** cổng đầy đủ.

**Blocked by:** Task 1, Task 2.

**Files likely touched:** `domain/asset/ObserveAssetsUseCase.kt`, `presentation/stale/StaleBadge.kt` (mới), `presentation/asset/list/AssetGroupCard.kt`, `res/values/strings.xml`. Test: `ObserveAssetsUseCaseTest`, `AssetListScreenTest`, `CategoryAssetsScreenTest`, `PlatformDetailScreenTest`, và các test dựng `ObserveAssetsUseCase`.

**Estimated scope:** M

**Kết quả (2026-12-06):**
- `ObserveAssetsUseCase` nhận `Clock`, `ZoneId`; "hôm nay" lấy ở mỗi lần phát. `AssetListItem.staleDays` tính bằng `StaleRule` theo ngưỡng của nhóm; nhóm không có trong danh sách dùng `AssetCategory.unknown` (35).
- `StaleBadge` (`presentation/stale`): icon `Warning` cỡ `AhaSize.iconSm` và chữ "Số liệu cũ {N} ngày" `labelMedium` đậm vừa (12sp như bản mẫu), màu `warning`. Nằm dưới dòng phụ của `AssetRow`, nên S4, S8, S3 cùng có, và nằm trong nhãn gộp của dòng.
- Test use case trên dữ liệu mẫu của spec (hôm nay 05/12/2026): chỉ "Quỹ trái phiếu D" có 38; hạ ngưỡng Trái phiếu thì "Trái phiếu E" có 46; mốc cũ hơn không đổi, mốc mới hơn xoá dấu; tài sản đã ngừng không có dấu.
- 7 file test khác dựng `ObserveAssetsUseCase` được thêm `fixedAssetClock`, `testZone`.

Cổng xanh, 665 test, độ phủ dòng 99,1 %, nhánh 94,3 %, lint 6 cảnh báo như trước.

#### Task 4: Dấu trên dòng của màn cập nhật nhanh

**Description:** `ObserveQuickUpdateRowsUseCase` đọc thêm `AssetCategoryRepository`, `Clock`, `ZoneId` và điền `QuickUpdateRow.staleDays`. `RowHeader` hiện `StaleBadge` dưới dòng "Lần trước".

**Acceptance criteria:**
- [x] Use case: dòng của tài sản cũ có `staleDays` đúng, tài sản khác `null`.
- [x] UI: dòng cũ có "Số liệu cũ 38 ngày" trong nhãn gộp của phần đầu dòng.
- [x] Test F-005 hiện có vẫn xanh.

**Verification:** cổng đầy đủ.

**Blocked by:** Task 1, Task 2.

**Files likely touched:** `domain/quickupdate/ObserveQuickUpdateRowsUseCase.kt`, `domain/quickupdate/QuickUpdateDraft.kt`, `presentation/quickupdate/QuickUpdateCards.kt`. Test: `ObserveQuickUpdateRowsUseCaseTest`, `QuickUpdateScreenTest`.

**Estimated scope:** S

Kết quả: `QuickUpdateRow.staleDays`; `ObserveQuickUpdateRowsUseCase` lấy ngưỡng theo nhóm và ngày hôm nay mỗi lần phát; dấu nằm dưới dòng "Lần trước" trong nút gộp của tiêu đề dòng. 2 test mới, cổng xanh (667 test, dòng 99,1 %, nhánh 94,1 %, lint 6 cảnh báo như cũ).

#### Task 5: Dải ở S7 — Chi tiết tài sản

**Description:** `ObserveAssetDetailUseCase` nhận `Clock`, `ZoneId` và điền `AssetDetail.staleDays`. `StaleBanner` (thẻ viền `warning`, bo `AhaRadius.card`, icon, tiêu đề "Số liệu đã cũ {N} ngày", câu nội dung) nằm giữa `AssetHeader` và nút cập nhật của F-006.

**Acceptance criteria:**
- [x] Use case: tài sản cũ có `staleDays`; tài sản `STOPPED` thì `null` dù mốc đã cũ.
- [x] UI: S7 của tài sản cũ có "Số liệu đã cũ 38 ngày" và câu "Giá trị đang hiển thị có thể khác giá thị trường. Cập nhật để số liệu đáng tin hơn."; dải nằm trên nút "Cập nhật giá trị". S7 của tài sản không cũ, và của tài sản đã ngừng theo dõi, không có dải.

**Verification:** cổng đầy đủ.

**Blocked by:** Task 1, Task 2.

**Files likely touched:** `domain/asset/ObserveAssetDetailUseCase.kt`, `presentation/stale/StaleBanner.kt` (mới), `presentation/asset/detail/AssetDetailScreen.kt`, `strings.xml`. Test: `ObserveAssetDetailUseCaseTest`, `AssetDetailScreenTest`, và các test dựng use case.

**Estimated scope:** S

Kết quả: `AssetDetail.staleDays`; `StaleBanner` (thẻ viền `warning` lấy độ dày viền từ `CardDefaults.outlinedCardBorder()`, gộp tiêu đề và nội dung cho trình đọc màn hình) nằm giữa `AssetHeader` và nút cập nhật. 4 test mới, cổng xanh (671 test, dòng 99,1 %, nhánh 94,1 %, lint 6 cảnh báo như cũ).

#### Task 6: Dải ở S0 → màn cập nhật nhanh

**Description:**
- `Dashboard.stale: StaleSummary?` tính trong `ObserveDashboardUseCase`.
- `StaleSummaryBanner` ngay dưới `TotalCard`:
  - nội dung: icon, "**{n} tài sản** số liệu cũ · {x,x}% tổng tài sản", mũi tên;
  - cả dải là một nút, cao tối thiểu `AhaSize.touchTarget`;
  - nhãn cho trình đọc màn hình: "{n} tài sản số liệu cũ, {x,x} phần trăm tổng tài sản. Mở cập nhật nhanh".
- `DashboardRoute` có thêm `onOpenQuickUpdate`; `AhaNavHost` điều hướng tới `quick-update`.

**Acceptance criteria:**
- [x] Domain trên dữ liệu mẫu: 1 tài sản, 60.000.000 ₫, 14,3% (60 / 420 triệu).
- [x] UI: dải đúng chữ và đúng nhãn cho trình đọc màn hình; không có tài sản cũ thì không có dải và không để chỗ trống; chạm dải gọi `onOpenQuickUpdate`.
- [x] Luồng Hilt: tài sản có mốc 38 ngày trước → S0 có dải → chạm → màn cập nhật nhanh.

**Verification:** cổng đầy đủ.

**Blocked by:** Task 3.

**Files likely touched:** `domain/dashboard/Dashboard.kt`, `domain/dashboard/ObserveDashboardUseCase.kt`, `presentation/stale/StaleSummaryBanner.kt` (mới), `presentation/dashboard/DashboardScreen.kt`, `core/navigation/AhaNavHost.kt`, `strings.xml`. Test: `ObserveDashboardUseCaseTest`, `DashboardScreenTest`, `DashboardFlowTest`.

**Estimated scope:** M

Kết quả: `Dashboard.stale` tính từ `staleDays` của tổng quan tài sản; `StaleSummaryBanner` (nền `warning` 12 %, cả dải một nút `Role.Button`, nhãn đọc màn hình đặt bằng `contentDescription`) dưới `TotalCard`; `AhaNavHost` mở `quick-update`. Chuỗi phần sau dùng ` ` vì Android bỏ dấu cách đầu chuỗi. 5 test mới, gồm luồng Hilt; cổng xanh (676 test, dòng 99,1 %, nhánh 94,1 %, lint 6 cảnh báo như cũ).

### Checkpoint: Dấu và dải (sau Task 3–6)
- [x] Cổng xanh, độ phủ đạt.
- [x] Mọi chỗ hiển thị đều dùng `staleDays` từ domain, không tự tính tuổi (chỉ ba use case trong `domain/` gọi `StaleRule`).

### Phase 3: Ngưỡng và Cài đặt

#### Task 7: Đổi ngưỡng và đặt lại mặc định (S5, S6)

**Description:**
- `ObserveStaleThresholdsUseCase`: nhóm `ACTIVE` theo `sortOrder`, mỗi nhóm kèm ngưỡng hiện tại và mặc định.
- `SetStaleThresholdUseCase(categoryId, days)`: chỉ nhận giá trị trong `ALLOWED`, đổi `updatedAt`.
- `ResetStaleThresholdsUseCase`: đưa **mọi** nhóm, kể cả nhóm đã lưu trữ, về mặc định, qua `AssetCategoryRepository.updateAll` (một transaction).

**Acceptance criteria:**
- [x] Giá trị ngoài danh sách (ví dụ 30) bị từ chối và không ghi gì; nhóm không tồn tại trả kết quả riêng.
- [x] Đặt lại đưa cả nhóm đã lưu trữ về mặc định; `observeAll` chỉ phát một lần cho cả lượt đặt lại (test Room).
- [x] Nhóm đã lưu trữ không có trong danh sách ngưỡng nhưng giữ giá trị của nó.
- [x] Nhóm tự tạo mới có trong danh sách với 35.

**Verification:** cổng đầy đủ.

**Blocked by:** Task 1.

**Files likely touched:** `domain/stale/StaleThresholdUseCases.kt` (mới), `domain/asset/AssetCategoryRepository.kt`, `data/asset/CategoryDao.kt`, `data/asset/RoomAssetCategoryRepository.kt`. Test: `StaleThresholdUseCasesTest` (mới), `RoomAssetCategoryRepositoryTest`, `InMemoryAssetCategoryRepository`.

**Estimated scope:** S

Kết quả: `StaleThresholdUseCases.kt` với `ObserveStaleThresholdsUseCase`, `SetStaleThresholdUseCase` (`Done` / `NotFound` / `NotAllowed`) và `ResetStaleThresholdsUseCase` (chỉ ghi các nhóm khác mặc định). `AssetCategoryRepository.updateAll` dùng một `@Update` nhận danh sách: Room tự bọc một lần gọi trong một transaction nên không cần `@Transaction`; test Room xác nhận lần phát đầu sau khi ghi đã có đủ hai giá trị mới. 6 test mới, cổng xanh (682 test, dòng 99,1 %, nhánh 94,1 %, lint 6 cảnh báo như cũ).

#### Task 8: S-T1 — màn Ngưỡng số liệu cũ

**Description:**
- Route `settings/stale-thresholds` trong `SettingsNavigation.kt` (mới; `AhaNavHost` gọi `settingsGraph`).
- `StaleThresholdsViewModel` và `StaleThresholdsScreen`:
  - thanh trên có nút quay lại và tiêu đề;
  - dòng giải thích;
  - một thẻ (`AhaRadius.card`), mỗi nhóm một dòng: tên, "{N} ngày", mũi tên;
  - hộp thoại chọn một trong 6 giá trị, mặc định có " (mặc định)", nút "Huỷ" / "Lưu";
  - nút chữ "Đặt lại mặc định" → hộp thoại xác nhận → snackbar "Đã đặt lại ngưỡng mặc định".

**Acceptance criteria:**
- [x] ViewModel: danh sách đủ nhóm đang hoạt động theo `sortOrder`; chọn 35 cho Trái phiếu thì ghi qua use case; đặt lại thì phát sự kiện snackbar.
- [x] UI:
  - đủ 9 nhóm với "35 ngày" / "365 ngày";
  - hộp thoại của Trái phiếu có "365 ngày (mặc định)", đang chọn 365; "Huỷ" không ghi gì;
  - hộp thoại đặt lại đúng tiêu đề, nội dung và hai nút.
- [x] Đổi ngưỡng xong, dấu ở S4 tính lại ngay (Flow), có test.

**Verification:** cổng đầy đủ.

**Blocked by:** Task 7.

**Files likely touched:** `core/navigation/SettingsNavigation.kt` (mới), `core/navigation/AhaNavHost.kt`, `presentation/settings/stale/StaleThresholdsScreen.kt`, `StaleThresholdsViewModel.kt`, `StaleThresholdDialogs.kt` (mới), `strings.xml`. Test: `StaleThresholdsViewModelTest`, `StaleThresholdsScreenTest` (mới).

**Estimated scope:** M

Kết quả: route `settings/stale-thresholds` trong `SettingsNavigation.kt` (`settingsGraph`, `AhaNavHost` gọi ở cuối đồ thị); `StaleThresholdsScreen` dùng lại `GroupedRow` của danh sách nền tảng cho thẻ nhóm; hộp thoại chọn giữ lựa chọn tạm bằng `rememberSaveable`, nên "Huỷ" không ghi gì; snackbar theo mẫu `resetDone` + `onMessageShown`. Màn chưa mở được từ giao diện cho tới Task 9. 9 test mới (4 ViewModel, gồm dấu S4 tính lại qua Flow; 5 UI), cổng xanh (691 test, lint 6 cảnh báo như cũ).

#### Task 9: Vỏ S-S1 — Cài đặt, mở từ bánh răng ở S0

**Description:**
- Nút bánh răng (`Icons.Filled.Settings`, mô tả "Cài đặt") ở bên phải thanh trên của S0. Nút hiện ở cả trạng thái có dữ liệu lẫn trạng thái trống.
- Route `settings` và `SettingsScreen`:
  - thanh trên có nút quay lại và tiêu đề "Cài đặt";
  - nhóm **Dữ liệu**: "Ngưỡng số liệu cũ" › (mở S-T1), "Nhóm tài sản" › (mở `category/manage`);
  - nhóm **Giới thiệu**: "Phiên bản" "0.1.0", "Cấu trúc dữ liệu" "v5";
  - chân trang hai câu, căn giữa, màu `onSurfaceVariant`.
- Mỗi nhóm có tiêu đề nhỏ và một thẻ (`AhaRadius.card`), dòng cao tối thiểu `AhaSize.touchTarget`, giữa các dòng có đường kẻ. Không có nhóm Hiển thị, Bảo mật, Nhắc nhở (thuộc F-009, F-018, F-019).

**Acceptance criteria:**
- [x] UI: đúng hai nhóm theo thứ tự, đúng dòng và giá trị, có chân trang; không có dòng của chức năng chưa có.
- [x] Luồng Hilt: S0 → bánh răng → S-S1 (không có thanh điều hướng dưới) → "Ngưỡng số liệu cũ" → S-T1 → quay lại → quay lại về S0. "Nhóm tài sản" mở màn quản lý nhóm.
- [x] Test F-007 và điều hướng hiện có vẫn xanh.

**Verification:** cổng đầy đủ.

**Blocked by:** Task 8.

**Files likely touched:** `presentation/settings/SettingsScreen.kt` (mới), `presentation/dashboard/DashboardScreen.kt`, `core/navigation/SettingsNavigation.kt`, `core/navigation/AhaNavHost.kt`, `core/database/AhaDatabase.kt` (hằng version), `strings.xml`. Test: `SettingsScreenTest` (mới), `DashboardScreenTest`, `DashboardFlowTest`.

**Estimated scope:** M

Kết quả: bánh răng nằm cuối hàng chữ "aha." nên có ở mọi trạng thái của S0; route `settings` trong `settingsGraph`; `SettingsScreen` nhận `versionName` và `databaseVersion` làm tham số (route đọc `PackageManager` và `AHA_DATABASE_VERSION`), nên test UI không phụ thuộc bản build. Câu chữ theo spec F-019 (chân trang không có vế "khi chưa có sự đồng ý"). Thanh điều hướng dưới tự ẩn vì `settings` không phải tab. 6 test mới, gồm luồng Hilt S0 → Cài đặt → S-T1 → Nhóm tài sản → S0; cổng xanh (697 test, lint 6 cảnh báo như cũ).

### Phase 4: Nghiệm thu

#### Task 10: Luồng nghiệm thu theo dữ liệu mẫu và kiểm trên máy

**Description:**
- Thêm luồng Hilt `StaleDataFlowTest` dựng dữ liệu mẫu của spec (đồng hồ cố định ở 05/12/2026), che các tiêu chí còn lại.
- Đối chiếu từng mục Success Criteria với test rồi đánh dấu vào spec.
- Kiểm trên máy.

**Acceptance criteria:**
- [x] Ở S-T1 đổi Trái phiếu thành 35 ngày → S4 có "Số liệu cũ 46 ngày" ở "Trái phiếu E", dải S0 thành "2 tài sản … 32,1%". "Đặt lại mặc định" → về như cũ.
- [x] Thêm mốc hôm nay cho "Quỹ trái phiếu D" ở S7 → mọi dấu và dải biến mất.
- [x] Lưu cập nhật nhanh với "Không đổi" ở "Quỹ trái phiếu D" → dấu biến mất.
- [x] Ngừng theo dõi "Quỹ trái phiếu D" → không còn dấu, dải biến mất.
- [x] Mọi mục Success Criteria được đánh dấu kèm test che nó, trừ mục kiểm trên máy.

**Verification:** cổng đầy đủ, rồi kiểm trên máy:
- Bật `stayon usb` trước khi kiểm. Sao lưu APK và DB (cả `-wal`, `-shm`) trước; xong thì khôi phục và so hash.
- Trên máy DB đang ở version 4; bản mới migrate lên 5, nên khôi phục bằng APK cũ (`install -r -d`) cùng file tar của DB.
- Kiểm ở chế độ sáng, chế độ tối và cỡ chữ lớn: dấu, dải S7, dải S0 (tương phản của nền `warning` nhạt), S-S1, S-T1 và hai hộp thoại.
- Xong thì trả lại chế độ tối, cỡ chữ cũ, tắt `stayon`.

**Blocked by:** Task 3–9.

**Files likely touched:** `test/.../presentation/stale/StaleDataFlowTest.kt` (mới), `docs/specs/f-008-stale-data/spec.md`, `docs/plans/f-008-stale-data/plan.md`.

**Estimated scope:** S

Kết quả:
- `StaleDataFlowTest` (4 luồng Hilt) dựng dữ liệu mẫu theo ngày tương đối với hôm nay thay cho đồng hồ cố định 05/12/2026. Tuổi và phần trăm vẫn như spec, và không phải gỡ `CoreModule` khỏi Hilt.
- 11/12 mục Success Criteria đã đánh dấu kèm test che nó.
- Kiểm trên máy (2026-12-06):
  - Máy đang ở DB version 2, không phải 4 như plan ghi. Bản mới mở được trên DB thật, chạy migration 2→5, không sập.
  - Dùng DB mẫu F-008, kiểm ở chế độ sáng, chế độ tối và cỡ chữ 2.0: dấu ở S4 và màn cập nhật nhanh, dải S7, dải S0, S-S1, S-T1, hai hộp thoại và snackbar. Đổi Trái phiếu sang 35 ngày thì dải S0 thành "2 tài sản … 32,1%".
  - Ở cỡ chữ lớn, dấu trên dòng S4 xuống hai dòng vì số tiền vẫn nằm bên phải (bố cục dòng của F-002); vẫn đọc được.
  - Khi cài lại APK cũ, Play Protect hỏi có gửi ứng dụng cho Google không; đã chọn "Không gửi".
  - Đã khôi phục APK và DB (hash khớp), cỡ chữ 0.85, chế độ tối; đã tắt `stayon`.

### Checkpoint: Hoàn tất
- [x] Mọi Success Criteria đạt; cổng xanh (701 test, dòng 99,1 %, nhánh 94,1 %, lint 6 cảnh báo như cũ).
- [ ] Tóm tắt bằng tiếng Việt, chờ duyệt rồi mới push và mở PR vào `upstream/main`.

## Đối chiếu Success Criteria → Task

| Tiêu chí của spec | Task |
|---|---|
| Chỉ "Quỹ trái phiếu D" có dấu 38 ngày ở S4; "Trái phiếu E" không có | T2, T3 |
| Dải S0 "1 tài sản số liệu cũ · 14,3% tổng tài sản"; chạm → cập nhật nhanh | T6 |
| S7 của "Quỹ trái phiếu D" có dải; S7 của FPT không có | T5 |
| Đổi Trái phiếu thành 35 → dấu 46 ngày, dải 32,1% | T7, T8, T10 |
| "Đặt lại mặc định" → Trái phiếu về 365 | T7, T8, T10 |
| Thêm mốc hôm nay → dấu và dải biến mất | T3, T10 |
| Cập nhật nhanh "Không đổi" → dấu biến mất | T10 |
| Ngừng theo dõi → không còn dấu và dải | T2, T5, T10 |
| Nhóm tự tạo mới hiện ở S-T1 với 35 | T1, T7 |
| Database version mới, migration, schema, test migration | T1 |
| Cổng, độ phủ | Mọi task |
| Kiểm trên máy (sáng / tối) | T10 |
| Vỏ S-S1 (phạm vi thêm) | T9 |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Thêm `Clock` / `ZoneId` vào ba use case phải sửa 18 chỗ dựng trong test | Thấp: sửa máy móc | Mỗi task sửa chỗ dựng của use case nó đổi, dùng đồng hồ cố định chung `testToday` |
| Test luồng Hilt dùng giờ thật nên dữ liệu "38 ngày trước" phải tính từ hôm nay | Trung bình: test sai khi qua ngày | Luồng dựng mốc theo `LocalDate.now()` trừ số ngày; tiêu chí cần ngày cố định thì kiểm ở test domain / UI |
| `versionName` đọc từ `PackageManager` trong Robolectric trả `null` | Thấp | Nếu xảy ra thì hỏi để bật `buildConfig` và dùng `BuildConfig.VERSION_NAME` |
| Nền `warning` nhạt không đủ tương phản ở một trong hai chế độ | Trung bình | Chữ trên dải dùng `onSurface` và `warning` (đã đạt AA trên `surface`); kiểm trên máy ở T10, chỉnh alpha nếu cần |
| Vỏ S-S1 lệch với F-019 khi F-019 làm sau | Thấp | Theo đúng bố cục và câu chữ F-019; F-019 chỉ thêm nhóm và dòng |

## Open Questions

Không còn câu hỏi mở. Lối vào S-T1 đã chốt ngày 2026-12-06: F-008 làm luôn vỏ S-S1. Hai lựa chọn kỹ thuật dưới đây được duyệt cùng plan (2026-12-06):
1. Nền dải S0 là `warning` với alpha 0.12, vì token chưa có màu nền nhạt cho `warning`.
2. "Phiên bản" đọc từ `PackageManager`, không bật `buildConfig`.
