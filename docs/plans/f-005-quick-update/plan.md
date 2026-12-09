# Implementation Plan: F-005 — Cập nhật nhanh

**Trạng thái:** Đã duyệt 2026-12-06 (người dùng chạy `/nxv:build auto`, duyệt plan). Làm trong worktree riêng `../aha-f005` (nhánh `feat/f-005-quick-update`, tạo từ `upstream/main` sau khi F-006 merge), vì thư mục repo chính đang được các phiên khác dùng.

Spec: [`docs/specs/f-005-quick-update/spec.md`](../../specs/f-005-quick-update/spec.md) (rev 2, đã duyệt) · Brief: [`docs/requirements/aha-wealth/brief.md`](../../requirements/aha-wealth/brief.md) · Plan trước: [`f-006`](../f-006-valuations/plan.md)

Trong plan này, "S8" và "S9" là tên màn của **spec F-005** (Cập nhật nhanh, Kết quả), không phải sheet S8 / S9 của F-006.

## Overview

Thêm màn Cập nhật nhanh: mọi tài sản đang theo dõi, nhóm theo nền tảng, mỗi dòng gõ số mới hoặc chạm "Không đổi", lưu một lần. Lượt lưu ghi một `QuickUpdate` và một mốc cho mỗi dòng đã sửa hoặc không đổi, trong một transaction, thay mốc cùng ngày theo V2 của F-006. Database lên version 3. Làm phần dữ liệu và domain trước (Phase 1). Phase 2 gồm các lát giao diện, mỗi lát là một đường đi người dùng thấy được.

## Hiện trạng repo (đã kiểm 2026-12-06, sau F-006)

- `AhaDatabase` version 2, migration duy nhất `Migration1To2` (đăng ký trong `AhaDatabaseSetup.withAhaSetup()`), test `Migration1To2Test` dùng `MigrationTestHelper` của `room3-testing` (đã có trong `build.gradle.kts`). Schema có `1.json`, `2.json`.
- `ValuationEntity` có 9 cột. Truy vấn `WITH_CURRENT_VALUATION` trong `AssetDao` liệt kê từng cột của mốc với tiền tố `current_` (dùng ở 2 truy vấn), nên **thêm cột vào `valuation` phải thêm vào câu này**. Có 2 chỗ dựng `ValuationEntity(`: `AssetEntityMapping.kt` và `AssetDaoTest.kt` (lệnh: `grep -rn 'ValuationEntity(' app/src`).
- `Valuation` (domain) dựng theo vị trí ở nhiều test; thêm `quickUpdateId: String? = null` ở **cuối** để không phải sửa chỗ nào.
- F-006 đã có: `ValuationRules.validate` (V1), `ValuationRules.value`, `ValuationRules.bigJump` (V5, số nguyên có dấu, so `> 20%` trên tỉ lệ làm tròn 4 chữ số), `AssetDao.replaceValuation` (V2), `UpdateValuationUseCase` (V3).
- `ObservePlatformsUseCase` xếp nền tảng như S1: tổng giá trị giảm dần, bằng nhau theo `Collator` vi-VN. `ObserveAssetsUseCase` xếp tài sản theo giá trị giảm dần rồi tên.
- `AssetsTabScreen` chưa có thanh trên, chỉ có hàng chọn Tài sản | Nền tảng và nút nổi. `AhaNavHost` chưa có route `quick-update`.
- `AssetTextField` (9 chỗ gọi) chưa nhận `imeAction` / `keyboardActions`. `DateField`, `ValuationDatePicker`, `AmountVisualTransformation`, `amountLabelRes` dùng lại được.
- Bản mẫu không có artboard Cập nhật nhanh (spec, mục Màn hình). Bố cục dựng từ theme và các mẫu của S4 / S7.
- `InMemoryDatabaseModule` (test Hilt) thay `DatabaseModule` và tự cung cấp DAO. DAO mới đặt trong module riêng của `data/quickupdate` thì test Hilt không phải sửa.

## Architecture Decisions

| Quyết định | Lý do |
|---|---|
| Thay đổi schema làm trong một task (T1): `QuickUpdateEntity`, cột `quick_update_id` (FK `ON DELETE SET NULL`, có index), `Valuation.quickUpdateId`, sửa `WITH_CURRENT_VALUATION`, `Migration2To3`, `3.json`, test migration | Room kiểm schema khi mở DB: entity, migration và file schema phải đổi cùng lúc thì build và test mới xanh |
| `QuickUpdateDao.save(quickUpdate, valuations, replacedIds)` là một hàm `@Transaction`: chèn lượt, xoá các mốc cùng ngày bị thay, chèn các mốc mới | U10 và V2: một lượt ghi hết hoặc không ghi gì. Use case quyết định mốc nào bị thay (như `AddValuationUseCase` của F-006), DAO chỉ làm cho nguyên tử |
| Trạng thái dòng là `sealed interface RowEntry` (Untouched / Unchanged / Edited) trong `QuickUpdateDraft`, một lớp thuần ở `domain/quickupdate`, có các hàm chuyển trạng thái U3, U7, U8 và đổi ngày | Spec, mục Code Style. Test được không cần Android |
| Kiểm từng dòng bằng `ValuationRules.validate` của F-006 trên một `ValuationInput` đã điền phần trống từ mốc hiện tại (U6) | Spec, Boundaries: dùng lại quy tắc của F-006, không viết bản thứ hai |
| Thêm vào `ValuationRules`: `isBigJump(new, compared)` (một chỗ cho ngưỡng 20%, `bigJump` của F-006 gọi lại nó) và `changePercent(new, compared)` (một chữ số thập phân, half-up, null khi giá trị so sánh là 0) | U11 dùng cùng hàm với V5, chỉ khác cách hiện % |
| Câu lỗi của màn này đặt riêng trong `presentation/quickupdate`, đổi `AssetError` ra câu của spec (giá: "Giá phải lớn hơn 0.") | Ô giá để trống nghĩa là "lấy giá cũ", nên câu "Nhập giá để tính giá trị hiện tại." của S6 không đúng ở đây |
| Bản nháp lưu trong `SavedStateHandle` qua một bộ mã hoá thuần (`QuickUpdateDraftCodec`): ngày là `Long` epoch day, các dòng là `ArrayList<String>` | `SavedStateHandle` nhận sẵn hai kiểu này, không cần thêm `kotlinx.serialization`. Bộ mã hoá có unit test riêng |
| S9 là trạng thái `Saved(summary)` của `QuickUpdateViewModel`, không phải route riêng | Spec, Open Questions 3 |
| Phím "Tiếp": `AssetTextField` nhận thêm `imeAction` và `onImeAction` (mặc định giữ hành vi cũ). Màn tính danh sách ô theo thứ tự hiển thị; ô cuối dùng `ImeAction.Done` | Dòng khoá và dòng không đổi không có ô nên tự được bỏ qua |

