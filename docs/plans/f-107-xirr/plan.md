# Implementation Plan: F-107 — Lợi nhuận bình quân năm (XIRR)

**Trạng thái:** Đã duyệt 2026-12-11; chủ sản phẩm chọn theo đề xuất ở mọi Open Question.

Spec: [`docs/specs/f-107-xirr/spec.md`](../../specs/f-107-xirr/spec.md) (rev 1, đã duyệt 2026-12-11) · Spec liên quan: [`f-101`](../../specs/f-101-portfolio-scope/spec.md) (PS3, PS8), [`f-102`](../../specs/f-102-gain-split/spec.md) (PD1–PD7, GS2, GS3, S-202), [`f-105`](../../specs/f-105-data-status/spec.md) (DS2, DS3, DS9) · Plan trước: [`f-102`](../f-102-gain-split/plan.md), [`f-105`](../f-105-data-status/plan.md) · Thứ tự Phase 2.0: [`phase-2-0`](../phase-2-0/plan.md)

## Overview

Mức Should, làm sau khi phát hành F-101 → F-105. Thẻ S-210 "Lợi nhuận bình quân năm (XIRR)" ở S-202 (vị trí 2, ngay dưới "Đầu tư kiếm được"), cùng kỳ với F-102:
- Có số: "{±x,x}% / năm" kèm câu "đã quy ra năm".
- "Chưa hiện" khi kỳ ngắn hơn 6 tháng.
- "Chưa tính được" kèm một trong ba lý do (một chiều, ngoài khoảng, nhiều nghiệm).

Không đổi database, không thêm thư viện. Đầu vào là `GainResult.Available` của F-102; bộ giải viết tay theo XR4.

Thứ tự làm:
1. Dòng tiền (XR2) và bộ giải (XR3–XR5), song song được; đối chiếu với `XIRR` của bảng tính.
2. Kết quả theo kỳ (XR1, XR8) và `Flow`.
3. Thẻ S-210.
4. Nghiệm thu và kiểm trên máy.

## Hiện trạng repo (đã kiểm 2026-12-11 trên `upstream/main` 35546cf, cộng phần F-101 → F-105 plan sẽ thêm)

- **Từ F-102 (plan):** `GainResult.Available(period, start, end, flows, …)` với `period.start` / `period.end` là ngày thật của mốc (sau khi cắt, PD2); `ObserveGainUseCase(choice)`; `ReportsViewModel` giữ kỳ; `ReportsSection` có `key` cho từng thẻ, chỗ trống ở vị trí 2.
- **Từ F-105 (plan):** `AffectedMetric` và danh sách ảnh hưởng của DS2, DS3 (hiện chỉ "Kiếm được").
- **Theme:** `AhaTheme.extendedColors.gain` / `.loss`, `AmountLarge`. Định dạng % hiện có (`AssetFormat.percent`) viết dấu phẩy thập phân; hàng nghìn "1.000" theo cách viết số của app.
- **Kiểm chứng trước đây (handoff 2026-12-11):** ví dụ 1 tính lại bằng Python (chia đôi) = 8,3443% / năm; ví dụ 2 có hai nghiệm 10% và 20%. **Chưa** so với `XIRR` của Excel / Google Sheets.

## Architecture Decisions

- **`domain/analytics/xirr`** (tên theo spec):
  - `DatedFlow(date, amount: Double)`.
  - `XirrCashFlows.of(gain: GainResult.Available): List<DatedFlow>` (XR2): −đầu kỳ ở s, nạp âm / rút dương ở ngày của chúng, +cuối kỳ ở e; gộp cùng ngày; bỏ ngày tổng 0. Cộng bằng `BigDecimal`, chỉ đổi sang `Double` ở cuối.
  - `XirrSolver.solve(flows): XirrOutcome` (XR3, XR4, XR5): lưới 4.001 điểm trên ln(1 + r) ∈ [ln 0,01; ln 11]; đếm khoảng đổi dấu, điểm NPV = 0 tính một nghiệm; một nghiệm thì chia đôi trên r tới độ rộng < 1e-10 (tối đa 200 vòng).
  - `XirrResult` (XR8): `Rate(period, rate, flowCount, method = "XIRR, năm 365 ngày")`, `NotShown(period)` (XR1), `Unavailable(period, gap: OneDirection | OutOfRange | ManyRoots)`.
  - `ObserveXirrUseCase(choice)` = `ObserveGainUseCase(choice).map { … }`; thẻ ẩn khi `GainResult.Unavailable`.
- **Đối chiếu với bảng tính (XR7):** ví dụ 1 và ít nhất hai dòng tiền khác nhập vào Google Sheets (hoặc LibreOffice Calc) `=XIRR(...)`; kết quả ghi vào test với sai số 0,01 điểm %. Người làm cần truy cập một bảng tính; nếu không có, dừng và nhờ chủ sở hữu chạy, không bỏ qua bước này.
- **`AffectedMetric.XIRR`** thêm vào DS2, DS3 (DS9 của F-105): "Ảnh hưởng: Kiếm được, Lợi nhuận bình quân năm."
- **Mỗi file code dưới 200 dòng.**

