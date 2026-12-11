# Implementation Plan: F-108 — Tỷ trọng mục tiêu và độ lệch

**Trạng thái:** Đã duyệt 2026-12-11; chủ sản phẩm chọn theo đề xuất ở mọi Open Question.

Spec: [`docs/specs/f-108-target-allocation/spec.md`](../../specs/f-108-target-allocation/spec.md) (rev 1, đã duyệt 2026-12-11) · Spec liên quan: [`f-101`](../../specs/f-101-portfolio-scope/spec.md) (PS1, PS3), [`f-102`](../../specs/f-102-gain-split/spec.md) (S-202, thứ tự thẻ), [`f-004`](../../specs/f-004-custom-asset-groups/spec.md) (G5, G7), [`f-007`](../../specs/f-007-dashboard/spec.md) (D3, D5), [`f-017`](../../specs/f-017-backup-restore/spec.md) · Plan trước: [`f-101`](../f-101-portfolio-scope/plan.md), [`f-102`](../f-102-gain-split/plan.md) · Thứ tự Phase 2.0: [`phase-2-0`](../phase-2-0/plan.md)

## Overview

Mức Could, làm sau khi phát hành F-101 → F-105.
- **S-211:** thẻ "Tỷ trọng mục tiêu" ở S-202 (vị trí 6): độ lệch theo điểm % của từng nhóm, xếp theo độ lệch lớn nhất.
- **S-212:** màn đặt % mục tiêu cho từng nhóm trong danh mục, tổng phải đúng 100.

Có thay đổi database: bảng mới `target_allocation` ở version kế tiếp (v10 nếu không có thay đổi schema nào khác sau F-101). Giá trị hiện tại lấy qua `domain/portfolio`; không theo kỳ đang chọn.

Thứ tự làm:
1. Bảng, migration, DAO, repository.
2. Phép tính độ lệch (TA1–TA9).
3. S-212, rồi S-211.
4. Nghiệm thu và kiểm trên máy.

## Hiện trạng repo (đã kiểm 2026-12-11 trên `upstream/main` 35546cf, cộng phần F-101, F-102 plan sẽ thêm)

**Database**
- Sau F-101: `AHA_DATABASE_VERSION = 9`, migration tới `Migration8To9`, schema `9.json`.
- Mẫu bảng con có khoá ngoại tới bảng khác và `ON DELETE CASCADE`: `GoalAllocationEntity` (`data/goal`). Mẫu một package data: `data/goal/` (`GoalEntity`, `GoalDao`, `GoalEntityMapping`, `RoomGoalRepository`, `GoalDataModule`).
- Backup chụp cả file database bằng `VACUUM INTO` (`data/backup/DatabaseSnapshotter.kt:14`), nên bảng mới tự nằm trong file backup. Restore file cũ hơn chạy migration (F-017), nên bảng mới rỗng = "chưa đặt". `BackupCounter` chỉ đếm vài bảng để hiện cho người dùng; không cần đếm bảng này.

**Nhóm**
- `AssetCategory` có `status` (`ACTIVE` / `ARCHIVED`), `sortOrder`, `countsAsInvestment`; nhóm có sẵn có `sortOrder` 1–9.
- Xoá nhóm (G7) qua `AssetCategoryRepository.delete`.

**Giá trị**
- Từ F-101 (plan): `PortfolioValue.on(ledger, today)` gồm tài sản kèm giá trị; `SharePercent.of` (1 chữ số, HALF_UP).

**Từ F-102 (plan):** `ReportsSection` có `key` từng thẻ; route của S-203 ở `core/navigation/AnalyticsRoutes.kt`.

## Architecture Decisions

- **Bảng `target_allocation(category_id TEXT PK → asset_category.id ON DELETE CASCADE, percent TEXT)`** trong package `data/analytics` (theo spec): `TargetAllocationEntity`, `TargetAllocationDao` (`observeAll`, `@Transaction replaceAll(rows)` = xoá hết rồi ghi, `clear()`), `RoomTargetAllocationRepository`, module Hilt.
- **Migration `Migration9To10`** tạo bảng và index (chép từ `10.json`). Nếu lúc làm database đã lên version khác, đổi số theo và gộp vào migration của đợt đó (spec cho phép).
- **`domain/analytics/target`:** `TargetAllocationRepository`, `TargetAllocation` (TA1–TA8: `GroupShare`, `GroupDrift`, `driftsOf`, tổng mục tiêu, trạng thái chưa đặt / TA-E2 / TA-E3), `SaveTargetAllocationUseCase` (TA2, TA3), `ClearTargetAllocationUseCase`, `ObserveTargetAllocationUseCase` (`combine` ledger và mục tiêu, `@DefaultDispatcher`).
- **Độ lệch tính từ tỷ trọng chưa làm tròn** (TA5); làm tròn chỉ khi hiển thị.
- **S-212 là route `analytics/target-allocation`**, màn toàn trang; số đang nhập ở `SavedStateHandle`. Ô số dùng bàn phím số (không phải bàn phím tiền F-027), tối đa 3 chữ số.
- **Mỗi file code dưới 200 dòng.**