## Dependency Graph

```
T1 Schema v3 + migration ── T2 Lưu một lượt (DAO + repository)
                                       │
T3 Luật dòng + bản nháp (domain) ──────┤
                                       └── T4 Đọc dòng + lưu lượt (use case)
                                                │
T5 Lối vào + S8 hiển thị ───────────────────────┤
                                                ├── T6 Nhập số, "Không đổi", bộ đếm, phím Tiếp
                                                │        └── T7 Ngày cập nhật, lưu, lỗi, S9
                                                │                 └── T8 Giữ bản nháp, "Bỏ thay đổi?", luồng Hilt
```

## Task List

### Phase 1: Dữ liệu và domain

#### Task 1: Database version 3

**Description:** Thêm `QuickUpdateEntity` (bảng `quick_update`: `id`, `valuation_date`, `saved_at`, `edited_count`, `unchanged_count`). Thêm vào `ValuationEntity` cột `quick_update_id` (FK → `quick_update.id`, `ON DELETE SET NULL`, index) và vào `Valuation` trường `quickUpdateId: String? = null` (đặt cuối). Sửa `WITH_CURRENT_VALUATION` và các hàm mapping. `AhaDatabase` lên version 3. Thêm `Migration2To3` vào `withAhaSetup()`. Commit `3.json`. `UpdateValuationUseCase` đặt `quickUpdateId = null` khi sửa mốc (spec, mục Dữ liệu).

**Acceptance criteria:**
- [x] Test migration: DB version 2 có nền tảng, tài sản, 2 mốc → migrate lên 3 → mọi dòng còn nguyên, mốc có `quick_update_id = null`, `runMigrationsAndValidate` khớp `3.json`.
- [x] (Chuyển sang Task 2) Mốc có `quickUpdateId` đọc ra đúng qua `observeById` / `observeValuations`. Xoá một `quick_update` thì mốc còn, `quick_update_id` thành null.
- [x] Sửa một mốc của lượt cập nhật nhanh (F-006) → `quickUpdateId = null`.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests '*Migration2To3Test' --tests '*AssetDaoTest' --tests '*RoomAssetRepositoryTest' --tests '*EditValuationUseCaseTest'`
- [x] Cổng: `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug`

**Kết quả (2026-12-06):** Xong. Cổng xanh: 405 test (thêm 2); độ phủ `domain` + `data` 747/755 dòng (98,9%), 358/388 nhánh (92,3%); lint 0 lỗi, 4 cảnh báo (như trước).
- `Migration2To3` tạo bảng `quick_update`, thêm cột bằng `ALTER TABLE … ADD COLUMN quick_update_id TEXT REFERENCES quick_update(id) ON DELETE SET NULL` (cột mặc định NULL nên SQLite cho thêm khoá ngoại, không phải dựng lại bảng `valuation`), rồi tạo index. `runMigrationsAndValidate` khớp `3.json`.
- `ValuationEntity.quickUpdateId` và `Valuation.quickUpdateId` đặt cuối, mặc định `null`, nên không phải sửa chỗ dựng nào. `WITH_CURRENT_VALUATION` thêm `v.quick_update_id AS current_quick_update_id`.
- Tiêu chí thứ hai (đọc `quickUpdateId`, xoá lượt thì mốc còn và link thành null) chuyển sang Task 2: muốn chèn được mốc có link thì phải có dòng `quick_update`, mà DAO ghi bảng này thuộc Task 2.
- Test "sửa mốc thì bỏ link" xanh ngay từ đầu: `UpdateValuationUseCase` dựng mốc mới qua `toValuation`, nên `quickUpdateId` đã mặc định là `null`. Test giữ lại để khoá hành vi này.
- Số test của F-006 ghi trong plan trước thấp hơn thực tế 2, do script đếm kết quả bỏ sót; script đã sửa.

**Blocked by:** None — có thể bắt đầu ngay.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/data/quickupdate/QuickUpdateEntity.kt` (mới), `data/asset/ValuationEntity.kt`, `data/asset/AssetDao.kt`, `data/asset/AssetEntityMapping.kt`, `domain/asset/Asset.kt`, `domain/asset/EditValuationUseCases.kt`
- `app/src/main/java/com/aha/wealth/core/database/AhaDatabase.kt`, `Migration2To3.kt` (mới), `AhaDatabaseSetup.kt`
- `app/schemas/com.aha.wealth.core.database.AhaDatabase/3.json` (sinh ra)
- Test: `Migration2To3Test` (mới), `AssetDaoTest`, `EditValuationUseCaseTest`

