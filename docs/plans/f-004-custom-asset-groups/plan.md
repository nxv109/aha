# Implementation Plan: F-004 — Nhóm tài sản tự tạo

**Trạng thái:** Đã duyệt 2026-12-06 ("duyệt, chạy hết": chạy hết 12 task, không dừng ở checkpoint giữa phase).

Spec: [`docs/specs/f-004-custom-asset-groups/spec.md`](../../specs/f-004-custom-asset-groups/spec.md) · Brief: [`docs/requirements/aha-wealth/brief.md`](../../requirements/aha-wealth/brief.md) · Plan trước: [`f-002`](../f-002-asset-management/plan.md), [`f-006`](../f-006-valuations/plan.md), [`f-005`](../f-005-quick-update/plan.md)

## Overview

Cho chủ sở hữu tạo, đổi tên, lưu trữ, khôi phục và xoá nhóm tài sản riêng, dùng được ở mọi chỗ nhóm mặc định đang dùng. Việc chính là một bước dọn trước: hiện nhóm được tra từ danh sách cố định trong code (`DefaultAssetCategories`) và tên nhóm lấy từ `strings.xml` theo id (`categoryLabelRes`). Phase 1 chuyển mọi chỗ đó sang đọc nhóm từ DB mà người dùng không thấy gì thay đổi. Phase 2 và 3 là các lát dọc người dùng thấy được.

## Hiện trạng repo (đã kiểm 2026-12-06, sau khi F-006 và F-005 vào `main`)

- `AhaDatabase` version 3 (F-005 thêm bảng `quick_update` và cột `valuation.quick_update_id`); `withAhaSetup()` (`core/database/AhaDatabaseSetup.kt`) gắn `Migration1To2`, `Migration2To3` và callback `DefaultCategorySeed`. Schema `1.json`, `2.json`, `3.json` đã commit. `room3-testing` đã có, `Migration2To3Test` là mẫu cho test migration.
- Bảng `asset_category` có `id`, `is_default`, `name`, `default_method`, `sort_order`. `AssetDao.categories()` đọc nhóm nhưng domain không dùng: mọi quy tắc đi qua `DefaultAssetCategories`.
- `DefaultAssetCategories` có 8 file dùng trong `main` (`grep -rln DefaultAssetCategories app/src/main`): `AssetCategory`, `AssetEditRules`, `AssetValidation`, `ObserveAssetsUseCase`, `RoomPlatformUsageReader`, `CategoryPickerScreen`, `AssetFormViewModel`, `AssetEditViewModel`; và 3 file test.
- `categoryLabelRes` có 8 file dùng (`AssetLabels` định nghĩa; `CategoryPickerScreen`, `AssetDetailHeader`, `AssetDetailSections`, `AssetEditFields`, `AssetFormSections`, `AssetGroupCard`, `PlatformRow`). `categoryColor` có 6 file.
- `AssetValidation.validate(input, today)` được gọi từ `AssetFormViewModel`; `AssetEditRules.validate` / `categoriesFor` từ `UpdateAssetUseCase` và `AssetEditViewModel`. Cả ba tra nhóm đồng bộ.
- `PlatformHoldings.categoryIds` (`domain/platform/PlatformUsageReader.kt`) có 4 file dùng; `PlatformRow` đổi id ra tên.
- Code của F-006 (`ValuationSheetState`, `ValuationSheetFields`) và F-005 (`QuickUpdateRowFields`) chỉ đọc `categoryId` cho `amountLabelRes(categoryId)` và phép so `categoryId == "fund"`; `AssetQuantityFields` cũng vậy. Nhánh `else` đã phủ nhóm tự tạo, nên Phase 1 không sửa các file này, chỉ thêm test (Task 6).
- `AssetFormText`: `namePlaceholderRes` / `amountLabelRes` có nhánh `else` (gợi ý của "Tài sản khác", "Giá trị hiện tại"), nên nhóm tự tạo đã có nhãn ô số tiền đúng spec; riêng gợi ý tên phải thêm "Ví dụ: tên khoản".
- `AssetActionResult` có `PlatformArchived`, `NameTaken`; G9 thêm một trường hợp.
- Chưa có màn Cài đặt; S8 chỉ mở từ S5.

## Architecture Decisions

| Quyết định | Lý do |
|---|---|
| **Migration 3 → 4 bằng `ALTER TABLE ADD COLUMN`**, cột `NOT NULL` khai báo `defaultValue` trong `@ColumnInfo` cho khớp schema Room | Không phải dựng lại bảng `asset_category` đang bị `asset` tham chiếu khoá ngoại. Room so `defaultValue` khi mở DB, nên entity và câu SQL phải cùng giá trị |
| `name_key` của 9 nhóm mặc định ghi cứng trong migration và `DefaultCategorySeed`, có test so với `NameNormalizer.key(tên trong strings.xml)` | Domain chặn trùng bằng một truy vấn, không đọc tài nguyên Android (spec, điểm tự điền 1) |
| `DefaultAssetCategories` chỉ còn giữ định nghĩa nghiệp vụ của nhóm mặc định (đơn vị, cho đổi cách định giá); `AssetCategory` thật đến từ `AssetCategoryRepository`, ghép định nghĩa đó với dòng DB. Nhóm tự tạo: `units = [UNIT]` | Một nguồn cho danh sách nhóm (DB), quy tắc đơn vị vẫn test được không cần DB |
| Hàm kiểm thuần nhận nhóm làm tham số (`AssetValidation.validate(input, category, today)`, `AssetEditRules.categoriesFor(asset, count, categories)`); use case và ViewModel lấy nhóm từ repository rồi truyền vào | Giữ hàm kiểm đồng bộ và thuần như F-002; chỉ chỗ gọi đổi |
| Use case trả nhóm dưới dạng `AssetCategory` (nhóm ở S4, chi tiết S7, `PlatformHoldings.categories`), màn hình gọi `AssetCategory.label()` | Một hàm hiển thị tên duy nhất (spec Code Style). Đổi theo kiểu mở rộng → chuyển dần → thu hẹp: thêm trường mới bên cạnh trường id, chuyển từng màn, cuối Phase 1 xoá trường id và đưa `categoryLabelRes` thành `private` |
| `CategoryDao` riêng (không nhét vào `AssetDao`) | `AssetDao` đã chứa truy vấn tài sản và mốc; nhóm có vòng đời riêng |
| Chế độ chọn của S9: lưu xong `navigate(AssetRoutes.form(id)) { popUpTo(S9) { inclusive = true } }` | Quay lại từ S6 về S5 như spec; không cần trả kết quả qua `SavedStateHandle` vì S9 không quay về S5 |
| G3 trả `CategoryError.NameArchived(id, name)` để màn hiện nút "Khôi phục" | Cùng cách R2 của F-001 |

## Dependency Graph