## Dependencies

Phụ thuộc ngoài: F-101 T1, T2, T4 (database v9, ledger, giá trị); F-102 T3 (`ReportsSection`) cho T5.

| Wave | Task | Blocked by | Parallel with |
|------|------|------------|---------------|
| 0 | T1 Bảng `target_allocation` và migration | - | T2 |
| 0 | T2 Độ lệch (TA1–TA9) | - | T1 |
| 1 | T3 Lưu và xoá mục tiêu | T1, T2 | - |
| 2 | T4 S-212 Đặt tỷ trọng mục tiêu | T3 | T5 |
| 2 | T5 S-211 thẻ "Tỷ trọng mục tiêu" | T3 | T4 |
| 3 | T6 Nghiệm thu và kiểm trên máy | all | - |

Critical path: T1 → T3 → T4 → T6

## Task List

### Phase 1: Dữ liệu và domain

#### Task 1: Bảng `target_allocation` và migration

**Description:**
- `data/analytics/TargetAllocationEntity.kt`, `TargetAllocationDao.kt` (mới); thêm entity và DAO vào `AhaDatabase`; `AHA_DATABASE_VERSION = 10`; `Migration9To10` vào `withAhaSetup()`; sinh `10.json`.
- Test migration v9 → v10 và test DAO.

**Acceptance criteria:**
- [ ] Migration trên `9.json` thật: bảng mới rỗng, dữ liệu cũ giữ nguyên số bản ghi.
- [ ] `replaceAll` thay toàn bộ trong một transaction; xoá nhóm thì dòng của nó tự xoá.
- [ ] Restore backup v1.0.0 (schema v8) chạy v8 → v9 → v10, bảng rỗng.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.core.database.*" --tests "com.aha.wealth.data.analytics.*"`; cổng đầy đủ.

**Blocked by:** None trong plan này (cần F-101 T1).

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/data/analytics/TargetAllocationEntity.kt` (mới)
- `app/src/main/java/com/aha/wealth/data/analytics/TargetAllocationDao.kt` (mới)
- `app/src/main/java/com/aha/wealth/core/database/Migration9To10.kt` (mới), `AhaDatabase.kt`, `AhaDatabaseSetup.kt`
- `app/schemas/com.aha.wealth.core.database.AhaDatabase/10.json` (mới, sinh tự động)
- Test: `Migration9To10Test.kt`, `TargetAllocationDaoTest.kt` (mới)

**Estimated scope:** M.

#### Task 2: Độ lệch (TA1–TA9)

**Description:** `domain/analytics/target/TargetAllocation.kt` (mới): nhóm được đặt (TA1), tỷ trọng thực tế (TA4), độ lệch và lọc / xếp dòng (TA5, TA6), nhóm thiếu dòng = 0 (TA7), mục tiêu của nhóm ra khỏi danh mục bị bỏ qua nhưng không xoá (TA8), tổng ≠ 100 → TA-E2, giá trị danh mục 0 → TA-E3.

**Acceptance criteria:**
- [ ] Bộ A, mục tiêu của spec: sáu dòng đúng thứ tự (Cổ phiếu −16,5; Tiền gửi +13,8; ETF −5,0; Vàng +4,7; Tài sản khác +3,7; Quỹ mở −0,8); không có Trái phiếu.
- [ ] Tắt nhóm Vàng: giá trị 347.500.000, không có dòng Vàng, TA-E2 với tổng 90; bật lại → như cũ.
- [ ] Biên: half-up số âm; bằng độ lệch thì theo `sortOrder`; nhóm đã lưu trữ bị loại; nhóm chưa có tài sản vẫn có ở TA1.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.analytics.target.*"`; cổng đầy đủ.

