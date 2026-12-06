# Spec: F-008 — Cảnh báo số liệu cũ

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-06 | Bản đầu, từ brief `docs/requirements/aha-wealth/brief.md` (rev 1, F-008, anti-goal "con số bị hiểu là giá hiện tại trong khi đã cũ"), PRD (FR-05, NFR-06), bản mẫu `Main.dc.html`, `AssetList.dc.html`, `AssetDetail.dc.html` / `AssetDetailStale.dc.html`, `Settings.dc.html`, và vòng hỏi đáp đợt B (D1–D5, chủ sản phẩm chấp nhận cả 5 khuyến nghị; vòng 1 Q8b xác nhận ngưỡng 35 / 365). Chủ sản phẩm đã duyệt 2026-12-06, kèm các điểm tự điền |

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất của app (brief §3).

**Vì sao:** theo D-1, giá trị hiện tại là mốc định giá gần nhất. Nếu lâu không cập nhật, con số trên màn hình trông như giá hôm nay nhưng thực ra đã cũ, đúng anti-goal của brief. F-008 đánh dấu tài sản nào đã quá ngưỡng của nhóm mình mà chưa có mốc mới, và cho biết bao nhiêu phần tổng tài sản đang dựa vào số cũ.

**User stories:**
- Là chủ sở hữu, mở Tổng quan tôi thấy "2 tài sản số liệu cũ · 4,6% tổng tài sản" và chạm để cập nhật luôn.
- Là chủ sở hữu, trong danh sách tài sản tôi thấy ngay khoản nào ghi "Số liệu cũ 38 ngày".
- Là chủ sở hữu, sổ đỏ và trái phiếu chỉ định giá mỗi năm một lần nên không bị đánh dấu cũ suốt.
- Là chủ sở hữu, tôi chỉnh ngưỡng của nhóm Cổ phiếu xuống 14 ngày vì tôi muốn theo sát hơn.

**Ngoài phạm vi spec này:**

| Phần | Để ở |
|---|---|
| Sắp xếp "Cập nhật lâu nhất", lọc theo trạng thái cũ | F-015 |
| Nhắc cập nhật bằng thông báo | F-021 (spec F-019) |
| Ẩn số tiền trên dải cảnh báo | F-009 (dải không có số tiền) |

## Dữ liệu

Thêm cột vào `asset_category`:

| Cột | Kiểu | Quy tắc |
|---|---|---|
| `stale_after_days` | INTEGER NOT NULL | Một trong 14, 35, 60, 90, 180, 365. Mặc định 35; `real_estate` và `bond` là 365 |

- Ngưỡng nằm trong database nên đi theo file backup (F-017).
- **Version:** cột được thêm ở version DB kế tiếp lúc làm (dự kiến v5, sau F-004 lên v4). Nếu bảng `app_setting` (F-019 / F-009) làm cùng đợt thì gộp hai thay đổi vào **một** lần đổi version. Migration ghi 365 cho `real_estate` và `bond`, 35 cho mọi nhóm khác, kể cả nhóm tự tạo. `DefaultCategorySeed` ghi đủ cột cho DB tạo mới.
- **Nhóm tự tạo (F-004)** lúc tạo nhận 35.
- **Mặc định** của từng nhóm (để "Đặt lại mặc định") nằm trong code: `DefaultStaleThresholds.of(categoryId)` trả 365 cho `real_estate` và `bond`, 35 cho mọi nhóm khác.

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| S1 | **Tuổi số liệu** của một tài sản = số ngày lịch từ `valuationDate` của mốc hiện tại (A8) đến hôm nay, theo múi giờ máy. Mốc ghi hôm nay thì tuổi là 0. |
| S2 | **Số liệu cũ** khi tài sản `TRACKED` và tuổi **lớn hơn** `stale_after_days` của nhóm nó. Ngưỡng 35 thì ngày thứ 36 mới có dấu. Tài sản `STOPPED` không bao giờ bị coi là cũ. |
| S3 | Thêm một mốc mới hơn (F-006), hoặc lưu cập nhật nhanh có dòng đó (kể cả "Không đổi", vì F-005 U10 ghi mốc mới cùng giá trị) thì tuổi tính lại từ mốc mới. Thêm mốc **cũ hơn** mốc hiện tại thì không đổi tuổi. |
| S4 | **Tổng hợp cho S0:** `n` = số tài sản cũ; giá trị cũ = Σ giá trị hiện tại của các tài sản cũ; % = giá trị cũ ÷ tổng tài sản (D1 của F-007), dùng `SharePercent` (1 chữ số thập phân, half-up). Tổng tài sản bằng 0 thì % là 0,0. `n = 0` thì không có dải cảnh báo. |
| S5 | **Đổi ngưỡng** chỉ nhận một giá trị trong {14, 35, 60, 90, 180, 365}. Đổi xong, mọi dấu và dải cảnh báo tính lại ngay (`Flow`). Nhóm mặc định và nhóm tự tạo đều đổi được. Nhóm đã lưu trữ không hiện trong màn ngưỡng nhưng vẫn giữ giá trị. |
| S6 | **Đặt lại mặc định** đưa mọi nhóm, kể cả nhóm đã lưu trữ, về `DefaultStaleThresholds.of`, sau khi hỏi xác nhận. |
| S7 | "Hôm nay" lấy qua `Clock` + `ZoneId` inject được. Sang ngày mới khi app đang mở thì lần phát dữ liệu kế tiếp (mở lại màn, dữ liệu đổi) tính theo ngày mới. Không cần hẹn giờ lúc nửa đêm. |