```
T1 DB v4 + migration 3 → 4 + CategoryDao
 └─ T2 AssetCategory + repository (đọc)
     ├─ T3 Hàm kiểm và use case tạo / sửa tài sản đọc nhóm từ repository
     │   └─ T6 S5, S6 đọc nhóm từ ViewModel ─────────────┐
     ├─ T4 S4 và S1 hiện tên nhóm qua label() ──────────┤
     ├─ T5 S7 hiện tên nhóm qua label() ────────────────┤  (T4, T5, T6 xong → thu hẹp)
     └─ T7 Domain tạo nhóm (G1–G3) ─────────────────────┤
                                                        └─ T8 Tạo nhóm từ S5 (S9 chế độ chọn → S6)
                                                            └─ T9 S8 Nhóm tài sản + tạo từ S8
                                                                └─ T10 Sửa nhóm (G4)
                                                                    └─ T11 Lưu trữ / khôi phục / xoá (G3 Khôi phục, G5–G7)
                                                                        └─ T12 Nhóm lưu trữ với tài sản (G8, G9)
```

Song song được: **T3 ∥ T4 ∥ T5 ∥ T7** sau T2 (không chung file, trừ `strings.xml` ở T7 thì không đụng). T6 cần T3 (chữ ký hàm kiểm mới).

## Task List

### Phase 1: Đọc nhóm từ DB (người dùng không thấy thay đổi)

#### Task 1: Database version 4, migration 3 → 4 và `CategoryDao`

**Description:** Thêm 5 cột vào `AssetCategoryEntity` (`name_key`, `status` mặc định `'ACTIVE'`, `archived_at`, `created_at`, `updated_at`) với `defaultValue` khớp câu SQL, index trên `name_key`. Viết `Migration3To4` (ALTER TABLE, ghi `name_key` và thời điểm cho 9 nhóm), nâng `AhaDatabase` lên 4, gắn vào `withAhaSetup()` sau `Migration2To3`. `DefaultCategorySeed` ghi đủ cột cho DB mới. `CategoryDao` có: đọc mọi nhóm theo `sortOrder`, đọc theo id, tìm theo `name_key`, thêm, sửa, xoá, đếm tài sản đang theo dõi / mọi tài sản theo nhóm, `max(sort_order)`. Làm đầu tiên vì dữ liệu thật trên điện thoại đi qua migration này.

**Acceptance criteria:**
- [x] Test migration: DB version 3 có nền tảng, tài sản, mốc, một lượt cập nhật nhanh và mốc gắn `quick_update_id` → migrate lên 4 → dữ liệu cũ còn nguyên từng trường; 9 nhóm `ACTIVE`, `name_key` bằng `NameNormalizer.key` của tên trong `strings.xml`; Room mở DB version 4 không báo lệch schema.
- [x] Chuỗi đầy đủ: DB version 2 migrate qua 3 rồi 4 vẫn mở được (đúng đường đi của DB thật trên điện thoại).
- [x] DB tạo mới có 9 nhóm với đủ cột mới.
- [x] Test DAO: tìm theo `name_key` gồm cả nhóm mặc định; đếm tài sản theo trạng thái; xoá nhóm còn tài sản bị khoá ngoại chặn.
- [x] `app/schemas/.../4.json` được sinh và commit.

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`
- [x] Manual: sao lưu DB và APK đang có trên điện thoại (`run-as`), đọc version DB trên máy, cài **đè** bản này, mở tab Tài sản: tài sản và nền tảng còn nguyên, không crash; DB version 4. Kiểm xong thì khôi phục bản sao lưu, trừ khi người dùng đồng ý giữ.

**Blocked by:** None — có thể bắt đầu ngay.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/data/asset/AssetCategoryEntity.kt`, `data/asset/CategoryDao.kt` (mới)
- `app/src/main/java/com/aha/wealth/core/database/Migration3To4.kt` (mới), `AhaDatabase.kt`, `AhaDatabaseSetup.kt`, `DefaultCategorySeed.kt`
- Test: `core/database/Migration3To4Test.kt` (mới), `data/asset/CategoryDaoTest.kt` (mới); `app/schemas/.../4.json`

**Estimated scope:** M

**Kết quả:**
- `Migration3To4` thêm 5 cột bằng `ALTER TABLE` (chép từ `4.json`), ghi `name_key` và thời điểm cho 9 nhóm, tạo index `name_key`. `DefaultCategorySeed` giữ danh sách 9 nhóm kèm `name_key` (một nguồn cho seed và migration). `Migration1To2` gọi `insertVersion2`, chỉ ghi các cột của version 2, vì đường đi 1 → 2 → 3 → 4 chạy trước khi có cột mới.
- `CategoryDao` (đọc theo thứ tự, theo id, theo `name_key`, `max(sort_order)`, đếm tài sản đang theo dõi và mọi tài sản, thêm, sửa, xoá), cung cấp qua `AssetDataModule`.
- Test: `Migration3To4Test` (3 → 4 có lượt cập nhật nhanh, chuỗi 2 → 3 → 4, khoá tên so với `strings.xml`), `CategoryDaoTest` (6 test, gồm DB tạo mới và khoá ngoại chặn xoá). `MigrationTestHelper` dựng DB không có seed, nên test tự chèn 9 nhóm như DB thật.
- Cổng: 477 test, 98,7% dòng, 92,4% nhánh, lint 0 lỗi.
- Manual trên điện thoại dời tới checkpoint Phase 1: cùng một lần cài đè kiểm cả migration lẫn luồng F-002/F-005/F-006, đỡ một vòng sao lưu và khôi phục.

#### Task 2: `AssetCategory` đầy đủ và `AssetCategoryRepository` (đọc)

**Description:** `AssetCategory` thêm `isDefault`, `name`, `status`, `sortOrder`; `units` lấy từ `DefaultAssetCategories` khi mặc định, `[UNIT]` khi tự tạo; `allows()` giữ nguyên. Thêm `AssetCategoryStatus`, interface `AssetCategoryRepository` (`observeAll()`, `get(id)`), `RoomAssetCategoryRepository` + mapping, binding trong `AssetDataModule`, và `InMemoryAssetCategoryRepository` cho test. `DefaultAssetCategories` chỉ còn định nghĩa 9 nhóm. Chưa ai gọi repository: các task sau chuyển chỗ gọi sang.