**Blocked by:** None trong plan này (cần F-101 T4).

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/analytics/target/TargetAllocation.kt` (mới)
- `app/src/test/java/com/aha/wealth/domain/analytics/target/TargetAllocationTest.kt` (mới)

**Estimated scope:** M.

#### Task 3: Lưu, xoá và quan sát mục tiêu

**Description:**
- `domain/analytics/target/TargetAllocationRepository.kt`, `SaveTargetAllocationUseCase.kt` (TA2, TA3: số nguyên 0–100, ô trống = 0, tổng đúng 100), `ClearTargetAllocationUseCase.kt`, `ObserveTargetAllocationUseCase.kt` (mới).
- `data/analytics/RoomTargetAllocationRepository.kt`, `TargetAllocationDataModule.kt` (mới).

**Acceptance criteria:**
- [ ] Tổng 99 / 101 → lỗi, không ghi; 100 → ghi một dòng cho mỗi nhóm ở TA1, kể cả 0%.
- [ ] Đổi mục tiêu, giá trị tài sản hoặc công tắc nhóm → `Flow` phát lại (Turbine).
- [ ] Độ phủ `domain/analytics/target` ≥ 90% / 80%.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.analytics.target.*" --tests "com.aha.wealth.data.analytics.*"`; Kover; cổng đầy đủ.

**Blocked by:** T1, T2.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/analytics/target/TargetAllocationRepository.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/analytics/target/SaveTargetAllocationUseCase.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/analytics/target/ClearTargetAllocationUseCase.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/analytics/target/ObserveTargetAllocationUseCase.kt` (mới)
- `app/src/main/java/com/aha/wealth/data/analytics/RoomTargetAllocationRepository.kt`, `TargetAllocationDataModule.kt` (mới)
- Test tương ứng (mới)

**Estimated scope:** M.

### Checkpoint: Dữ liệu và domain
- [ ] Cổng xanh; database v10; số của bộ A khớp spec.

### Phase 2: Màn hình

#### Task 4: S-212 Đặt tỷ trọng mục tiêu

**Description:**
- Route `analytics/target-allocation` (`AnalyticsRoutes`).
- `presentation/analytics/target/TargetAllocationEditViewModel.kt`, `TargetAllocationEditScreen.kt` (mới): dòng giải thích; mỗi nhóm ở TA1 (chấm màu, tên, "Thực tế {a,a}%", ô số có hậu tố "%"); dòng "Tổng {t}%" cố định (✓ `gain` khi 100, `error` khi khác); lỗi TA-E1 (`role=alert`) và lỗi ô > 100; chân màn; "Lưu" (tắt khi lỗi) → về S-202, snackbar "Đã lưu tỷ trọng mục tiêu"; nút chữ `error` "Xoá tỷ trọng mục tiêu" (chỉ khi đã đặt) với hộp thoại "Giữ lại" / "Xoá"; "Bỏ thay đổi?" khi thoát lúc đã sửa. Số đang nhập ở `SavedStateHandle`.

**Acceptance criteria:**
- [ ] Lần đầu: bảy dòng theo `sortOrder`, mọi ô 0, "Tổng 0%", lỗi "Tổng đang là 0%. Thêm 100 điểm % ở một nhóm để lưu.", "Lưu" tắt; không có Tiền mặt, Bất động sản.
- [ ] Tiền gửi 55 → "Tổng đang là 105%. Bớt 5 điểm % ở một nhóm để lưu."; sửa về 50 → "Tổng 100%", lưu được.
- [ ] Tạo nhóm "Tiền điện tử" (tính đầu tư) → có thêm dòng 0%. "Xoá tỷ trọng mục tiêu" → xác nhận → về chưa đặt.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.analytics.target.*"`; cổng đầy đủ.

