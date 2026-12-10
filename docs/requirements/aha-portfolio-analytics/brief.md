# Requirement Brief: Aha — Phân tích danh mục đầu tư (Phase 2.0)

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-10 | Bản nháp đầu từ `Aha_Portfolio_Analytics_Phase_2.0_PRD_v1.0.md` (v1.0, 2026-12-09), brief Phase 1 `docs/requirements/aha-wealth/brief.md` (rev 2), đối chiếu code Phase 1 (database v8, F-013, F-014, F-022) và buổi discovery với chủ sản phẩm; bổ sung sau builder check (tài sản thêm / ngừng giữa kỳ, form sửa số ở F-103, giá vốn khi chuyển nội bộ, tiền chờ đầu tư, nạp/rút chỉ tính trong danh mục) |

> Chủ sản phẩm đồng thời là người viết PRD, người dùng duy nhất và người phát triển. "Confirmed" trong brief này nghĩa là chủ sản phẩm đã nói hoặc đã chấp nhận đề xuất. Brief Phase 1 vẫn có hiệu lực; brief này chỉ ghi phần Phase 2.0 thêm vào hoặc thay đổi.

## 1. Background and Goals

- **Problem today:** Phase 1 cho biết tổng tài sản và mức thay đổi giữa hai lần cập nhật, nhưng không tách được phần thay đổi do chủ sở hữu bỏ thêm tiền với phần do đầu tư sinh ra. Màn báo cáo F-014 liệt kê nạp/rút theo tháng và lãi/lỗ ước tính so với giá vốn, và tự ghi "không phải báo cáo hiệu suất đầu tư". Câu "kỳ này phần đầu tư thật sự kiếm được bao nhiêu tiền?" vẫn phải tự tính ngoài app.
- **Why now:** Phase 1 đã xong (tag v1.0.0), dữ liệu định giá hằng tháng bắt đầu tích lại. (Assumed: chủ sản phẩm không nêu lý do thời điểm)
- **Goals:**
  - Mỗi tháng, sau lượt cập nhật nhanh, biết ngay phần đầu tư kiếm được bao nhiêu tiền trong kỳ, đã trừ tiền tự bỏ thêm. Đây là lý do chính của Phase 2.0.
  - Biết số đó có đáng tin không: thiếu gì, cũ ở đâu, tính từ những số nào.
  - Biết tài sản nào đang lãi, tài sản nào đang lỗ tính từ lúc mua; biết mức sinh lời quy ra % mỗi năm (Should).
  - Có thì tốt: danh mục có lệch khỏi tỷ trọng mong muốn, có dồn vào vài tài sản hay một nền tảng không.
- **Con số dùng để làm gì:** Quyết định tháng sau tiếp tục rót tiền vào đầu tư hay để ngoài / gửi tiết kiệm; khi số xấu thì xem tài sản nào đang lỗ. (Confirmed 2026-12-10: chủ sản phẩm chấp nhận đề xuất; kiểm lại sau 2–3 tháng dùng)
- **Success looks like:** Sau mỗi lần cập nhật nhanh, nhìn dashboard là thấy "bạn bỏ thêm X, đầu tư kiếm được Y" cho kỳ vừa qua; chạm vào thì thấy số đó tính từ đâu. Khi dữ liệu không đủ, app nói "chưa tính được" và thiếu gì, thay vì hiện một con số trông chính xác.

## 2. Anti-goals

- Phải ghi đủ mọi giao dịch thì số mới đúng, khiến nhập liệu nặng hơn Phase 1 (đi ngược mục tiêu "nhanh hơn Excel" của Phase 1).
- App hiện một con số lãi hoặc % sai mà trông chắc chắn, ví dụ quên ghi một lần nạp nên "kiếm được" bị phóng to.
- Phase 2 đổi ý nghĩa dữ liệu Phase 1 hoặc làm mất dữ liệu cũ.
- F-014 và màn phân tích Phase 2 ra hai con số khác nhau cho cùng một thứ.

## 3. Users and Roles