**Acceptance criteria:**
- [x] `observeAll()` trả 9 nhóm theo `sortOrder`, nhóm mặc định có đúng đơn vị và cách định giá như F-002 (`DefaultAssetCategoriesTest` vẫn xanh).
- [x] Một dòng nhóm tự tạo chèn bằng DAO được đọc ra với `units = [UNIT]`, cho cả hai cách định giá.

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Blocked by:** Task 1

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/asset/AssetCategory.kt`, `domain/asset/AssetCategoryRepository.kt` (mới)
- `app/src/main/java/com/aha/wealth/data/asset/RoomAssetCategoryRepository.kt` (mới), `data/asset/AssetDataModule.kt`
- Test: `data/asset/RoomAssetCategoryRepositoryTest.kt` (mới), `domain/asset/InMemoryAssetCategoryRepository.kt` (mới)

**Estimated scope:** M

**Kết quả:**
- `AssetCategory` thêm `isDefault`, `name`, `status`, `sortOrder`, `archivedAt`, `createdAt`, `updatedAt`. Các trường mới có giá trị mặc định, nên những chỗ đang dựng nhóm mặc định không phải sửa. `AssetCategory.CUSTOM_UNITS = [UNIT]`.
- `AssetCategoryRepository` (`observeAll`, `get`), `RoomAssetCategoryRepository` có mapping `AssetCategoryEntity.toDomain()`: nhóm mặc định lấy đơn vị từ `DefaultAssetCategories`, nhóm tự tạo nhận `[UNIT]`. Binding nằm trong `AssetDataModule`. Test có `InMemoryAssetCategoryRepository` và hàm `customCategory(...)`.
- Cổng: 479 test, 98,8% dòng, 92,1% nhánh. Nhánh còn hụt là trường hợp `is_default = 1` với id lạ, không xảy ra được.

#### Task 3: Hàm kiểm và use case tạo / sửa tài sản đọc nhóm từ repository

**Description:** `AssetValidation.validate` và `AssetEditRules.validate` / `categoriesFor` nhận nhóm (hoặc danh sách nhóm) làm tham số thay vì tra `DefaultAssetCategories`. `CreateAssetUseCase` và `UpdateAssetUseCase` lấy nhóm qua `AssetCategoryRepository`; id không có → `CategoryUnknown` như cũ. Hai ViewModel form chỉ sửa chỗ gọi (lấy nhóm từ repository khi khởi tạo). Thêm test G10 bằng nhóm tự tạo dựng trong repository giả.

**Acceptance criteria:**
- [x] Mọi test F-002 của `AssetValidation`, `CreateAssetUseCase`, `UpdateAssetUseCase`, form ViewModel vẫn xanh (chỉ sửa cách dựng dữ liệu).
- [x] G10: tài sản vàng (chỉ) có 1 mốc chuyển được sang nhóm tự tạo với đơn vị `UNIT`; có 2 mốc thì nhóm tự tạo không có trong `categoriesFor` và `validate` trả `UnitLocked`. Tài sản `TOTAL_VALUE` luôn chuyển được.
- [x] Trong `domain` không còn chỗ nào gọi `DefaultAssetCategories.byId` ngoài `AssetCategory` / repository.

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Blocked by:** Task 2

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/asset/AssetValidation.kt`, `AssetEditRules.kt`, `CreateAssetUseCase.kt`, `UpdateAssetUseCase.kt`
- `app/src/main/java/com/aha/wealth/presentation/asset/form/AssetFormViewModel.kt`, `AssetEditViewModel.kt`
- Test: `AssetValidationTest`, `CreateAssetUseCaseTest`, `UpdateAssetUseCaseTest`

**Estimated scope:** L, nhưng sửa máy móc (6 file `main`, đếm bằng `grep -rln "AssetValidation.validate\|AssetEditRules\." app/src/main`). Đầy 200 dòng thì tách file.

**Kết quả:**
- `AssetValidation.validate(input, category, today)` và `AssetEditRules.validate(edit, asset, count, category)` / `categoriesFor(asset, count, categories)` nhận nhóm làm tham số. Nhóm `null` cho ra `CategoryUnknown` như cũ.
- `CreateAssetUseCase`, `UpdateAssetUseCase` lấy nhóm qua `AssetCategoryRepository.get`. `AssetFormViewModel` tải nhóm trong coroutine khi khởi tạo; `AssetEditViewModel` đọc mọi nhóm một lần rồi tra trong danh sách đó.
- Test: thêm 5 test, đỏ vì assertion trước khi đổi thân hàm. Gồm: vàng 1 mốc chuyển sang nhóm tự tạo với "đơn vị"; vàng 2 mốc bị `UnitLocked`; tài sản tổng giá trị luôn chuyển được; `categoriesFor` có nhóm tự tạo chỉ khi đơn vị còn đổi được; tạo tài sản trong nhóm tự tạo.
- Trong `domain` không còn `DefaultAssetCategories.byId` nào ngoài `AssetCategory.kt`. Phần sắp xếp của `ObserveAssetsUseCase` thuộc Task 4.
- Cổng: 484 test, 98,9% dòng, 92,1% nhánh. Một lần lint lỗi nội bộ ở `NoPermissionsManifestTest.kt` (lỗi của lint, như ở F-005); chạy lại thì xanh.

#### Task 4: S4 và S1 hiện tên nhóm qua `label()`

**Description:** Thêm `presentation/asset/CategoryLabel.kt`: `AssetCategory.label()` và `categoryColor(AssetCategory)` (nhóm tự tạo → `chart.other`). `ObserveAssetsUseCase` lấy nhóm từ repository: nhóm trong kết quả mang `AssetCategory`, thứ tự bằng nhau theo `sortOrder` thay cho vị trí trong `DefaultAssetCategories`. `RoomPlatformUsageReader` trả `PlatformHoldings.categories: List<AssetCategory>` (giữ `categoryIds` tới cuối Phase 1). `AssetGroupCard` và `PlatformRow` dùng `label()`.

