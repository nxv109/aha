# Bản mẫu giao diện Aha

Bản sao mã nguồn của canvas thiết kế trên claude.ai, chép ngày 2026-12-05 từ phiên bản `1796480079-f511`.

**Lưu ý:** ngày 2026-12-11, `Goals.dc.html` và `History.dc.html` trong repo được sửa tay cho khớp spec F-011, F-013, F-014 (xem mục "Prototype đã khớp spec" bên dưới). Hai file này cũng đã được đưa lên canvas claude.ai ngày 2026-12-11 (phiên bản `1796987449-777e`), nên cả hai nơi giống hệt nhau; các file khác vẫn như bản chép ngày 2026-12-05. Canvas sửa tiếp thì chép lại vào đây.

- **Xem bằng mắt:** <https://claude.ai/artifact/6ZQA7qLJ3UfUSeh2BEPgC1> (riêng tư, chỉ chủ sở hữu mở được). Thêm `#artboard-<Tên>` vào cuối link để mở thẳng một màn, ví dụ `#artboard-Main`.
- **Đọc khi code:** các file `.dc.html` trong thư mục này. Mỗi file chứa HTML, CSS, logic JS và dữ liệu mẫu của một màn. Đọc file là thấy bố cục, câu chữ, các trạng thái và quy tắc kiểm tra dữ liệu nhập.
- File không mở riêng được trong trình duyệt: chúng cần `support.js` và runtime của canvas, hai thứ này không có trong repo.

## Khi dựng màn bằng Compose

1. **Màu, chữ, khoảng cách lấy từ theme, không chép từ HTML.** Dùng `MaterialTheme.colorScheme`, `AhaTheme.extendedColors`, `MaterialTheme.typography`, `Amount*`, `AhaSpace`, `AhaRadius`, `AhaSize`. Mã màu trong CSS của bản mẫu chỉ để minh họa; nguồn chuẩn là [bộ token](../aha-design-tokens.md).
2. **Mỗi trạng thái trong bảng dưới là một tiêu chí nghiệm thu**, kiểm tra được bằng Compose UI Test.
3. **Logic trong `class Component` là tham chiếu, không phải đặc tả.** Quy tắc nghiệp vụ chuẩn nằm trong PRD và spec của từng chức năng. Bản mẫu và spec lệch nhau thì hỏi lại, không tự chọn.

## Bảng tra màn hình

Cột "Trạng thái dựng sẵn" là các file nhỏ chỉ nhúng màn chính với tham số khác (`<dc-import>`), để canvas hiện sẵn trạng thái đó.

| Màn | File chính | Trạng thái dựng sẵn | PRD |
|---|---|---|---|
| Tổng quan (Dashboard) | `Main.dc.html` | — | FR-01, FR-05 |
| Thêm tài sản (5 bước) | `AddAsset.dc.html` | `AddAssetStep2Details` (`start-step=2`), `AddAssetStep3Goals` (3), `AddAssetStep4Review` (4), `AddAssetStep5Saved` (5) | FR-02, FR-06 |
| Ghi giao dịch (4 bước) | `RecordTransaction.dc.html` | `RecordTransactionStep2Details` (`start-step=2`), `RecordTransactionStep3Preview` (3), `RecordTransactionStep4Done` (4) | FR-03, mục 5.6 |
| Danh sách tài sản | `AssetList.dc.html` | `AssetListEmpty` (`empty=true`) | FR-02, FR-08 |
| Chi tiết tài sản | `AssetDetail.dc.html` | `AssetDetailStale` (`asset="fundD"`, giá cũ 38 ngày) | FR-02, FR-05, mục 5.7 |
| Mục tiêu | `Goals.dc.html` | `GoalsDetail` (`view="detail" goal="edu"`), `GoalsCreate` (`sheet="create"`) | FR-06, mục 5.5 |
| Lịch sử và báo cáo | `History.dc.html` | `HistoryReports` (`view="reports"`) | FR-04, FR-07, FR-08 |
| Cài đặt | `Settings.dc.html` | `SettingsBackup` (`view="backup"`), `SettingsExport` (`demo="export"`), `SettingsRestore` (`demo="restore"`), `SettingsRestoreInvalid` (`demo="invalid"`) | FR-09, FR-10, NFR-01 |

`canvas.json` lưu vị trí, kích thước khung (rộng 390) và ghi chú của từng màn trên canvas.

## Phase 2.0 — Phân tích danh mục