## Dependencies

Phụ thuộc ngoài: F-102 T2 (`GainResult`) cho T1 và T3; F-102 T3 (`ReportsSection`) cho T4.

| Wave | Task | Blocked by | Parallel with |
|------|------|------------|---------------|
| 0 | T1 Dòng tiền XIRR (XR2) | - | T2 |
| 0 | T2 Bộ giải và đối chiếu bảng tính (XR3–XR5, XR7) | - | T1 |
| 1 | T3 Kết quả theo kỳ và `Flow` (XR1, XR8) | T1, T2 | - |
| 2 | T4 Thẻ S-210 | T3 | - |
| 3 | T5 Nghiệm thu và kiểm trên máy | all | - |

Critical path: T2 → T3 → T4 → T5

## Task List

### Phase 1: Domain

#### Task 1: Dòng tiền XIRR (XR2)

**Description:** `domain/analytics/xirr/DatedFlow.kt`, `XirrCashFlows.kt` (mới) như Architecture Decisions.

**Acceptance criteria:**
- [ ] Ví dụ 1 dựng thành đúng năm dòng của bảng spec.
- [ ] Ví dụ 2: nạp 140.000.000 và cuối kỳ 8.000.000 gộp thành −132.000.000 ngày 01/01/2027.
- [ ] Biên: dấu nạp / rút; gộp vào ngày s và ngày e; bỏ ngày có tổng 0.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.analytics.xirr.*"`; cổng đầy đủ.

**Blocked by:** None trong plan này (cần F-102 T2).

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/analytics/xirr/DatedFlow.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/analytics/xirr/XirrCashFlows.kt` (mới)
- `app/src/test/java/com/aha/wealth/domain/analytics/xirr/XirrCashFlowsTest.kt` (mới)

**Estimated scope:** S.

#### Task 2: Bộ giải và đối chiếu bảng tính (XR3–XR5, XR7)

**Description:**
- `domain/analytics/xirr/XirrSolver.kt` (mới) theo XR4.
- Nhập ví dụ 1 và ít nhất hai dòng tiền khác (một nghiệm âm, một kỳ có nhiều khoản nạp / rút) vào Google Sheets hoặc LibreOffice Calc `=XIRR(...)`; ghi giá trị và công cụ dùng vào test và vào ghi chú task.

**Acceptance criteria:**
- [ ] Ví dụ 1 ra 8,3443% và lệch với `XIRR` của bảng tính ≤ 0,01 điểm %; hai dòng tiền thêm cũng vậy.
- [ ] Ví dụ 2 → `ManyRoots`. Mọi dòng cùng dấu → `OneDirection`. Nghiệm ngoài [−99%; +1.000%] → `OutOfRange`.
- [ ] Biên: nghiệm âm; nghiệm rơi đúng điểm lưới (đếm một lần).
- [ ] Độ phủ `domain/analytics/xirr` ≥ 90% / 80%.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.analytics.xirr.*"`; Kover; cổng đầy đủ.

**Blocked by:** None.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/analytics/xirr/XirrSolver.kt` (mới)
- `app/src/test/java/com/aha/wealth/domain/analytics/xirr/XirrSolverTest.kt` (mới)

**Estimated scope:** S.

#### Task 3: Kết quả theo kỳ và `Flow` (XR1, XR8)

**Description:**
- `domain/analytics/xirr/XirrResult.kt`, `ObserveXirrUseCase.kt` (mới): XR1 so `period.start.plusMonths(6)` với `period.end` (ngày thật của mốc); gọi T1, T2; đếm số khoản nạp / rút sau khi gộp (trừ dòng đầu và cuối kỳ).
- `AffectedMetric.XIRR` vào danh sách của DS2, DS3.

**Acceptance criteria:**
- [ ] Bộ A: mọi kỳ → `NotShown` ("Toàn bộ" là 10/10 → 10/12/2026).
- [ ] Biên 6 tháng: 31/08 + 6 tháng = 28/02; năm nhuận 29/02; kỳ "1 năm" bị cắt dùng ngày thật.
- [ ] Huỷ một khoản nạp → `Flow` phát số mới (Turbine). `GainResult.Unavailable` → không có kết quả (thẻ ẩn).
- [ ] Mục DS2 của bộ A ghi "Ảnh hưởng: Kiếm được, Lợi nhuận bình quân năm."

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.analytics.*"`; cổng đầy đủ.

