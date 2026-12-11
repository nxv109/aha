# Implementation Plan: Phase 2.0 — Phân tích danh mục (thứ tự giữa các chức năng)

**Trạng thái:** Đã duyệt 2026-12-11; chủ sản phẩm chọn theo đề xuất ở mọi Open Question.

Brief: [`docs/requirements/aha-portfolio-analytics/brief.md`](../../requirements/aha-portfolio-analytics/brief.md) · PRD: `Aha_Portfolio_Analytics_Phase_2.0_PRD_v1.0.md` · Bản mẫu: [`docs/design/prototype/README.md`](../../design/prototype/README.md) (phần Phase 2.0)

## Overview

File này chỉ nối 9 plan của Phase 2.0: thứ tự làm, cổng phát hành, và các quyết định dùng chung. Task chi tiết nằm trong plan của từng chức năng.

| Chức năng | Mức | Plan |
|---|---|---|
| F-101 Phạm vi danh mục và phân loại dòng tiền | Must | [`f-101-portfolio-scope`](../f-101-portfolio-scope/plan.md) |
| F-102 (+F-104) Kiếm được, chọn kỳ | Must | [`f-102-gain-split`](../f-102-gain-split/plan.md) |
| F-103 Hỏi nạp / rút trong cập nhật nhanh | Must | [`f-103-quick-update-prompts`](../f-103-quick-update-prompts/plan.md) |
| F-105 Trạng thái dữ liệu | Must | [`f-105-data-status`](../f-105-data-status/plan.md) |
| F-106 Lãi / lỗ theo tài sản | Should | [`f-106-holding-profit-loss`](../f-106-holding-profit-loss/plan.md) |
| F-107 XIRR | Should | [`f-107-xirr`](../f-107-xirr/plan.md) |
| F-108 Tỷ trọng mục tiêu | Could | [`f-108-target-allocation`](../f-108-target-allocation/plan.md) |
| F-109 Mức độ tập trung | Could | [`f-109-concentration`](../f-109-concentration/plan.md) |
| F-110 Danh mục và tiền đã bỏ vào | Could | [`f-110-portfolio-vs-contributed-chart`](../f-110-portfolio-vs-contributed-chart/plan.md) |

Phát hành khi đủ năm chức năng Must (F-101 → F-105). Should và Could làm sau, mỗi chức năng một PR.

## Quyết định dùng chung

- **Một nguồn số:** mọi chức năng đọc phạm vi, giá trị và dòng tiền qua `domain/portfolio` (F-101): `ObservePortfolioLedgerUseCase`, `PortfolioValue.on`, `PortfolioFlows.between`. Không chức năng nào đọc cờ nhóm hay truy vấn database theo ngày.
- **Một kỳ:** F-102, F-105, F-107, F-110 dùng cùng `AnalysisPeriod` do `ReportsViewModel` giữ (PD7). F-106, F-108, F-109 dùng giá trị hôm nay, không theo kỳ.
- **Một bộ dữ liệu test:** `PortfolioFixtureA` (F-101 T2) cho mọi plan.
- **Thứ tự thẻ S-202** (F-102): kỳ → 1 kiếm được (F-102) → 2 XIRR (F-107) → 3 biểu đồ (F-110) → 4 độ tin cậy (F-105) → 5 lãi / lỗ (F-106; trước đó là thẻ giá vốn F-014) → 6 tỷ trọng mục tiêu (F-108) → 7 tập trung (F-109) → 8 dòng tiền F-014. Mỗi thẻ là một `item` có `key`; thẻ chưa làm thì không có item.
- **`AffectedMetric`** (F-105) chỉ nêu chỉ số đã có. F-106, F-107, F-110 mỗi plan có bước thêm tên của mình.
- **Database:** F-101 lên v9 (chỉ đổi dữ liệu). F-108 lên v10 (bảng mới). Không chức năng nào khác đổi schema.
- **Làm trong worktree riêng** tách từ `upstream/main`, mỗi chức năng một nhánh `feat/f-1xx-…`, để checkout chính giữ nguyên việc đang dở.