Các màn S-201 → S-214 nằm ở page "Phase 2.0 — Phân tích danh mục" của canvas (<https://claude.ai/artifact/6ZQA7qLJ3UfUSeh2BEPgC1#page-phase-2>), chép ngày 2026-12-11 từ phiên bản `1796967502-6717`. Mã màn là mã dùng trong spec. Mỗi màn là một file, không có file trạng thái dựng sẵn: trạng thái đổi bằng tweak (`data-props`) trên canvas, ghi ở cột "Trạng thái".

| Mã | Màn | File | Trạng thái | Spec |
|---|---|---|---|---|
| S-201 | Tổng quan, thẻ "Phần đầu tư" | `S201Dashboard.dc.html` | Có số · Chưa tính được | F-102, F-105 |
| S-202 | Lịch sử › Báo cáo: chọn kỳ, "Đầu tư kiếm được", "Độ tin cậy của số liệu" | `S202Analytics.dc.html` | Có số · Chưa tính được; bấm chip kỳ | F-102, F-104, F-105 |
| S-203 | Cách tính | `S203CalcDetail.dc.html` | — | F-102, F-105 |
| S-204 | Chọn kỳ tuỳ chọn (bottom sheet) | `S204CustomPeriod.dc.html` | Hợp lệ · Cùng một lần cập nhật | F-102 (F-104) |
| S-205 | Kết quả cập nhật nhanh, "Có tiền vào hoặc ra không?" | `S205QuickUpdatePrompts.dc.html` | Dòng sổ A bấm thử được: hỏi · sửa số · đã ghi · không phải | F-103 |
| S-206 | Cài đặt › Hỏi tiền vào, ra (ngưỡng) | `S206PromptThreshold.dc.html` | Hợp lệ · Sai giá trị | F-103 |
| S-207 | Sửa nhóm, hộp thoại "Tính lại số liệu đầu tư?" | `S207GroupInvestToggle.dc.html` | — | F-101 |
| S-208 | Chi tiết tài sản, phần "Lãi / lỗ" | `S208AssetProfitLoss.dc.html` | Có giá vốn · Có chuyển nội bộ · Chưa có giá vốn | F-106 |
| S-209 | Báo cáo › Lãi / lỗ theo tài sản | `S209HoldingsProfitLoss.dc.html` | — | F-106 |
| S-210 | Báo cáo › Lợi nhuận bình quân năm (XIRR) | `S210Xirr.dc.html` | Theo kỳ (3 tháng: chưa hiện) · Nhiều nghiệm | F-107 |
| S-211 | Báo cáo › Tỷ trọng mục tiêu | `S211TargetAllocation.dc.html` | Đã đặt · Chưa đặt | F-108 |
| S-212 | Đặt tỷ trọng mục tiêu | `S212TargetAllocationEdit.dc.html` | Tổng 100% · Tổng sai | F-108 |
| S-213 | Báo cáo › Mức độ tập trung | `S213Concentration.dc.html` | — | F-109 |
| S-214 | Báo cáo › Danh mục và tiền đã bỏ vào | `S214PortfolioVsContributed.dc.html` | — | F-110 |

Màn nào chỉ vẽ phần mới thì có dòng chữ "Giữ như …" chỉ phần giữ nguyên của màn Phase 1. Dữ liệu mẫu giữa các màn Phase 2.0 không khớp nhau hoàn toàn; số chuẩn để kiểm là bộ dữ liệu mẫu A trong spec F-101. Chỗ spec khác bản mẫu được ghi ở Open Questions của từng spec.

## Những trạng thái chỉ có khi bấm thử

Không có file riêng, phải đọc logic trong file chính hoặc bấm thử trên canvas:

- **Dashboard:** đổi kỳ biểu đồ 1T/3T/1N/Tất cả, đổi kiểu phân bổ (nhóm / tài khoản / mục tiêu), ẩn số dư, sheet của nút + mở Thêm tài sản hoặc Ghi giao dịch.
- **Danh sách tài sản:** tìm kiếm, chip nhóm, sheet lọc (tài khoản, mục tiêu, trạng thái, sắp xếp), chế độ xem theo tài khoản.
- **Chi tiết tài sản:** sheet cập nhật giá (cảnh báo khi giá đổi quá 20%), đóng và mở lại tài sản.
- **Mục tiêu:** sheet phân bổ (chặn phân bổ vượt giá trị tài sản), mục tạm dừng và đã xong.
- **Lịch sử:** hủy giao dịch có xác nhận.
- **Cài đặt:** sheet mã PIN, sheet tỷ giá USD; xuất file có hoặc không mã hóa; khôi phục với 4 file mẫu.
  - Mật khẩu `aha12345` trong `Settings.dc.html` là mật khẩu của file mẫu, chỉ để bấm thử, không phải thông tin thật.

## Lệch nhau đã biết trong dữ liệu mẫu

- Vàng nhẫn là 1,5 lượng ở Danh sách tài sản, nhưng 2 lượng ở các màn khác.
- Lệnh mua ABC trong luồng Ghi giao dịch không xuất hiện trong Lịch sử.
- Bản mẫu gọi nơi giữ tài sản là "Tài khoản". App gọi là **"Nền tảng"** (chốt 2026-12-05, theo brief và spec F-001), và đầu mỗi dòng nền tảng là biểu tượng loại thay cho chữ cái đầu, vì nền tảng có trường loại.

## Việc PRD chưa chốt mà bản mẫu đã tạm chọn

- **Sửa số dư:** không sửa thẳng. Lệch với thực tế thì ghi giao dịch loại "Điều chỉnh" (`RecordTransaction.dc.html`).
- **Giá vốn:** bình quân gia quyền khi mua thêm (`RecordTransaction.dc.html`, hàm `compute`), chưa có FIFO.
- **Giá trong giao dịch có thành giá định giá mới không:** bản mẫu chưa thể hiện.
- **Ngừng theo dõi tài sản khi vẫn còn số lượng:** cho phép, chỉ cảnh báo và gợi ý ghi giao dịch Bán trước (`AssetDetail.dc.html`).
- **Hoàn thành mục tiêu:** chỉ đổi trạng thái sang "Đã xong", phần phân bổ giữ nguyên (`Goals.dc.html`).
- **Hợp nhất bản sao lưu:** mục trùng giữ bản cập nhật mới hơn (`Settings.dc.html`).

## Prototype đã khớp spec (2026-12-11)

Hai màn dưới đây từng lệch spec, và app đã làm theo spec. Bản sao trong repo nay khớp spec để không ai báo nhầm app là sai. Spec là nguồn đúng; prototype chỉ là tham chiếu hình thức.

**`Goals.dc.html` (spec F-011):** số lớn ở thẻ tổng là "x,x% tổng tài sản"; dòng nhóm gập hiện % hoàn thành, ngày dd/MM/yyyy; ghi chú khi đã hoàn thành "Phần phân bổ vẫn giữ…"; hạn có hậu tố "· tháng này", "· đã quá hạn"; dòng tài sản chỉ có "{p}% giá trị tài sản"; biểu đồ lịch sử theo thang so với mục tiêu, cột cùng màu primary, có đường 100% và nhãn % trên cột; menu có "Xoá mục tiêu" kèm hộp thoại xác nhận; form tạo có "Tích luỹ dài hạn", "Số tiền mục tiêu", ô mô tả; sheet phân bổ nhập theo phần trăm, loại tài sản đã có trong mục tiêu.

**`History.dc.html` (spec F-013, F-014):** "Chuyển nội bộ" và đủ 9 loại giao dịch (có "Khác"); lãi, cổ tức, phí không có dấu; không có nhãn "Nội bộ"; ô tìm chỉ hiện gợi ý "Tài sản, ghi chú", tên "Tìm giao dịch" là nhãn cho trình đọc màn hình; nhóm lọc "Nền tảng"; sheet chi tiết có các dòng Nền tảng, Loại, Số lượng / Giá / Phí, Phân loại, Giá vốn; huỷ giao dịch qua hộp thoại, viết "Huỷ"; báo cáo mặc định 6 tháng, công tắc kỳ nằm trong thẻ dòng tiền; bỏ khối "Tài sản ròng theo tháng" và "Tổng tài sản theo…"; thẻ giá vốn là dòng hai tầng, đồng đầy đủ, không mũi tên.

Số liệu mẫu thêm để các dòng trên có chỗ hiển thị (ví dụ số lượng, giá, phí của giao dịch mua bán, giá vốn của hai giao dịch bán) là số tạo ra cho bản mẫu, không phải số thật.

**Chưa sửa, vẫn lệch spec trong prototype:**
- Mục tiêu: số tháng của nhịp chưa cộng thêm tháng hạn và chưa làm tròn lên nghìn; ghi chú tạm dừng đọc "Không nhắc tiến độ…" (spec: "Không hiện gợi ý tiến độ…"); mục tiêu "Mua xe máy" đã xong nhưng không còn phân bổ; chi tiết chưa hiện mô tả; form tạo chưa có kiểm tra tên trùng, hạn đã qua, độ dài; chưa có chế độ "Sửa mục tiêu", chưa có bộ chọn tháng "Bỏ hạn", chưa có bàn phím tính; dòng tài sản chưa sắp theo số tiền và chưa chạm để sửa phân bổ; chưa có sheet "Sửa phân bổ" (G-S5), trạng thái trống và chế độ ẩn số dư.
- Lịch sử: chưa có "Xem từng tháng", các trạng thái trống của báo cáo, dòng "{n} / {m} tài sản có giá vốn", mở rộng nhóm giá vốn, trạng thái "Chưa có giao dịch nào", chip "Tài sản: {tên}", biểu tượng ở dòng lưu ý; "Phân loại" của Chuyển nội bộ luôn là "Không tính là nạp/rút"; loại "Khác" chưa có dòng mẫu.

**Đã chốt theo token (2026-12-11):** cỡ chữ và độ đậm của tiêu đề lấy theo token: tiêu đề tab 20/600 (`titleLarge`), tên mục tiêu 22/600 (`headlineSmall`), số tiền ở chi tiết mục tiêu 24/700 (`amountLarge`), tiêu đề sheet và hộp thoại 20/600. Nút nổi (FAB) dùng `primaryContainer`, như app; doc token đã chuyển FAB từ hàng `primary` sang `primaryContainer`. Các file prototype khác (Dashboard, danh sách tài sản, cài đặt…) chưa rà theo quy tắc này và vẫn ghi 24/700 ở tiêu đề.

## Cập nhật bản sao

Sửa canvas xong thì chép lại các file đã đổi vào thư mục này và sửa phiên bản ở đầu file. Commit cùng spec liên quan, để thiết kế và code đi cùng một lịch sử.