**Estimated scope:** L, nhưng phần lớn là thay đổi cơ học phải đi cùng nhau (Room kiểm schema). Không tách được mà vẫn giữ build xanh.

#### Task 2: Lưu một lượt trong một transaction

**Description:** `QuickUpdate` (domain), `QuickUpdateRepository.save(quickUpdate, valuations, replacedIds)`, `QuickUpdateDao` với hàm `@Transaction` (chèn lượt, xoá mốc bị thay, chèn mốc mới), `RoomQuickUpdateRepository`, `QuickUpdateDataModule` (Hilt, lấy DAO từ `AhaDatabase`). Bản giả `InMemoryQuickUpdateRepository` cho test domain.

**Acceptance criteria:**
- [x] Lưu một lượt có 3 mốc → 1 dòng `quick_update`, 3 mốc cùng `quick_update_id`.
- [x] Mốc cùng ngày được thay: số mốc của tài sản không đổi, mốc ngày khác còn nguyên.
- [x] Lỗi giữa chừng (ví dụ mốc trùng id) → không còn gì của lượt, mốc cũ cùng ngày vẫn còn.
- [x] Mốc có `quickUpdateId` đọc ra đúng qua `observeById` / `observeValuations`; xoá một `quick_update` thì mốc còn, `quick_update_id` thành null (chuyển từ Task 1).
- [x] Lưu 100 mốc trên Room in-memory xong dưới 1 giây (kiểm sơ bộ; số thật đo trên máy ở checkpoint).

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests '*RoomQuickUpdateRepositoryTest'`
- [x] Cổng như Task 1

**Kết quả (2026-12-06):** Xong. Cổng xanh: 409 test (thêm 4); độ phủ `domain` + `data` 768/776 dòng (99,0%), 362/392 nhánh (92,3%); lint 0 lỗi, 4 cảnh báo (như trước).
- `QuickUpdateDao.save` là `@Transaction`: chèn lượt, xoá các mốc bị thay (nếu có), chèn mốc mới. Test "lỗi giữa chừng" dùng hai mốc trùng id: sau lỗi không còn dòng `quick_update` nào và mốc cũ cùng ngày vẫn còn.
- Phần "xoá một `quick_update` thì `quick_update_id` thành null" không có test chạy thật: app không có đường xoá lượt (spec không yêu cầu), và Room 3 không cho chạy SQL thô gọn trong test. Hành vi `ON DELETE SET NULL` được khoá bằng kiểm schema: `Migration2To3Test` so khoá ngoại (kể cả `onDelete`) với `3.json`.
- Test 100 mốc chạy trên Robolectric nên chỉ là kiểm sơ bộ; số thật đo trên máy ở checkpoint cuối.
- Chưa tạo `InMemoryQuickUpdateRepository`: để Task 4 tạo khi use case cần.

**Blocked by:** Task 1

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/quickupdate/QuickUpdate.kt`, `QuickUpdateRepository.kt` (mới)
- `app/src/main/java/com/aha/wealth/data/quickupdate/QuickUpdateDao.kt`, `RoomQuickUpdateRepository.kt`, `QuickUpdateDataModule.kt` (mới), `core/database/AhaDatabase.kt`
- Test: `RoomQuickUpdateRepositoryTest`, `InMemoryQuickUpdateRepository` (mới)

**Estimated scope:** M

#### Task 3: Luật của một dòng và bản nháp (domain, hàm thuần)

**Description:** `ValuationRules.isBigJump` và `changePercent` (`bigJump` của F-006 gọi lại `isBigJump`). `QuickUpdateRow` (tài sản, mốc hiện tại, khoá hay không), `RowEntry`, `QuickUpdateDraft` với:
- U3: khoá theo ngày; đổi ngày tính lại và bỏ phần đã nhập của dòng thành khoá;
- U7, U8: chuyển trạng thái;
- bộ đếm n/N toàn màn và theo nền tảng;
- `QuickUpdateRules`: `ValuationInput` của một dòng (U5, U6 điền phần trống từ mốc hiện tại), lỗi qua `ValuationRules.validate`, giá trị mới, thay đổi và % (U11).

**Acceptance criteria:**
- [x] U3: mốc mới nhất sau ngày → khoá; cùng ngày hoặc trước ngày → không khoá. Đổi ngày làm dòng thành khoá thì dòng mất số đã gõ.
- [x] U5: số tiền 0 hợp lệ; −1 và số lẻ bị chặn. U6: chỉ gõ giá → số lượng lấy từ mốc hiện tại, và ngược lại; 6 chữ số thập phân được, 7 bị chặn; giá trị làm tròn half-up.
- [x] U7, U8: "Không đổi" xoá số và bật; chạm lại thì tắt; gõ vào dòng không đổi thì thành đã sửa. "Các khoản còn lại không đổi" chỉ đổi dòng chưa động tới và không khoá.
- [x] U11: 200.000.000 → 201.000.000 cho +1.000.000 và +0,5%; giá trị hiện tại 0 thì không có %; đổi đúng 20% không cảnh báo, 20,01% có. `bigJump` của F-006 vẫn qua mọi test cũ.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests '*QuickUpdateDraftTest' --tests '*QuickUpdateRulesTest' --tests '*ValuationRulesTest'`
- [x] Cổng như Task 1

**Kết quả (2026-12-06):** Xong. Cổng xanh: 425 test (thêm 16); độ phủ `domain` + `data` 832/840 dòng (99,0%), 396/430 nhánh (92,1%); lint 0 lỗi, 4 cảnh báo (như trước).
- `isBigJump` giữ đúng cách tính của V5 (chia lấy 4 chữ số, half-up, so với 0,20), nên `bigJump` của F-006 gọi lại nó mà không đổi kết quả nào; mọi test F-006 cũ vẫn xanh.
- `QuickUpdateDraft` chỉ giữ ngày và trạng thái các dòng đã động tới (map theo id tài sản); dòng chưa động tới không có trong map. Các hàm nhận danh sách dòng khi cần biết dòng nào khoá. Gõ vào dòng khoá hoặc bấm "Không đổi" trên dòng khoá không làm gì.
- Xoá hết số trong một dòng đã sửa thì dòng về chưa động tới (U4: "đã sửa" là có số trong ít nhất một ô).
- Ô trống của dòng số lượng × giá lấy số của mốc hiện tại, viết lại theo cách người dùng gõ ("," là dấu thập phân), vì `DecimalInput.parse` coi "." là dấu nghìn.

**Blocked by:** Task 1 (dùng `Valuation` mới). Không phụ thuộc Task 2.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/asset/ValuationRules.kt`
- `app/src/main/java/com/aha/wealth/domain/quickupdate/QuickUpdateDraft.kt`, `QuickUpdateRules.kt` (mới)
- Test: `QuickUpdateDraftTest`, `QuickUpdateRulesTest` (mới), `ValuationRulesTest`