**Blocked by:** T3.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/analytics/target/TargetAllocationEditViewModel.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/analytics/target/TargetAllocationEditScreen.kt` (mới)
- `app/src/main/java/com/aha/wealth/core/navigation/AnalyticsRoutes.kt`, `AhaNavHost.kt`
- `app/src/main/res/values/strings.xml`
- Test: `TargetAllocationEditViewModelTest.kt`, `TargetAllocationEditScreenTest.kt` (mới)

**Estimated scope:** M.

#### Task 5: S-211 thẻ "Tỷ trọng mục tiêu"

**Description:**
- `TargetAllocationCard.kt` (mới): tiêu đề, nút "Sửa" (khi đã đặt); dòng phụ "Dùng giá trị hiện tại, không theo kỳ đang chọn."; đã đặt: dòng giải thích, dòng nhóm ("{±x,x} điểm %" màu `onSurface`, "Thực tế {a,a}%" · "Mục tiêu {b}%", thanh hai lớp), TA-E2 (`warning`, "chưa đủ" / "vượt"), chân thẻ "Chỉ để tham khảo… Tính trên {giá trị} của danh mục."; chưa đặt: câu + nút viền "Đặt tỷ trọng mục tiêu"; TA-E3. Mô tả cho trình đọc màn hình mỗi dòng.
- `ReportsViewModel` gộp `ObserveTargetAllocationUseCase`; `ReportsSection` đặt thẻ ở vị trí 6; `ReportsActions.onOpenTargetAllocation`.

**Acceptance criteria:**
- [ ] Bộ A: sáu dòng và số như bảng spec; chân thẻ "… Tính trên 407.500.000 ₫ của danh mục."
- [ ] Chưa đặt / TA-E2 / TA-E3 đúng câu; ẩn số tiền: % và điểm % vẫn hiện, chân thẻ "•••".
- [ ] Đổi kỳ ở S-202 → thẻ không đổi.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.history.report.*"`; cổng đầy đủ.

**Blocked by:** T3.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/history/report/TargetAllocationCard.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/history/report/ReportsViewModel.kt`, `ReportsSection.kt`
- `app/src/main/java/com/aha/wealth/presentation/history/HistoryRoute.kt`, `core/navigation/TransactionNavigation.kt`
- `app/src/main/res/values/strings.xml`
- Test: `TargetAllocationCardTest.kt` (mới)

**Estimated scope:** M.

### Checkpoint: Màn hình
- [ ] Cổng xanh; S-211 và S-212 đúng bộ A.

### Phase 3: Nghiệm thu

#### Task 6: Luồng nghiệm thu và kiểm trên máy

**Description:**
- `TargetAllocationAcceptanceFlowTest` (Hilt): S-202 → "Đặt tỷ trọng mục tiêu" → nhập bộ mục tiêu → "Lưu" → S-211 đúng thứ tự; tắt nhóm Vàng ở S9 → TA-E2; bật lại → như cũ.
- Kiểm trên máy thật, sáng và tối: S-211 (đã đặt, chưa đặt, TA-E2), S-212 (dòng tổng, lỗi, xoá). Sao lưu rồi restore một backup v1.0.0 trên máy → thẻ "chưa đặt". Bật `stay awake` khi test, tắt khi xong; sao lưu DB trước, khôi phục sau.

**Acceptance criteria:**
- [ ] Luồng xanh; không thêm `Log.`.
- [ ] Mọi Success Criteria có test hoặc đã kiểm trên máy.

**Verification:** cổng đầy đủ; kiểm tay trên máy.

**Blocked by:** T1–T5.

**Files likely touched:**
- `app/src/test/java/com/aha/wealth/presentation/TargetAllocationAcceptanceFlowTest.kt` (mới)
- `docs/plans/f-108-target-allocation/plan.md`

**Estimated scope:** S.

### Checkpoint: Xong
- [ ] Mọi Success Criteria của spec đã có test hoặc đã kiểm trên máy.
- [ ] Người dùng duyệt trước khi mở PR.

## Đối chiếu Success Criteria của spec

| Tiêu chí | Task |
|---|---|
| S-212 lần đầu: bảy dòng, "Tổng 0%", lỗi, "Lưu" tắt | T4 |
| 105% → lỗi; 100% → lưu được | T3, T4 |
| S-211 sáu dòng, không có Trái phiếu, chân thẻ | T2, T5 |
| Tắt / bật nhóm Vàng | T2, T6 |
| Nhóm "Tiền điện tử" thêm dòng 0% | T2, T4 |
| Xoá tỷ trọng → chưa đặt | T3, T4 |
| Ẩn số tiền | T5 |
| Migration giữ dữ liệu; backup v1.0.0 restore được | T1, T6 |
| Cổng xanh, không log | mọi task |
| Kiểm S-211, S-212 trên máy, sáng / tối | T6 |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Số version database đụng với thay đổi schema khác làm cùng lúc | Trung bình | Kiểm `AHA_DATABASE_VERSION` trên `main` ngay trước T1; gộp vào migration của đợt đó nếu có. |
| `ReportsViewModel` vượt 200 dòng khi thêm thẻ thứ sáu | Trung bình | Theo Risk của F-102: tách ViewModel cho các thẻ không theo kỳ (F-106, F-108, F-109). |

## Open Questions

Không có. Các điểm tự điền đã được duyệt cùng spec.
</content>
</invoke>