**Acceptance criteria:**
- [x] Test S4 và S1 của F-002 vẫn xanh.
- [x] Một tài sản trong nhóm tự tạo (dựng bằng DAO trong test) hiện thẻ có tên nhóm ở S4 và tên nhóm ở dòng phụ S1; thẻ bằng tổng xếp theo `sortOrder`.

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Blocked by:** Task 2

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/asset/CategoryLabel.kt` (mới), `presentation/asset/list/AssetGroupCard.kt`, `presentation/platform/list/PlatformRow.kt`
- `app/src/main/java/com/aha/wealth/domain/asset/ObserveAssetsUseCase.kt`, `domain/platform/PlatformUsageReader.kt`, `data/asset/RoomPlatformUsageReader.kt`
- Test: `ObserveAssetsUseCaseTest`, `RoomPlatformUsageReaderTest`, `AssetListScreenTest`, `PlatformListScreenTest`

**Estimated scope:** M (6 file; `PlatformHoldings` có giá trị mặc định nên chỗ tạo nó không phải sửa — đếm lại bằng `grep -rln PlatformHoldings app/src`)

**Kết quả:**
- `presentation/asset/CategoryLabel.kt`: `AssetCategory.label()`. `AssetGroupCard` (S4) và `PlatformRow` (S1) hiện tên nhóm qua hàm này. Màu chấm vẫn là `categoryColor(id)`, vì id của nhóm tự tạo luôn rơi vào `chart.other`.
- `AssetGroup` mang `category: AssetCategory`; `categoryId` thành thuộc tính tính ra, nên `AssetListScreen` không phải sửa. `ObserveAssetsUseCase` kết hợp thêm `AssetCategoryRepository`; các nhóm bằng tổng xếp theo `sortOrder`.
- Lệch plan: `PlatformHoldings.categoryIds` được thay thẳng bằng `categories: List<AssetCategory>` ngay ở task này, không giữ song song tới Task 6. Lý do: chỉ có 4 chỗ dùng, đều nằm trong task này. `RoomPlatformUsageReader` đọc thêm `CategoryDao`. Tài sản trỏ tới nhóm không có dòng nào (khoá ngoại không cho xảy ra) dùng `AssetCategory.unknown`, xếp cuối.
- Test: nhóm tự tạo ở S4 và S1 (đỏ vì assertion trước khi dùng `label()`), thứ tự khi bằng tổng ở use case và ở reader, nhóm không có dòng.
- Cổng: 488 test xanh, 98,8% dòng, 93,9% nhánh. Sau đó thêm test nhóm không có dòng và chạy `spotlessApply`; đã chạy riêng test đó.

#### Task 5: S7 hiện tên nhóm qua `label()`

**Description:** `ObserveAssetDetailUseCase` trả kèm `AssetCategory` của tài sản. Đầu trang "{nhóm} · {nền tảng}" và mục Thông tin ở S7 dùng `label()` / `categoryColor(AssetCategory)`.

**Acceptance criteria:**
- [x] Test S7 của F-002 vẫn xanh.
- [x] Tài sản ở nhóm tự tạo hiện tên nhóm ở đầu trang và mục Thông tin.

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Blocked by:** Task 2; dùng `CategoryLabel.kt` của Task 4 (làm sau Task 4, hoặc Task nào đến trước thì tạo file)

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/asset/ObserveAssetDetailUseCase.kt`
- `app/src/main/java/com/aha/wealth/presentation/asset/detail/AssetDetailHeader.kt`, `AssetDetailSections.kt`, `AssetDetailViewModel.kt`
- Test: `ObserveAssetDetailUseCaseTest`, `AssetDetailScreenTest`

**Estimated scope:** S–M

**Kết quả:**
- `AssetDetail` thêm `category: AssetCategory`. `ObserveAssetDetailUseCase` kết hợp thêm `AssetCategoryRepository`; nhóm không có dòng thì dùng `AssetCategory.unknown`.
- Dòng phụ "{nhóm} · {nền tảng}" (`AssetDetailHeader`) và dòng "Nhóm" ở mục Thông tin (`AssetDetailSections`) dùng `label()`. Plan ghi `AssetDetailScreen.kt`, nhưng sau F-006 phần đầu trang nằm ở `AssetDetailHeader.kt`.
- Test: use case trả nhóm mặc định, nhóm tự tạo và nhóm không có dòng; S7 với nhóm tự tạo hiện tên ở đầu trang và mục Thông tin (đỏ vì assertion trước khi đổi màn). Các chỗ dựng `AssetDetail` trong test truyền `defaultCategory(...)`.
- Cổng: 491 test xanh, 98,8% dòng, 94,0% nhánh. Sau đó thêm một assertion cho nhóm không có dòng; đã chạy riêng test đó.

#### Task 6: S5 và S6 đọc nhóm từ ViewModel; thu hẹp

**Description:** Thêm `CategoryPickerViewModel` (nhóm đang hoạt động từ repository); `CategoryPickerScreen` vẽ từ danh sách đó, gợi ý nhóm tự tạo "Nhóm của bạn". `AssetFormUiState` mang `AssetCategory` thay cho id ở dòng "Loại" và danh sách đổi nhóm; `AssetFormSections`, `AssetEditFields` dùng `label()`; gợi ý tên của nhóm tự tạo "Ví dụ: tên khoản". Thu hẹp: xoá `PlatformHoldings.categoryIds` và các trường id tạm của Task 4–5; `categoryLabelRes` thành `private` trong `CategoryLabel.kt`.

