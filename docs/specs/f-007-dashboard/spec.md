# Spec: F-007 — Dashboard (Tổng quan)

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-06 | Bản đầu, từ brief `docs/requirements/aha-wealth/brief.md` (rev 1), bản mẫu `Main.dc.html` và vòng hỏi đáp F-007 (11 câu, chủ sản phẩm chấp nhận cả 11 khuyến nghị). Chủ sản phẩm đã duyệt 2026-12-06, kèm năm điểm tự điền |
| 2 | 2026-12-06 | Cập nhật theo code sau F-004, F-005, F-006 và brief rev 2: database version 4; nhóm tự tạo (F-004) có trong phân bổ; thêm dòng "thay đổi so với lần cập nhật nhanh trước" (D7), vì spec F-005 đã để phần này cho F-007; nhãn luôn là "Tổng tài sản" (Q-001 = B). Chủ sản phẩm đã duyệt 2026-12-06, kèm ba điểm mới ở Open Questions |

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất của app (brief §3).

**Vì sao:** mục tiêu đầu tiên của brief là "mở app là nắm ngay tình hình tài sản, không phải đi gom số". Tab Tổng quan đang là màn "Sắp có". F-007 thay nó bằng tổng tài sản, ngày số liệu mới nhất và phân bổ theo nhóm / nền tảng. Chạm vào con số nào cũng mở ra danh sách tài sản tạo nên con số đó (luồng "Xem nhanh", brief §4.3).

**Phạm vi spec này:**
- **S0 — Tổng quan:** thẻ "Tổng tài sản" kèm dòng thay đổi so với lần cập nhật nhanh trước và ngày cập nhật gần nhất, thẻ "Phân bổ tài sản" có hai tab Nhóm / Nền tảng, nút nổi "Thêm tài sản", trạng thái trống.
- **S8 — Tài sản theo nhóm:** danh sách tài sản đang theo dõi của một nhóm, mở từ dòng nhóm ở S0.
- **Nối với màn đã có:** chạm tổng tài sản thì mở tab Tài sản ở mục "Tài sản"; chạm dòng nền tảng thì mở S3 (F-001); nút nổi mở S5 (F-002).

**User stories:**
- Là chủ sở hữu, tôi mở app và thấy ngay "Tổng tài sản 315.000.000 ₫ · Cập nhật 05/12/2026".
- Là chủ sở hữu, cập nhật nhanh xong tôi thấy tổng tài sản đã đổi bao nhiêu so với trước lần cập nhật đó.
- Là chủ sở hữu, tôi xem tiền đang nằm ở nhóm nào (Tiền gửi 63,5%, Cổ phiếu 27,0%...) và ở nền tảng nào.
- Là chủ sở hữu, tôi chạm "Tiền gửi" để xem những khoản tạo nên con số đó, rồi chạm tiếp để vào chi tiết một khoản.
- Là chủ sở hữu, tôi thêm tài sản ngay từ Tổng quan.

**Ngoài phạm vi spec này** (bản mẫu có, để chức năng khác):

| Phần | Để ở |
|---|---|
| "Tài sản ròng", "Tổng nợ" | Không làm: F-025 là Won't (Q-001 = B). Thẻ luôn ghi "Tổng tài sản" |
| Dòng thay đổi "trong 30 ngày" của bản mẫu | Thay bằng D7 (brief F-007: so với lần cập nhật nhanh trước) |
| Nút mở màn Cập nhật nhanh trên S0 | Dải số liệu cũ của F-008 mở màn này; nút ở tab Tài sản (F-005) giữ nguyên |
| Thẻ biểu đồ "Biến động", chọn kỳ 1T/3T/1N/Tất cả | F-010 |
| Dải "N tài sản chưa cập nhật giá...", % giá trị là số liệu cũ | F-008 |
| Nút mắt "Ẩn số tiền" | F-009 (mọi số tiền vẫn đi qua `MoneyText`) |
| Nút Cài đặt trên thanh trên | F-019 |
| Tab "Mục tiêu" trong Phân bổ tài sản | F-012 |
| Sheet "Thêm mới" có "Ghi giao dịch" | F-013 |