| Role | Who / how many | What they may do | Status |
|------|----------------|------------------|--------|
| Chủ sở hữu | 1 người (chủ sản phẩm), 1 điện thoại Android | Toàn quyền, như Phase 1. Không có tài khoản đăng nhập; vào app qua khoá app | Confirmed |

- Dùng riêng, chưa phát hành Play Store. Lưu ý "không phải tư vấn đầu tư / thuế" chỉ là lời nhắc cho chính chủ sở hữu, không phải văn bản pháp lý. — Confirmed
- Giao diện chỉ tiếng Việt. Thuật ngữ tiếng Anh của PRD có tên tiếng Việt trong app (ví dụ "Lợi nhuận bình quân năm (XIRR)", "Độ lệch tỷ trọng"); tên cụ thể chốt trong spec từng màn. — Confirmed

## 4. Key Flows

1. **Xem kết quả tháng (luồng chính)** — Chủ sở hữu làm cập nhật nhanh như Phase 1 → lưu → màn kết quả hỏi những dòng có vẻ là nạp/rút/mua/bán (F-103): sổ tiết kiệm tăng 5% → "Ghi nạp 10.000.000 ₫?" → chạm "Ghi nạp"; cổ phiếu FPT từ 100 lên 150 cp → "Bạn mua thêm 50 cp? Tiền mới bỏ vào / Tiền có sẵn trong danh mục / Không phải mua" → chọn → dashboard hiện "Phần đầu tư: thay đổi +12.000.000 ₫ — bạn bỏ thêm 10.000.000 ₫, đầu tư kiếm được +2.000.000 ₫ (từ 10/11 đến 10/12)".
2. **Kiểm tra con số** — Chạm dòng "đầu tư kiếm được" → màn phân tích, kỳ mặc định "từ lần cập nhật trước": giá trị đầu kỳ (ngày), giá trị cuối kỳ (ngày), các khoản nạp, các khoản rút, nạp ròng, kiếm được; khối trạng thái dữ liệu: "18% giá trị đang là số liệu cũ", "2 tài sản chưa có giá vốn", tài sản nào bị loại ra → chạm một khoản nạp → giao dịch gốc.
3. **Xem dài hạn** — Ở màn phân tích đổi kỳ sang "1 năm" → app bám vào lượt cập nhật gần nhất trước mốc một năm trước và lượt mới nhất, ghi rõ hai ngày → hiện kiếm được cả năm và lợi nhuận bình quân năm (XIRR) kèm lời giải thích "đã quy ra năm, có tính thời điểm và số tiền nạp/rút" → kéo xuống phần nạp/rút theo tháng (giữ từ F-014).
4. **Xem lãi/lỗ từng tài sản** — Ở màn phân tích hoặc chi tiết tài sản: giá vốn bình quân/đơn vị, giá vốn còn lại, lãi/lỗ chưa thực hiện, lãi/lỗ đã thực hiện từ các lệnh bán đã ghi; tài sản chưa có giá vốn thì hiện "chưa có giá vốn" và lối tắt đi sửa tài sản.
5. **Đặt tỷ trọng mục tiêu (Could)** — Nhập % mục tiêu cho từng nhóm trong danh mục, tổng phải đúng 100% mới lưu → màn hiện tỷ trọng thực tế, mục tiêu, độ lệch (điểm %), sắp được theo độ lệch, kèm lưu ý "chỉ để tham khảo, không phải khuyến nghị mua/bán".

## 5. Function List