**Acceptance criteria:**
- [x] Test S5, S6 và các test luồng F-002 (`AddAssetFlowTest`, `EditAssetFlowTest`) vẫn xanh.
- [x] `grep -rn "categoryLabelRes\|DefaultAssetCategories" app/src/main` chỉ còn trong `CategoryLabel.kt`, `CategoryPickerScreen` (gợi ý nhóm mặc định), `domain/asset/AssetCategory.kt` và data.
- [x] Nhóm tự tạo dựng bằng DAO hiện ở S5 sau "Tài sản khác"; mở S6 với nhóm đó: "Loại: {tên}", cách định giá theo `defaultMethod`, đơn vị "đơn vị".
- [x] Tài sản `TOTAL_VALUE` ở nhóm tự tạo: ô số tiền ở sheet định giá (F-006) và ở dòng cập nhật nhanh (F-005) có nhãn "Giá trị hiện tại" (thêm test, không sửa code).

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Blocked by:** Task 3, Task 4, Task 5

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/asset/category/CategoryPickerScreen.kt`, `category/CategoryPickerViewModel.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/asset/form/AssetFormUiState.kt`, `AssetFormSections.kt`, `AssetEditFields.kt`, `AssetFormText.kt`
- `app/src/main/res/values/strings.xml`
- Test: `CategoryPickerViewModelTest` (mới), `AssetFormScreenTest`, `AssetEditScreenTest`, `ValuationSheetContentTest`, `QuickUpdateScreenTest`

**Estimated scope:** L (vượt 5 file vì thu hẹp; nếu dài, tách phần thu hẹp thành task riêng)

**Kết quả:**
- `CategoryPickerViewModel` lấy các nhóm đang hoạt động từ repository. `CategoryPickerRoute` (dùng trong `AhaNavHost`) truyền danh sách vào `CategoryPickerScreen`; thẻ nhóm tự tạo có dòng gợi ý "Nhóm của bạn".
- `AssetFormUiState` mang `category: AssetCategory?` (`categoryId` thành thuộc tính tính ra) và `categories: List<AssetCategory>`. `CategoryLine`, `CategoryChooser` và màn chọn dùng `label()`. Nhóm tự tạo có gợi ý tên "Ví dụ: tên khoản"; nhãn ô số tiền vẫn rơi vào "Giá trị hiện tại".
- Thu hẹp: `categoryLabelRes` chuyển vào `CategoryLabel.kt`, để `internal` vì `Migration3To4Test` cần so khoá tên. Kết quả grep chỉ còn ở `CategoryLabel.kt`, `AssetCategory.kt` và `RoomAssetCategoryRepository`. `PlatformHoldings.categoryIds` đã bỏ từ Task 4.
- F-005/F-006 không sửa code. Đã thêm test: sheet định giá và dòng cập nhật nhanh của tài sản tổng giá trị trong nhóm tự tạo đều có ô "Giá trị hiện tại".
- Test mới: màn chọn với nhóm tự tạo; `CategoryPickerViewModelTest` (bỏ nhóm lưu trữ, xếp theo `sortOrder`); form thêm và form sửa với nhóm tự tạo; ViewModel form với nhóm "Số lượng × giá" tự tạo. 3 test giao diện đỏ vì assertion trước khi đổi sang `label()`. Hai test viết sai giả định đã được sửa: dòng "Loại: …" là một chuỗi gộp, và placeholder chỉ hiện khi ô có focus.
- Cổng: 498 test, 98,9% dòng, 94,2% nhánh, lint 0 lỗi.

### Checkpoint: Phase 1
- [x] Cổng xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.
- [x] Manual: cài đè trên điện thoại, đi lại toàn bộ luồng F-002 (thêm, sửa đổi nhóm, ngừng, mở lại), một lần cập nhật giá (F-006) và một lượt cập nhật nhanh (F-005): không có gì thay đổi so với trước. — Đạt: A1 của MVP release (cài 1.0.0 đè lên 0.1.0 có dữ liệu, đi lại F-002, F-005, F-006), 09/12/2026.
  - Ở checkpoint cuối đã làm trên máy: thêm, ngừng, mở lại; mở sheet cập nhật giá và màn cập nhật nhanh (hiện đúng) nhưng chưa bấm lưu ở hai màn đó, và chưa thử sửa tài sản đổi nhóm trên máy (có test `UpdateAssetUseCaseTest`, `EditAssetFlowTest`). Còn để ngỏ.
- [x] Người dùng xem trước khi sang Phase 2: bỏ qua theo lệnh "duyệt, chạy hết".

**Kết quả (2026-12-06):** Cổng sau Task 6: 498 test, 98,9% dòng, 94,2% nhánh, lint 0 lỗi. Phần kiểm trên điện thoại gộp vào checkpoint "Hoàn tất F-004": một lần sao lưu DB, cài đè và khôi phục cho cả migration lẫn các luồng cũ, thay vì hai vòng.

### Phase 2: Tạo và quản lý nhóm

#### Task 7: Domain tạo nhóm (G1–G3)

**Description:** `CategoryValidation` (tên 1–30 sau `NameNormalizer.displayName`), `CategoryResult` / `CategoryError` (`NameEmpty`, `NameTooLong`, `NameTaken`, `NameArchived(id, name)`), `CreateCategoryUseCase` (UUID, `sortOrder = max(100, max hiện có + 1)`, `nameKey`, thời điểm qua `Clock`). Repository thêm `findByNameKey`, `insert`.

**Acceptance criteria:**
- [x] G1: tên 30 lưu được, 31 bị chặn, trống / chỉ khoảng trắng bị chặn.
- [x] G2: "tiền gửi" và " TIỀN GỬI " trùng nhóm mặc định → `NameTaken`; trùng nhóm tự tạo đang hoạt động → `NameTaken`. G3: trùng nhóm lưu trữ → `NameArchived` có id và tên.
- [x] Nhóm đầu tiên có `sortOrder = 100`, nhóm sau 101.

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Blocked by:** Task 2

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/asset/CategoryValidation.kt`, `CategoryResult.kt`, `CreateCategoryUseCase.kt` (mới), `AssetCategoryRepository.kt`
- `app/src/main/java/com/aha/wealth/data/asset/RoomAssetCategoryRepository.kt`
- Test: `CategoryValidationTest`, `CreateCategoryUseCaseTest` (mới)

**Estimated scope:** M

**Kết quả:**
- `CategoryValidation.nameError` (G1, 1–30 ký tự sau khi chuẩn hoá). `CategoryInput`, `CategoryResult`, `CategoryError` gồm `NameEmpty`, `NameTooLong`, `NameTaken`, `NameArchived(id, name)`, và `NotFound`, `NotEditable` để dành cho Task 10. `asNameConflict()` chọn giữa G2 và G3.
- `CreateCategoryUseCase`: chuẩn hoá tên, chặn trùng bằng `findByNameKey`, `sortOrder = max(100, max hiện có + 1)`, thời điểm lấy qua `Clock`.
- Repository thêm `findByNameKey`, `maxSortOrder`, `insert`. Room ghi `name_key` bằng `NameNormalizer.key(name)`. Repository giả dùng khoá của `DefaultCategorySeed` cho nhóm mặc định, giống DB.
- Test: `CategoryValidationTest`, `CreateCategoryUseCaseTest` (5 test, đỏ vì assertion trước khi có thân hàm), thêm/tìm/`maxSortOrder` ở Room.
- Cổng: 505 test, 98,7% dòng, 93,6% nhánh.

#### Task 8: Tạo nhóm từ S5 (S9 chế độ chọn → S6)

**Description:** `CategoryRoutes` (`category/manage`, `category/new`, `category/new?pick=true`, `category/{id}/edit`). `CategoryFormScreen` + `CategoryFormViewModel` ở chế độ thêm: tên (`x/30`), cách định giá mặc định, lỗi dưới ô tên theo spec, "Bỏ thay đổi?". S5 thêm thẻ nét đứt "+ Nhóm mới" → S9 chế độ chọn; lưu xong mở S6 với nhóm mới, S9 rời khỏi back stack. Nút "Khôi phục" của G3 chưa làm (Task 11): lỗi G3 hiện chữ, chưa có nút.

**Acceptance criteria:**
- [x] S5 → "+ Nhóm mới" → "Tiền điện tử", "Số lượng × giá" → Lưu → S6 "Loại: Tiền điện tử", cách "Số lượng × giá", đơn vị "đơn vị"; quay lại từ S6 về S5, S5 có thẻ "Tiền điện tử" sau "Tài sản khác".
- [x] Lưu "Bitcoin" ở nhóm đó → S4 có thẻ "Tiền điện tử · 1", chấm `chart.other`.
- [x] "tiền gửi" → "Đã có nhóm tên này"; tên 31 ký tự → "Tên tối đa 30 ký tự"; trống → "Nhập tên nhóm".

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`
- [x] Manual: điện thoại, tạo nhóm từ S5 và thêm một tài sản vào nhóm (chế độ sáng và tối).

**Blocked by:** Task 6, Task 7

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/core/navigation/CategoryRoutes.kt` (mới), `core/navigation/AhaNavHost.kt`
- `app/src/main/java/com/aha/wealth/presentation/asset/category/form/CategoryFormScreen.kt`, `CategoryFormViewModel.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/asset/category/CategoryPickerScreen.kt`, `app/src/main/res/values/strings.xml`
- Test: `CategoryFormViewModelTest`, `CategoryFormScreenTest`, `CreateCategoryFlowTest` (mới)