## Dữ liệu

**Không đổi database.** Database vẫn ở version 4 (sau F-005 và F-004). Mọi số liệu tính từ các bảng có sẵn `asset`, `valuation`, `platform`, `asset_category`, `quick_update`, qua `AssetRepository`, `PlatformRepository`, `AssetCategoryRepository` và `QuickUpdateRepository`.

Thêm hai truy vấn đọc, không thêm bảng, cột hay index:
- Lượt cập nhật nhanh gần nhất: `valuation_date` lớn nhất, bằng nhau thì `saved_at` lớn nhất (`Flow`, có thể `null`).
- Giá trị của mọi tài sản tại một ngày `t`: với mỗi tài sản, mốc có `valuation_date` lớn nhất ≤ `t` (bằng nhau thì `created_at` lớn hơn, như A8), kèm `status` và `stopped_at` của tài sản. Cùng kiểu với truy vấn giá trị hiện tại, nên dùng được index `(asset_id, valuation_date)`.

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| D1 | Tổng tài sản = tổng giá trị hiện tại (A8) của mọi tài sản `TRACKED`, giống A9 của F-002. Nhãn luôn là "Tổng tài sản", không gọi là "tài sản ròng" khi chưa có nợ |
| D2 | Ngày cập nhật gần nhất = `valuationDate` lớn nhất trong các mốc hiện tại của tài sản `TRACKED`. Chỉ hiện ngày (mốc định giá không lưu giờ). Tài sản đã ngừng theo dõi không tính |
| D3 | Phân bổ theo nhóm: gom tài sản `TRACKED` theo `categoryId`, gồm cả nhóm tự tạo (F-004). Mỗi phần có tổng, số tài sản và % trên D1 (`SharePercent`, 1 chữ số thập phân, half-up). Xếp theo tổng giảm dần; bằng nhau thì theo `sortOrder` của nhóm. Nhóm không có tài sản đang theo dõi thì không hiện |
| D4 | Phân bổ theo nền tảng: gom tài sản `TRACKED` theo `platformId`. Mỗi phần có tổng, số tài sản, % trên D1 và danh sách nhóm của nó (theo giá trị giảm dần, như `PlatformHoldings.categories` của S1). Xếp theo tổng giảm dần; bằng nhau thì theo tên (`Collator` tiếng Việt). Nền tảng không có tài sản đang theo dõi thì không hiện |
| D5 | Các % được làm tròn riêng từng phần, nên tổng có thể lệch 100,0% một chút. Không ép cho đủ 100 |
| D6 | Mọi phép tổng hợp chạy ngoài luồng giao diện, trên dispatcher nền inject được (test thay bằng dispatcher test). Số liệu là `Flow`: dữ liệu đổi (thêm, sửa, ngừng, mở lại, xoá tài sản; thêm, sửa, xoá mốc; lưu cập nhật nhanh) thì S0 và S8 tự cập nhật |
| D7 | **Thay đổi so với lần cập nhật nhanh trước.** Gọi `Q` là lượt cập nhật nhanh gần nhất, `b` là ngày ngay trước `Q.valuationDate`. Tổng so sánh `B` = giá trị tại ngày `b` theo W3, W4 của spec F-010: cộng, trên các tài sản có mốc ≤ `b` và không phải (`STOPPED` và ngày của `stopped_at` ≤ `b`), giá trị của mốc gần nhất ≤ `b`. Thay đổi = D1 − `B`. % = thay đổi ÷ `B` (`SharePercent`, 1 chữ số thập phân, half-up). Không hiện dòng khi chưa có lượt cập nhật nhanh nào, hoặc không có tài sản nào được tính tại `b`. Thay đổi bằng 0 thì "Không đổi". Gọi là "thay đổi", không gọi "lãi" (D-1 của brief) |