| ID | Function | Role(s) | Priority | Done when | Status |
|----|----------|---------|----------|-----------|--------|
| F-101 | Phạm vi danh mục và phân loại dòng tiền | Chủ sở hữu | Must | Một quy tắc duy nhất, dùng chung cho F-014 và mọi chức năng Phase 2: danh mục = tài sản thuộc nhóm bật "Tính vào phần đầu tư"; giá trị danh mục tại một ngày = tổng mốc định giá gần nhất (tính đến ngày đó) của các tài sản trong danh mục đang theo dõi tại ngày đó; nạp/rút theo T5 của F-013 nhưng **chỉ tính cho tài sản trong danh mục** (Assumed: code hiện tính mọi nạp/rút bất kể nhóm; sau khi bất động sản ra khỏi danh mục, nạp vào bất động sản không được là tiền vào danh mục — F-014 đổi theo, chỉ khác ở tài sản ngoài danh mục). Có bảng ánh xạ 9 loại giao dịch Phase 1 sang ý nghĩa tài chính của PRD (nạp, rút, chuyển nội bộ, mua/bán, thu nhập, phí, số dư đầu, điều chỉnh). Migration v8 → v9 tắt cờ của nhóm "bất động sản", giữ 100% dữ liệu. Đổi công tắc của một nhóm hiện cảnh báo rằng số liệu quá khứ sẽ tính lại | Confirmed |
| F-102 | Tách thay đổi: "bạn bỏ thêm" và "đầu tư kiếm được" | Chủ sở hữu | Must | Với kỳ đang chọn: giá trị đầu kỳ, giá trị cuối kỳ, nạp, rút, nạp ròng = nạp − rút, kiếm được = cuối − đầu − nạp ròng. Tài sản bắt đầu theo dõi trong kỳ: giá trị của mốc định giá đầu tiên tính là **nạp** tại ngày đó; tài sản ngừng theo dõi trong kỳ: mốc định giá cuối tính là **rút** tại ngày ngừng (D-205). Hiện ở dashboard (một dòng cho phần đầu tư, tách khỏi "thay đổi" của tổng tài sản) và ở màn phân tích. Chạm vào thấy được các số đầu vào (ngày đầu/cuối kỳ, từng khoản nạp/rút, tài sản bị loại hoặc có số liệu cũ). Khớp với bộ ví dụ đối chiếu tính tay. Thiếu mốc đầu hoặc cuối kỳ thì hiện "chưa tính được" kèm lý do | Confirmed |
| F-103 | Hỏi nạp/rút/mua/bán trong cập nhật nhanh | Chủ sở hữu | Must | Mở rộng F-022 ở màn kết quả cập nhật nhanh. Tài sản số lượng × giá trong danh mục có số lượng đổi → hỏi mua thêm / bán bớt, với lựa chọn tiền từ ngoài vào (rút ra ngoài) / tiền có sẵn trong danh mục (giữ trong danh mục) / không phải mua (bán); chọn ghi thì tạo `BUY` / `SELL` tương ứng. Tài sản tổng giá trị giảm có thêm lựa chọn "Không phải, mua bán bên trong danh mục" (cho tiền chờ đầu tư). Tài sản tổng giá trị trong danh mục tăng/giảm vượt ngưỡng (mặc định 2%, thay cho 20%, chỉnh được trong Cài đặt) → hỏi nạp/rút như F-022. Phần thay đổi đã được giải thích bằng giao dịch ghi sau mốc trước của tài sản đó được trừ ra trước khi so ngưỡng và trước khi điền sẵn (Assumed: tránh ghi trùng). Câu hỏi có form nhỏ tại dòng: điền sẵn số tiền (nạp/rút = phần thay đổi còn lại) hoặc số lượng × giá của lượt cập nhật, phí 0, ngày của lượt cập nhật; sửa được trước khi ghi. Có hoàn tác tại dòng | Confirmed |
| F-104 | Chọn kỳ | Chủ sở hữu | Must | Kỳ: từ lần cập nhật trước (mặc định), 3 tháng, 6 tháng, từ đầu năm, 1 năm, toàn bộ, tuỳ chọn. Mốc đầu và cuối kỳ là lượt cập nhật nhanh gần nhất tại hoặc trước ngày chọn; màn hình ghi ngày thật đã dùng. Không nội suy. Mọi chỉ số theo kỳ dùng cùng kỳ | Confirmed |
| F-105 | Trạng thái dữ liệu | Chủ sở hữu | Must | Mỗi chỉ số kèm: ngày định giá, % giá trị danh mục đang là số liệu cũ (ngưỡng theo nhóm của F-008), tài sản chưa có giá vốn, kỳ không đủ lượt cập nhật, tài sản bắt đầu hoặc ngừng theo dõi trong kỳ (D-205), tài sản mới có giao dịch nạp/mua cùng ngày với mốc đầu tiên (có thể bị tính hai lần). Nói rõ thiếu gì và chỉ số nào bị ảnh hưởng. Chỉ số không đủ dữ liệu thì hiện trạng thái "chưa tính được", không hiện số. Thay dòng lưu ý "không phải báo cáo hiệu suất đầu tư" của F-014 | Confirmed |
| F-106 | Lãi/lỗ theo tài sản | Chủ sở hữu | Should | Cho tài sản trong danh mục: số lượng, giá trị hiện tại, giá vốn còn lại, giá vốn bình quân/đơn vị (tài sản số lượng × giá), lãi/lỗ chưa thực hiện = giá trị − giá vốn (và %), lãi/lỗ đã thực hiện = tiền bán thực nhận − phần giá vốn lệnh bán đã trừ (`cost_delta`), ngày và nguồn định giá. Thay bảng giá vốn của F-014. Giá vốn bình quân như F-013 T6; T6 giữ nguyên, chuyển nội bộ không mang giá vốn theo — tài sản có chuyển nội bộ (nguồn hoặc đích) mang nhãn "giá vốn chưa chính xác do có chuyển nội bộ" kèm lối tắt sửa giá vốn | Confirmed |
| F-107 | Lợi nhuận bình quân năm (XIRR) | Chủ sở hữu | Should | Dòng tiền: giá trị đầu kỳ (âm), nạp (âm), rút (dương) theo ngày giao dịch, giá trị cuối kỳ (dương); gộp các dòng cùng ngày. Chỉ hiện khi kỳ ≥ 6 tháng. Không có nghiệm, có nhiều nghiệm hoặc không hội tụ → "chưa tính được" kèm lý do. Có lời giải thích "đã quy ra năm" | Confirmed (ngưỡng 6 tháng: Assumed, chốt trong spec) |
| F-108 | Tỷ trọng mục tiêu và độ lệch | Chủ sở hữu | Could | Đặt % mục tiêu theo nhóm trong danh mục; tổng = 100% mới lưu. Hiện thực tế, mục tiêu, độ lệch (điểm %), sắp theo độ lệch tuyệt đối. Chưa đặt thì có trạng thái trống. Có lưu ý "chỉ để tham khảo" | Confirmed |
| F-109 | Mức độ tập trung | Chủ sở hữu | Could | Top 5 tài sản chiếm bao nhiêu % danh mục; tỷ trọng theo nhóm và theo nền tảng trong danh mục. Tài sản chưa có định giá hiện riêng, không tính là 0 | Confirmed |
| F-110 | Biểu đồ giá trị danh mục và tiền đã bỏ vào | Chủ sở hữu | Could | Hai đường theo lượt cập nhật nhanh: giá trị danh mục và tổng nạp ròng luỹ kế (bắt đầu từ giá trị danh mục ở lượt đầu tiên). Chỉ vẽ tại ngày có lượt cập nhật, không nội suy | Confirmed |
| F-111 | Xuất CSV phân tích | — | Won't | Xuất CSV dữ liệu gốc đã có ở F-020; dùng riêng, không có người nhận file | Confirmed |

