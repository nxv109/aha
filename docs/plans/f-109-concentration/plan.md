# Implementation Plan: F-109 — Mức độ tập trung

**Trạng thái:** Đã duyệt 2026-12-11; chủ sản phẩm chọn theo đề xuất ở mọi Open Question.

Spec: [`docs/specs/f-109-concentration/spec.md`](../../specs/f-109-concentration/spec.md) (rev 1, đã duyệt 2026-12-11) · Spec liên quan: [`f-101`](../../specs/f-101-portfolio-scope/spec.md) (PS1–PS3, audit), [`f-102`](../../specs/f-102-gain-split/spec.md) (S-202, thứ tự thẻ), [`f-001`](../../specs/f-001-platform-management/spec.md) (nền tảng, màn chi tiết), [`f-007`](../../specs/f-007-dashboard/spec.md) (D4, D5), [`f-108`](../../specs/f-108-target-allocation/spec.md) (S-211) · Plan trước: [`f-101`](../f-101-portfolio-scope/plan.md), [`f-102`](../f-102-gain-split/plan.md) · Thứ tự Phase 2.0: [`phase-2-0`](../phase-2-0/plan.md)

## Overview

Mức Could, làm sau khi phát hành F-101 → F-105. Thẻ S-213 "Mức độ tập trung" ở S-202 (vị trí 7):
- Số chính: "{k} tài sản lớn nhất chiếm {x,x}% danh mục", kèm thanh ngang.
- Danh sách k tài sản lớn nhất; danh sách theo nền tảng.
- Không theo kỳ đang chọn; dùng giá trị hôm nay.

Không đổi database, không thêm thư viện.

Thứ tự làm:
1. Phép tính (CN1–CN7).
2. Thẻ S-213 và chạm tài sản / nền tảng.
3. Nghiệm thu và kiểm trên máy.

## Hiện trạng repo (đã kiểm 2026-12-11 trên `upstream/main` 35546cf, cộng phần F-101, F-102 plan sẽ thêm)

- **Từ F-101 (plan):** `ObservePortfolioLedgerUseCase`, `PortfolioValue.on(ledger, today)` (tài sản thuộc danh mục được tính hôm nay, kèm giá trị). `LedgerAsset` có `name`, `platformId`, `categoryId`.
- **Nền tảng:** `PlatformRepository.observeAll(): Flow<List<Platform>>` (gồm nền tảng đã lưu trữ); màn chi tiết nền tảng `PlatformRoutes.detail(id)` (`core/navigation/PlatformRoutes.kt:22`).
- **Thứ tự theo tên:** S0 (F-007 D4) đã xếp nền tảng theo tổng rồi `Collator` vi-VN; dùng cùng cách tạo `Collator`.
- **`SharePercent.of`** (1 chữ số, HALF_UP).
- **Từ F-102 (plan):** `ReportsSection` có `key` từng thẻ; `ReportsActions.onOpenAsset` mở S7.

## Architecture Decisions

- **`domain/analytics/concentration`** (tên theo spec): `Concentration` (CN1–CN6: `Holding(asset, platformName, categoryId, value, share)`, `TopHoldings(items, share)`, `PlatformShare(platform, value, share)`, trạng thái CN-E1) và `ObserveConcentrationUseCase` (`combine` ledger và nền tảng, `@DefaultDispatcher`).
- **CN3 tính trên tổng giá trị của k tài sản**, không cộng % đã làm tròn; test dùng đúng ví dụ 96,5% / 96,4% của spec để bắt sai.
- **Thanh ngang** vẽ bằng `Box` theo theme (`primary` trên `surfaceVariant`), không dùng `LinearProgressIndicator` để khỏi có ngữ nghĩa "đang tải".
- **Chạm nền tảng** → `PlatformRoutes.detail(id)` qua `ReportsActions.onOpenPlatform`, `HistoryRoute`, `historyGraph`.
- **Mỗi file code dưới 200 dòng.**

## Dependencies

Phụ thuộc ngoài: F-101 T4 (giá trị hôm nay) cho T1; F-102 T3 (`ReportsSection`) cho T2.

| Wave | Task | Blocked by | Parallel with |
|------|------|------------|---------------|
| 0 | T1 Mức độ tập trung (CN1–CN7) | - | - |
| 1 | T2 Thẻ S-213 | T1 | - |
| 2 | T3 Nghiệm thu và kiểm trên máy | all | - |

Critical path: T1 → T2 → T3

## Task List

### Phase 1: Domain

#### Task 1: Mức độ tập trung (CN1–CN7)

**Description:** `domain/analytics/concentration/Concentration.kt`, `ObserveConcentrationUseCase.kt` (mới) như Architecture Decisions.