## Màn hình

Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Dấu và dải dùng màu `warning` của `AhaTheme.extendedColors`, kèm biểu tượng cảnh báo để không chỉ dựa vào màu. Chữ dùng "số liệu cũ" của brief thay cho "giá cũ" của bản mẫu.

**Dấu trên dòng tài sản** ở S4 (danh sách, F-002), S8 (tài sản theo nhóm, F-007), danh sách tài sản trong S3 (chi tiết nền tảng, F-001) và dòng của màn cập nhật nhanh (F-005). Bản mẫu: `AssetList.dc.html`.
- Thêm một dòng dưới dòng phụ hiện có: biểu tượng cảnh báo nhỏ + "Số liệu cũ {N} ngày", chữ nhỏ (`labelSmall` hoặc tương đương), màu `warning`.
- Trình đọc màn hình đọc dòng này trong cùng nhãn của dòng tài sản.

**Dải ở S7 — Chi tiết tài sản.** Bản mẫu: `AssetDetailStale.dc.html`.
- Một thẻ viền `warning` ngay dưới khối giá trị (trên nút "Cập nhật giá" của F-006): tiêu đề "Số liệu đã cũ {N} ngày", nội dung "Giá trị đang hiển thị có thể khác giá thị trường. Cập nhật để số liệu đáng tin hơn."
- Không có nút riêng: nút "Cập nhật giá" / "Cập nhật giá trị" của F-006 nằm ngay dưới.
- Chỉ khi S2 đúng (tài sản đã ngừng theo dõi thì không có).

**Dải ở S0 — Tổng quan.** Bản mẫu: `Main.dc.html` (dải "2 tài sản chưa cập nhật giá…").
- Nằm ngay dưới thẻ Tổng tài sản, trên thẻ biểu đồ (F-010) và thẻ Phân bổ. Rộng hết hàng, nền nhạt theo `warning`, bo `AhaRadius.card`.
- Nội dung: biểu tượng cảnh báo, "**{n} tài sản** số liệu cũ · {x,x}% tổng tài sản", mũi tên bên phải.
- Chạm cả dải → màn cập nhật nhanh (route `quick-update` của F-005). Nhãn cho trình đọc màn hình: "{n} tài sản số liệu cũ, {x,x} phần trăm tổng tài sản. Mở cập nhật nhanh".
- Không có tài sản cũ → không có dải, không để chỗ trống.

**S-T1 — Ngưỡng số liệu cũ** (route `settings/stale-thresholds`, mở từ dòng "Ngưỡng số liệu cũ" trong Cài đặt, F-019). Không có bản mẫu theo nhóm (bản mẫu chỉ có một ngưỡng chung "Cảnh báo giá cũ sau"): dựng bằng thành phần của S-S1.
- Thanh trên: quay lại, tiêu đề "Ngưỡng số liệu cũ".
- Dòng giải thích: "Tài sản chưa có mốc định giá mới quá số ngày này sẽ được đánh dấu số liệu cũ."
- Một thẻ, mỗi nhóm đang hoạt động một dòng theo `sortOrder` (nhóm mặc định rồi đến nhóm tự tạo): tên nhóm, bên phải "{N} ngày" và mũi tên.
- Chạm dòng → hộp thoại, tiêu đề là tên nhóm, chọn một: "14 ngày" / "35 ngày" / "60 ngày" / "90 ngày" / "180 ngày" / "365 ngày"; lựa chọn bằng mặc định của nhóm có thêm " (mặc định)". Nút "Huỷ" / "Lưu".
- Nút chữ "Đặt lại mặc định" dưới thẻ → hộp thoại "Đặt lại tất cả ngưỡng?" / "Mọi nhóm về 35 ngày, riêng Bất động sản và Trái phiếu về 365 ngày." · "Huỷ" / "Đặt lại" → snackbar "Đã đặt lại ngưỡng mặc định".

## Tech Stack

Như spec F-001. Không thêm thư viện.

## Commands