## Màn hình

Câu chữ lấy từ bản mẫu `Main.dc.html`, đổi "Tài khoản" thành **"Nền tảng"**. Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Thẻ truyền `AhaRadius.card`. Biểu đồ vẽ trên `surface` (token §3).

**S0 — Tổng quan** (tab Tổng quan, thay "Sắp có"). Bản mẫu: `Main.dc.html`.
- **Thanh trên:** chữ "aha" và dấu "." màu `accentText`. Không có nút nào khác (Q9).
- **Thẻ Tổng tài sản:** nhãn "Tổng tài sản", số tiền D1 (`MoneyText`, `AmountHero`), rồi dòng thay đổi D7, rồi dòng "Cập nhật dd/MM/yyyy" (D2, `onSurfaceVariant`).
  - Dòng thay đổi: "▲ +5.000.000 ₫ (+1,6%)" màu `gain` hoặc "▼ −80.000.000 ₫ (−25,8%)" màu `loss`, theo sau là "so với trước lần cập nhật nhanh dd/MM/yyyy" (`onSurfaceVariant`, ngày của `Q`). `B` bằng 0 thì bỏ phần %. Thay đổi bằng 0: "Không đổi so với trước lần cập nhật nhanh dd/MM/yyyy". Mũi tên và dấu đi kèm màu, nên không chỉ dựa vào màu. Số tiền đi qua `MoneyText`. Chạm cả thẻ thì chuyển sang tab Tài sản, **luôn ở mục "Tài sản"**, kể cả khi lần trước người dùng rời tab ở mục "Nền tảng" (Q5).
- **Thẻ Phân bổ tài sản:** tiêu đề "Phân bổ tài sản", nút chuyển hai tab **"Nhóm" | "Nền tảng"** (mặc định Nhóm).
  - **Tab Nhóm:** một thanh ngang chia phần theo tỉ lệ tổng của từng nhóm, mỗi phần mang màu `chart.*` của nhóm (nhóm tự tạo của F-004 dùng `chart.other`, qua `categoryColor`). Giữa các phần có khe `AhaSize.chartSegmentGap` màu `surface`. Phần nhỏ vẫn rộng tối thiểu `AhaSpace.xs` để còn thấy được. Thanh chỉ để trang trí, đọc màn hình bỏ qua nó; danh sách bên dưới là chú thích.
    Danh sách mỗi nhóm một dòng: chấm màu nhóm, tên nhóm, dòng phụ "{N} tài sản", bên phải là tổng (`MoneyText`) và "{x,x}%", rồi mũi tên. Chạm thì mở S8 của nhóm đó.
  - **Tab Nền tảng:** không có thanh chia phần, vì màu đi theo nhóm chứ không theo nền tảng (Q6). Mỗi nền tảng một dòng: biểu tượng loại nền tảng (`PlatformTypeIcon`), tên, dòng phụ "{N} tài sản · {các nhóm}" (tối đa 2 tên nhóm, còn nữa thì thêm "…", như S1), bên phải là tổng và "{x,x}%", rồi mũi tên. Chạm thì mở S3 của nền tảng đó.
  - Các dòng cách nhau bằng đường kẻ, cao tối thiểu `AhaSize.touchTarget`.
- **Nút nổi** "Thêm tài sản" (biểu tượng +, nhãn cho trình đọc màn hình "Thêm tài sản") mở S5. Lưu xong thì luồng thêm mở S7 như F-002; quay lại từ S7 thì về S0.
- **Trống** (không có tài sản `TRACKED` nào), thay cả hai thẻ (Q7):
  - Chưa có tài sản nào: "Chưa có tài sản nào" / "Thêm tài sản đầu tiên để thấy tổng tài sản của bạn."
  - Chỉ còn tài sản đã ngừng theo dõi: "Chưa có tài sản đang theo dõi" / cùng câu dưới.
  - Nút "Thêm tài sản đầu tiên" mở S5. Ở trạng thái trống không có nút nổi.