**Estimated scope:** M

#### Task 4: Đọc các dòng và lưu lượt (use case)

**Description:**
- `ObserveQuickUpdateRowsUseCase`: tài sản `TRACKED` nhóm theo nền tảng, thẻ xếp như S1, dòng xếp theo giá trị rồi tên.
- `SaveQuickUpdateUseCase(draft)`:
  - U9: trả `Invalid(lỗi theo tài sản)` khi có dòng sai, `NothingToSave` khi n = 0;
  - U10: dòng không đổi chép đủ ba số; tìm mốc cùng ngày để thay; `source = MANUAL`, `quickUpdateId` = lượt;
  - U12: tổng trước, tổng sau và thay đổi của mọi tài sản `TRACKED`;
  - trả `Saved(QuickUpdateSummary)`.

**Acceptance criteria:**
- [x] Ba tài sản (một sửa, một không đổi, một bỏ trống) → 1 lượt (1 đã sửa, 1 không đổi), đúng 2 mốc với ngày cập nhật và nguồn nhập tay; tài sản bỏ trống không có mốc mới. Mốc của dòng không đổi có cùng số lượng, giá, giá trị với mốc trước.
- [x] Tài sản đã có mốc hôm nay → sau khi lưu vẫn một mốc hôm nay, mang giá trị mới. Ngày cập nhật hôm qua → mốc ghi ngày hôm qua.
- [x] Tổng trước / sau / thay đổi đúng khi có mốc bị thay. Dòng sai hoặc n = 0 → không ghi gì.
- [x] Tài sản đã ngừng không có trong các dòng; thẻ nền tảng và dòng đúng thứ tự.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests '*QuickUpdateUseCaseTest' --tests '*ObserveQuickUpdateRowsUseCaseTest'`
- [x] Cổng như Task 1

**Kết quả (2026-12-06):** Xong. Cổng xanh: 434 test (thêm 9); độ phủ `domain` + `data` 920/928 dòng (99,1%), 422/458 nhánh (92,1%); lint 0 lỗi, 4 cảnh báo (như trước).
- `SaveQuickUpdateUseCase` đọc lại các tài sản `TRACKED` từ repository khi lưu (không tin danh sách màn đang giữ), nên tài sản vừa bị ngừng ở nơi khác không được ghi. Tổng sau cũng đọc lại sau khi lưu, không tự cộng.
- Mốc bị thay suy ra từ mốc hiện tại: dòng không khoá thì mốc mới nhất không sau ngày cập nhật, nên có mốc đúng ngày đó khi và chỉ khi mốc mới nhất mang ngày đó. Không cần thêm truy vấn.
- Kiểm lỗi chạy trước khi xét "n = 0", và chỉ trên dòng đã sửa. Dòng khoá luôn đọc là chưa động tới, kể cả khi bản nháp còn số cũ của nó.
- Mốc của dòng không đổi chép nguyên mốc hiện tại (số lượng, giá, giá trị, tiền tệ), chỉ đổi id, ngày, nguồn, `createdAt` và `quickUpdateId`.
- `InMemoryQuickUpdateRepository` (bản giả cho test) ghi mốc vào `InMemoryAssetRepository`, để test thấy đúng điều repository thật làm.
- Một test của `ObserveQuickUpdateRowsUseCaseTest` đỏ lần đầu do số liệu test sai (tổng thẻ TCBS nhỏ hơn Vietcombank), không do code; đã sửa số liệu.

**Blocked by:** Task 2, Task 3

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/quickupdate/ObserveQuickUpdateRowsUseCase.kt`, `SaveQuickUpdateUseCase.kt`, `QuickUpdateResult.kt` (mới)
- Test: `ObserveQuickUpdateRowsUseCaseTest`, `QuickUpdateUseCaseTest` (mới)

**Estimated scope:** M

### Checkpoint: Phase 1
- [x] Cổng xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh. (434 test; 99,1% dòng, 92,1% nhánh.)
- [x] Schema có `3.json`; test migration 2 → 3 xanh.

### Phase 2: Giao diện

#### Task 5: Lối vào và S8 hiển thị

**Description:**
- Thanh trên cho tab Tài sản: tiêu đề "Tài sản", nút "Cập nhật nhanh" (biểu tượng + chữ), hiện ở cả hai mục.
- Route `quick-update` (`QuickUpdateRoutes`).
- `QuickUpdateViewModel` (tải các dòng) và `QuickUpdateScreen`:
  - thanh trên có nút đóng;
  - dòng "Ngày cập nhật" (chưa chọn được);
  - mỗi nền tảng một thẻ, đầu thẻ có tên nền tảng;
  - mỗi dòng có tên và "Lần trước: …";
  - dòng khoá có ghi chú của U3;
  - trạng thái trống có nút "Thêm tài sản" → S5.