```
Build debug:       ./gradlew assembleDebug
Install debug:     ./gradlew installDebug
Format fix:        ./gradlew spotlessApply
Cổng trước commit: ./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug
```

## Project Structure

```
app/src/main/java/com/aha/wealth/
  domain/stale/                  → StaleRule (S1, S2), DefaultStaleThresholds, StaleSummary (S4),
                                   ObserveStaleThresholdsUseCase, SetStaleThresholdUseCase, ResetStaleThresholdsUseCase
  domain/asset/                  → AssetCategory thêm staleAfterDays; AssetWithValue (hoặc lớp hiển thị) mang staleDays: Int?
  data/asset/                    → AssetCategoryEntity thêm cột, AssetCategoryDao cập nhật ngưỡng
  core/database/                 → AhaDatabase version mới, Migration, DefaultCategorySeed, schema
  presentation/stale/            → StaleBadge (dấu trên dòng), StaleBanner (S7), StaleSummaryBanner (S0)
  presentation/settings/stale/   → StaleThresholdsScreen (S-T1), ViewModel
```

Các màn S4, S8, S3, S7, S0 và cập nhật nhanh chỉ thêm composable dùng chung ở `presentation/stale/`, không tự tính tuổi. Mỗi file code dưới 200 dòng.

## Code Style

Như spec F-001 và F-002: quy tắc trong `domain`, ViewModel phát một `StateFlow<UiState>`.

