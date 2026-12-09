# Implementation Plan: F-002 — Quản lý tài sản (kèm F-003 và lõi F-006)

**Trạng thái:** Đã duyệt 2026-12-06 (người dùng chạy `/nxv:build auto` sau câu hỏi duyệt spec, bốn điểm tự điền và plan).

Spec: [`docs/specs/f-002-asset-management/spec.md`](../../specs/f-002-asset-management/spec.md) · Brief: [`docs/requirements/aha-wealth/brief.md`](../../requirements/aha-wealth/brief.md) · Plan trước: [`f-001`](../f-001-platform-management/plan.md)

## Overview

Thêm tài sản vào app đã có nền tảng: 9 nhóm mặc định, bảng tài sản và bảng mốc định giá (database version 2), luồng thêm theo hai cách định giá, danh sách theo nhóm, chi tiết, sửa, ngừng theo dõi / mở lại / xoá, rồi nối số liệu thật vào các màn nền tảng. Cắt theo lát dọc như F-001: nền dữ liệu trước, sau đó mỗi task là một đường đi người dùng thấy được.

## Hiện trạng repo (đã kiểm 2026-12-06)

- `AhaDatabase` version 1, chỉ có `PlatformEntity`; `DatabaseModule` chưa có migration nào. Schema `app/schemas/com.aha.wealth.core.database.AhaDatabase/1.json` đã commit.
- Chưa có `androidx.room3:room3-testing` trong `gradle/libs.versions.toml` (chỉ `room3-runtime`, `room3-compiler`, plugin `room3`).
- `Clock` chỉ có `nowMillis()`. Chưa có converter nào; `PlatformEntityMapping.kt` đổi entity ↔ domain bằng tay.
- `NoAssetsPlatformUsageReader` có 4 chỗ nhắc tới (`grep -rln NoAssetsPlatformUsageReader app/src`): bản cài đặt, `PlatformDataModule`, test của nó, `PlatformListViewModelTest`. `PlatformUsageReader` có 7 file dùng trong `main`.
- Route thêm nền tảng là `platform/new` (`PlatformRoutes.ADD`, 4 chỗ dùng). Spec đã sửa theo tên này (`asset/new`, `platform/new?pick=true`).
- Mục "Tài sản" của tab Tài sản đang là `ComingSoonScreen` trong `AssetsTabScreen`.
- Không bật core library desugaring; `java.time` có sẵn từ API 26, nhưng `LocalDate.ofInstant` cần API 34 nên dùng `Instant.atZone(zone).toLocalDate()`.

## Architecture Decisions

| Quyết định | Lý do |
|---|---|
| **Một migration 1 → 2 tạo cả 3 bảng** ngay ở Task 1, dù domain và màn hình đến sau | Điện thoại của chủ sản phẩm đang chạy DB version 1. Mỗi lần cài bản có schema khác cùng số version là hỏng; tách thành v2/v3/v4 thì sinh migration thừa. Schema đã chốt trong spec |
| Entity giữ số thập phân và enum dạng `String`; đổi sang `BigDecimal` / enum ở file mapping của `data` | Cùng cách với `PlatformEntityMapping`, không cần `@ColumnTypeConverter`; domain không biết tới Room |
| Danh mục nhóm mặc định là code trong domain (`DefaultAssetCategories`: id, cách định giá mặc định, đổi được không, đơn vị). Bảng `asset_categories` giữ id, `sortOrder`, `defaultMethod`, `isDefault`, `name` cho khoá ngoại và F-004 | Quy tắc đơn vị và đổi cách định giá là nghiệp vụ, phải test được không cần DB. Một test so dữ liệu migration chèn với danh mục trong code |
| Tên nhóm và nhãn đơn vị lấy từ `strings.xml` theo id / enum (`presentation/asset/AssetLabels.kt`) | Mọi chuỗi giao diện trong `strings.xml` (Phần 0) |
| "Hôm nay" = `Instant.ofEpochMilli(clock.nowMillis()).atZone(zoneId).toLocalDate()`, `ZoneId` cung cấp qua Hilt (`ZoneId.systemDefault()`), test truyền múi giờ cố định | Không phụ thuộc giờ máy trong test; chạy trên API 26 |
| Parse số người dùng gõ bằng một hàm thuần trong domain (`DecimalInput.parse`): bỏ dấu chấm nghìn, "," là thập phân, trả `BigDecimal?` | Spec Code Style; test được ở mức unit |
| Ô số tiền hiện dấu chấm nghìn bằng `VisualTransformation`, giá trị trong state là chuỗi chữ số | Con trỏ không nhảy khi gõ; state không chứa ký tự định dạng |
| "+ Nền tảng mới": route `platform/new?pick=true` dùng lại `PlatformFormRoute`; khi `pick` thì lưu xong đặt `previousBackStackEntry.savedStateHandle["pickedPlatformId"]` rồi `popBackStack()` | Không nhân đôi form nền tảng; luồng thêm nền tảng thường giữ nguyên |
| Giá trị hiện tại tính trong SQL (mốc có `valuationDate` lớn nhất, cùng ngày lấy `createdAt` lớn nhất) | 100 tài sản × 120 mốc vẫn là một truy vấn; không kéo cả lịch sử lên bộ nhớ |
| Xoá A7 đếm mốc qua `AssetRepository.valuationCount(assetId)`; khi F-013 có bảng giao dịch thì thêm điều kiện ở cùng use case | Một chỗ duy nhất quyết định có hiện "Xoá" |

## Dependency Graph

```
T1 Database v2 + migration + 9 nhóm ─────────┐
T2 Domain tài sản + tạo tài sản (thuần) ─────┤
                                             └─ T3 Repository Room cho tài sản
                                                 ├─ T4 Danh sách tài sản (S4) ──────────┐
                                                 └─ T5 Chi tiết tài sản (S7, chỉ đọc) ──┤
                                                     │                                   └─ T6 Thêm tài sản, cách "Tổng giá trị" (S5 → S6 → S7)
                                                     │                                       ├─ T7 Cách "Số lượng × giá"
                                                     │                                       │   └─ T9 Sửa tài sản
                                                     │                                       └─ T8 "+ Nền tảng mới"
                                                     ├─ T10 Ngừng theo dõi / mở lại / xoá (cần T4)
                                                     └─ T11 Nối số liệu thật vào màn nền tảng
```

Song song được: **T1 ∥ T2** (không chung file); **T4 ∥ T5**; **T7 ∥ T8**; **T9 ∥ T10 ∥ T11** (T9 sửa form, T10 sửa chi tiết tài sản, T11 sửa màn nền tảng).

## Task List

### Phase 1: Nền dữ liệu

#### Task 1: Database version 2, migration và 9 nhóm mặc định

**Description:** Thêm 3 entity (`AssetCategoryEntity`, `AssetEntity`, `ValuationEntity`) đúng bảng dữ liệu của spec, nâng `AhaDatabase` lên version 2, viết `Migration1To2` (tạo 3 bảng, index `(platformId, nameKey)`, khoá ngoại, chèn 9 nhóm theo `sortOrder`), đăng ký migration trong `DatabaseModule`. DB tạo mới cũng có 9 nhóm (callback `onCreate` dùng chung câu lệnh chèn). Thêm `room3-testing` (đã được hỏi ở spec) và cho test đọc thư mục `app/schemas`. Làm đầu tiên vì rủi ro cao nhất: dữ liệu thật trên điện thoại đi qua migration này.