## 6. Non-functional Requirements

| Category | Requirement | Reason | Status |
|----------|-------------|--------|--------|
| Performance | Dashboard (thêm dòng F-102) vẫn hiện đủ trong ≤ 2 s. Màn phân tích với kỳ "toàn bộ" hiện đủ trong ≤ 2 s. Mọi phép tính chạy ngoài luồng giao diện | PRD NFR-02; nối tiếp Phase 1 | Confirmed |
| Capacity | Đạt hiệu năng trên với 100 tài sản, 20 nền tảng, 10 năm định giá hằng tháng, vài nghìn giao dịch | Quy mô đã chốt ở Phase 1 | Confirmed |
| Data | Không lưu số đã tính sẵn (snapshot, cache): mọi chỉ số tính lại từ mốc định giá và giao dịch mỗi lần mở màn. Chỉ thêm cache khi không đạt mục tiêu 2 s | Sửa hoặc huỷ giao dịch cũ thì số luôn đổi theo (PRD NFR-06); mọi kết quả truy về dữ liệu gốc | Confirmed |
| Data | Migration v8 → v9 giữ 100% bản ghi, kiểm thử từ schema v8 thật. File backup làm từ v1.0.0 restore được trên bản Phase 2 | PRD §10.5; NFR Data của Phase 1 | Confirmed |
| Accuracy | Tiền và số lượng dùng `BigDecimal`; chỉ làm tròn khi hiển thị (VND đến đồng, % một chữ số thập phân). Mỗi công thức (kiếm được, giá vốn bình quân, lãi/lỗ đã thực hiện, XIRR) có bộ ví dụ đối chiếu lưu cùng test, kèm cách tính. XIRR lệch so với hàm `XIRR` của Excel / Google Sheets ≤ 0,01 điểm % | PRD §7.13, §13.3 | Confirmed |
| Explainability | Mỗi chỉ số cho xem được kỳ, công thức, các số đầu vào và trạng thái dữ liệu (thuộc F-102, F-105) | PRD §5.2; cũng là cách tự phát hiện quên ghi nạp | Confirmed |
| Maintainability | Phần tính toán là Kotlin thuần, không phụ thuộc Android, Compose, Room; unit test được độc lập. Mỗi kết quả trả về kèm kỳ, phương pháp, trạng thái dữ liệu. Không làm "Analytics Context" hay gì cho AI | PRD §9; giữ đường cho Phase 3 mà không làm trước | Confirmed |
| Availability | Mọi chức năng Phase 2.0 chạy offline | PRD NFR-03 | Confirmed |
| Security, Privacy | Như Phase 1: không xin quyền Internet, không ghi số tiền vào log, backup mã hoá | PRD NFR-04; brief Phase 1 §6 | Confirmed |
| Compatibility, Accessibility, Operability | Như Phase 1 | Không có gì mới | Confirmed |