**Acceptance criteria:**
- [x] Tab Tài sản có nút "Cập nhật nhanh" ở mục Tài sản và mục Nền tảng; chạm mở S8; nút đóng quay lại.
- [x] S8 nhóm theo nền tảng, thẻ đúng thứ tự. Dòng có "Lần trước: {giá trị} · dd/MM/yyyy" (`QUANTITY_PRICE` thêm "· {số lượng} {đơn vị} × {giá}"). Tài sản đã ngừng không có mặt.
- [x] Dòng khoá hiện "Đã có mốc ngày dd/MM/yyyy, sau ngày cập nhật", không có ô nhập.
- [x] Không có tài sản đang theo dõi → "Chưa có tài sản nào đang theo dõi" và nút "Thêm tài sản" mở S5.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests '*QuickUpdate*' --tests '*AssetsTab*'`
- [x] Cổng như Task 1

**Kết quả (2026-12-06):** Xong. Cổng xanh: 441 test (thêm 7); độ phủ `domain` + `data` 920/928 dòng (99,1%), 422/458 nhánh (92,1%); lint 0 lỗi, 4 cảnh báo (như trước).
- Tab Tài sản có thanh trên: tiêu đề "Tài sản" và nút tonal "Cập nhật nhanh" (biểu tượng bút + chữ, kích thước theo `ButtonDefaults`), nằm trên hàng chọn mục nên có ở cả hai mục. Route `quick-update` mở `QuickUpdateRoute`; nút đóng và "Thêm tài sản" (→ S5) đi qua `navController`.
- Thẻ nền tảng dùng lại `SectionCard` của S7 (`AhaRadius.card`, màu `surface`), để T6 gắn "n/N xong" vào chỗ `trailing`.
- Dòng khoá vẫn hiện "Lần trước: …" và thêm ghi chú U3. Không có token độ mờ, nên "mờ đi" làm bằng màu chữ phụ của theme (`onSurfaceVariant`) cho tên tài sản, không đặt alpha tự chọn.
- File UI tách sẵn: `QuickUpdateScreen.kt` (khung, đầu màn, trống) và `QuickUpdateCards.kt` (thẻ, dòng).
- Màn chưa xem trên máy thật; checkpoint cuối sẽ xem cả sáng lẫn tối.

**Blocked by:** Task 4

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/assets/AssetsTabScreen.kt`, `core/navigation/AhaNavHost.kt`, `core/navigation/QuickUpdateRoutes.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/quickupdate/QuickUpdateViewModel.kt`, `QuickUpdateScreen.kt`, `QuickUpdateRow.kt` (mới)
- `app/src/main/res/values/strings.xml`
- Test: `QuickUpdateViewModelTest`, `QuickUpdateScreenTest`, `AssetsTabScreenTest` (mới hoặc thêm)

**Estimated scope:** M–L. Nếu `QuickUpdateScreen.kt` vượt 200 dòng thì tách phần thẻ nền tảng.

#### Task 6: Nhập số, "Không đổi", bộ đếm, phím "Tiếp"

**Description:** Ô nhập theo U5 / U6, với chữ mờ là số lần trước, dấu chấm nghìn, bàn phím số, "," thập phân. Nhãn ô:
- `TOTAL_VALUE`: theo nhóm, như S6;
- `QUANTITY_PRICE`: "Số lượng ({đơn vị})" và "Giá 1 {đơn vị}" (quỹ mở: "NAV / CCQ").

Còn lại trong task:
- Chip "Không đổi" (U7). Khi bật: ẩn ô, hiện "Không đổi · {giá trị lần trước}".
- Dòng thay đổi "▲ +… · +x,x%" / "▼ −… · −x,x%", màu tăng / giảm, màu cảnh báo khi chênh > 20%, "Không đổi" khi bằng 0. `QUANTITY_PRICE` thêm dòng "= {giá trị mới}".
- Bộ đếm "Đã xong n/N" và "n/N xong" theo thẻ.
- Nút "Các khoản còn lại không đổi" (U8).
- Nút "Lưu (n)" cố định ở đáy, tắt khi n = 0. Bấm lưu thì chưa làm gì, Task 7 nối vào.
- Phím "Tiếp" sang ô kế tiếp, qua cả thẻ; ô cuối là "Xong". `AssetTextField` nhận thêm `imeAction` / `onImeAction`.