```kotlin
object StaleRule {
    /** S1 + S2: days past the valuation date when the asset is stale, or null when it is not. */
    fun staleDays(asset: Asset, currentDate: LocalDate, thresholdDays: Int, today: LocalDate): Int? {
        if (asset.status != AssetStatus.TRACKED) return null
        val age = ChronoUnit.DAYS.between(currentDate, today).toInt()
        return age.takeIf { it > thresholdDays }
    }
}
```

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, đồng hồ giả | S2 ở biên (35/36 ngày, 365/366 cho `bond`), `STOPPED` không cũ, mốc hôm nay tuổi 0; S3 mốc cũ hơn không đổi tuổi; S4 % half-up (60.000.000 / 1.318.500.000 → 4,6%), tổng 0, `n = 0`; S5 giá trị ngoài danh sách bị từ chối; S6 về đúng mặc định cả nhóm đã lưu trữ |
| DAO / Migration | Room trên Robolectric, `MigrationTestHelper` | Migration ghi 365 cho `real_estate`, `bond`, 35 cho nhóm khác và nhóm tự tạo có sẵn; DB tạo mới có đủ cột; cập nhật ngưỡng phát lại `Flow` |
| ViewModel | coroutines-test, Turbine | S0 có / không có dải; S7 có dải khi cũ; S-T1 đổi ngưỡng → dấu tính lại |
| UI | Compose UI Test trên Robolectric | Dấu "Số liệu cũ {N} ngày" trên dòng S4; dải S7 đúng chữ; dải S0 đúng chữ và nhãn cho trình đọc màn hình; S-T1 đủ nhóm, hộp thoại có "(mặc định)" |
| Luồng (Hilt) | `@HiltAndroidTest` + `createAndroidComposeRule<MainActivity>` | Tài sản có mốc 38 ngày trước → dải S0 → chạm → màn cập nhật nhanh; thêm mốc hôm nay ở S7 → dấu và dải biến mất |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain` và `data`: ≥ 90% dòng, ≥ 80% nhánh.

## Boundaries

- **Always:** như F-001 và F-002 · tuổi và tổng hợp tính trong `domain` · "hôm nay" qua `Clock` + `ZoneId` · dấu luôn có biểu tượng kèm màu.
- **Ask first:** thêm giá trị ngưỡng ngoài danh sách · đổi cách tính tuổi (ví dụ tính theo giờ) · thêm thư viện.
- **Never:** như F-001 và F-002 · đánh dấu tài sản đã ngừng theo dõi · tự tạo mốc định giá để "làm mới" số liệu · gọi là "giá cũ" ở chỗ này nhưng "số liệu cũ" ở chỗ khác.

## Success Criteria

Dữ liệu mẫu (hôm nay 05/12/2026, dựng trong test):

| Tài sản | Nhóm | Giá trị | Mốc hiện tại | Tuổi |
|---|---|---|---|---|
| Sổ tiết kiệm 12 tháng | Tiền gửi | 200.000.000 ₫ | 01/12/2026 | 4 |
| Quỹ trái phiếu D | Quỹ mở | 60.000.000 ₫ | 28/10/2026 | 38 |
| Trái phiếu E | Trái phiếu | 75.000.000 ₫ | 20/10/2026 | 46 |
| FPT | Cổ phiếu | 85.000.000 ₫ | 05/12/2026 | 0 |

- [x] Chỉ "Quỹ trái phiếu D" có dấu "Số liệu cũ 38 ngày" ở S4; "Trái phiếu E" không có (ngưỡng 365). Test: `ObserveAssetsUseCaseTest.onlyAnAssetOlderThanItsGroupsThresholdIsStale`, `AssetListScreenTest`.
- [x] S0 có dải "1 tài sản số liệu cũ · 14,3% tổng tài sản" (60 / 420 triệu); chạm → màn cập nhật nhanh. Test: `ObserveDashboardUseCaseTest.theF008SampleHasOneStaleAssetWorthItsShareOfTheTotal`, `DashboardScreenTest`, `DashboardFlowTest.aStaleAssetBringsTheBannerToTheOverviewAndItOpensTheQuickUpdate`.
- [x] S7 của "Quỹ trái phiếu D" có "Số liệu đã cũ 38 ngày" và câu nội dung; S7 của FPT không có. Test: `AssetDetailScreenTest.aStaleAssetShowsTheStaleBannerAboveTheUpdateButton`, `AssetDetailScreenTest.anAssetThatIsNotStaleHasNoStaleBanner`, `ObserveAssetDetailUseCaseTest`.
- [x] Ở S-T1 đổi Trái phiếu thành 35 ngày → "Trái phiếu E" có dấu "Số liệu cũ 46 ngày", dải S0 thành "2 tài sản … 32,1%". Test: `StaleDataFlowTest.bondsAt35DaysMarkTheBondAndResetBringsTheSampleBack`.
- [x] "Đặt lại mặc định" → Trái phiếu về 365, dải về như cũ. Test: `StaleDataFlowTest.bondsAt35DaysMarkTheBondAndResetBringsTheSampleBack`, `StaleThresholdUseCasesTest.resetBringsEveryGroupBackToItsDefaultArchivedOnesIncluded`.
- [x] Thêm mốc hôm nay cho "Quỹ trái phiếu D" → mọi dấu và dải biến mất. Test: `StaleDataFlowTest.aValuationOfTodayOnTheDetailClearsTheMarkAndTheBanner`.
- [x] Lưu cập nhật nhanh với "Không đổi" ở "Quỹ trái phiếu D" → dấu biến mất. Test: `StaleDataFlowTest.anUnchangedFundInTheQuickUpdateIsNoLongerStale`.
- [x] Ngừng theo dõi "Quỹ trái phiếu D" → không còn dấu, dải biến mất. Test: `StaleDataFlowTest.stoppingTheFundRemovesItsMarkAndTheBanner`.
- [x] Nhóm tự tạo mới (F-004) hiện ở S-T1 với 35 ngày. Test: `CreateCategoryUseCaseTest`, `StaleThresholdUseCasesTest.theListHasEveryActiveGroupBySortOrderWithItsThresholdAndDefault`, `StaleThresholdsViewModelTest.theListHasEveryActiveGroupBySortOrder`.
- [x] Database lên version mới, có migration, schema và test migration. Version 5, `Migration4To5`, `app/schemas/.../5.json`. Test: `Migration4To5Test`.
- [x] Cổng (spotless, test, Kover, lint, build) xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh. 701 test, dòng 99,1 %, nhánh 94,1 %.
- [x] Đã kiểm trên máy thật ở chế độ sáng và tối (bản mẫu là HTML; S-T1 không có bản mẫu). Kiểm ngày 2026-12-06, cả cỡ chữ 2.0.

## Open Questions

**Đã chốt trong vòng hỏi đáp (2026-12-06), lệch bản mẫu:**
1. Ngưỡng theo từng nhóm (35, riêng Bất động sản / Trái phiếu 365), lưu ở cột `stale_after_days`; bản mẫu có một ngưỡng chung 30 ngày với lựa chọn 7/14/30/60.
2. Lựa chọn ngưỡng 14 / 35 / 60 / 90 / 180 / 365 và nút "Đặt lại mặc định".
3. "Cũ" khi tuổi **lớn hơn** ngưỡng.
4. Dải S0 ghi cả số tài sản và % tổng tài sản (bản mẫu chỉ có số tài sản), chạm mở cập nhật nhanh.
5. Chữ "Số liệu cũ" thay "Giá cũ".

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-06:**
1. Câu chữ của S-T1, hộp thoại đặt lại, snackbar, nhãn cho trình đọc màn hình của dải S0.
2. Vị trí dải S0: dưới thẻ Tổng tài sản, trên thẻ biểu đồ.
3. Dải S7 không có nút riêng vì nút cập nhật của F-006 ở ngay dưới.
4. "Đặt lại mặc định" áp cả nhóm đã lưu trữ.

**Phụ thuộc:** S0 của F-007 (nhánh `feat/f-007-dashboard`); màn cập nhật nhanh của F-005; S-T1 cần màn Cài đặt (F-019); nhóm tự tạo (F-004).