**Acceptance criteria:**
- [ ] Bộ A với nền tảng gán như spec: "5 … 96,5%" (393.250.000 ÷ 407.500.000); năm tài sản theo thứ tự Sổ A 51,5%, Vàng 14,7%, Quỹ C 14,2%, Sổ D 12,3%, Tiền chờ 3,7%; ABC không có. Nền tảng: Ngân hàng A 63,8%, Cất giữ tại nhà 14,7% (không gồm Căn hộ), Ứng dụng quỹ C 14,2%, Công ty CK B 7,2%; không có Vietcombank.
- [ ] Ngừng Sổ D, Tiền chờ, ABC → "3 … 100,0%".
- [ ] Biên: tài sản giá trị 0 tính 0%; bằng giá trị thì theo tên; < 5 tài sản; nền tảng đã lưu trữ vẫn có; danh mục trống / giá trị 0 → CN-E1. Đổi giá trị hoặc tắt công tắc nhóm → `Flow` phát lại.
- [ ] Độ phủ `domain/analytics/concentration` ≥ 90% / 80%.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.analytics.concentration.*"`; Kover; cổng đầy đủ.

**Blocked by:** None trong plan này (cần F-101 T4).

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/analytics/concentration/Concentration.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/analytics/concentration/ObserveConcentrationUseCase.kt` (mới)
- Test: `ConcentrationTest.kt`, `ObserveConcentrationUseCaseTest.kt` (mới)

**Estimated scope:** S.

### Checkpoint: Domain
- [ ] Cổng xanh; số của bộ A khớp spec.

### Phase 2: Màn hình

#### Task 2: Thẻ S-213

**Description:**
- `ConcentrationCard.kt` (mới): tiêu đề, dòng phụ; số chính "{k} tài sản lớn nhất chiếm" + "{x,x}% danh mục" (`AmountLarge`) + thanh; "Tài sản lớn nhất" (số thứ tự, tên, "{nền tảng} · {nhóm}", %, giá trị; chạm → S7); "Theo nền tảng" (tên, %, giá trị, thanh; chạm → chi tiết nền tảng); dòng trỏ sang "Theo nhóm…"; chân thẻ "Mô tả cấu trúc danh mục, không phải dự báo rủi ro."; CN-E1. Mô tả cho trình đọc màn hình theo spec (bỏ số tiền khi ẩn).
- `ReportsViewModel` gộp `ObserveConcentrationUseCase`; `ReportsSection` đặt thẻ ở vị trí 7; thêm `onOpenPlatform` vào `ReportsActions`, `HistoryRoute`, `historyGraph`.

**Acceptance criteria:**
- [ ] UI bộ A: số chính, năm dòng, bốn nền tảng đúng như spec.
- [ ] Chạm Sổ A gọi `onOpenAsset`; chạm Ngân hàng A gọi `onOpenPlatform`.
- [ ] Ẩn số tiền: % vẫn hiện, số tiền "•••". Đổi kỳ S-202 → thẻ không đổi.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.history.*"`; cổng đầy đủ.

**Blocked by:** T1.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/history/report/ConcentrationCard.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/history/report/ReportsViewModel.kt`, `ReportsSection.kt`
- `app/src/main/java/com/aha/wealth/presentation/history/HistoryRoute.kt`, `core/navigation/TransactionNavigation.kt`
- `app/src/main/res/values/strings.xml`
- Test: `ConcentrationCardTest.kt` (mới)

**Estimated scope:** M.

### Phase 3: Nghiệm thu

#### Task 3: Nghiệm thu và kiểm trên máy

**Description:**
- Test luồng (Hilt): S-213 chạm một tài sản → S7 của tài sản đó; chạm một nền tảng → màn chi tiết nền tảng.
- Kiểm trên máy thật, sáng và tối: số chính, hai danh sách, thanh, CN-E1, ẩn số tiền. Bật `stay awake` khi test, tắt khi xong; sao lưu DB trước, khôi phục sau.

**Acceptance criteria:**
- [ ] Luồng xanh; không thêm `Log.`.
- [ ] Mọi Success Criteria có test hoặc đã kiểm trên máy.

**Verification:** cổng đầy đủ; kiểm tay trên máy.

**Blocked by:** T1, T2.

**Files likely touched:**
- `app/src/test/java/com/aha/wealth/presentation/ConcentrationAcceptanceFlowTest.kt` (mới)
- `docs/plans/f-109-concentration/plan.md`

**Estimated scope:** S.

### Checkpoint: Xong
- [ ] Mọi Success Criteria của spec đã có test hoặc đã kiểm trên máy.
- [ ] Người dùng duyệt trước khi mở PR.

## Đối chiếu Success Criteria của spec

| Tiêu chí | Task |
|---|---|
| "5 tài sản lớn nhất chiếm 96,5%" (không phải 96,4%) | T1, T2 |
| Năm tài sản, ABC không có | T1, T2 |
| Bốn nền tảng, không có Vietcombank | T1, T2 |
| Ngừng ba tài sản → "3 … 100,0%" | T1 |
| Đổi kỳ → thẻ không đổi | T2 |
| Ẩn số tiền | T2 |
| Cổng xanh, không log | mọi task |
| Kiểm S-213 trên máy, sáng / tối | T3 |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Tên nền tảng dài làm vỡ dòng | Thấp | Một dòng, cắt bằng dấu ba chấm; kiểm ở T3. |
| `ReportsViewModel` vượt 200 dòng | Trung bình | Theo Risk của F-102 / F-108: tách ViewModel cho thẻ không theo kỳ. |

## Open Questions

Không có. Các điểm tự điền đã được duyệt cùng spec.
</content>
</invoke>