**Acceptance criteria:**
- [x] Test migration: DB version 1 có 2 nền tảng → migrate lên 2 → 2 nền tảng còn nguyên từng trường, bảng `asset_categories` có đúng 9 dòng theo thứ tự spec, Room mở DB version 2 không báo lệch schema.
- [x] DB tạo mới (in-memory) cũng có đúng 9 nhóm.
- [x] Xoá một nền tảng còn tài sản bị khoá ngoại chặn; xoá tài sản kéo theo mốc của nó (test DAO tối thiểu bằng câu SQL).
- [x] `app/schemas/.../2.json` được sinh và commit.

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`
- [x] Manual: cài **đè** lên bản F-001 đang có trên điện thoại (không gỡ app), mở tab Tài sản → Nền tảng: các nền tảng cũ còn nguyên, không crash.

**Kết quả (2026-12-06):** Xong. Cổng xanh: 164 test, độ phủ `domain` + `data` 217/218 dòng (99,5%), 62/62 nhánh; lint 0 lỗi, 4 cảnh báo (như trước).
- Tên bảng số ít như `platform` có sẵn: `asset_category`, `asset`, `valuation`. Câu SQL trong `Migration1To2` chép từ `2.json` do Room sinh.
- `MigrationTestHelper` của `room3-testing` chạy được trên Robolectric. Robolectric chỉ đọc assets của bản debug (`mergeDebugAssets`), không đọc source set `test`, nên `app/schemas` được gắn vào assets của `debug`. Bản release không chứa file schema.
- 9 nhóm được chèn ở hai chỗ dùng chung một câu lệnh (`DefaultCategorySeed`): trong migration và trong callback `onCreate` cho DB mới. `withAhaSetup()` gắn cả hai vào builder của `DatabaseModule` và `InMemoryDatabaseModule`.
- Đưa sớm một `AssetDao` tối thiểu (thêm, đọc nhóm, đọc tài sản, đọc mốc, xoá) từ Task 3: không có nó thì 3 entity không được dùng ở đâu và độ phủ tụt còn 85,3%. Test DAO kiểm entity khớp bảng, khoá ngoại chặn xoá nền tảng còn tài sản, xoá tài sản kéo theo mốc. Task 3 mở rộng DAO này.
- Kiểm trên điện thoại (Android 15): sao lưu DB version 1 (1 nền tảng) bằng `run-as`, cài đè, mở mục Nền tảng → DB version 2, nền tảng giống hệt trước (so mã băm các dòng, không in nội dung), 9 nhóm, không crash. Bản sao lưu để trong scratchpad của phiên tới hết F-002.

**Blocked by:** None — có thể bắt đầu ngay.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/data/asset/AssetCategoryEntity.kt`, `AssetEntity.kt`, `ValuationEntity.kt` (mới)
- `app/src/main/java/com/aha/wealth/core/database/Migration1To2.kt` (mới), `AhaDatabase.kt`, `DatabaseModule.kt`
- `gradle/libs.versions.toml`, `app/build.gradle.kts`
- `app/src/test/java/com/aha/wealth/core/database/Migration1To2Test.kt` (mới), `InMemoryDatabaseModule.kt`

**Estimated scope:** M (3 entity nhỏ; phần chính là migration và test của nó)

#### Task 2: Domain tài sản và tạo tài sản

**Description:** Mô hình domain (`Asset`, `AssetStatus`, `Valuation`, `ValuationMethod`, `ValuationSource`, `AssetUnit`, `AssetCategory`, `DefaultAssetCategories`), `ValuationMath`, `DecimalInput`, `AssetValidation` (A1), `AssetRepository` (interface), `AssetError` / `AssetResult`, và `CreateAssetUseCase` (A1, A2, A3) chạy với repository giả trong bộ nhớ. Thêm `ZoneId` vào `CoreModule`.