**Estimated scope:** M

**Kết quả (Task 8):** S9 (`CategoryFormScreen`, `CategoryFormViewModel`) ở chế độ thêm; S5 có nút nét đứt "+ Nhóm mới" cuối lưới, mở `category/new?pick=true`; lưu xong mở S6 với nhóm mới và S9 rời khỏi back stack. Sau lần bấm Lưu đầu tiên, lỗi trống / quá 30 ký tự cập nhật ngay khi gõ; lỗi trùng tên (G2/G3) xoá khi sửa và kiểm lại khi lưu. `CountedTextField` nhận `errorMessage` và `placeholder` để S2 và S9 dùng chung. Test mới: `CategoryFormViewModelTest` (7), `CategoryFormScreenTest` (5), `CreateCategoryFlowTest` (2), thêm 1 test S5. Gate xanh: 520 test, line 98,7 %, branch 93,8 %. Kiểm trên máy để đến checkpoint cuối.

#### Task 9: S8 Nhóm tài sản và tạo nhóm từ S8

**Description:** `ObserveCategoriesUseCase` (nhóm tự tạo kèm số tài sản đang theo dõi, chia đang hoạt động / đã lưu trữ). `CategoryListScreen` + `CategoryListViewModel`: câu dẫn, dòng "{N} tài sản · {cách định giá}", nút nét đứt "+ Nhóm mới", "Đã lưu trữ (n)" thu gọn, trạng thái trống với nút "Tạo nhóm". S5 thêm nút "Quản lý nhóm" → S8. S9 mở từ S8 lưu xong quay lại S8.

**Acceptance criteria:**
- [x] S8 trống hiện "Chưa có nhóm nào của bạn" và "Tạo nhóm"; tạo xong quay lại S8, nhóm có trong danh sách.
- [x] Nhóm có Bitcoin hiện "1 tài sản · Số lượng × giá"; tài sản đã ngừng không được đếm.
- [x] S5 → "Quản lý nhóm" → S8.

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Blocked by:** Task 8

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/asset/ObserveCategoriesUseCase.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/asset/category/manage/CategoryListScreen.kt`, `CategoryListViewModel.kt` (mới)
- `app/src/main/java/com/aha/wealth/core/navigation/AhaNavHost.kt`, `presentation/asset/category/CategoryPickerScreen.kt`, `strings.xml`
- Test: `ObserveCategoriesUseCaseTest`, `CategoryListScreenTest`, `CategoryListViewModelTest` (mới)

**Estimated scope:** M

**Kết quả (Task 9):** `ObserveCategoriesUseCase` đếm tài sản đang theo dõi từ `AssetRepository.observeAll()` (không thêm truy vấn mới), bỏ 9 nhóm mặc định, chia đang hoạt động / đã lưu trữ theo `sortOrder`. S8 (`CategoryListScreen`, `CategoryListViewModel`) dùng lại `GroupedRow`, `DashedAddButton`, `ArchivedHeader` của S1. S5 có nút chữ "Quản lý nhóm" trên thanh trên. S9 mở từ S8 lưu xong quay lại S8. Chạm một dòng ở S8 chưa làm gì: S9 sửa có ở Task 10. Test mới: `ObserveCategoriesUseCaseTest` (3), `CategoryListViewModelTest` (3), `CategoryListScreenTest` (5), `ManageCategoriesFlowTest` (1), thêm 1 test S5. Gate xanh: 533 test, line 98,8 %, branch 93,9 %.

#### Task 10: Sửa nhóm (G4)

**Description:** `UpdateCategoryUseCase` (G1–G3 trừ trùng chính nó; nhóm mặc định → lỗi; đổi `defaultMethod` không đụng tài sản). S9 chế độ sửa: tiêu đề "Sửa nhóm", điền sẵn, lưu xong quay lại S8. Chạm dòng ở S8 → S9 sửa.

**Acceptance criteria:**
- [x] Đổi "Tiền điện tử" thành "Crypto" → S8, S5, S4, S7 của Bitcoin và dòng phụ S1 hiện "Crypto".
- [x] Đổi hoa thường của chính tên mình lưu được; trùng nhóm khác bị chặn.
- [x] Đổi cách định giá mặc định → tài sản có sẵn giữ nguyên cách định giá; tài sản mới trong nhóm mặc định theo cách mới.

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Blocked by:** Task 9

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/asset/UpdateCategoryUseCase.kt` (mới), `AssetCategoryRepository.kt`, `data/asset/RoomAssetCategoryRepository.kt`
- `app/src/main/java/com/aha/wealth/presentation/asset/category/form/CategoryFormViewModel.kt`, `CategoryFormScreen.kt`
- Test: `UpdateCategoryUseCaseTest` (mới), `CategoryFormViewModelTest`, `RenameCategoryFlowTest` (mới)

**Estimated scope:** M

**Kết quả (Task 10):** `UpdateCategoryUseCase` áp G1–G3 trừ trùng chính nó, chặn nhóm mặc định (`NotEditable`) và nhóm không còn (`NotFound`); chỉ đổi `name`, `defaultMethod`, `updatedAt`. Use case không nhận `AssetRepository`, nên tài sản có sẵn giữ cách định giá của mình; tài sản mới lấy `defaultMethod` của nhóm như Task 7. `AssetCategoryRepository.update` ghi lại `name_key` theo tên mới. S9 chế độ sửa (`category/{id}/edit`): tiêu đề "Sửa nhóm", điền sẵn, lưu xong quay lại S8; nhóm mặc định hoặc không còn thì rời form. Test mới: `UpdateCategoryUseCaseTest` (5), `RenameCategoryFlowTest` (1: S8, S5, S4, S7, S1 đều hiện "Crypto"), thêm 4 test view model, 1 test màn hình, 1 test repository. Gate xanh: 545 test, line 99,0 %, branch 94,0 %.

### Checkpoint: Phase 2
- [x] Cổng xanh; độ phủ đạt.
- [x] Manual: điện thoại, sáng và tối: tạo nhóm từ S5 và từ S8, thêm tài sản, đổi tên; ghi lại những chỗ bố cục lệch S1 / S2 (không có bản mẫu).
- [x] Người dùng xem S5, S8, S9 trước khi sang Phase 3. — Đã qua: PR đã được duyệt và merge (MVP release, 09/12/2026).

**Kết quả (Checkpoint Phase 2):** cổng xanh sau Task 10 (545 test, line 99,0 %, branch 94,0 %). Người dùng duyệt chạy hết ("duyệt, chạy hết"), nên không dừng ở đây: kiểm trên máy và phần xem S5 / S8 / S9 dời đến checkpoint cuối.

### Phase 3: Vòng đời nhóm