## 7. Constraints

- **Deadline / budget:** Không hạn chót, không ngân sách; chủ sản phẩm tự làm. Phát hành khi đủ năm chức năng Must (F-101 → F-105); Should và Could làm sau.
- **Platforms:** Như Phase 1: Android 8.0 (API 26)+, điện thoại; Kotlin, Compose, Room, Hilt, Coroutines/Flow.
- **Design:** Chủ sản phẩm mở rộng canvas bản mẫu trên claude.ai (như Phase 1, `docs/design/prototype/`) trước khi viết spec của từng màn, dùng bộ token hiện có. Các màn cần: dòng tách trên dashboard (`Main`), màn phân tích (nâng từ `HistoryReports`), câu hỏi ở màn kết quả cập nhật nhanh, lãi/lỗ ở chi tiết tài sản (`AssetDetail`), tỷ trọng mục tiêu. Chưa có bản mẫu thì spec phần màn hình chờ; phần tính toán làm trước được.
- **Existing systems and data:** Database Phase 1 v8 với dữ liệu thật trên máy. Thực tế Phase 1 khác PRD: không có thực thể "Account" (vai trò đó là **nền tảng**); tiền mặt là một tài sản thuộc nhóm "tiền mặt" (không tính đầu tư); giá trị lấy từ mốc định giá (D-1), giao dịch chỉ là nhật ký gồm 9 loại; không có loại "số dư đầu" và không có trường thuế; giá vốn là trường `cost_basis` trên tài sản, mỗi giao dịch lưu `cost_delta`; giao dịch bị huỷ chứ không xoá; không có nợ.
- **Quy trình:** Không viết file `Aha_Portfolio_Analytics_Phase_2.0_Technical_Design_v1.0.md` riêng như PRD OQ-01. Phần audit Phase 1 còn lại, bảng ánh xạ giao dịch và migration nằm trong spec F-101, làm trước mọi spec khác; sau đó mỗi chức năng đi spec → plan như Phase 1.
- **Integrations:** Không có.
- **Legal / compliance:** Không có (dùng riêng). Thuế theo luật ngoài phạm vi.