**Acceptance criteria:**
- [x] Sổ tiết kiệm 200.000.000 ₫ gõ 201.000.000 → "▲ +1.000.000 ₫ · +0,5%". FPT 1.000 × 85.000 ₫ chỉ gõ giá 90.000 → "= 90.000.000 ₫".
- [x] Chênh > 20% → dòng thay đổi màu cảnh báo; đúng 20% thì không.
- [x] "Không đổi" và "Các khoản còn lại không đổi" như U7, U8; bộ đếm thành N/N; nút "Các khoản còn lại không đổi" ẩn khi không còn dòng chưa động tới. Nút "Lưu (n)" tắt khi n = 0.
- [x] Phím "Tiếp" đi qua mọi ô theo thứ tự trên màn, bỏ qua dòng khoá và dòng không đổi.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests '*QuickUpdate*'`
- [x] Cổng như Task 1

**Kết quả (2026-12-06):** Xong. Cổng xanh: 451 test (thêm 10); độ phủ `domain` + `data` 920/928 dòng (99,1%), 422/458 nhánh (92,1%); lint 0 lỗi, 5 cảnh báo (thêm 1: `PluralsCandidate` cho "%1$d/%2$d xong". Tiếng Việt không có số nhiều; cùng loại với cảnh báo đã có ở `platform_archive_blocked`, giữ câu của spec).
- Danh sách S8 đổi từ `LazyColumn` sang `Column` cuộn được. Lý do: phím "Tiếp" phải tới được ô ở thẻ chưa hiện trên màn, mà `LazyColumn` không dựng thẻ đó nên không gắn được `FocusRequester`. Với vài chục tài sản thì dựng hết không đáng kể; checkpoint cuối sẽ xem độ mượt trên máy.
- Thứ tự ô (`fieldOrder`) tính từ trạng thái: duyệt thẻ rồi dòng, bỏ dòng khoá và dòng không đổi; dòng số lượng × giá có hai ô. Ô cuối dùng `ImeAction.Done`, bấm thì ẩn bàn phím và bỏ focus. `AssetTextField` nhận thêm `imeAction` / `onImeAction`, mặc định giữ hành vi cũ.
- Dòng thay đổi dựng bằng hàm thuần (`RowChange.text()`, `tone()`), có unit test riêng: mũi tên, dấu "+" / "−" (U+2212), % một chữ số. Màu cảnh báo thắng màu tăng / giảm. Biên 20% do `isBigJump` (Task 3) quyết định.
- ViewModel lọc chữ gõ như S6 (`digits()` cho tiền và giá, `decimal()` cho số lượng: dấu "." của bàn phím thành ","). Gõ vào một ô của dòng số lượng × giá giữ nguyên ô kia.
- Chữ mờ trong ô là số lần trước (tiền và giá có dấu chấm nghìn). Chip "Không đổi" là `FilterChip`.
- "Lưu (n)" chưa làm gì (Task 7 nối vào).

**Blocked by:** Task 5

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/quickupdate/QuickUpdateViewModel.kt`, `QuickUpdateRow.kt`, `QuickUpdateRowFields.kt` (mới), `QuickUpdateScreen.kt`
- `app/src/main/java/com/aha/wealth/presentation/asset/form/AssetFormFields.kt`
- `app/src/main/res/values/strings.xml`
- Test: `QuickUpdateViewModelTest`, `QuickUpdateScreenTest`, `QuickUpdateRowTest` (mới)

**Estimated scope:** M–L

#### Task 7: Ngày cập nhật, lưu, lỗi và S9

**Description:**
- Chạm dòng "Ngày cập nhật" mở `ValuationDatePicker` (U2); đổi ngày tính lại dòng khoá (U3).
- "Lưu (n)" gọi `SaveQuickUpdateUseCase`. Lỗi hiện dưới ô với câu của spec, sau lần bấm đầu thì cập nhật khi gõ; màn cuộn tới dòng lỗi đầu tiên.
- Lưu xong sang S9:
  - "Đã cập nhật {n} tài sản" / "{a} đã sửa · {b} không đổi · ngày dd/MM/yyyy";
  - "{tổng trước} → {tổng sau}" và dòng thay đổi;
  - "Xong" và back quay về nơi đã mở S8.

**Acceptance criteria:**
- [x] Không chọn được ngày mai. Chọn hôm qua làm dòng có mốc hôm nay thành khoá, và dòng đó mất số đã gõ.
- [x] Số lượng 0 → "Số lượng phải lớn hơn 0."; giá 0 → "Giá phải lớn hơn 0."; số tiền lẻ → "Số tiền phải là số nguyên từ 0 trở lên."; không lưu, cuộn tới dòng lỗi. Ví tiền mặt gõ 0 → lưu được.
- [x] S9 hiện "Đã cập nhật 2 tài sản", tổng trước → sau, thay đổi đúng; "Xong" về tab Tài sản.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests '*QuickUpdate*'`
- [x] Cổng như Task 1

**Kết quả (2026-12-06):** Xong. Cổng xanh: 459 test (thêm 8); độ phủ `domain` + `data` 921/928 dòng (99,2%), 423/458 nhánh (92,4%); lint 0 lỗi, 6 cảnh báo (thêm 1 `PluralsCandidate` cho "Đã cập nhật %1$d tài sản"; tiếng Việt không có số nhiều, giữ câu của spec). Lần chạy cổng đầu, lint crash nội bộ khi phân tích `NoPermissionsManifestTest.kt` (lỗi của lint, đã gặp ở F-006); chạy lại thì xanh.
- Lỗi tính lại ngay trong ViewModel bằng `QuickUpdateRules.errors` (cùng hàm use case dùng), chỉ khi đã bấm Lưu một lần. Mỗi lần lưu hỏng, `errorFocusRequest` tăng; màn đặt focus vào ô lỗi đầu tiên theo thứ tự trên màn. Focus kéo ô vào tầm nhìn và mở bàn phím, nên đây là cách "cuộn tới dòng lỗi".
- Câu lỗi: chỉ giá dùng câu riêng "Giá phải lớn hơn 0." (`QuickUpdateErrorText.kt`); số lượng và số tiền dùng lại câu của S6, vốn trùng với spec.
- Ô số tiền chỉ nhận chữ số (như S6), nên không gõ được số lẻ trên màn này. Câu "Số tiền phải là số nguyên từ 0 trở lên." vẫn có test hiển thị; luật được khoá ở test domain (Task 3).
- Dòng "Ngày cập nhật" bấm được, mở `ValuationDatePicker` của S6 (chỉ chọn tới hôm nay). Trạng thái mở bộ chọn là trạng thái giao diện tạm (`rememberSaveable`), không nằm trong ViewModel.
- S9 (`QuickUpdateSaved.kt`) dùng lại `ChangeLine` của dòng (không có màu cảnh báo ở tổng). "Xong" gọi cùng `onClose` với nút đóng. Back ở S9 đi theo back mặc định của điều hướng nên cũng về nơi đã mở S8. Phần "Xong về tab Tài sản" kiểm ở luồng Hilt của Task 8.
- Bấm Lưu hai lần liền không lưu hai lượt (cờ `saving`).

**Blocked by:** Task 6

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/quickupdate/QuickUpdateViewModel.kt`, `QuickUpdateScreen.kt`, `QuickUpdateSummary.kt` (mới), `QuickUpdateErrorText.kt` (mới)
- `app/src/main/res/values/strings.xml`
- Test: `QuickUpdateViewModelTest`, `QuickUpdateScreenTest`, `QuickUpdateSummaryTest` (mới)