- **Đang tải:** khi dữ liệu đầu tiên chưa về, màn không hiện gì (không có vòng xoay, không loé lên trạng thái trống).

**S8 — Tài sản theo nhóm** (mở từ dòng nhóm ở S0). Không có bản mẫu: dựng bằng các thành phần đã có của S4.
- Thanh trên: nút quay lại, tiêu đề là tên nhóm.
- Đầu trang: tổng của nhóm (`MoneyText`, `AmountLarge`) và dòng "{N} tài sản · {x,x}% tổng tài sản".
- Danh sách tài sản `TRACKED` của nhóm: dòng giống S4 (tên; "{tên nền tảng} · {số lượng} {đơn vị}"; giá trị), xếp theo giá trị giảm dần, bằng nhau thì theo tên. Chạm thì mở S7.
- Không có nhóm "Đã ngừng theo dõi" và không có nút nổi.
- Nhóm không còn tài sản đang theo dõi (ví dụ vừa ngừng theo dõi khoản cuối ở S7 rồi quay lại): hiện "Nhóm này không còn tài sản đang theo dõi." thay danh sách, tổng là 0 ₫, không hiện %.

**Điều hướng:**
- Tab Tổng quan (`overview`) hiện S0.
- S8: `asset/category/{categoryId}`, cùng kiểu với các route trong `AssetRoutes`.
- Chạm tổng tài sản: chuyển sang tab Tài sản theo cách của thanh điều hướng dưới (giữ trạng thái các tab), kèm yêu cầu mở mục "Tài sản". Mục đang chọn của `AssetsTabScreen` phải nhận được yêu cầu đó từ bên ngoài.

## Tech Stack

Như spec F-001. **Không thêm thư viện:** thanh chia phần vẽ bằng Compose (`Row` với `weight` hoặc `Canvas`), không dùng thư viện biểu đồ.

## Commands

```
Build debug:       ./gradlew assembleDebug
Install debug:     ./gradlew installDebug
Format fix:        ./gradlew spotlessApply
Cổng trước commit: ./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug
```

Đọc độ phủ sau khi chạy `koverXmlReportDebug` (`koverVerifyDebug` không sinh lại file XML).

## Project Structure

Thêm vào cấu trúc của spec F-001 và F-002:

```
app/src/main/java/com/aha/wealth/
  core/common/                     → Qualifier @DefaultDispatcher và provider Dispatchers.Default trong CoreModule (D6)
  domain/dashboard/                → Dashboard, TotalChange, ObserveDashboardUseCase (D1–D7); dòng nền tảng dùng lại PlatformListItem
  data/asset/, data/quickupdate/   → hai truy vấn đọc của D7 (giá trị tại ngày t, lượt cập nhật nhanh gần nhất)
  presentation/dashboard/          → DashboardScreen, DashboardViewModel, AllocationCard, AllocationBar, DashboardEmpty
  presentation/asset/category/     → CategoryAssetsScreen, CategoryAssetsViewModel (S8), cạnh CategoryPickerScreen
  core/navigation/                 → AssetRoutes thêm route S8; AhaNavHost cắm S0 thay ComingSoonScreen cho OVERVIEW;
                                     cách báo AssetsTabScreen mở mục "Tài sản"
app/src/main/res/values/strings.xml → Chuỗi của S0, S8
```

`ComingSoonScreen` vẫn dùng cho tab Mục tiêu và Lịch sử. Hàng tài sản của S4 được tách ra để S8 dùng chung, không chép lại. Mỗi file code dưới 200 dòng.

## Code Style

Như spec F-001 và F-002: quy tắc nghiệp vụ trong `domain`, ViewModel phát một `StateFlow<UiState>`, màn hình không giữ trạng thái. Tổng hợp nằm trong use case, không nằm trong ViewModel hay DAO:

