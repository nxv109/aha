# Spec: F-108 — Tỷ trọng mục tiêu và độ lệch

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-11 | Bản đầu. Nguồn: brief `docs/requirements/aha-portfolio-analytics/brief.md` (rev 1; F-108 Could, luồng §4.5, §8 "Gợi ý cân bằng lại"); PRD Phase 2.0 (FR-10); spec F-101, F-102, F-007 (D3, D5); bản mẫu S-211, S-212 trên canvas. Chủ sản phẩm đã duyệt 2026-12-11, kèm các điểm tự điền |

## Objective

**Người dùng:** chủ sở hữu (brief §3).

**Vì sao:** brief §1 ghi mục tiêu "có thì tốt": biết danh mục đang lệch bao nhiêu so với tỷ trọng mong muốn. Chủ sở hữu tự đặt % mục tiêu cho từng nhóm trong danh mục. App so với tỷ trọng thực tế và hiện độ lệch theo điểm %. Đây chỉ là theo dõi, không phải khuyến nghị mua hay bán (PRD FR-10, brief §8).

**User stories:**
- Là chủ sở hữu, tôi đặt Tiền gửi 50%, Cổ phiếu 20%, Quỹ mở 15%, Vàng 10%, ETF 5%. Tôi thấy Cổ phiếu đang thiếu 16,5 điểm %, xếp đầu danh sách.
- Là chủ sở hữu, tôi nhập tổng 105%, app không cho lưu và nói tôi cần bớt 5 điểm %.