**Estimated scope:** M

#### Task 8: Giữ bản nháp, "Bỏ thay đổi?", luồng Hilt

**Description:**
- `QuickUpdateDraftCodec` ghi ngày, trạng thái và số của từng dòng vào `SavedStateHandle`; `QuickUpdateViewModel` khôi phục khi tạo lại.
- Rời màn có chủ ý (Bỏ, hoặc lưu xong) thì xoá bản nháp.
- Nút đóng hoặc back khi có dòng đã sửa / không đổi → "Bỏ thay đổi?" (Bỏ / Tiếp tục sửa).
- Test luồng Hilt theo spec.

**Acceptance criteria:**
- [x] Tạo lại ViewModel từ cùng `SavedStateHandle` → ngày, số đã gõ, trạng thái từng dòng còn nguyên (giả lập Android tắt tiến trình).
- [x] Thoát khi có thay đổi → "Bỏ thay đổi?"; thoát khi chưa động gì → không hỏi.
- [x] Luồng Hilt:
  - từ tab Tài sản mở Cập nhật nhanh;
  - sửa một khoản, đánh dấu một khoản không đổi, bỏ trống một khoản, rồi Lưu;
  - S9 đúng số; "Xong" về tab Tài sản;
  - S4 và S7 hiện giá trị mới; khoản bỏ trống không có mốc mới.

**Verification:**
- [x] `./gradlew testDebugUnitTest --tests '*QuickUpdate*'`
- [x] Cổng như Task 1

**Kết quả (2026-12-06):** Xong. Cổng xanh: 469 test (thêm 10); độ phủ `domain` + `data` 921/928 dòng (99,2%), 423/458 nhánh (92,4%); lint 0 lỗi, 6 cảnh báo (như Task 7).
- `QuickUpdateDraftCodec`: ngày là `Long` epoch day; mỗi dòng đã động tới là một chuỗi "id, trạng thái, ô 1, ô 2" nối bằng ký tự `U+001F` (không gõ được từ bàn phím số). Chuỗi đọc không ra thì bỏ qua dòng đó. Dòng chưa động tới không ghi.
- ViewModel ghi bản nháp vào `SavedStateHandle` ở mỗi lần đổi (gõ, "Không đổi", "Các khoản còn lại không đổi", đổi ngày), khôi phục khi tạo lại, và xoá khi lưu xong hoặc bấm "Bỏ".
- "Bỏ thay đổi?" hỏi khi n > 0 (có dòng đã sửa hoặc không đổi), từ nút đóng và từ back (`BackHandler`). Chỉ đổi ngày thì không hỏi, theo câu chữ của spec. Hộp thoại dùng lại `DiscardDialog` của S5/S6.
- `QuickUpdateFlowTest` (Hilt) có hai luồng: (1) sửa Sổ tiết kiệm, FPT không đổi, Ví tiền mặt bỏ trống, lưu, S9 đúng số ("290.000.000 ₫ → 291.000.000 ₫", "+0,3%"), "Xong" về tab Tài sản, S4 hiện 201.000.000 ₫, S7 có mốc hôm nay; trong DB mốc FPT chép đủ số và có `quickUpdateId`, ví tiền mặt vẫn một mốc. (2) gõ số, bấm back, "Bỏ" thì về tab và không ghi gì.
- Lần chạy đầu luồng (2) đỏ do test bấm back trước khi màn vẽ lại sau khi gõ (khi đó `BackHandler` chưa bật). Người dùng thật không gặp, vì giữa lúc gõ và lúc bấm back màn đã vẽ lại. Test giờ chờ "Đã xong 1/3" trước khi bấm back.
- Tách `QuickUpdateParts.kt` (đầu màn có ngày, thanh "Lưu (n)") ra khỏi `QuickUpdateScreen.kt`, để mọi file dưới 200 dòng.