#### Task 11: Lưu trữ, khôi phục, xoá nhóm (G3 Khôi phục, G5–G7)

**Description:** `ArchiveCategoryUseCase` (G5), `RestoreCategoryUseCase` (G6), `DeleteCategoryUseCase` (G7), cùng kiểu use case nền tảng của F-001. Menu "Thêm lựa chọn" ở S9 chế độ sửa: Lưu trữ / Khôi phục / Xoá theo trạng thái và G7; hộp thoại xác nhận, hộp thoại chặn G5; dải "Đã lưu trữ." Lỗi G3 có nút "Khôi phục": khôi phục rồi đi tiếp như vừa lưu (chế độ chọn → S6, từ S8 → S8).

**Acceptance criteria:**
- [x] Lưu trữ "Crypto" khi Bitcoin còn theo dõi → "Còn 1 tài sản đang theo dõi. Hãy chuyển chúng sang nhóm khác hoặc ngừng theo dõi trước."; ngừng Bitcoin rồi lưu trữ → nhóm vào "Đã lưu trữ (1)" ở S8, tổng tài sản không đổi.
- [x] Tạo "crypto" → "Nhóm «Crypto» đang được lưu trữ" + "Khôi phục"; chạm → nhóm hoạt động lại.
- [x] Nhóm chưa từng có tài sản có "Xoá", xoá xong biến khỏi S8 và S5; nhóm từng có tài sản (kể cả đã ngừng) không có "Xoá".

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Blocked by:** Task 10

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/asset/CategoryLifecycleUseCases.kt` (mới), `AssetCategoryRepository.kt`, `data/asset/RoomAssetCategoryRepository.kt`
- `app/src/main/java/com/aha/wealth/presentation/asset/category/form/CategoryFormViewModel.kt`, `CategoryFormDialogs.kt` (mới), `CategoryFormScreen.kt`
- Test: `CategoryLifecycleUseCaseTest` (mới), `CategoryFormViewModelTest`, `CategoryFormScreenTest`

**Estimated scope:** M–L

**Kết quả (Task 11):** `CategoryLifecycleUseCases.kt`: `ArchiveCategoryUseCase` (G5), `RestoreCategoryUseCase` (G6), `DeleteCategoryUseCase` (G7), kết quả `CategoryActionResult`; nhóm mặc định trả `NotEditable`. `AssetCategoryRepository` thêm `trackedAssetCount`, `assetCount`, `delete` (dùng truy vấn DAO có sẵn từ Task 2). S9 chế độ sửa: menu "Thêm lựa chọn" (Lưu trữ / Khôi phục, Xoá khi G7 cho phép), dải "Đã lưu trữ.", hộp thoại hỏi lưu trữ / xoá, hộp thoại chặn G5 có nút "Đã hiểu" (kiểm số tài sản trước khi hỏi). Lỗi G3 có nút "Khôi phục": khôi phục rồi đi tiếp như vừa lưu nhóm đó. View model nhận một `CategoryLifecycle` gom ba use case. Test mới: `CategoryLifecycleUseCaseTest` (6), `CategoryLifecycleFlowTest` (3), thêm 6 test view model, 7 test màn hình, 1 test repository. Gate xanh: 568 test, line 99,0 %, branch 93,8 %; lint vẫn 6 cảnh báo cũ.

#### Task 12: Nhóm lưu trữ với tài sản (G8, G9)

**Description:** `CategoryPickerViewModel` bỏ nhóm lưu trữ (đã lọc nhóm đang hoạt động ở Task 6, thêm test). `AssetEditRules.categoriesFor` / `AssetEditViewModel` giữ nhóm hiện tại của tài sản dù đã lưu trữ, bỏ các nhóm lưu trữ khác. `CreateAssetUseCase` / `UpdateAssetUseCase` trả `CategoryUnavailable` khi nhóm đích đã lưu trữ (trừ nhóm hiện tại khi sửa). `ReopenAssetUseCase` thêm `AssetActionResult.CategoryArchived(name)` theo thứ tự nền tảng → nhóm → tên trùng; S7 hiện hộp thoại "Đã hiểu".

**Acceptance criteria:**
- [x] Mở lại Bitcoin khi "Crypto" lưu trữ → "Nhóm «Crypto» đang được lưu trữ. Hãy khôi phục nhóm trước."; nền tảng cũng lưu trữ thì báo nền tảng trước.
- [x] Sửa tài sản đang ở nhóm lưu trữ: danh sách đổi nhóm có nhóm hiện tại, lưu tên mới được; không có nhóm lưu trữ khác.
- [x] Tạo tài sản vào nhóm vừa bị lưu trữ (S6 còn mở) → bị chặn, không ghi gì.

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Blocked by:** Task 11

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/asset/AssetLifecycleUseCases.kt`, `AssetEditRules.kt`, `CreateAssetUseCase.kt`, `UpdateAssetUseCase.kt`, `AssetResult.kt`
- `app/src/main/java/com/aha/wealth/presentation/asset/detail/AssetDetailDialogs.kt`, `presentation/asset/form/AssetFormText.kt`
- Test: `AssetLifecycleUseCaseTest`, `CreateAssetUseCaseTest`, `UpdateAssetUseCaseTest`, `AssetDetailViewModelTest`, `ArchivedCategoryFlowTest` (mới)

**Estimated scope:** L (domain 5 file nhưng mỗi file thêm một nhánh; nếu dài, tách G9 ra task riêng)

**Kết quả (Task 12):** G9: `ReopenAssetUseCase` nhận thêm `AssetCategoryRepository`, kiểm theo thứ tự nền tảng → nhóm → tên trùng, trả `AssetActionResult.CategoryArchived(name)`; S7 hiện "Nhóm «X» đang được lưu trữ. Hãy khôi phục nhóm trước." với nút "Đã hiểu". G8: `AssetEditRules.categoriesFor` giữ nhóm hiện tại dù đã lưu trữ và bỏ các nhóm lưu trữ khác; `AssetValidation` (tạo) và `AssetEditRules.validate` (sửa, trừ nhóm hiện tại) trả `AssetError.CategoryUnavailable`. S5 đã bỏ nhóm lưu trữ từ Task 6 (`CategoryPickerViewModelTest` có nhóm lưu trữ). Lệch plan: plan không nói S6 hiện gì khi bị chặn; để khỏi bấm Lưu mà không thấy gì, S6 hiện "Nhóm này đang được lưu trữ. Hãy khôi phục nhóm hoặc chọn nhóm khác." dưới dòng nhóm (`AssetField.CATEGORY`, câu chữ mới). Test mới: `ArchivedCategoryFlowTest` (3), thêm 2 test mở lại, 1 test tạo, 3 test sửa / danh sách đổi nhóm, 1 test view model, 2 test màn hình. Kèm commit riêng làm chắc hai test luồng S9 (chờ form nạp xong). Gate xanh: 580 test, line 99,0 %, branch 93,6 %; lint vẫn 6 cảnh báo cũ.