**Acceptance criteria:**
- [x] A1 đúng ở các biên: tên 50/51 ký tự, ghi chú 500/501, số lượng 6/7 chữ số thập phân, giá và số tiền 0/1, giá vốn trống / 0 / âm, ngày hôm nay / ngày mai, đơn vị không thuộc nhóm, nhóm không đổi được cách định giá mà chọn "Số lượng × giá".
- [x] A2: trùng tên tài sản đang theo dõi cùng nền tảng bị chặn ("VÍ" = "ví"); khác nền tảng hoặc trùng tài sản đã ngừng thì lưu được. Nền tảng đã lưu trữ bị chặn.
- [x] A3: tạo xong có một `Asset` và một `Valuation` (`MANUAL`, đúng ngày, `value` = 1,5 × 3 → 5). `DecimalInput.parse("1.234.567")` = 1234567, `parse("1,5")` = 1.5, chuỗi rác → `null`.

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug`

**Kết quả (2026-12-06):** Xong. Cổng xanh: 190 test (thêm 26), độ phủ `domain` + `data` 400/401 dòng, 148/150 nhánh (2 nhánh thiếu nằm trong lớp `*_Factory` do Hilt sinh); lint 0 lỗi.
- `AssetValidation.validate` trả **tập lỗi** thay vì một lỗi như nền tảng, vì form tài sản hiện mọi lỗi cùng lúc (bản mẫu). `CreateAssetUseCase` thêm `PlatformUnavailable` (nền tảng không có hoặc đã lưu trữ) và `NameTaken` vào cùng tập.
- `DecimalInput.parse` bỏ mọi dấu chấm rồi nhận `\d+(,\d+)?`; không nhận dấu âm. Số lượng lưu ở dạng đã bỏ số 0 thừa (`1,5000000` → `1.5`).
- Số đếm ký tự dùng lại `PlatformValidation.charCount` (đếm theo NFC).
- `ZoneId` cung cấp qua `CoreModule` (`ZoneId.systemDefault()`); test dùng `Asia/Ho_Chi_Minh`.

**Blocked by:** None — có thể bắt đầu ngay.

**Files likely touched (mới, trừ `CoreModule.kt`):**
- `app/src/main/java/com/aha/wealth/domain/asset/Asset.kt`, `AssetCategory.kt` (kèm `DefaultAssetCategories`), `ValuationMath.kt`, `DecimalInput.kt`, `AssetValidation.kt`, `AssetRepository.kt`, `AssetResult.kt`, `CreateAssetUseCase.kt`
- `app/src/main/java/com/aha/wealth/core/common/CoreModule.kt`
- `app/src/test/java/com/aha/wealth/domain/asset/*Test.kt`, `InMemoryAssetRepository.kt`

**Estimated scope:** M (nhiều file nhỏ, toàn mã thuần)

#### Task 3: Repository Room cho tài sản

**Description:** `AssetDao` (thêm asset + mốc trong một transaction, đọc giá trị hiện tại theo A8, quan sát danh sách tài sản kèm giá trị hiện tại, quan sát một tài sản và lịch sử mốc, đếm mốc), mapping entity ↔ domain, `RoomAssetRepository`, `AssetDataModule` (Hilt). Thêm test so 9 dòng migration với `DefaultAssetCategories`.

**Acceptance criteria:**
- [x] Lỗi giữa chừng khi tạo (giả lập bằng mốc vi phạm khoá ngoại) không để lại asset thiếu mốc.
- [x] Giá trị hiện tại lấy mốc ngày lớn nhất; cùng ngày lấy mốc tạo sau. Flow phát lại khi thêm tài sản hoặc thêm mốc.
- [x] `BigDecimal` đi qua DB không mất chữ số (ví dụ `0.000001`, `123456789012345`).

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug`

**Kết quả (2026-12-06):** Xong. Cổng xanh: 196 test (thêm 6), độ phủ `domain` + `data` 466/468 dòng (99,6%), 160/170 nhánh (94,1%); lint 0 lỗi.
- Giá trị hiện tại lấy bằng một truy vấn: `JOIN valuation` theo id của mốc mới nhất (subquery `ORDER BY valuation_date DESC, created_at DESC LIMIT 1`), đọc vào `AssetWithCurrentValuation` (`@Embedded` với tiền tố `current_`).
- Transaction tạo tài sản là phương thức mặc định `@Transaction` của `AssetDao`. Test chứng minh: mốc vi phạm khoá ngoại → không còn tài sản nào.
- `AssetRepository` thêm `observeAll`, `observeById`, `observeValuations`, `valuationCount`, kiểu `AssetWithValue`. `InMemoryAssetRepository` (test) làm theo cùng quy tắc chọn mốc.
- Lần chạy cổng đầu tiên gặp lỗi nội bộ của lint (`lintAnalyzeDebugUnitTest`, "Unexpected failure during lint analysis of NoPermissionsManifestTest.kt"); chạy lại thì xanh, không đổi gì. Ghi lại nếu lặp lại.

**Blocked by:** Task 1, Task 2

**Files likely touched (mới, trừ `AhaDatabase.kt`, `DatabaseModule.kt`):**
- `app/src/main/java/com/aha/wealth/data/asset/AssetDao.kt`, `AssetEntityMapping.kt`, `RoomAssetRepository.kt`, `AssetDataModule.kt`
- `app/src/main/java/com/aha/wealth/core/database/AhaDatabase.kt`, `DatabaseModule.kt` (cung cấp `AssetDao`)
- `app/src/test/java/com/aha/wealth/data/asset/AssetDaoTest.kt`, `RoomAssetRepositoryTest.kt`

**Estimated scope:** M

### Checkpoint: Nền dữ liệu (sau Task 1–3)
- [x] Cổng xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh (đọc sau `koverXmlReportDebug`).
- [x] App cài đè trên điện thoại vẫn mở được, nền tảng cũ còn nguyên.
  - 2026-12-06: cổng xanh ở Task 3 (99,6% dòng, 94,1% nhánh). Cài đè lần hai: DB version 2, 1 nền tảng, 9 nhóm, không crash.

### Phase 2: Xem và thêm tài sản

#### Task 4: Danh sách tài sản (S4)

**Description:** `ObserveAssetsUseCase` (nhóm theo `AssetCategory`, tổng và % theo A9, thứ tự thẻ và dòng như spec, tách nhóm "Đã ngừng theo dõi"), `AssetListViewModel`, `AssetListScreen` thay `ComingSoonScreen` trong mục "Tài sản". Nút nổi "Thêm tài sản" chỉ ở mục "Tài sản"; ở task này nút mở route `asset/new` đã đăng ký với một màn tạm `ComingSoonScreen` (Task 6 thay).

**Acceptance criteria:**
- [x] Trống: "Chưa có tài sản nào", câu mô tả và nút "Thêm tài sản đầu tiên" đúng spec; mục "Nền tảng" không có nút nổi.
- [x] Dữ liệu dựng sẵn (repository giả): thẻ theo nhóm xếp theo tổng giảm dần; đầu thẻ "{nhóm} · {số}", tổng và "{x,x}%"; dòng phụ "{nền tảng} · {số lượng} {đơn vị}"; dòng tóm tắt "{N} tài sản" và tổng.
- [x] Tài sản đã ngừng nằm trong "Đã ngừng theo dõi (n)" thu gọn, không tính vào tổng và %.

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`
- [x] Manual: điện thoại, chế độ sáng và tối, mục "Tài sản" hiện màn trống và nút nổi; mục "Nền tảng" không có nút nổi.

**Kết quả (2026-12-06):** Xong. Cổng xanh: 212 test (thêm 16), độ phủ `domain` + `data` 512/514 dòng (99,6%), 177/194 nhánh (91,2%); lint 0 lỗi.
- `ObserveAssetsUseCase` trả `AssetOverview` (số tài sản đang theo dõi, tổng, các nhóm, danh sách đã ngừng); % tính bằng `SharePercent.of` (một chữ số, half-up, tổng 0 thì không có %).
- `AhaNavigationTest` chuyển sang Hilt (`MainActivity`) vì mục "Tài sản" giờ dùng `hiltViewModel()`; thêm test nút nổi chỉ có ở mục "Tài sản". `AddPlatformFlowTest` đợi chữ "Chưa có tài sản nào" thay cho "Sắp có".
- Route `asset/new` tạm mở `ComingSoonScreen`; chạm dòng tài sản chưa làm gì cho tới Task 5.
- Kiểm trên điện thoại (sáng và tối): mục "Tài sản" hiện màn trống và nút nổi "Thêm tài sản"; mục "Nền tảng" không có nút nổi; không crash. Màn có dữ liệu kiểm ở checkpoint Phase 2.

**Blocked by:** Task 3

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/asset/ObserveAssetsUseCase.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/asset/list/AssetListScreen.kt`, `AssetListViewModel.kt`, `AssetGroupCard.kt` (mới), `presentation/asset/AssetLabels.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/assets/AssetsTabScreen.kt`, `core/navigation/AssetRoutes.kt` (mới), `AhaNavHost.kt`
- `app/src/main/res/values/strings.xml`
- Test: `ObserveAssetsUseCaseTest`, `AssetListScreenTest`, `AssetListViewModelTest`; sửa `AhaNavigationTest` và `AddPlatformFlowTest` (đang chờ chữ "Sắp có" ở mục Tài sản)

**Estimated scope:** M

#### Task 5: Chi tiết tài sản, chỉ đọc (S7)

**Description:** `ObserveAssetDetailUseCase`, `AssetDetailViewModel`, `AssetDetailScreen` với đầu trang, dòng định giá, thống kê, "Lịch sử định giá", "Thông tin", dải "Đã ngừng theo dõi" (hiển thị theo trạng thái; nút trên dải nối ở Task 10). Menu ở task này chỉ có các mục chưa nối, nên chưa hiện. Route `asset/{id}`; chạm dòng ở S4 mở S7 nếu Task 4 xong trước, không thì nối ở task sau.

**Acceptance criteria:**
- [x] Tài sản "Số lượng × giá": "Định giá 85.000 ₫ / cổ phiếu · dd/MM/yyyy · nhập tay", ô Số lượng, Tổng giá vốn, Giá vốn trung bình (làm tròn đến đồng); tài sản "Tổng giá trị" không có ô Số lượng.
- [x] Lịch sử định giá liệt kê mọi mốc, mới nhất trước, cùng ngày thì mốc tạo sau đứng trước.
- [x] Mục "Thông tin" đủ trường; không có ghi chú thì hiện "—". Chạm "Nền tảng" mở S3. Id không tồn tại → quay lại.

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Kết quả (2026-12-06):** Xong. Cổng xanh: 227 test, độ phủ `domain` + `data` 536/538 dòng (99,6%), 188/206 nhánh (91,3%); lint 0 lỗi, 4 cảnh báo (như trước).
- `ObserveAssetDetailUseCase` ghép tài sản, mốc hiện tại, mọi mốc (thứ tự lấy từ repository: ngày mới trước, cùng ngày thì mốc tạo sau trước) và tên nền tảng. Giá vốn trung bình = giá vốn ÷ số lượng của mốc hiện tại, làm tròn HALF_UP đến đồng; không có giá vốn hoặc số lượng thì không có ô này.
- Màn S7 theo spec, không theo các phần của bản mẫu thuộc tính năng sau (Cập nhật giá, Ghi giao dịch, lãi/lỗ, Tỷ trọng, biểu đồ, Phân bổ mục tiêu). Nhãn trong "Thông tin" theo spec ("Nhóm", "Nền tảng"), bản mẫu còn ghi "Loại tài sản", "Tài khoản".
- Số tiền nằm giữa câu (dòng định giá, "{số lượng} × {giá}") dùng chung `MoneyFormatter` với `MoneyText`.
- Route `asset/{assetId}`; chạm dòng ở S4 mở S7, chạm "Nền tảng" mở S3. Id không tồn tại: route gọi `onBack`. Test luồng Hilt xác nhận nút "Thêm tài sản" vẫn vào `asset/new`, không bị khớp nhầm với `asset/{assetId}`.
- Tệp giao diện: `AssetDetailScreen.kt` và `AssetDetailSections.kt` (lịch sử + thông tin) thay cho tên `AssetValuationHistory.kt` dự kiến.
- Chưa kiểm trên điện thoại: chưa tạo được tài sản bằng giao diện trước Task 6. Kiểm ở checkpoint Phase 2.

**Blocked by:** Task 3

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/asset/ObserveAssetDetailUseCase.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/asset/detail/AssetDetailScreen.kt`, `AssetDetailViewModel.kt`, `AssetValuationHistory.kt` (mới)
- `app/src/main/java/com/aha/wealth/core/navigation/AssetRoutes.kt`, `AhaNavHost.kt`, `strings.xml`
- Test: `ObserveAssetDetailUseCaseTest`, `AssetDetailViewModelTest`, `AssetDetailScreenTest`

**Estimated scope:** M

#### Task 6: Thêm tài sản theo "Tổng giá trị" (S5 → S6 → S7)

**Description:** `CategoryPickerScreen` (9 thẻ, lưới 2 cột, chạm là đi tiếp), `AssetFormViewModel` + `AssetFormScreen` ở chế độ thêm cho các trường chung và cách "Tổng giá trị": tên, nền tảng (chỉ nền tảng đang hoạt động, mặc định theo tài sản cùng nhóm tạo gần nhất), ô số tiền có nhãn theo nhóm và dấu chấm nghìn, ngày định giá (DatePicker, không cho ngày tương lai), "Thông tin thêm (tuỳ chọn)". Lưu xong mở S7, S5 và S6 rời back stack. Hỏi "Bỏ thay đổi?" khi quay lại có thay đổi.

**Acceptance criteria:**
- [x] Luồng Hilt: S4 trống → "Thêm tài sản đầu tiên" → Tiền gửi → "Sổ tiết kiệm 12 tháng", Vietcombank, Số dư gốc 200.000.000 → Lưu → S7 hiện "200.000.000 ₫" và một mốc; quay lại về S4 (không qua S5, S6), S4 có thẻ "Tiền gửi · 1".
- [x] Mỗi lỗi của spec hiện dưới đúng trường khi bấm "Lưu" (tên trống / quá dài / trùng, chưa chọn nền tảng, số tiền trống, ngày sau hôm nay, ghi chú quá dài); sau lần bấm đầu, lỗi cập nhật khi sửa.
- [x] Gõ "200000000" hiện "200.000.000"; quay lại khi đã gõ → hỏi "Bỏ thay đổi?".

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`
- [ ] Manual: điện thoại, thêm một tài sản Tiền gửi bằng bàn phím thật (Telex), bấm giờ: dưới 1 phút. → M1 của `docs/specs/mvp-release/spec.md`, chủ sở hữu làm.

**Kết quả (2026-12-06):** Xong phần tự động. Cổng xanh: 251 test, độ phủ `domain` + `data` 536/538 dòng (99,6%), 194/206 nhánh (94,2%); lint 0 lỗi, 4 cảnh báo (như trước).
- Route: `asset/new` (S5) → `asset/new/{categoryId}` (S6) → `asset/{assetId}` (S7). Lưu xong `popUpTo(asset/new, inclusive)` nên quay lại từ S7 về thẳng S4 (test luồng Hilt).
- `AssetFormViewModel` giữ một `AssetDraft` và bản ban đầu; "có thay đổi" = hai bản khác nhau, nên nền tảng chọn sẵn không bị tính là thay đổi. Lỗi chỉ hiện sau lần bấm "Lưu" đầu; sau đó mỗi lần sửa chạy lại `AssetValidation`. Hai lỗi chỉ use case biết (trùng tên, nền tảng không còn hoạt động) được giữ đến khi sửa tên hoặc nền tảng.
- Nền tảng mặc định: nền tảng của tài sản cùng nhóm tạo gần nhất, chỉ khi nền tảng đó còn hoạt động. Danh sách nền tảng là chip, chỉ nền tảng đang hoạt động, cập nhật theo DB (Task 8 dùng).
- Ô số tiền chỉ nhận chữ số; `AmountVisualTransformation` hiện dấu chấm nghìn và giữ đúng vị trí con trỏ (test riêng). Ngày định giá: `DatePickerDialog` không cho chọn ngày sau hôm nay.
- `AhaTopAppBar` thêm tham số icon điều hướng để S5 có nút "Đóng" (X).
- Khác bản mẫu, theo spec: nhãn "Nền tảng" (bản mẫu "Tài khoản / nơi lưu giữ"), không có chọn tiền tệ (chỉ VND), "nhập tay" (bản mẫu "nhập thủ công"), tiêu đề S6 "Thêm tài sản" (bản mẫu có 4 bước, F-002 chỉ 2).
- Nhóm mặc định "Số lượng × giá" (Vàng, Cổ phiếu, ETF, Trái phiếu) chưa có ô giá trị ở commit này; Task 7 thêm.
- Điện thoại (Android 15, chế độ tối): S5 lưới 2 cột, S6 Tiền gửi, lịch không cho chọn ngày tương lai, quay lại khi chưa sửa không hỏi. Không lưu gì lên máy. Phần bấm giờ với bàn phím Telex thật cần người dùng làm: dời sang checkpoint Phase 2.

**Blocked by:** Task 4, Task 5

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/asset/category/CategoryPickerScreen.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/asset/form/AssetFormScreen.kt`, `AssetFormFields.kt`, `AssetFormViewModel.kt`, `AmountVisualTransformation.kt` (mới)
- `app/src/main/java/com/aha/wealth/core/navigation/AssetRoutes.kt`, `AhaNavHost.kt`, `strings.xml`
- Test: `AssetFormViewModelTest`, `AssetFormScreenTest`, `CategoryPickerScreenTest`, `AddAssetFlowTest`

**Estimated scope:** L (form lớn nhất của app; giữ mỗi file < 200 dòng bằng cách tách `AssetFormFields`)

#### Task 7: Cách định giá "Số lượng × giá"

**Description:** Thêm vào form: chọn cách định giá (chỉ khi thêm, chỉ nhóm đổi được), Số lượng (thập phân ","), Đơn vị (danh sách theo nhóm; một đơn vị thì chỉ hiện chữ), "Giá 1 {đơn vị}" (quỹ mở "NAV / CCQ"), ô "Giá trị hiện tại" tính sẵn. S4 và S7 đã hiển thị loại này từ Task 4–5.

**Acceptance criteria:**
- [x] Thêm "FPT" nhóm Cổ phiếu, 1.000 × 85.000 → ô Giá trị hiện tại hiện "1.000 cổ phiếu × 85.000 ₫" và "85.000.000 ₫" trước khi lưu; S7 hiện dòng định giá đúng.
- [x] Quỹ mở mặc định "Tổng giá trị", đổi được sang "Số lượng × giá" với đơn vị CCQ; Tiền gửi không có lựa chọn đổi. Vàng có 3 đơn vị, mặc định "chỉ".
- [x] Số lượng 7 chữ số thập phân → "Số lượng tối đa 6 chữ số thập phân"; giá trống → "Nhập giá để tính giá trị hiện tại."

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Kết quả (2026-12-06):** Xong. Cổng xanh: 265 test, độ phủ `domain` + `data` 536/538 dòng (99,6%), 194/206 nhánh (94,2%); lint 0 lỗi, 4 cảnh báo (như trước). Lần chạy đầu gặp lại lỗi nội bộ của lint (FIR) trên `NoPermissionsManifestTest.kt` như Task 1; chạy lại thì qua.
- Chọn cách định giá bằng nút chia đoạn, chỉ hiện với nhóm đổi được (`AssetCategory.allows` cho cả hai cách: Vàng, Cổ phiếu, ETF, Quỹ mở, Trái phiếu, Tài sản khác). ViewModel bỏ qua yêu cầu đổi cách và đổi đơn vị không hợp lệ.
- Số lượng: chỉ nhận chữ số và một dấu phẩy; dấu chấm từ phím thập phân của bàn phím số được đổi thành dấu phẩy. Phần nguyên hiện dấu chấm nghìn như ô số tiền (`AmountVisualTransformation` giờ để nguyên phần sau dấu phẩy).
- Nhóm một đơn vị: đơn vị là hậu tố của ô Số lượng; Material 3 chỉ hiện hậu tố khi ô đang được chọn hoặc đã có chữ, nên lúc trống người dùng thấy đơn vị qua nhãn "Giá 1 {đơn vị}" / "NAV / CCQ". Nhóm nhiều đơn vị (Vàng): chip chọn đơn vị.
- Ô "Giá trị hiện tại" tính ngay khi gõ (`AssetFormUiState.currentValue`, làm tròn như `ValuationMath`), báo cho trình đọc màn hình bằng live region.
- Tách file để mỗi file dưới 200 dòng: `AssetFormUiState.kt` (draft, state, actions), `AssetFormSections.kt` (dòng nhóm, "Thông tin thêm", hộp thoại bỏ thay đổi), `AssetQuantityFields.kt`.

**Blocked by:** Task 6

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/asset/form/AssetFormFields.kt`, `AssetQuantityFields.kt` (mới), `AssetFormViewModel.kt`, `strings.xml`
- Test: `AssetFormViewModelTest`, `AssetFormScreenTest`

**Estimated scope:** M

#### Task 8: "+ Nền tảng mới" trong form tài sản

**Description:** Route `platform/new?pick=true` dùng lại `PlatformFormRoute`; ở chế độ chọn, lưu xong ghi id vào `savedStateHandle` của màn trước và quay lại. `AssetFormViewModel` nhận id đó, chọn sẵn nền tảng; dữ liệu đã gõ giữ nguyên (state sống trong ViewModel của S6). Luồng "Thêm nền tảng" thường vẫn mở S3.

**Acceptance criteria:**
- [x] Luồng Hilt: đang thêm tài sản, đã gõ tên và số → "+ Nền tảng mới" → tạo "TCBS" → quay về S6, "TCBS" được chọn, tên và số còn nguyên.
- [x] Huỷ ở form nền tảng → quay về S6, lựa chọn nền tảng không đổi.
- [x] `AddPlatformFlowTest` (thêm nền tảng từ S1 → S3) vẫn xanh.

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Kết quả (2026-12-06):** Xong. Cổng xanh: 268 test, độ phủ `domain` + `data` 536/538 dòng (99,6%), 194/206 nhánh (94,2%); lint 0 lỗi, 4 cảnh báo (như trước).
- Route form nền tảng đổi thành `platform/new?pick={pick}` (mặc định `false`), nên `navigate("platform/new")` cũ vẫn khớp. Ở chế độ chọn, lưu (hoặc khôi phục nền tảng đã lưu trữ trùng tên) ghi id vào `savedStateHandle` của màn trước dưới khoá `PlatformRoutes.PICKED_ID` rồi quay lại; chế độ thường vẫn mở S3. `PlatformFormRoute` không phải sửa: `AhaNavHost` chọn hành động sau khi lưu theo tham số `pick`.
- S6 đọc id đó từ `savedStateHandle` của chính nó, gọi `AssetFormViewModel.onPlatformCreated` rồi xoá khoá, để xoay màn hình không chọn lại. Dữ liệu đã gõ còn nguyên vì ViewModel của S6 vẫn sống trong back stack.
- "+ Nền tảng mới" là một chip có icon "+" đứng sau các chip nền tảng.
- Test: `PickPlatformFlowTest` (tạo "TCBS" → được chọn, tên và số còn; quay lại từ form nền tảng → lựa chọn cũ giữ nguyên); `AddPlatformFlowTest` vẫn xanh.

**Blocked by:** Task 6

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/core/navigation/PlatformRoutes.kt`, `AhaNavHost.kt`
- `app/src/main/java/com/aha/wealth/presentation/platform/form/PlatformFormScreen.kt` (tham số chế độ chọn)
- `app/src/main/java/com/aha/wealth/presentation/asset/form/AssetFormViewModel.kt`, `AssetFormScreen.kt`
- Test: `PickPlatformFlowTest` (mới)

**Estimated scope:** M

### Checkpoint: Xem và thêm (sau Task 4–8)
- [x] Cổng xanh, độ phủ đạt.
- [x] Manual trên điện thoại (sáng và tối): thêm một tài sản mỗi cách định giá, một lần qua "+ Nền tảng mới"; S4 và S7 đúng số. Dọn dữ liệu test sau khi kiểm.
- [x] Người dùng xem trước khi sang Phase 3 (chạy lại `/nxv:build auto` ngày 2026-12-06).

**Kết quả (2026-12-06):** Điện thoại Android 15, bản build sau Task 8.
- Sao lưu DB trước khi kiểm (app đã dừng, `run-as` + `tar`): version 2, 1 nền tảng thật (mã băm giống bản sao lưu version 1), 0 tài sản.
- Thêm "So tiet kiem" (Tiền gửi, 200.000.000) → S7 đúng giá trị, dòng "Định giá 06/12/2026 · nhập tay", một mốc; quay lại về thẳng S4: "Tiền gửi · 1", 100,0%.
- Thêm "FPT" (Cổ phiếu) qua "+ Nền tảng mới" tạo "TCBS": quay về S6 với TCBS được chọn, tên và số lượng còn nguyên; ô Giá trị hiện tại "1.000 cổ phiếu × 85.000 ₫" / "85.000.000 ₫"; S7 "Định giá 85.000 ₫ / cổ phiếu · 06/12/2026 · nhập tay", ô Số lượng "1.000 cổ phiếu". S4: 2 tài sản, 285.000.000 ₫, 70,2% / 29,8%.
- Xem cả chế độ sáng và tối: S4, S7, form Cổ phiếu, form Vàng (3 chip đơn vị, không chọn sẵn nền tảng vì chưa có tài sản Vàng nào).
- Dọn dữ liệu: dừng app, khôi phục bản sao lưu; ba file DB giống hệt bản sao lưu (so mã băm), app mở lại thấy "Chưa có tài sản nào" và đúng 1 nền tảng cũ. Trả lại chế độ tối, tắt giữ màn hình sáng.
- Còn lại cho người dùng: bấm giờ thêm một tài sản Tiền gửi bằng bàn phím Telex thật (mục tiêu dưới 1 phút, Task 6). `adb input` không gõ được tiếng Việt nên phần này chưa làm.


### Phase 3: Vòng đời và nối với nền tảng

#### Task 9: Sửa tài sản

**Description:** `UpdateAssetUseCase` (A4) và form ở chế độ sửa (route `asset/{id}/edit`): sửa tên, nhóm (chỉ nhóm A4 cho phép), nền tảng, giá vốn, ghi chú; đơn vị chỉ khi tài sản có đúng một mốc. Không hiện số lượng, giá, số tiền, ngày. Menu S7 có "Sửa".

**Acceptance criteria:**
- [x] Sửa tên, nền tảng, giá vốn, ghi chú → quay lại S7 hiện giá trị mới; số tiền và mốc không đổi.
- [x] Danh sách nhóm khi sửa chỉ gồm nhóm hợp lệ (ví dụ Cổ phiếu → ETF, Trái phiếu, Vàng... với đơn vị phải chọn lại; không có Tiền gửi). Sửa trùng chính mình (đổi hoa thường) lưu được; trùng tài sản khác cùng nền tảng bị chặn.
- [x] Tài sản có 2 mốc (dựng trong test) không đổi được đơn vị.

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Blocked by:** Task 7 (và Task 5 qua Task 6)

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/asset/UpdateAssetUseCase.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/asset/form/AssetFormViewModel.kt`, `AssetFormScreen.kt`, `presentation/asset/detail/AssetDetailMenu.kt` (mới)
- `app/src/main/java/com/aha/wealth/core/navigation/AssetRoutes.kt`, `AhaNavHost.kt`
- Test: `UpdateAssetUseCaseTest`, `AssetFormViewModelTest`, `EditAssetFlowTest` (mới)

**Estimated scope:** M

**Kết quả (2026-12-06):**
- Domain: `AssetEdit` + `AssetEditRules` (nhóm được chuyển, đổi đơn vị được không, kiểm không cần tra DB) và `UpdateAssetUseCase` (nền tảng mới phải đang hoạt động, giữ được nền tảng đã lưu trữ mà tài sản đang ở; A2 trừ chính nó; tài sản không còn → `AssetResult.Missing`). Thêm `AssetError.UnitLocked`, `AssetRepository.get` / `update`, `AssetDao.updateAsset`.
- Khác plan: form sửa có ViewModel riêng (`AssetEditViewModel`, route `asset/{id}/edit`), phần dùng chung với form thêm tách thành `AssetDraftViewModel`; `AssetFormScreen` dùng cho cả hai. Lý do: hai chế độ khác đầu vào, use case và cách kiểm; gộp vào một ViewModel thì nhánh nào cũng phải hỏi chế độ.
- Danh sách nhóm khi sửa (A4): cùng cách định giá; khi đơn vị bị khoá (từ hai mốc) chỉ còn nhóm có đúng đơn vị đang dùng (Cổ phiếu có 2 mốc → chỉ Cổ phiếu, nên không hiện danh sách). Đổi sang nhóm không có đơn vị đang dùng thì đơn vị chuyển sang đơn vị đầu tiên của nhóm mới, người dùng chọn lại trong các chip (Vàng → chỉ / lượng / gram).
- Màn sửa: tiêu đề "Sửa tài sản", dòng "Loại: …" mở danh sách nhóm, "Cách định giá" dạng chữ, "Đơn vị" khi đổi được, "Thông tin thêm" mở sẵn; không có số lượng, giá, số tiền, ngày. Menu S7 "Thêm lựa chọn" → "Sửa".
- Test: `UpdateAssetUseCaseTest` (12), `AssetEditViewModelTest` (8), `AssetEditScreenTest` (5), `EditAssetFlowTest` (2), thêm 1 test `RoomAssetRepositoryTest`, 1 test `AssetDetailScreenTest`. 268 → 297 test, độ phủ 99,7% dòng / 94,3% nhánh. Lint lại crash một lần ở `NoPermissionsManifestTest.kt` (lỗi FIR như Task 1), chạy lại thì qua.
- Cần xem trên máy: màn sửa chưa kiểm bằng mắt; sẽ kiểm ở checkpoint cuối cùng vòng đời.


#### Task 10: Ngừng theo dõi, mở lại, xoá

**Description:** `StopTrackingAssetUseCase` (A5), `ReopenAssetUseCase` (A6), `DeleteAssetUseCase` (A7), menu S7 theo trạng thái, hộp thoại xác nhận (kèm dòng "Bạn vẫn đang có {số lượng} {đơn vị}."), hộp thoại báo chặn "Đã hiểu", nút "Mở lại" trên dải. Xoá xong quay về màn trước.

**Acceptance criteria:**
- [x] Ngừng theo dõi → dải "Đã ngừng theo dõi" ở S7; tài sản xuống "Đã ngừng theo dõi (1)" ở S4, tổng giảm đúng. Mở lại → về thẻ nhóm, tổng tăng lại.
- [x] Mở lại khi nền tảng đang lưu trữ → "Nền tảng «X» đang được lưu trữ. Hãy khôi phục nền tảng trước."; khi trùng tên tài sản đang theo dõi → thông báo trùng (test domain + một test màn).
- [x] Tài sản một mốc có "Xoá"; xác nhận → biến mất khỏi S4. Tài sản hai mốc không có "Xoá".

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Blocked by:** Task 4, Task 5

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/asset/StopTrackingAssetUseCase.kt`, `ReopenAssetUseCase.kt`, `DeleteAssetUseCase.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/asset/detail/AssetDetailViewModel.kt`, `AssetDetailDialogs.kt` (mới), `AssetDetailMenu.kt`
- Test: ba use case test, `AssetDetailViewModelTest`, `AssetLifecycleFlowTest` (mới)

**Estimated scope:** M (nếu Task 9 chưa tạo `AssetDetailMenu.kt` thì task này tạo)

**Kết quả (2026-12-06):**
- Domain: `StopTrackingAssetUseCase`, `ReopenAssetUseCase`, `DeleteAssetUseCase` gom trong `AssetLifecycleUseCases.kt`, cùng trả `AssetActionResult` (Done / NotFound / PlatformArchived / NameTaken / HasHistory), giống `PlatformActionResult` của F-001. `AssetDetail.canDelete` = đúng một mốc. Thêm `AssetRepository.delete` (Room: `deleteAsset`, mốc đi theo nhờ `ON DELETE CASCADE`).
- S7: menu Sửa · Ngừng theo dõi / Mở lại theo dõi · Xoá (chỉ khi một mốc); dải "Đã ngừng theo dõi." có nút "Mở lại"; hộp thoại xác nhận ngừng (tài sản số lượng × giá thêm dòng "Bạn vẫn đang có 1.000 cổ phiếu."), xác nhận xoá, và hộp thoại "Đã hiểu" khi A6 chặn. Câu chữ theo spec.
- Xoá xong không cần lệnh quay lại riêng: luồng chi tiết phát `Missing` và màn tự quay về như với id không tồn tại. Thêm một lệnh quay lại nữa sẽ bật hai màn.
- Test: `AssetLifecycleUseCaseTest` (9, gộp ba use case trong một file thay vì ba file), `AssetDetailViewModelTest` (+6), `AssetDetailScreenTest` (+8), `RoomAssetRepositoryTest` (+1), `AssetLifecycleFlowTest` (2: ngừng → S4 "Đã ngừng theo dõi (1)" và tổng giảm từ 285.000.000 còn 85.000.000, mở lại → tổng về lại; xoá → về S4, tài sản biến mất). 297 → 323 test, 99,7% dòng / 93,8% nhánh.
- Ghi chú: test màn được viết trước code, nhưng chỉ chạy được lần đầu sau khi có code vì màn cũ chưa có `AssetDetailActions` (lỗi biên dịch thay vì đỏ ở assertion). Lint crash ở `NoPermissionsManifestTest.kt` lặp lại lần nữa, chạy lại thì qua.


#### Task 11: Nối số liệu thật vào màn nền tảng

**Description:** `RoomPlatformUsageReader` (A10) thay `NoAssetsPlatformUsageReader` trong `PlatformDataModule`; xoá bản cũ và test của nó, sửa `PlatformListViewModelTest`. Dòng nền tảng ở S1 thêm "{N} tài sản · {các nhóm}" và %; S3 liệt kê tài sản (dòng như S4, chạm mở S7) và nhóm "Đã ngừng theo dõi (n)".

**Acceptance criteria:**
- [x] S1 hiện "Vietcombank · 200.000.000 ₫ · 1 tài sản · Tiền gửi" và % trên tổng tài sản; tối đa 2 tên nhóm, còn nữa thì "…".
- [x] S3 của Vietcombank liệt kê "Sổ tiết kiệm 12 tháng", chạm mở S7. Lưu trữ khi còn tài sản đang theo dõi → "Còn 1 tài sản đang theo dõi..."; nền tảng từng có tài sản (kể cả đã ngừng) không còn "Xoá".
- [x] Tài sản đã ngừng không tính vào tổng và số tài sản của nền tảng.

**Verification:**
- [x] `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`
- [x] Manual: điện thoại, R4 chặn lưu trữ với dữ liệu thật (mục F-001 còn chưa kiểm được trên máy).

**Blocked by:** Task 5 (cần S7 để chạm vào); dùng Task 3

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/data/asset/RoomPlatformUsageReader.kt` (mới), `data/platform/PlatformDataModule.kt`; xoá `NoAssetsPlatformUsageReader.kt` và test của nó
- `app/src/main/java/com/aha/wealth/domain/platform/PlatformUsageReader.kt` (thêm tên nhóm vào `PlatformHoldings`)
- `app/src/main/java/com/aha/wealth/presentation/platform/list/PlatformRow.kt`, `presentation/platform/detail/PlatformDetailScreen.kt`
- Test: `RoomPlatformUsageReaderTest` (mới), `PlatformListScreenTest`, `PlatformDetailScreenTest`, `PlatformListViewModelTest`

**Estimated scope:** M (đổi `PlatformHoldings` chạm 7 file đang dùng `PlatformUsageReader`; đếm lại bằng `grep -rln PlatformHoldings app/src` lúc bắt đầu)

**Kết quả (2026-12-06):**
- `RoomPlatformUsageReader` (data/asset) thay `NoAssetsPlatformUsageReader` trong `PlatformDataModule`; bản cũ và test của nó đã xoá. Tổng và số tài sản chỉ tính tài sản đang theo dõi, cộng bằng `BigDecimal` trong Kotlin (không dùng `SUM` của SQLite trên cột chuỗi). `activeAssetCount` / `hasAnyAsset` là hai truy vấn mới trong `AssetDao`.
- `PlatformHoldings` thêm `categoryIds` (nhóm theo giá trị giảm dần, bằng nhau theo thứ tự nhóm), có giá trị mặc định nên 21 chỗ đang tạo nó không phải sửa. `PlatformListItem` thêm `sharePercent` (A9, dùng chung `SharePercent` với S4).
- S1: dòng phụ "{N} tài sản · {nhóm}" (tối đa 2 tên, ngăn cách ", ", còn nữa thì "…", theo bản mẫu `AssetList.dc.html`), dưới tổng là "{x,x}%". Nền tảng không có tài sản giữ "0 tài sản"; khi chưa theo dõi gì thì không hiện %.
- S3: `ObserveAssetsUseCase(platformId)` lọc theo nền tảng; `AssetOverview.tracked` là danh sách phẳng theo giá trị giảm dần. S3 dùng lại `AssetRow` và `StoppedHeader` của S4; nhóm "Đã ngừng theo dõi (n)" mặc định thu gọn.
- Test: `RoomPlatformUsageReaderTest` (4), `ObservePlatformsUseCaseTest` (+2, sửa 1 test so cả đối tượng), `ObserveAssetsUseCaseTest` (+1), `PlatformListScreenTest` (+3), `PlatformDetailScreenTest` (+3), `PlatformDetailViewModelTest` (+1, test cũ chỉ còn so phần `detail` vì `Loaded` có thêm tài sản và một lần đổi tên có thể phát hai lần), `PlatformAssetsFlowTest` (2: S1 → S3 → S7; R4 chặn lưu trữ, R6 ẩn "Xoá"). 323 → 337 test, 99,8% dòng / 92,3% nhánh.
- Như Task 10, test màn S3 chỉ chạy được sau khi có code (đổi chữ ký `PlatformDetailActions`).
- Manual R4 trên máy: làm cùng checkpoint Hoàn tất (ghi ở đó).

### Checkpoint: Hoàn tất F-002
- [x] Cổng xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.
- [x] Mọi tiêu chí trong mục Success Criteria của spec đã đánh dấu (bảng đối chiếu dưới).
- [x] Manual trên điện thoại (sáng và tối): toàn bộ vòng đời một tài sản; dữ liệu test được dọn; chế độ tối được bật lại.
- [x] Người dùng duyệt trước khi bắt đầu chức năng tiếp theo (PR #3 merge ngày 2026-12-06).

**Kết quả (2026-12-06):** Điện thoại Android 15, bản build sau Task 11 (cài đè, không gỡ app).
- Cổng: 337 test, 0 lỗi; độ phủ 99,8% dòng / 92,3% nhánh; lint 0 lỗi, 4 cảnh báo cũ. Không có lệnh log trong `app/src/main`, manifest không có `INTERNET`, `2.json` đã commit. Đã đánh dấu toàn bộ mục Success Criteria trong spec.
- Sao lưu DB trước khi kiểm: version 2, 1 nền tảng thật đang hoạt động, 0 tài sản.
- Vòng đời (chế độ tối): thêm "Vang nhan" (Vàng, 2 chỉ × 8.500.000) → S7 17.000.000 ₫. Menu S7: Sửa · Ngừng theo dõi · Xoá. Sửa: danh sách nhóm chỉ có Vàng, Cổ phiếu, ETF, Quỹ mở, Trái phiếu, Tài sản khác (không có Tiền gửi); đổi sang Cổ phiếu thì đơn vị thành "cổ phiếu", đổi lại Vàng thì về chip chỉ / lượng / gram; sửa tên "Vang nhan SJC", giá vốn 16.000.000, ghi chú → S7 hiện giá trị mới, giá vốn trung bình 8.000.000 ₫, giá trị và mốc giữ nguyên.
- S1: "1 tài sản · Vàng", 17.000.000 ₫, 100,0%. S3 liệt kê tài sản; "Lưu trữ" bị chặn với "Còn 1 tài sản đang theo dõi. Hãy ngừng theo dõi chúng trước." (R4); menu không có "Xoá" (R6).
- Ngừng theo dõi từ S7: hộp thoại có "Bạn vẫn đang có 2 chỉ."; S7 có dải và nút "Mở lại"; S3 tổng 0 ₫, nhóm "Đã ngừng theo dõi (1)"; S1 "0 tài sản", không hiện %; S4 tổng 0 ₫. Mở lại từ nhóm đã ngừng ở S4 → S4 về "Vàng · 1", 17.000.000 ₫, 100,0%.
- Chế độ sáng: chụp S4, menu S7, form sửa, hộp thoại ngừng theo dõi, S1, S3.
- Xoá (một mốc): hộp thoại "Xoá vĩnh viễn «Vang nhan SJC»?" → về đúng một màn (S3), "Chưa có tài sản"; menu nền tảng có lại "Xoá" vì không còn tài sản nào.
- Dọn dữ liệu: dừng app, khôi phục bản sao lưu; ba file DB giống hệt bản sao lưu (so mã băm); app mở lại thấy "Chưa có tài sản nào". Bật lại chế độ tối, tắt giữ màn hình sáng.
- Để người dùng xem: ở S3 các dòng tài sản nằm thẳng trên nền, không có thẻ bao như S4 và S1. Spec chỉ ghi "dòng như S4" nên em giữ nguyên.


## Đối chiếu tiêu chí của spec → task

| Tiêu chí của spec | Task |
|---|---|
| DB v2 có 9 nhóm, `2.json` commit | T1 |
| Migration 1 → 2 giữ nền tảng | T1 |
| Thêm Tiền gửi từ S4 trống → S7 có giá trị và một mốc | T6 |
| "FPT" 1.000 × 85.000, dòng định giá ở S7 | T7 (S7 hiển thị: T5) |
| 1,5 × 3 = 5; 7 chữ số thập phân bị chặn | T2 (domain), T7 (form) |
| Quỹ mở đổi được cách, Tiền gửi không | T2, T7 |
| Trùng tên cùng / khác nền tảng | T2, T6 |
| Ngày mai bị chặn, hôm qua lưu được | T2, T6 |
| "+ Nền tảng mới" quay về với nền tảng đã chọn | T8 |
| Quay lại từ S7 về S4 | T6 |
| S4 gom theo nhóm, tổng, % | T4 |
| S1 dòng nền tảng có số tài sản, nhóm, % | T11 |
| S3 liệt kê tài sản | T11 |
| R4 chặn lưu trữ, R6 ẩn Xoá với dữ liệu thật | T11 |
| Sửa không đổi số tiền | T9 |
| Ngừng theo dõi / mở lại, tổng đổi đúng, chặn khi nền tảng lưu trữ | T10 |
| Xoá khi một mốc, không khi hai mốc | T10 |
| "Bỏ thay đổi?" ở S6 | T6 |
| Cổng xanh, độ phủ | Mọi task, checkpoint |
| Không log dữ liệu, không `INTERNET` | Mọi task (`NoPermissionsManifestTest` đã có) |
| Kiểm trên máy sáng / tối | Checkpoint Phase 2 và Hoàn tất |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| `MigrationTestHelper` của `room3-testing` không chạy trên Robolectric / JVM như mong đợi (API Room 3 cho KMP khác Room 2) | Med | Task 1 làm đầu tiên. Nếu không chạy: dựng DB version 1 bằng chính câu SQL trong `1.json` qua `BundledSQLiteDriver`, rồi mở bằng `Room.databaseBuilder(...).addMigrations(Migration1To2)`; Room tự đối chiếu schema khi mở nên vẫn bắt được lệch. Khi đó bỏ `room3-testing` |
| Migration làm mất nền tảng thật trên điện thoại | High | Test migration với dữ liệu; kiểm tay bằng cài đè (không gỡ app) ở Task 1 trước mọi task khác |
| Form S6 vượt 200 dòng / file và khó test | Med | Tách `AssetFormFields`, `AssetQuantityFields`, `AmountVisualTransformation`; logic kiểm ở domain, ViewModel chỉ ghép |
| % làm tròn một chữ số khiến tổng các thẻ ≠ 100% | Low | Chấp nhận (giống bản mẫu); mỗi % tính độc lập, half-up |
| Kết quả "+ Nền tảng mới" bị mất khi xoay màn hoặc process bị giết | Low | Kết quả đi qua `SavedStateHandle` (sống qua process death); test luồng ở Task 8 |
| Đổi `PlatformHoldings` ở Task 11 làm vỡ test F-001 | Low | Đếm chỗ dùng trước khi sửa; test R4/R6 domain đã có từ F-001 |

## Open Questions

Không còn. Bốn điểm spec tự điền (đổi cách định giá chỉ với nhóm có đơn vị; đổi đơn vị chỉ khi có một mốc; A6 chặn mở lại; thêm `room3-testing`) được duyệt cùng plan ngày 2026-12-06.