**Màn hình** (canvas: <https://claude.ai/artifact/6ZQA7qLJ3UfUSeh2BEPgC1#page-phase-2>):

| Mã | Màn | Bản mẫu | Từ đâu → đi đâu |
|---|---|---|---|
| S-211 | Lịch sử › Báo cáo, thẻ "Tỷ trọng mục tiêu" | `S211TargetAllocation.dc.html` | "Sửa" / "Đặt tỷ trọng mục tiêu" → S-212 |
| S-212 | Đặt tỷ trọng mục tiêu (màn toàn trang) | `S212TargetAllocationEdit.dc.html` | "Lưu" hoặc quay lại → S-202 |

**Ngoài phạm vi:**

| Phần | Để ở đâu / lý do |
|---|---|
| Gợi ý mua / bán để cân bằng lại | Brief §8, PRD FR-10: chỉ theo dõi |
| Mục tiêu theo tài sản, theo nền tảng, theo ngành | PRD FR-10: chỉ theo nhóm (asset class) |
| Tỷ trọng mục tiêu theo kỳ, lịch sử độ lệch | Thẻ dùng giá trị hiện tại |
| Phân bổ theo nhóm không có mục tiêu | Đã có ở S0 (F-007 D3) |

## Dữ liệu

**Bảng mới `target_allocation`.** Database lên version kế tiếp lúc làm, có migration, file schema và test migration. Nếu cùng đợt với thay đổi khác thì gộp chung.

| Cột | Kiểu | Quy tắc |
|---|---|---|
| `category_id` | TEXT PK | FK → `asset_category.id`, `ON DELETE CASCADE` |
| `percent` | TEXT | Số nguyên 0–100 dạng chuỗi (TA2), đọc bằng `BigDecimal` |

- Chưa có dòng nào nghĩa là **chưa đặt**.
- Lưu S-212 thay toàn bộ bảng trong **một transaction**: xoá hết dòng cũ, rồi ghi một dòng cho mỗi nhóm hiện trên S-212, kể cả nhóm 0%.
- Bảng tự nằm trong file backup (F-017). Backup cũ không có bảng này thì restore xong là "chưa đặt".
- Xoá nhóm (G7 của F-004, chỉ khi nhóm chưa từng có tài sản) thì dòng của nó tự xoá theo.

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| TA1 | **Nhóm được đặt mục tiêu** là các nhóm thuộc danh mục (PS1 của F-101) đang `ACTIVE`, gồm cả nhóm chưa có tài sản. Nhóm đã lưu trữ không có tài sản đang theo dõi (G5 của F-004), nên luôn bị loại. Thứ tự theo `sortOrder`: nhóm có sẵn trước, nhóm tự tạo sau, như F-007 D3. |
| TA2 | **% mục tiêu** là số nguyên từ 0 đến 100. Ô để trống tính là 0. |
| TA3 | **Lưu** chỉ được khi tổng % mục tiêu của các nhóm ở TA1 đúng bằng 100. Lệch thì hiện lỗi TA-E1 và tắt nút "Lưu". |
| TA4 | **Tỷ trọng thực tế** của nhóm g = giá trị của g ÷ giá trị danh mục hôm nay. Giá trị danh mục hôm nay là PS3 của F-101 tại hôm nay; giá trị của g là phần của PS3 thuộc các tài sản trong g. Kết quả là `BigDecimal`. Hiển thị 1 chữ số thập phân, half-up (`SharePercent`). Giá trị danh mục bằng 0 thì thẻ hiện trạng thái TA-E3. Các % làm tròn riêng nên tổng có thể lệch 100,0% (F-007 D5). |
| TA5 | **Độ lệch** = tỷ trọng thực tế (chưa làm tròn) − mục tiêu, đơn vị điểm %, làm tròn 1 chữ số thập phân half-up khi hiển thị. Luôn có dấu: "+" là đang nhiều hơn mục tiêu, "−" là đang ít hơn. Bằng 0 thì hiện "0,0 điểm %". |
| TA6 | **Dòng hiện ở S-211:** nhóm ở TA1 có mục tiêu > 0 hoặc tỷ trọng thực tế > 0. Xếp theo \|độ lệch\| chưa làm tròn giảm dần; bằng nhau thì theo `sortOrder`. |
| TA7 | **Nhóm không có dòng mục tiêu** (nhóm mới tạo, hoặc vừa bật "Tính vào phần đầu tư" sau khi đã đặt) có mục tiêu 0%. |
| TA8 | **Mục tiêu của nhóm ra khỏi danh mục** (tắt công tắc, hoặc lưu trữ) bị bỏ qua khi tính, nhưng không bị xoá. Bật lại thì mục tiêu cũ quay lại. Khi tổng mục tiêu của các nhóm ở TA1 khác 100 (do TA7 hoặc TA8), S-211 vẫn tính độ lệch, kèm dòng cảnh báo TA-E2. |
| TA9 | Tính trong `domain`, Kotlin thuần, trên dispatcher nền, là `Flow`. Thay đổi giá trị, tài sản, công tắc nhóm hay mục tiêu thì thẻ tự cập nhật. Không theo kỳ đang chọn ở S-202 (PD7 của F-102 không áp dụng). |
| TA10 | Không log % mục tiêu hay số tiền. |

## Màn hình

Câu chữ lấy từ bản mẫu. Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Thẻ truyền `AhaRadius.card`, ô nhập truyền `AhaRadius.input`. Số tiền qua `MoneyText`. Khi ẩn số tiền (F-009), % và điểm % vẫn hiện.

**S-211 — Thẻ "Tỷ trọng mục tiêu"** (vị trí 6 trong thứ tự thẻ của S-202, F-102).
- Đầu thẻ: tiêu đề "Tỷ trọng mục tiêu"; nút chữ "Sửa" bên phải (chỉ khi đã đặt) mở S-212.
- Dòng phụ: "Dùng giá trị hiện tại, không theo kỳ đang chọn."
- **Đã đặt:**
  - Dòng giải thích: "Xếp theo độ lệch lớn nhất. Độ lệch = thực tế − mục tiêu."
  - Mỗi nhóm (TA6) một dòng: chấm màu nhóm, tên nhóm; bên phải "{±x,x} điểm %". Dòng con: "Thực tế {a,a}%" · "Mục tiêu {b}%". Có thể thêm thanh ngang hai lớp (thực tế và vạch mục tiêu) như bản mẫu.
  - Màu độ lệch: `onSurface` cho số, không dùng `gain` / `loss`, vì lệch không phải lãi / lỗ. Dấu "+" / "−" và chữ "điểm %" đủ để đọc mà không cần màu.
  - TA-E2 (khi tổng mục tiêu ≠ 100), dòng màu `warning` có biểu tượng: "Mục tiêu của các nhóm trong danh mục đang cộng lại {t}%, chưa đủ 100%. Sửa tỷ trọng mục tiêu để so cho đúng." Với t > 100 thì đổi "chưa đủ" thành "vượt".
  - Chân thẻ (`onSurfaceVariant`): "Chỉ để tham khảo, không phải khuyến nghị mua hay bán. Tính trên {giá trị danh mục} của danh mục."
- **Chưa đặt:** "Bạn chưa đặt tỷ trọng mong muốn cho từng nhóm. Đặt để xem danh mục đang lệch bao nhiêu." và nút viền "Đặt tỷ trọng mục tiêu" mở S-212.
- **TA-E3** (giá trị danh mục bằng 0 hoặc danh mục không có tài sản đang theo dõi): "Danh mục chưa có giá trị để so với mục tiêu." Nút "Sửa" vẫn còn.
- Mô tả cho trình đọc màn hình, mỗi dòng: "{nhóm}: thực tế {a} phần trăm, mục tiêu {b} phần trăm, {nhiều hơn | ít hơn} {x} điểm phần trăm".

**S-212 — Đặt tỷ trọng mục tiêu** (màn toàn trang, route `analytics/target-allocation`).
- Thanh trên: nút quay lại, tiêu đề "Tỷ trọng mục tiêu".
- Dòng giải thích: "Đặt % mong muốn cho từng nhóm trong danh mục. Tổng phải đúng 100%. Để 0% cho nhóm bạn không muốn giữ."
- Mỗi nhóm ở TA1 một dòng: chấm màu, tên nhóm, dòng phụ "Thực tế {a,a}%" (TA4); bên phải ô số có hậu tố "%", bàn phím số, tối đa 3 chữ số.
  - Giá trị ban đầu: mục tiêu đã lưu; nhóm chưa có dòng thì 0 (TA7). Chưa đặt lần nào thì mọi ô là 0.
- Dòng "Tổng" cố định phía trên nút, cập nhật khi gõ: "{t}%". Đúng 100 thì có dấu ✓ màu `gain`; khác 100 thì màu `error`.
- Lỗi TA-E1 dưới dòng tổng (`role=alert`):
  - t > 100: "Tổng đang là {t}%. Bớt {t − 100} điểm % ở một nhóm để lưu."
  - t < 100: "Tổng đang là {t}%. Thêm {100 − t} điểm % ở một nhóm để lưu."
  - Ô có số > 100: "Nhập số nguyên từ 0 đến 100." dưới ô đó.
- Chân màn (`onSurfaceVariant`): "Chỉ các nhóm bật "Tính vào phần đầu tư". Nhóm mới thêm sau có mục tiêu 0%."
- Nút "Lưu" (tắt khi TA-E1). Lưu xong: quay lại S-202, snackbar "Đã lưu tỷ trọng mục tiêu".
- Nút chữ màu `error` "Xoá tỷ trọng mục tiêu" (chỉ khi đã đặt). Chạm thì hỏi "Xoá tỷ trọng mục tiêu?" / "Thẻ Tỷ trọng mục tiêu sẽ về trạng thái chưa đặt." · "Giữ lại" / "Xoá". Xoá xong quay lại S-202, snackbar "Đã xoá tỷ trọng mục tiêu".
- Thoát khi đã sửa ô → "Bỏ thay đổi?" (Bỏ / Tiếp tục sửa), như các form khác.
- Số đang nhập nằm trong `SavedStateHandle`.

## Tech Stack

Như F-101. Không thêm thư viện.

## Commands

```
Test một package:  ./gradlew testDebugUnitTest --tests "com.aha.wealth.domain.analytics.target.*"
Cổng trước PR:     ./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug :app:minifyReleaseWithR8
```

## Project Structure

```
app/src/main/java/com/aha/wealth/
  core/database/                          → Migration (version kế tiếp), AhaDatabase thêm TargetAllocationEntity
  data/analytics/                         → TargetAllocationEntity, TargetAllocationDao, RoomTargetAllocationRepository
  domain/analytics/target/                → TargetAllocationRepository, TargetAllocation (TA1–TA8), SaveTargetAllocationUseCase,
                                            ClearTargetAllocationUseCase, ObserveTargetAllocationUseCase
  presentation/history/report/            → TargetAllocationCard (S-211)
  presentation/analytics/target/          → TargetAllocationEditScreen, TargetAllocationEditViewModel (S-212)
app/schemas/com.aha.wealth.core.database.AhaDatabase/{version}.json
```

## Code Style

Như F-101.

```kotlin
/** TA5, TA6: each group's drift from its target, largest first. */
fun driftsOf(groups: List<GroupShare>, targets: Map<String, BigDecimal>): List<GroupDrift> =
    groups
        .map { GroupDrift(it.category, actual = it.percent, target = targets[it.category.id] ?: BigDecimal.ZERO) }
        .filter { it.actual.signum() > 0 || it.target.signum() > 0 }
        .sortedWith(compareByDescending<GroupDrift> { it.drift.abs() }.thenBy { it.category.sortOrder })
```

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, `PortfolioFixtureA` | TA1 nhóm ngoài danh mục, nhóm đã lưu trữ, nhóm chưa có tài sản · TA2–TA3 tổng 99 / 100 / 101, ô trống · TA4 làm tròn half-up, giá trị danh mục 0 · TA5 dấu, làm tròn số âm · TA6 lọc dòng, xếp, bằng nhau theo `sortOrder` · TA7 nhóm mới · TA8 tắt công tắc một nhóm có mục tiêu, bật lại |
| DAO / Migration | Room trên Robolectric, `MigrationTestHelper` | Lưu thay toàn bộ trong một transaction; xoá nhóm xoá dòng; migration thêm bảng, dữ liệu cũ giữ nguyên; backup cũ restore được, kết quả là "chưa đặt" |
| ViewModel | coroutines-test, Turbine | S-212 tổng cập nhật khi gõ, lỗi TA-E1 hai chiều, "Lưu" bật / tắt, hỏi bỏ thay đổi, xoá có xác nhận |
| UI | Compose UI Test trên Robolectric | S-211 đã đặt / chưa đặt / TA-E2 / TA-E3, thứ tự dòng, chân thẻ; S-212 dòng tổng, lỗi, nút xoá chỉ khi đã đặt; ẩn số tiền vẫn hiện % |
| Luồng (Hilt) | `@HiltAndroidTest` | S-202 → "Đặt tỷ trọng mục tiêu" → nhập → "Lưu" → S-211 hiện đúng thứ tự |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain/analytics/target`: ≥ 90% dòng, ≥ 80% nhánh.

## Boundaries

- **Always:** giá trị và phạm vi lấy qua `domain/portfolio` (F-101) · luôn có câu "Chỉ để tham khảo, không phải khuyến nghị mua hay bán".
- **Ask first:** cho % có phần thập phân · thêm mục tiêu theo tài sản hay nền tảng · tự chuẩn hoá tổng về 100.
- **Never:** gợi ý lệnh mua / bán hay số tiền cần chuyển · tự xoá mục tiêu khi nhóm ra khỏi danh mục · tô độ lệch bằng màu lãi / lỗ.

## Success Criteria

Dùng bộ dữ liệu mẫu A của F-101, hôm nay 10/12/2026. Giá trị danh mục 407.500.000 ₫: Tiền gửi 260.000.000 (Sổ A 210.000.000 + Sổ D 50.000.000), Vàng 60.000.000, Quỹ mở 58.000.000, Tài sản khác 15.250.000, Cổ phiếu 14.250.000. ETF và Trái phiếu chưa có tài sản. Tiền mặt và Bất động sản ngoài danh mục.

Mục tiêu đặt: Tiền gửi 50, Cổ phiếu 20, Quỹ mở 15, Vàng 10, ETF 5, Trái phiếu 0, Tài sản khác 0.

| Nhóm | Giá trị | Thực tế (chưa tròn) | Hiển thị | Mục tiêu | Độ lệch |
|---|---|---|---|---|---|
| Cổ phiếu | 14.250.000 | 3,4969…% | 3,5% | 20% | −16,5 điểm % |
| Tiền gửi | 260.000.000 | 63,8037…% | 63,8% | 50% | +13,8 điểm % |
| ETF | 0 | 0% | 0,0% | 5% | −5,0 điểm % |
| Vàng | 60.000.000 | 14,7239…% | 14,7% | 10% | +4,7 điểm % |
| Tài sản khác | 15.250.000 | 3,7423…% | 3,7% | 0% | +3,7 điểm % |
| Quỹ mở | 58.000.000 | 14,2331…% | 14,2% | 15% | −0,8 điểm % |

- [ ] S-212 lần đầu: bảy dòng theo `sortOrder` (Tiền gửi, Vàng, Cổ phiếu, ETF, Quỹ mở, Trái phiếu, Tài sản khác), mọi ô 0, "Tổng 0%", lỗi "Tổng đang là 0%. Thêm 100 điểm % ở một nhóm để lưu.", nút "Lưu" tắt. Không có dòng Tiền mặt, Bất động sản.
- [ ] Nhập bộ mục tiêu trên nhưng Tiền gửi 55 → "Tổng đang là 105%. Bớt 5 điểm % ở một nhóm để lưu." Sửa về 50 → "Tổng 100%", lưu được.
- [ ] S-211 hiện sáu dòng đúng thứ tự và số của bảng trên. Không có dòng Trái phiếu (mục tiêu 0, thực tế 0). Chân thẻ "… Tính trên 407.500.000 ₫ của danh mục."
- [ ] Tắt "Tính vào phần đầu tư" của nhóm Vàng: giá trị danh mục 347.500.000 ₫, dòng Vàng biến mất, TA-E2 "Mục tiêu của các nhóm trong danh mục đang cộng lại 90%, chưa đủ 100%…". Bật lại → về như bảng trên, không mất mục tiêu 10%.
- [ ] Tạo nhóm tự tạo "Tiền điện tử" (tính đầu tư) → S-212 có thêm dòng với 0%, S-211 không đổi.
- [ ] "Xoá tỷ trọng mục tiêu" → xác nhận → S-211 về trạng thái chưa đặt.
- [ ] Đang ẩn số tiền: các % và điểm % vẫn hiện, chân thẻ hiện "•••".
- [ ] Migration thêm bảng giữ nguyên dữ liệu; backup v1.0.0 restore được.
- [ ] Cổng xanh; không log số tiền hay %.
- [ ] Đã kiểm S-211, S-212 trên máy thật, chế độ sáng và tối (bản mẫu là HTML).

## Open Questions

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-11:**
1. **Lưu bằng bảng riêng** `target_allocation`, không thêm cột vào `asset_category`. "Chưa đặt" là bảng trống, nên "Xoá tỷ trọng mục tiêu" chỉ là xoá hết dòng.
2. **% mục tiêu là số nguyên 0–100.** Bản mẫu chỉ có số nguyên; cho phần thập phân thì phải hỏi trước.
3. **Nhóm ra khỏi danh mục giữ mục tiêu** (TA8) và S-211 cảnh báo khi tổng ≠ 100, thay vì tự xoá hay tự chia lại.
4. **Độ lệch tính từ tỷ trọng chưa làm tròn**, nên độ lệch hiển thị có thể khác 0,1 so với phép trừ hai số đã làm tròn trên màn.
5. **S-211 bỏ dòng có mục tiêu 0 và thực tế 0**, để thẻ không dài vì nhóm trống.
6. **Màu độ lệch trung tính** (`onSurface`), không dùng `gain` / `loss`, tránh hiểu lệch là tốt hay xấu.
7. **Thêm trạng thái TA-E3** cho danh mục chưa có giá trị, và câu chữ cho lỗi thiếu, ô > 100, hộp thoại xoá (bản mẫu không có).

**Phụ thuộc:** F-101 (PS1, PS3), F-102 (S-202 và thứ tự thẻ), F-004 (nhóm, G5, G7), F-007 (D3, D5, `SharePercent`), F-017 (bảng mới trong backup).