## Dependencies

Mỗi dòng là một plan; "Blocked by" ghi task cụ thể của plan khác khi chỉ cần một phần.

| Wave | Plan | Blocked by | Parallel with |
|------|------|------------|---------------|
| 0 | F-101 | - | F-103 |
| 0 | F-103 | - (bước 5 của luồng nghiệm thu T9 cần F-102) | F-101, F-102 |
| 1 | F-102 | F-101 T2, T5 | F-103 |
| 2 | F-105 | F-102 T2, T4, T6, T7 | F-103 |
| 3 | Phát hành Phase 2.0 | F-101, F-102, F-103, F-105 | - |
| 4 | F-106 | F-101, F-105 | F-107, F-109 |
| 4 | F-107 | F-102, F-105 | F-106, F-109 |
| 4 | F-109 | F-101, F-102 | F-106, F-107 |
| 5 | F-110 | F-102, F-105 | F-108 |
| 5 | F-108 | F-101, F-102 | F-110 |

F-108 và F-110 đặt ở wave 5 chỉ để các PR chạm `ReportsViewModel` / `ReportsSection` không chồng nhau quá nhiều; về logic chúng chạy được ở wave 4.

Critical path: F-101 → F-102 → F-105 → Phát hành

## Checkpoint: Phát hành Phase 2.0

- [ ] F-101, F-102, F-103, F-105 đã merge; mọi Success Criteria của bốn spec có test hoặc đã kiểm trên máy.
- [ ] Cổng xanh trên `main`: `./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug :app:minifyReleaseWithR8`.
- [ ] Đo GS6 trên máy thật (100 tài sản, 120 ngày cập nhật, 5.000 giao dịch): S-201 và S-202 "Toàn bộ" ≤ 2 s (F-102 T9).
- [ ] Migration v8 → v9 chạy trên bản sao database thật của chủ sở hữu: chỉ cờ `real_estate` đổi; backup v1.0.0 restore được (F-101 T9).
- [ ] Đã kiểm quy ước "Tiền chờ đầu tư" (brief §10, PS9) trên dữ liệu thật và đếm cảnh báo F-105 (F-105 T5).
- [ ] Bản phát hành theo cách của `docs/plans/mvp-release/plan.md`.
- [ ] Chủ sở hữu duyệt trước khi phát hành.

## Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Nhiều plan cùng sửa `ReportsViewModel`, `ReportsSection`, `strings.xml` | Trung bình | Làm tuần tự theo bảng trên; rebase trước mỗi PR; tách ViewModel cho thẻ không theo kỳ khi `ReportsViewModel` vượt 200 dòng (F-102 Risk). |
| Việc pill controls (`AhaChoiceChip`, `AhaSegmentedSwitch`, sửa `LineChart`) và CR stepped-flows đang dở ở checkout chính | Trung bình | Không phụ thuộc vào chúng: F-102 dùng `FilterChip`, F-110 vẽ biểu đồ riêng, F-103 không dùng TX-S1. Rebase khi chúng merge. |
| Hiệu năng GS6 không đạt | Trung bình | Đo sớm bằng test JVM (F-102 T2); cache chỉ khi đo thấy không đạt và chủ sở hữu đồng ý (D-204). |

## Open Questions

**Đã chốt với chủ sản phẩm (2026-12-11),** chi tiết trong từng plan:
- F-101: CSV export đổi theo PS4.
- F-102: thẻ "Phần đầu tư" nằm ngay dưới "Tổng tài sản" trên S0.
- F-103: kết quả lượt cập nhật nhanh lưu vào `SavedStateHandle`.
- F-106: tài sản trong danh mục bỏ hai ô giá vốn ở khối thống kê của S7.