```kotlin
class ObserveDashboardUseCase @Inject constructor(
    private val assets: AssetRepository,
    private val platforms: PlatformRepository,
    @param:DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    // Phác hoạ; D7 ghép thêm lượt cập nhật nhanh gần nhất và giá trị tại ngày b.
    operator fun invoke(): Flow<Dashboard> =
        combine(assets.observeAll(), platforms.observeAll()) { all, platformList ->
            val tracked = all.filter { it.asset.status == AssetStatus.TRACKED }
            val total = tracked.sumOf { it.current.value }
            Dashboard(
                total = total,
                lastValuationDate = tracked.maxOfOrNull { it.current.valuationDate },
                byCategory = categorySharesOf(tracked, total),
                byPlatform = platformSharesOf(tracked, total, platformList),
                hasStoppedOnly = tracked.isEmpty() && all.isNotEmpty(),
            )
        }.flowOn(dispatcher)
}
```

- Số tiền và % là `BigDecimal` từ domain tới `MoneyText`; tỉ lệ độ rộng của thanh chia phần là phép tính hiển thị duy nhất được đổi sang `Float`, và chỉ ở tầng giao diện.
- Ngày hiển thị theo `dd/MM/yyyy`, định dạng ở tầng giao diện từ `LocalDate`.

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, coroutines-test, repository giả | D7: chưa có lượt nào thì không có dòng; tăng, giảm, không đổi; tài sản ngừng sau `b` vẫn tính vào `B`, ngừng trước hoặc đúng `b` thì không; tài sản chưa có mốc ≤ `b` không tính; `B` = 0 không có %; hai lượt cùng ngày lấy `saved_at` lớn hơn. D1 bỏ tài sản `STOPPED`; D2 lấy ngày lớn nhất, bỏ tài sản đã ngừng, `null` khi trống; D3 thứ tự theo tổng, bằng nhau theo `sortOrder`; D4 thứ tự, bằng nhau theo tên, danh sách nhóm của nền tảng; D5 % làm tròn half-up (ví dụ 15/315 → 4,8%); trống và "chỉ còn tài sản đã ngừng"; S8 lọc đúng nhóm |
| DAO | Room in-memory trên Robolectric | Bộ dữ liệu 100 tài sản × 120 mốc (20 nền tảng): giá trị hiện tại từng tài sản và D1 đúng; `EXPLAIN QUERY PLAN` của truy vấn giá trị hiện tại và truy vấn giá trị tại ngày `t` dùng index `(asset_id, valuation_date)`, không quét toàn bảng `valuation`. Giá trị tại ngày `t` lấy đúng mốc ≤ `t`; lượt cập nhật nhanh gần nhất theo ngày rồi `saved_at` |
| ViewModel | coroutines-test, Turbine | S0: đang tải → có dữ liệu, không phát trạng thái trống trước dữ liệu đầu; đổi tab giữ được qua `SavedStateHandle`. S8: nhóm mất hết tài sản thì sang trạng thái "không còn tài sản" |
| UI | Compose UI Test trên Robolectric | S0 trống (hai câu chữ); S0 có dữ liệu: tổng, dòng thay đổi tăng / giảm / không đổi / không có, "Cập nhật dd/MM/yyyy", dòng nhóm có "{N} tài sản" và %; chuyển tab Nền tảng thấy dòng phụ "{N} tài sản · {các nhóm}" và không có thanh chia phần; S8 có dữ liệu và trạng thái không còn tài sản |
| Luồng (Hilt) | `@HiltAndroidTest` + `createAndroidComposeRule<MainActivity>` | App mở vào S0; chạm tổng → tab Tài sản mục "Tài sản" (kể cả khi trước đó để ở "Nền tảng"); chạm nhóm → S8 → chạm tài sản → S7; chạm nền tảng → S3; nút nổi → S5 → lưu → quay lại về S0 với tổng mới; ngừng theo dõi một tài sản → S0 giảm đúng; lưu một lượt cập nhật nhanh → S0 có dòng thay đổi đúng |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain` và `data`: ≥ 90% dòng, ≥ 80% nhánh.
- Mock chỉ ở ranh giới (`Clock`, `IdGenerator`, dispatcher).
- Không có test bấm giờ trên JVM. Thời gian mở dashboard trên máy thật (≤ 2 s, NFR Performance) đo ở mốc nghiệm thu các chức năng Must (Q10).

## Boundaries

- **Always:** như F-001 và F-002 · mọi số tiền trên S0 và S8 đi qua `MoneyText` · tổng hợp nằm trong `domain`, có unit test · màu biểu đồ lấy từ `AhaTheme.extendedColors` theo nhóm.
- **Ask first:** bất kỳ thay đổi database nào, kể cả thêm index nếu query plan không đạt · thêm thư viện (kể cả thư viện biểu đồ) · thêm quyền Android · thêm phần nào của bản mẫu đang để cho chức năng khác (bảng "Ngoài phạm vi").
- **Never:** như F-001 và F-002 · gọi tổng là "tài sản ròng" hay gọi thay đổi là "lãi" · tô màu nền tảng bằng màu nhóm · hiện con số "thay đổi" nào khác D7 · ghi số tiền vào log.

## Success Criteria

Dữ liệu mẫu dùng trong các tiêu chí dưới (dựng trong test):

| Tài sản | Nhóm | Nền tảng | Giá trị | Ngày định giá |
|---|---|---|---|---|
| Sổ tiết kiệm 12 tháng | Tiền gửi | Vietcombank | 200.000.000 ₫ | 01/12/2026 |
| FPT (1.000 × 85.000) | Cổ phiếu | TCBS | 85.000.000 ₫ | 05/12/2026 |
| E1VFVN30 | ETF | TCBS | 15.000.000 ₫ | 03/12/2026 |
| Vàng nhẫn (2 chỉ × 7.500.000) | Vàng | Két nhà | 15.000.000 ₫ | 03/12/2026 |

FPT còn một mốc cũ 80.000.000 ₫ (1.000 × 80.000) ngày 01/12/2026. Mốc 05/12/2026 của FPT là của lượt cập nhật nhanh ngày 05/12/2026 (FPT sửa giá, ba khoản kia không động tới). Tổng tại 04/12/2026 là 310.000.000 ₫.

**Thẻ Tổng tài sản**
- [ ] S0 hiện "Tổng tài sản", "315.000.000 ₫", "▲ +5.000.000 ₫ (+1,6%) so với trước lần cập nhật nhanh 05/12/2026", "Cập nhật 05/12/2026". Không có chữ "Tài sản ròng", "Tổng nợ" hay "trong 30 ngày".
- [ ] Cùng dữ liệu nhưng chưa có lượt cập nhật nhanh nào (mốc 05/12 của FPT thêm ở S7) → không có dòng thay đổi.
- [ ] Từ tab Tài sản mở Cập nhật nhanh, lưu một lượt có thay đổi → quay về S0 thấy dòng thay đổi của lượt đó.
- [ ] Chạm thẻ → tab Tài sản ở mục "Tài sản", kể cả khi trước đó đã chọn mục "Nền tảng".

**Phân bổ**
- [ ] Tab Nhóm theo thứ tự: Tiền gửi 200.000.000 ₫ 63,5% · Cổ phiếu 85.000.000 ₫ 27,0% · Vàng 15.000.000 ₫ 4,8% · ETF 15.000.000 ₫ 4,8% (Vàng trước ETF vì `sortOrder`). Mỗi dòng có "1 tài sản". Có thanh chia phần 4 màu.
- [ ] Tab Nền tảng: Vietcombank 63,5% "1 tài sản · Tiền gửi" · TCBS 100.000.000 ₫ 31,7% "2 tài sản · Cổ phiếu, ETF" · Két nhà 4,8%. Không có thanh chia phần.
- [ ] Chỉ có hai tab "Nhóm" | "Nền tảng".
- [ ] Chạm "Tiền gửi" → S8 "Tiền gửi" với 200.000.000 ₫, "1 tài sản · 63,5% tổng tài sản" và dòng "Sổ tiết kiệm 12 tháng"; chạm dòng → S7.
- [ ] Chạm "TCBS" → S3 của TCBS.

**Cập nhật theo dữ liệu**
- [ ] Ngừng theo dõi FPT (hôm nay 06/12/2026) → S0 hiện 230.000.000 ₫, "▼ −80.000.000 ₫ (−25,8%) so với trước lần cập nhật nhanh 05/12/2026" và "Cập nhật 03/12/2026"; dòng Cổ phiếu biến mất; TCBS còn 15.000.000 ₫ "1 tài sản · ETF".
- [ ] Ngừng theo dõi Vàng nhẫn khi đang mở S8 "Vàng" (qua S7) rồi quay lại → "Nhóm này không còn tài sản đang theo dõi.", 0 ₫.
- [ ] Nút nổi → S5 → thêm một tài sản → quay lại từ S7 về S0, tổng tăng đúng giá trị tài sản mới.

**Trống**
- [ ] Cài mới → S0 hiện "Chưa có tài sản nào" và nút "Thêm tài sản đầu tiên"; không có nút nổi, không có thẻ phân bổ.
- [ ] Chỉ còn tài sản đã ngừng theo dõi → "Chưa có tài sản đang theo dõi".

**Chung**
- [ ] Test DAO trên 100 tài sản × 120 mốc xanh; query plan của cả hai truy vấn dùng index `(asset_id, valuation_date)`.
- [ ] Cổng (spotless, test, Kover, lint, build) xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.
- [ ] Không log số tiền; manifest vẫn không có `INTERNET`; database vẫn version 4.
- [ ] Đã kiểm trên máy thật ở chế độ sáng và tối, cả cỡ chữ hệ thống lớn (bản mẫu là HTML, không phải ảnh; S8 và trạng thái trống không có bản mẫu).

## Open Questions

**Tự điền, chủ sản phẩm đã duyệt 2026-12-06:**
1. Bố cục S8 (tổng, "{N} tài sản · {x,x}% tổng tài sản", danh sách như S4, không có mục đã ngừng) và câu "Nhóm này không còn tài sản đang theo dõi.".
2. Trạng thái trống không có nút nổi, vì đã có nút "Thêm tài sản đầu tiên".
3. Khi đang tải không hiện gì, để không loé lên trạng thái trống.
4. Tab Nhóm / Nền tảng được nhớ khi đi sang màn khác rồi quay lại; mở lại app thì về Nhóm.
5. Phần nhỏ của thanh chia phần rộng tối thiểu `AhaSpace.xs`, không thêm token mới.

**Rev 2, tự điền, chủ sản phẩm đã duyệt 2026-12-06:**
6. D7: tổng so sánh là tổng tài sản ngày ngay trước lượt cập nhật nhanh gần nhất (tính như W3, W4 của F-010), không phải "trong 30 ngày" như bản mẫu. Dùng được ngay sau lượt cập nhật nhanh đầu tiên.
7. Câu chữ dòng thay đổi "… so với trước lần cập nhật nhanh dd/MM/yyyy"; không hiện dòng khi chưa có lượt nào.
8. Dòng thay đổi không chạm riêng được: chạm cả thẻ vẫn mở tab Tài sản. F-007 không thêm nút Cập nhật nhanh trên S0 (spec F-005 ghi "F-007 sẽ mở cùng route"; lối vào từ S0 để dải số liệu cũ của F-008 làm).

**Thiết kế:** S8 và trạng thái trống của S0 chưa có trong bản mẫu. Spec chỉ mô tả hành vi; bản mẫu có thể bổ sung sau, khi đó cập nhật spec.

**Từ brief, chưa chặn spec này:**
- Q-001 (nợ): đã trả lời B, không theo dõi nợ; thẻ luôn là "Tổng tài sản".
- Q-002 (ngoại tệ): đã trả lời A, chỉ VND; D1 và D7 cộng thẳng.