**Blocked by:** Task 7

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/quickupdate/QuickUpdateDraftCodec.kt` (mới), `QuickUpdateViewModel.kt`, `QuickUpdateScreen.kt`
- Test: `QuickUpdateDraftCodecTest` (mới), `QuickUpdateViewModelTest`, `QuickUpdateFlowTest` (mới)

**Estimated scope:** M

### Checkpoint: Hoàn tất F-005
- [x] Cổng xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh; database version 3, có `3.json`.
- [x] Mọi tiêu chí trong mục Success Criteria của spec đã đánh dấu (bảng đối chiếu dưới).
- [x] Manual trên điện thoại (sáng và tối). Trước khi kiểm: sao lưu DB, và đọc version DB trên máy (bản F-005 sẽ migrate DB thật lên version 3). Các mục cần kiểm:
  - lối vào ở hai mục;
  - S8 với vài tài sản mỗi cách định giá;
  - phím "Tiếp";
  - đổi ngày;
  - lưu, S9;
  - rời sang app khác rồi quay lại.

  Sau khi kiểm: khôi phục bản sao lưu bằng cách cài lại bản đang có trên máy, hoặc giữ DB version 3 nếu người dùng đồng ý (hỏi trước). Rồi bật lại chế độ tối, tắt giữ màn hình sáng.
- [x] Đo thời gian lưu 100 dòng trên máy (≤ 1 s, không chạy trên luồng giao diện).
- [ ] Bấm giờ một lượt 20 khoản: cần người dùng tự làm, vì `adb` không thay được người gõ thật. Ghi kết quả vào plan. → M2 của `docs/specs/mvp-release/spec.md`, chủ sở hữu làm.
- [x] Người dùng duyệt trước khi bắt đầu chức năng tiếp theo. — Đã qua: PR đã được duyệt và merge (MVP release, 09/12/2026).

**Kết quả (2026-12-06):**
- Cổng: 469 test xanh; độ phủ 921/928 dòng (99,2%), 423/458 nhánh (92,4%); lint 0 lỗi, 6 cảnh báo (PluralsCandidate, chấp nhận vì tiếng Việt không có số nhiều).
- Trên máy: DB của app cũ được sao lưu, rồi bản F-005 migrate lên version 3 không lỗi (mở tab Tài sản là migrate). Đã kiểm ở cả chế độ sáng và tối:
  - lối vào ở hai mục;
  - S8 với cổ phiếu, vàng, tiền gửi, ví tiền mặt, có cả dòng khoá;
  - phím "Tiếp" đi qua mọi ô, ô cuối ẩn bàn phím;
  - đổi ngày qua lịch;
  - rời sang app khác rồi quay lại;
  - tắt tiến trình rồi mở lại: nháp còn nguyên;
  - lưu, S9.
- Lỗi tìm thấy trên máy: bàn phím che ô đang gõ ở nửa dưới danh sách. Đã sửa bằng `imePadding()` cho danh sách và thanh "Lưu (n)", giống S6.
- Lưu 100 dòng: khoảng 25 ms, chạy ngoài luồng giao diện. Cuộn danh sách 100 dòng: 6,5% khung hình giật, p90 15 ms.
- Sau khi kiểm: đã cài lại APK cũ (sha khớp), khôi phục DB (hash của aha.db, -wal, -shm, .lck khớp bản sao lưu), bật lại chế độ tối, tắt giữ màn hình sáng (stay_on 0).
- Còn lại cho người dùng: bấm giờ một lượt 20 khoản, và duyệt.

## Đối chiếu tiêu chí của spec → task

| Tiêu chí của spec | Task |
|---|---|
| DB version 3, bảng `quick_update`, cột `quick_update_id`, `3.json` | T1 |
| Test migration 2 → 3 | T1 |
| Nút "Cập nhật nhanh" ở cả hai mục | T5 |
| Trạng thái trống, "Thêm tài sản" mở S5 | T5 |
| Nhóm theo nền tảng, thứ tự như S1, "Lần trước", không có tài sản đã ngừng | T4, T5 |
| Dòng khoá, ghi chú, không tính vào N | T3, T5 |
| Sổ tiết kiệm +1.000.000 ₫ · +0,5% | T3, T6 |
| FPT chỉ gõ giá | T3, T6 |
| Cảnh báo > 20%, đúng 20% không cảnh báo | T3, T6 |
| Số tiền 0 lưu được; số lượng 0, giá 0 bị chặn | T3, T7 |
| "Không đổi" bật / tắt, gõ thì thành đã sửa | T3, T6 |
| "Các khoản còn lại không đổi", bộ đếm N/N | T3, T6 |
| Phím "Tiếp" | T6 |
| Giữ bản nháp khi rời app / tiến trình bị tắt | T8 |
| "Bỏ thay đổi?" | T8 |
| "Lưu (n)" tắt khi n = 0 | T6 |
| Một sửa, một không đổi, một bỏ trống → 1 lượt, 2 mốc | T2, T4, T8 |
| Mốc không đổi chép đủ ba số | T4 |
| Mốc hôm nay bị thay | T2, T4 |
| Ngày hôm qua; không chọn được ngày mai | T4, T7 |
| S9 đúng số, "Xong" về tab Tài sản, S4 và S7 đổi | T7, T8 |
| Lưu 100 dòng ≤ 1 s | T2 (sơ bộ), checkpoint (trên máy) |
| Cổng, độ phủ | Mọi task, checkpoint |
| Không log, không `INTERNET` | Mọi task (`NoPermissionsManifestTest` đã có) |
| Kiểm trên máy sáng / tối; bấm giờ 20 khoản | Checkpoint Hoàn tất |

## Risks and Mitigations

| Rủi ro | Mức | Cách giảm |
|---|---|---|
| Quên thêm `quick_update_id` vào `WITH_CURRENT_VALUATION` → Room báo lỗi biên dịch, hoặc mốc hiện tại đọc thiếu cột | Trung bình | T1 có test đọc `quickUpdateId` qua `observeById` |
| Migration hỏng trên DB thật của người dùng | Cao | Test migration với dữ liệu thật mẫu (T1). Sao lưu DB trước khi cài lên máy. Hỏi trước khi để DB trên máy ở version 3 |
| Màn dài (≈ 30 dòng, 60 ô) chậm khi gõ | Trung bình | Dùng `LazyColumn` với khoá theo tài sản. Mỗi phím gõ chỉ đổi một dòng trong bản nháp |
| Phím "Tiếp" không cuộn tới ô nằm ngoài màn trong `LazyColumn` | Trung bình | Giữ `FocusRequester` theo ô và cuộn tới dòng trước khi chuyển focus. Có test UI cho thứ tự ô |
| Bản nháp lớn vượt giới hạn `SavedStateHandle` | Thấp | Chỉ lưu dòng đã động tới (vài trăm byte mỗi dòng) |

## Open Questions

- Không có câu hỏi chặn. Spec đã trả lời mọi điểm cần cho các task trên; câu chữ lấy từ spec.