**Blocked by:** T1, T2.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/domain/analytics/xirr/XirrResult.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/analytics/xirr/ObserveXirrUseCase.kt` (mới)
- `app/src/main/java/com/aha/wealth/domain/analytics/DataStatusRules.kt`
- Test: `ObserveXirrUseCaseTest.kt` (mới), `DataStatusRulesTest.kt`

**Estimated scope:** S.

### Checkpoint: Domain
- [ ] Cổng xanh; đối chiếu bảng tính đã ghi trong test.

### Phase 2: Màn hình

#### Task 4: Thẻ S-210

**Description:**
- `XirrCard.kt` (mới): tiêu đề; có số ("{±x,x}% / năm", `AmountLarge`, `gain` / `loss`, 0 thì "0,0% / năm" màu `onSurfaceVariant`), câu giải thích, dòng phụ "Tính từ: …{n} khoản nạp / rút theo ngày…" (n = 0 viết "giá trị đầu kỳ và giá trị cuối kỳ…"); "Chưa hiện" + câu; "Chưa tính được" + lý do a / b / c; mô tả cho trình đọc màn hình. Hàng nghìn của % dùng dấu chấm.
- `ReportsViewModel` gộp `ObserveXirrUseCase` cùng kỳ; `ReportsSection` đặt thẻ ở vị trí 2.

**Acceptance criteria:**
- [ ] Ví dụ 1: "+8,3% / năm", "… 3 khoản nạp / rút theo ngày …". Ví dụ 2: "Chưa tính được" lý do (c).
- [ ] Đổi kỳ 3 tháng ↔ 1 năm (dữ liệu đủ dài) → "Chưa hiện" ↔ có số.
- [ ] Thẻ ẩn khi F-102 chưa tính được; ẩn số tiền vẫn hiện %.

**Verification:** `./gradlew testDebugUnitTest --tests "com.aha.wealth.presentation.history.report.*"`; cổng đầy đủ.

**Blocked by:** T3.

**Files likely touched:**
- `app/src/main/java/com/aha/wealth/presentation/history/report/XirrCard.kt` (mới)
- `app/src/main/java/com/aha/wealth/presentation/history/report/ReportsViewModel.kt`, `ReportsSection.kt`
- `app/src/main/res/values/strings.xml`
- Test: `XirrCardTest.kt` (mới), `ReportsViewModelTest.kt`

**Estimated scope:** M.

### Phase 3: Nghiệm thu

#### Task 5: Nghiệm thu và kiểm trên máy

**Description:**
- Test luồng (Hilt): dữ liệu dài hơn 6 tháng dựng theo ví dụ 1 (mốc 10/01, 10/03, 10/06, 10/09, 10/12 và các giao dịch), chọn "1 năm" → "+8,3% / năm"; chọn "3 tháng" → "Chưa hiện".
- Kiểm trên máy thật, sáng và tối: có số, "Chưa hiện", "Chưa tính được". Bật `stay awake` khi test, tắt khi xong; sao lưu DB trước, khôi phục sau.

**Acceptance criteria:**
- [ ] Luồng xanh; mọi Success Criteria có test hoặc đã kiểm trên máy.

**Verification:** cổng đầy đủ; kiểm tay trên máy.

**Blocked by:** T1–T4.

**Files likely touched:**
- `app/src/test/java/com/aha/wealth/presentation/XirrAcceptanceFlowTest.kt` (mới)
- `docs/plans/f-107-xirr/plan.md`

**Estimated scope:** S.

### Checkpoint: Xong
- [ ] Mọi Success Criteria của spec đã có test hoặc đã kiểm trên máy.
- [ ] Người dùng duyệt trước khi mở PR.

## Đối chiếu Success Criteria của spec

| Tiêu chí | Task |
|---|---|
| Ví dụ 1 "+8,3% / năm", 3 khoản | T1, T2, T4, T5 |
| Ví dụ 2 lý do (c), kiếm được vẫn −2.000.000 | T2, T4 |
| Bộ A: mọi kỳ "Chưa hiện" | T3 |
| Kỳ "1 năm" bị cắt dùng ngày thật | T3 |
| Đầu kỳ 0, không nạp → lý do (a) | T2, T4 |
| Lệch bảng tính ≤ 0,01 điểm % | T2 |
| Cổng xanh, độ phủ | mọi task |
| Kiểm S-210 trên máy, sáng / tối | T5 |

## Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Không truy cập được bảng tính để đối chiếu | Trung bình | Dừng ở T2 và nhờ chủ sở hữu nhập ba dòng tiền vào Google Sheets; không tự ghi số của chính bộ giải làm "số Excel". |
| `Double` mất chính xác với số tiền lớn | Thấp | Gộp bằng `BigDecimal` trước, chỉ NPV chạy bằng `Double`; sai số yêu cầu 0,01 điểm %. |
| Hai nghiệm sát nhau hơn một bước lưới bị bỏ sót | Thấp | Đã chấp nhận trong spec (Open Question 2). |

## Open Questions

Không có. Các điểm tự điền đã được duyệt cùng spec.
</content>
</invoke>