### Checkpoint: Hoàn tất F-004
- [x] Cổng xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.
- [x] Mọi tiêu chí trong Success Criteria của spec đã đánh dấu (bảng đối chiếu dưới).
- [x] Không log tên nhóm / tài sản / số tiền; manifest không có `INTERNET`; `4.json` đã commit.
- [x] Manual trên điện thoại, sáng và tối: toàn bộ vòng đời một nhóm; khôi phục bản sao lưu DB sau khi kiểm; bật lại `stayon` về `false`.
- [x] Người dùng duyệt trước khi mở PR. — Đã qua: PR đã được duyệt và merge (MVP release, 09/12/2026).

**Kết quả (Checkpoint Hoàn tất):** cổng xanh (581 test, line 99,0 %, branch 93,6 %; lint 6 cảnh báo cũ); không có `Log` / `println` trong các file `main` đã đổi; manifest không có `INTERNET`; `4.json` đã commit. Thêm một test bảo vệ: S7 của tài sản trong nhóm đã lưu trữ vẫn hiện tên nhóm. Kiểm trên điện thoại (2026-12-06): sao lưu APK và DB trước; DB trên máy đang ở version 2 (2 nền tảng, chưa có tài sản), cài bản F-004 đè lên và mở tab Tài sản thì DB lên version 4, 2 nền tảng còn nguyên, 9 nhóm mặc định `ACTIVE` với `name_key` đúng. Chạy ở chế độ sáng: S5 có "Quản lý nhóm" và "+ Nhóm mới", S8 trống, tạo "Crypto" (Số lượng × giá) từ S8, tạo nhóm từ S5 ở chế độ chọn → S6 "Giá trị hiện tại", quay lại về S5; thêm BTC → S4 "Crypto · 1", 100,0 %; đổi tên "Coin" → S8, S5, S4, S1 ("1 tài sản · Coin"). Chế độ tối: S5, S8, menu S9 (chỉ "Lưu trữ", không "Xoá"), hộp thoại chặn G5; xoá nhóm chưa có tài sản; ngừng BTC rồi lưu trữ "Coin" → S8 "Đã lưu trữ (1)", biến khỏi S5; mở lại BTC bị chặn với câu G9; tạo "coin" → lỗi G3 + "Khôi phục" → S6 với "Coin"; mở lại BTC được; sheet định giá (F-006) và cập nhật nhanh (F-005) hiện đúng với tài sản nhóm tự tạo. Không thấy bố cục lệch S1 / S2. Sau khi kiểm: cài lại APK cũ (hash `ecff5937…` khớp), trả `aha.db`, `-wal`, `-shm` về bản sao lưu (hash khớp từng file), bật lại chế độ tối, `stayon` về `false`. Câu chữ S8 / S9 vẫn do Claude viết, chờ bản mẫu trên canvas (spec, Open Questions).

## Đối chiếu tiêu chí của spec → task

| Tiêu chí của spec | Task |
|---|---|
| DB v4, `4.json` commit | T1 |
| Migration 3 → 4 giữ dữ liệu, 9 nhóm `ACTIVE` có `name_key` | T1 |
| "+ Nhóm mới" từ S5 → S6 với nhóm mới, cách định giá, đơn vị | T8 (S6 với nhóm tự tạo: T6) |
| Quay lại S6 → S5; thẻ nhóm sau "Tài sản khác" | T8 |
| "Bitcoin" → thẻ S4 có tên, chấm `chart.other`, tổng, % | T4, T8 |
| "tiền gửi" → "Đã có nhóm tên này"; 31 ký tự bị chặn | T7, T8 |
| S8 liệt kê nhóm, dòng phụ số tài sản và cách định giá | T9 |
| Đổi tên → S4, S7, S1 hiện tên mới | T10 (hiển thị: T4, T5) |
| G5 chặn lưu trữ khi còn tài sản đang theo dõi | T11 |
| Lưu trữ → "Đã lưu trữ (1)", biến khỏi S5, S7 giữ tên, tổng không đổi | T11, T12 |
| Mở lại tài sản khi nhóm lưu trữ bị chặn | T12 |
| Tên trùng nhóm lưu trữ → nút "Khôi phục" | T11 |
| Xoá khi chưa từng có tài sản; nhóm từng có tài sản không có "Xoá" | T11 |
| Sửa tài sản: danh sách đổi nhóm có nhóm tự tạo | T3, T6 |
| Vàng 2 mốc không chuyển được sang nhóm tự tạo; 1 mốc chuyển được | T3 |
| Cổng xanh, độ phủ | Mọi task, checkpoint |
| Không log, không `INTERNET` | Mọi task (`NoPermissionsManifestTest` đã có) |
| Kiểm S5, S8, S9 trên máy sáng / tối | Checkpoint Phase 2 và Hoàn tất |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Migration làm mất tài sản thật trên điện thoại | High | Task 1 làm đầu tiên; test migration có dữ liệu; sao lưu DB bằng `run-as` rồi cài đè trước mọi task khác |
| Room báo lệch schema vì `defaultValue` của cột mới trong entity khác câu `ALTER TABLE` | Med | Chép câu SQL từ `4.json` do Room sinh (như F-002 làm với `2.json`); test migration mở DB bằng Room nên bắt được lệch |
| `name_key` ghi cứng của nhóm mặc định lệch với `NameNormalizer.key` của tên trong `strings.xml` (ví dụ sửa chuỗi sau này) | Low | Test ở Task 1 so từng khoá với tài nguyên thật; sửa chuỗi thì test đỏ |
| Phase 1 sửa nhiều file cùng lúc làm vỡ test F-002 | Med | Mở rộng → chuyển dần → thu hẹp (Task 4–6); mỗi task giữ test F-002 xanh, không đổi câu chữ |
| DB thật trên điện thoại có thể còn ở version 2 (bản cài trước F-005) nên đi qua 2 → 3 → 4 trong một lần mở | Med | Task 1 có test chuỗi 2 → 3 → 4; đọc version DB trên máy trước khi cài đè |
| Code F-005 / F-006 đọc thẳng `categoryId` (`amountLabelRes`, `"fund"`) | Low | Nhánh `else` đã đúng cho nhóm tự tạo; Task 6 thêm test cho sheet định giá và dòng cập nhật nhanh |
| Không có bản mẫu cho S8, S9 nên bố cục lệch các màn khác | Low | Dựng lại composable của S1 / S2 / S5; người dùng xem ở checkpoint Phase 2 |

## Open Questions

Không còn. Năm điểm tự điền của spec đã được duyệt ngày 2026-12-06. Thiết kế S8, S9 trên canvas vẫn để ngỏ (spec, Open Questions), không chặn plan.