## 8. Out of Scope

| Item | Reason |
|------|--------|
| TWR, so với chỉ số tham chiếu, sụt giảm tối đa, độ biến động, phân tích thu nhập, theo ngành / tổ chức phát hành / quốc gia | PRD: Phase 2.1 |
| Đóng góp của từng tài sản vào kết quả trong kỳ ("tài sản nào kéo xuống tháng này") | PRD: Phase 2.1. Lệnh mua bằng tiền có sẵn không ghi tiền lấy từ tài sản nào nên chưa tách đúng được; F-106 chỉ cho lãi/lỗ tính từ lúc mua |
| Đa tiền tệ, tác động tỷ giá | Phase 1 chốt chỉ VND (Q-002) |
| Tự lấy giá cổ phiếu, NAV quỹ | PRD: Phase 2.2; app không có quyền Internet |
| AI phân tích, báo cáo tự động, báo cáo định kỳ | PRD: Phase 3 |
| Tài sản ròng, nợ phải trả | Không theo dõi nợ (Phase 1 F-025 Won't) |
| Nhiều danh mục độc lập | PRD FR-01: một danh mục hợp nhất |
| FIFO, chọn lô, tính thuế theo luật | PRD FR-09: dùng giá vốn bình quân |
| Luồng riêng cho chia tách cổ phiếu, quyền mua, sáp nhập | PRD §7.11. Chia tách xử lý qua F-103: chọn "không phải mua", giá vốn giữ nguyên nên giá vốn bình quân/đơn vị tự giảm |
| Mô hình tài khoản / số dư tiền, giao dịch "số dư đầu", giao dịch làm gốc của số lượng | Giữ D-1 (D-201) |
| Trường thuế riêng | Thuế giao dịch gộp vào ô "phí" |
| Lưu cờ "tính vào đầu tư" theo thời gian | Đổi công tắc thì tính lại toàn bộ, có cảnh báo |
| Bảng snapshot, cache số đã tính | D-204 |
| Báo cáo PDF, xuất CSV phân tích | PRD loại PDF; F-111 Won't |
| Gợi ý cân bằng lại, khuyến nghị mua/bán | PRD §2.3; tỷ trọng mục tiêu chỉ để theo dõi |
| Backend, đồng bộ đám mây | PRD §2.3 |

## 9. Decisions

### D-201: Giữ D-1 ở Phase 2 (2026-12-10)
- **Context:** PRD viết theo mô hình chung: có tài khoản, số dư tiền, giao dịch quyết định số lượng, có "số dư đầu" và thuế. Phase 1 chọn D-1: giá trị lấy từ mốc định giá, giao dịch là nhật ký tuỳ chọn. Phase 2 cần nạp/rút đúng để tính "kiếm được".
- **Decision:** Giữ D-1. Kiếm được = giá trị cuối kỳ − giá trị đầu kỳ − (nạp − rút) đã ghi. Khái niệm của PRD ánh xạ vào mô hình hiện tại (trong spec F-101), không dựng lại mô hình giao dịch.
- **Alternatives:** Chuyển sang giao dịch làm gốc: số lượng và giá vốn chính xác theo ngày, nhưng phải ghi mọi giao dịch, nhập liệu nặng hơn Phase 1 (anti-goal), và phải chuyển đổi dữ liệu lịch sử.
- **Consequences:** "Kiếm được" chỉ đúng khi nạp/rút được ghi, nên F-103 là Must. Lãi/lỗ đã thực hiện chỉ có ở tài sản có lệnh bán đã ghi. Không có đóng góp theo tài sản trong kỳ.

### D-202: Kỳ tính bám lượt cập nhật nhanh (2026-12-10)
- **Context:** Định giá thưa, hằng tháng. PRD cấm nội suy và tạo điểm dữ liệu giả.
- **Decision:** Mốc đầu và cuối kỳ là lượt cập nhật nhanh gần nhất tại hoặc trước ngày chọn; ghi rõ ngày thật.
- **Alternatives:** Ngày lịch tuỳ ý với giá trị "tính đến ngày": giá trị đầu kỳ là số cũ trong khi nạp/rút tính theo ngày thật, hai bên lệch nhau.
- **Consequences:** Kỳ "1 tháng" thực tế là "giữa hai lần cập nhật". Kỳ tuỳ chọn có thể ngắn hoặc dài hơn ngày chọn vài ngày.

### D-203: Không viết Technical Design riêng (2026-12-10)
- **Context:** PRD OQ-01 yêu cầu một file Technical Design trước khi code. Repo đã có quy trình brief → spec → plan.
- **Decision:** Nội dung audit, ánh xạ giao dịch, migration vào spec F-101; các chức năng khác theo spec → plan.
- **Alternatives:** Viết file Technical Design: hai nơi mô tả cùng một thứ, dễ lệch nhau.
- **Consequences:** Spec F-101 phải làm trước và đủ chi tiết để các spec khác dựa vào.

### D-204: Không lưu số đã tính sẵn (2026-12-10)
- **Context:** PRD FR-06 gợi ý bảng snapshot danh mục; NFR-06 đòi số phải đổi khi sửa dữ liệu gốc.
- **Decision:** Tính lại từ dữ liệu gốc mỗi lần; chỉ thêm cache khi không đạt 2 s.
- **Alternatives:** Lưu snapshot hoặc cache: nhanh hơn nhưng phải làm mất hiệu lực đúng mỗi khi sửa/huỷ giao dịch, sửa mốc định giá, đổi công tắc nhóm.
- **Consequences:** Không có bảng mới cho số đã tính. Hiệu năng phải được đo ở quy mô Capacity.

### D-205: Tài sản thêm / ngừng giữa kỳ là nạp / rút ngầm (2026-12-10)
- **Context:** Phase 1 không ghi giao dịch khi tạo hay ngừng theo dõi tài sản. Áp nguyên công thức thì giá trị tài sản mới bị tính là "kiếm được", tài sản ngừng bị tính là lỗ. PRD §7.9 / §17: số dư đầu không được tạo ra lãi giả.
- **Decision:** Mốc định giá đầu tiên của tài sản bắt đầu theo dõi trong kỳ tính là nạp tại ngày đó; mốc cuối của tài sản ngừng theo dõi trong kỳ tính là rút tại ngày ngừng. Dùng cho cả kiếm được (F-102) và XIRR (F-107).
- **Alternatives:** Chỉ tính trên tài sản có mặt ở cả đầu và cuối kỳ — bỏ sót tiền mới bỏ vào tài sản mới. Vẫn tính và chỉ cảnh báo — con số chính sai thường xuyên.
- **Consequences:** Sổ đáo hạn chuyển sang sổ mới tự triệt tiêu, không phải ghi gì. Tạo tài sản rồi ghi thêm nạp cùng số tiền sẽ tính hai lần — F-105 cảnh báo. Nạp/mua ghi trên tài sản mới trước hoặc cùng ngày mốc đầu tiên cần quy tắc chính xác trong spec F-101.

## 10. Assumptions to Validate

| Assumption | Why we assume it | How to validate | Status |
|------------|------------------|-----------------|--------|
| Con số "kiếm được" dùng để quyết định có tiếp tục rót tiền vào đầu tư không | Chủ sản phẩm nhờ đề xuất | Dùng 2–3 tháng sau khi phát hành | Confirmed (2026-12-10), cần theo dõi |
| Ngưỡng 2% bắt được hầu hết các lần gửi thêm mà không hỏi quá nhiều (quỹ cổ phiếu có thể dao động > 2%/tháng) | Lãi tiết kiệm ~0,5%/tháng | Đếm số câu hỏi "Không phải" sau 2–3 lượt cập nhật; chỉnh ngưỡng trong Cài đặt | Confirmed (2026-12-10), cần theo dõi |
| Bất động sản đang theo dõi là nhà ở, không phải đầu tư | Thường gặp; định giá 1 năm/lần làm nhảy số tháng | Chủ sản phẩm bật lại cờ nếu sai | Confirmed (2026-12-10) |
| XIRR chỉ có nghĩa khi kỳ ≥ 6 tháng | Kỳ ngắn quy ra năm cho số rất lớn, dễ hiểu sai | Chốt trong spec F-107 | Assumed |
| Tiền chưa đầu tư ở công ty chứng khoán / nền tảng quỹ được ghi là một tài sản **tổng giá trị** trong một nhóm **tính đầu tư** (ví dụ "Tiền chờ đầu tư – {nền tảng}"), nên mua bằng tiền đó là "tiền có sẵn trong danh mục" và tiền bán giữ lại vẫn ở trong danh mục | Chủ sản phẩm nhờ đề xuất; khớp PRD §7.6 (mua/bán bên trong danh mục không phải nạp/rút) | Kiểm trên dữ liệu thật khi làm spec F-101; nếu đang ghi khác thì sửa dữ liệu theo quy ước này trước khi dùng Phase 2 | Confirmed (2026-12-10), kiểm trên dữ liệu thật |
| Dữ liệu thật trên máy đủ để tính (có mốc định giá ở các lượt cập nhật, nạp/rút đã ghi) | Chưa xem dữ liệu thật | Sau F-101: chạy thử trên bản sao dữ liệu thật, đếm các cảnh báo F-105 | Assumed |

## 11. Glossary

| Term | Meaning in this project |
|------|-------------------------|
| Danh mục (đầu tư) | Các tài sản thuộc nhóm bật "Tính vào phần đầu tư" — chính là "phần đầu tư" của Phase 1. Tiền mặt và (mặc định) bất động sản nằm ngoài. PRD gọi là "Portfolio" |
| Giá trị danh mục | Tổng mốc định giá gần nhất (tính đến ngày xét) của các tài sản trong danh mục đang theo dõi |
| Nạp / rút | Như Phase 1 (T5 của F-013): tiền đi vào / ra khỏi danh mục. PRD gọi là "External contribution / withdrawal" |
| Nạp ròng ("bạn bỏ thêm") | Nạp − rút trong kỳ |
| Kiếm được ("đầu tư kiếm được") | Giá trị cuối kỳ − giá trị đầu kỳ − nạp ròng. PRD gọi là "Cash-flow-adjusted gain/loss". Là số tiền, không phải % |
| Kỳ | Khoảng giữa hai lượt cập nhật nhanh dùng làm mốc đầu và cuối |
| Tiền chờ đầu tư | Tiền chưa đầu tư nằm ở công ty chứng khoán / nền tảng quỹ; ghi là một tài sản tổng giá trị trong nhóm tính đầu tư |
| Lượt cập nhật | Một lần lưu cập nhật nhanh (F-005) |
| Giá vốn bình quân | Giá vốn còn lại ÷ số lượng còn lại |
| Lãi/lỗ chưa thực hiện | Giá trị hiện tại − giá vốn còn lại của tài sản còn giữ |
| Lãi/lỗ đã thực hiện | Tiền bán thực nhận − phần giá vốn của số lượng đã bán |
| Lợi nhuận bình quân năm (XIRR) | Mức sinh lời quy ra % mỗi năm, có tính thời điểm và số tiền nạp/rút. PRD gọi là "Money-Weighted Return" |
| Tỷ trọng mục tiêu | % mong muốn của mỗi nhóm trong danh mục, do chủ sở hữu đặt |
| Độ lệch tỷ trọng | Tỷ trọng thực tế − tỷ trọng mục tiêu, tính bằng điểm % |
| Trạng thái dữ liệu | Thông tin cho biết một chỉ số có đủ dữ liệu không, thiếu gì, cũ ở đâu |

## 12. Q&A

| ID | Section | Question | Options (recommended first) | Blocks | Ask | Status | Answer |
|----|---------|----------|-----------------------------|--------|-----|--------|--------|
| — | — | Không còn câu hỏi mở sau buổi discovery | — | — | — | — | — |
