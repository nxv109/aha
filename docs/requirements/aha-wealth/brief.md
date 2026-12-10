# Requirement Brief: Aha — Personal Wealth Tracker (Phase 1)

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-05 | Bản nháp đầu từ `aha_wealth_tracker_prd.md` v0.2, `README.md` và buổi discovery với chủ sản phẩm; bổ sung sau builder check (xác nhận "Không đổi", ngưỡng số liệu cũ theo nhóm, phạm vi nạp/rút) |
| 2 | 2026-12-06 | Cập nhật khi viết spec F-008 → F-023: trả lời Q-001, Q-002, Q-004; Q-003 hoãn tới lần nhập CSV đầu; xác nhận các giả định §10, mục tiêu 20 khoản ≤ 3 phút và F-022; F-024 bỏ khỏi Phase 1 |
| 3 | 2026-12-10 | Thêm F-027 (bàn phím tính toán cho ô tiền), từ yêu cầu của chủ sản phẩm; spec `docs/specs/f-027-amount-keypad/spec.md` |

> Chủ sản phẩm đồng thời là người dùng duy nhất và người phát triển. "Confirmed" trong brief này nghĩa là chủ sản phẩm đã nói hoặc đã chấp nhận đề xuất.

## 1. Background and Goals

- **Problem today:** Chủ sản phẩm có tài sản rải ở nhiều nền tảng (ngân hàng, công ty chứng khoán, nền tảng quỹ, vàng, tiền mặt...). Muốn biết tình hình thì phải mở từng nền tảng xem số, rồi nhập tay sang Excel để tự cộng trừ. Mỗi lần cập nhật đều mất thời gian mà vẫn không hiệu quả: không nhìn được tổng thể một cách trực quan, khó xem lại lịch sử thay đổi.
- **Why now:** Không có sự kiện bên ngoài thúc ép; đây là dự án cá nhân. (Assumed: chủ sản phẩm không nêu lý do thời điểm)
- **Goals:**
  - Mở app là nắm ngay tình hình tài sản, không phải đi gom số.
  - Nhìn tổng thể trực quan: tổng tài sản, phân bổ theo nhóm / nền tảng / mục tiêu.
  - Giữ lịch sử thay đổi giá trị theo thời gian.
  - Có một app của riêng mình, phát triển tiếp tuỳ ý — kể cả nối API các nền tảng để tự lấy số về ở giai đoạn sau.
- **Success looks like:** Chủ sản phẩm bỏ Excel và dùng app làm nơi duy nhất theo dõi tài sản; mỗi lần cập nhật nhanh hơn rõ rệt so với Excel (mục tiêu: 20 khoản trong ≤ 3 phút — Confirmed 2026-12-06; vẫn cần bấm giờ để so với Excel).

## 2. Anti-goals

- Nhập liệu vẫn mất thời gian như Excel. Mọi luồng nhập được đo theo tiêu chí này.
- App trở thành công cụ giao dịch hoặc tư vấn đầu tư (từ định vị trong PRD).
- Con số trên dashboard bị hiểu là giá hiện tại trong khi thực ra đã cũ (từ rủi ro "định giá cũ" trong PRD).
- Tổng tài sản bị tính trùng (chuyển nội bộ, phân bổ mục tiêu).

## 3. Users and Roles

| Role | Who / how many | What they may do | Status |
|------|----------------|------------------|--------|
| Chủ sở hữu | 1 người (chủ sản phẩm), 1 điện thoại Android | Toàn quyền với mọi dữ liệu. Không có tài khoản đăng nhập; truy cập qua khoá app (PIN / vân tay) | Confirmed |

- Tài sản của con / người nhà mà chủ sản phẩm quản lý được ghi như tài sản của chủ sản phẩm; tách theo mục đích bằng **Mục tiêu**. Không có trường "chủ sở hữu". — Confirmed
- Phase 1 dùng riêng, không phát hành Play Store. — Confirmed
- Giao diện chỉ tiếng Việt; chuỗi hiển thị tách khỏi code để thêm tiếng Anh sau. — Confirmed

## 4. Key Flows

1. **Bắt đầu dùng (một lần)** — Chủ sở hữu cài app → đặt PIN (bật vân tay nếu muốn) → tải file CSV mẫu, điền danh sách tài sản hiện có từ Excel (tên, nhóm, nền tảng, cách định giá, số lượng/giá hoặc tổng giá trị, giá vốn nếu có) → nhập vào app; app báo dòng lỗi trước khi lưu → dashboard hiện tổng tài sản. Không có CSV thì tạo tay từng tài sản.
2. **Cập nhật hằng tháng (luồng chính)** — Nhận thông báo "Đã 30 ngày bạn chưa cập nhật" → chạm, mở khoá → màn **Cập nhật nhanh**: mọi tài sản đang theo dõi, nhóm theo nền tảng, mỗi dòng có số lần trước → mở app nền tảng, chép số: tiền gửi / quỹ gõ tổng giá trị, cổ phiếu / vàng gõ số lượng và/hoặc giá → khoản không đổi thì chạm "Không đổi" (hoặc cuối màn chạm "Các khoản còn lại không đổi") → lưu một lần → app tạo một mốc định giá (ngày hôm nay, nguồn "nhập tay") cho mỗi khoản đã sửa hoặc đã xác nhận không đổi; dòng không động tới thì không ghi gì → nhắc backup → dashboard hiện tổng mới và mức thay đổi.
3. **Xem nhanh** — Mở khoá → dashboard: tổng tài sản, thay đổi so với lần cập nhật nhanh trước, ngày cập nhật gần nhất, % giá trị đang là số liệu cũ, phân bổ theo nhóm / nền tảng / mục tiêu → chạm một phần phân bổ → danh sách tài sản liên quan → chạm một tài sản → chi tiết và lịch sử mốc định giá. Đang ở nơi đông người thì chạm "ẩn số tiền".
4. **Ghi một lệnh mua (tuỳ chọn)** — Chọn tài sản → Giao dịch "Mua": ngày, số lượng, giá, phí → lưu → app hỏi "Cập nhật số lượng thành X?" → chạm xác nhận → app tạo mốc định giá mới; giá vốn cộng thêm (tiền mua + phí).
5. **Theo dõi mục tiêu** — Tạo mục tiêu "Quỹ khẩn cấp", đích 200 triệu → gán 60% sổ tiết kiệm A và 100% quỹ mở B → màn mục tiêu hiện số đã có (= tổng % × giá trị hiện tại) và % hoàn thành; giá trị tài sản đổi thì tiến độ đổi theo.
6. **Đổi máy** — Máy cũ: Backup → đặt mật khẩu → lưu file qua trình chọn file Android (ví dụ Google Drive) → máy mới: cài app → Restore → chọn file, nhập mật khẩu → xác nhận ghi đè → dữ liệu khôi phục đủ.

## 5. Function List

| ID | Function | Role(s) | Priority | Done when | Status |
|----|----------|---------|----------|-----------|--------|
| F-001 | Quản lý nền tảng | Chủ sở hữu | Must | Tạo / sửa / lưu trữ nền tảng (tên, loại, ghi chú). Xem tổng giá trị và danh sách tài sản thuộc nền tảng. Nền tảng lưu trữ bị ẩn khỏi danh sách nhưng lịch sử giữ nguyên | Confirmed |
| F-002 | Quản lý tài sản | Chủ sở hữu | Must | Tạo tài sản (tên, nhóm, nền tảng, cách định giá: *tổng giá trị* hoặc *số lượng × giá*, đơn vị, giá trị ban đầu, giá vốn tuỳ chọn, ghi chú) trong ≤ 1 phút. Sửa, xem chi tiết. Ngừng theo dõi: không còn tính vào tổng từ ngày ngừng, lịch sử giữ nguyên | Confirmed |
| F-003 | Nhóm tài sản mặc định | Chủ sở hữu | Must | Có sẵn: tiền mặt, tiền gửi, vàng/kim loại quý, cổ phiếu, ETF, quỹ mở, trái phiếu, bất động sản, khác | Confirmed |
| F-004 | Nhóm tài sản tự tạo | Chủ sở hữu | Should | Thêm, đổi tên, lưu trữ nhóm riêng | Confirmed |
| F-005 | Cập nhật nhanh | Chủ sở hữu | Must | Một màn liệt kê mọi tài sản đang theo dõi, nhóm theo nền tảng, kèm số lần trước. Mỗi dòng có nút "Không đổi" một chạm; cuối màn có nút "Các khoản còn lại không đổi" (chủ sở hữu chủ động bấm). Lưu một lần → mỗi khoản đã sửa hoặc đã xác nhận không đổi có một mốc định giá ghi ngày và nguồn (khoản không đổi: mốc mới cùng giá trị cũ); dòng không động tới thì không ghi gì. 20 khoản xong trong ≤ 3 phút (Confirmed) | Confirmed |
| F-006 | Định giá từng tài sản và lịch sử định giá | Chủ sở hữu | Must | Thêm mốc định giá cho một tài sản (ngày tuỳ chọn, mặc định hôm nay). Xem danh sách mốc theo thời gian. Sửa / xoá mốc nhập sai | Confirmed |
| F-007 | Dashboard | Chủ sở hữu | Must | Hiện tổng tài sản, thay đổi so với lần cập nhật nhanh trước, ngày cập nhật gần nhất, phân bổ theo nhóm / nền tảng / mục tiêu. Chạm một con số → danh sách tài sản liên quan. Gọi là "Tổng tài sản", không gọi "tài sản ròng" khi chưa có nợ | Confirmed |
| F-008 | Cảnh báo số liệu cũ | Chủ sở hữu | Must | Ngưỡng đặt theo từng nhóm tài sản (mặc định 35 ngày; bất động sản và trái phiếu 365 ngày; chỉnh được trong Cài đặt). Tài sản quá ngưỡng của nhóm mình chưa có mốc mới thì có dấu. Dashboard hiện % tổng giá trị đang là số liệu cũ | Confirmed |
| F-009 | Ẩn số tiền | Chủ sở hữu | Must | Một chạm che mọi số tiền trên mọi màn hình; trạng thái được nhớ giữa các lần mở | Confirmed |
| F-010 | Biểu đồ lịch sử tổng tài sản | Chủ sở hữu | Must | Hiển thị theo tháng. Giá trị tại một thời điểm = tổng mốc định giá gần nhất (tính đến thời điểm đó) của các tài sản đang theo dõi tại thời điểm đó | Confirmed |
| F-011 | Mục tiêu tài chính | Chủ sở hữu | Must | Tạo / sửa / tạm dừng / hoàn thành mục tiêu (tên, số tiền đích, ngày đích tuỳ chọn, mô tả) | Confirmed |
| F-012 | Phân bổ tài sản vào mục tiêu và tiến độ | Chủ sở hữu | Must | Gán một % của tài sản vào một hay nhiều mục tiêu; tổng % của một tài sản ≤ 100%. Mục tiêu hiện số đã có = Σ(% × giá trị hiện tại) và % hoàn thành. Phân bổ không làm đổi tổng tài sản | Confirmed |
| F-013 | Ghi giao dịch (tuỳ chọn) | Chủ sở hữu | Should | Ghi / sửa / huỷ giao dịch: mua, bán, nạp, rút, chuyển nội bộ, lãi, cổ tức, phí, khác. Giao dịch không tự đổi giá trị hiện tại (D-1). Mua / bán có gợi ý cập nhật số lượng bằng một chạm. Chuyển nội bộ ghi cả nguồn và đích, không tính là nạp/rút | Confirmed |
| F-014 | Báo cáo dòng tiền và lãi/lỗ ước tính | Chủ sở hữu | Should | Liệt kê nạp/rút vào phần đầu tư theo tháng (không phải báo cáo thu chi). So giá vốn với giá trị hiện tại cho tài sản có giá vốn. Ghi rõ "số liệu quản lý, không phải báo cáo hiệu suất đầu tư" | Confirmed |
| F-015 | Tìm kiếm, lọc, sắp xếp | Chủ sở hữu | Should | Tìm theo tên / nền tảng / ghi chú. Lọc theo nhóm, nền tảng, mục tiêu, trạng thái. Sắp xếp theo tên, giá trị, ngày cập nhật | Confirmed |
| F-016 | Nhập danh sách tài sản từ CSV | Chủ sở hữu | Should | Tải được file mẫu. Nhập file → xem trước, báo rõ dòng nào lỗi và vì sao trước khi lưu. Nền tảng chưa có thì tạo mới. Chỉ nhập giá trị hiện tại, không nhập lịch sử | Confirmed |
| F-017 | Backup / restore | Chủ sở hữu | Must | Xuất file backup mã hoá bằng mật khẩu qua trình chọn file Android. Restore: kiểm tra mật khẩu, phiên bản cấu trúc và tính toàn vẹn; báo lỗi rõ nếu file không hợp lệ; xác nhận rồi ghi đè toàn bộ, tự backup dữ liệu hiện tại trước khi ghi đè. Restore khôi phục đủ 100% bản ghi. Nhắc backup sau mỗi lần cập nhật nhanh | Confirmed |
| F-018 | Khoá app | Chủ sở hữu | Must | Mở app phải qua PIN hoặc vân tay (nếu máy hỗ trợ). Tự khoá khi chạy nền quá 1 phút. Che nội dung ở màn đa nhiệm, chặn chụp màn hình | Confirmed |
| F-019 | Cài đặt | Chủ sở hữu | Must | Chỉnh ngưỡng số liệu cũ theo nhóm tài sản, khoá app (đổi PIN, bật/tắt vân tay, thời gian tự khoá), ẩn số tiền, nhắc cập nhật, backup / restore, xem phiên bản | Confirmed |
| F-020 | Xuất dữ liệu ra CSV | Chủ sở hữu | Could | Xuất tài sản, mốc định giá, giao dịch ra CSV mở được bằng Excel | Confirmed |
| F-021 | Nhắc cập nhật | Chủ sở hữu | Should | Thông báo trên máy khi quá N ngày (mặc định 30) chưa cập nhật nhanh; chạm mở thẳng màn cập nhật nhanh. Chỉnh được ngày, tắt được | Confirmed |
| F-022 | Hỏi nạp/rút khi biến động lớn | Chủ sở hữu | Could | Trong cập nhật nhanh, tài sản đầu tư (không áp dụng cho tiền mặt, tài khoản thanh toán, ví) tăng/giảm vượt ngưỡng thì app hỏi "Có phải bạn nạp/rút tiền?" và cho ghi nhanh giao dịch nạp/rút | Confirmed (2026-12-06, spec F-013) |
| F-023 | Tự động backup định kỳ | Chủ sở hữu | Could | Tự ghi file backup vào thư mục đã chọn theo chu kỳ | Confirmed |
| F-024 | Mã hoá database trên máy | — | Won't | Database mã hoá bằng khoá trong Android Keystore. Không làm ở Phase 1: trái NFR Security (dựa vào mã hoá thiết bị) | Confirmed (2026-12-06) |
| F-025 | Nợ phải trả và tài sản ròng | Chủ sở hữu | Won't | — | Confirmed: Q-001 = B |
| F-026 | Đa tiền tệ | Chủ sở hữu | Won't | — | Confirmed: Q-002 = A |
| F-027 | Bàn phím tính toán cho ô tiền | Chủ sở hữu | Should | Mọi ô tiền dùng bàn phím của app có + − × ÷ thay cho bàn phím số của hệ thống; ô hiện biểu thức và kết quả xem trước; lưu con số cuối, làm tròn half-up đến đồng. Không áp dụng cho ô số lượng, ô % | Confirmed (2026-12-10) |

## 6. Non-functional Requirements

| Category | Requirement | Reason | Status |
|----------|-------------|--------|--------|
| Performance | Mở khoá → dashboard hiện đủ trong ≤ 2 s trên máy tầm trung. Lưu cập nhật nhanh ≤ 1 s. Phép tổng hợp không chạy trên luồng giao diện | Mục tiêu "nắm tài sản nhanh" | Confirmed |
| Capacity | Đạt mức hiệu năng trên với 100 tài sản, 20 nền tảng, 10 năm định giá hằng tháng, vài nghìn giao dịch | ~3× quy mô giả định (30 khoản / 10 nền tảng, Q-004) | Confirmed |
| Availability | Mọi chức năng Phase 1 chạy hoàn toàn offline | PRD NFR-02 | Confirmed |
| Security | Khoá PIN / vân tay, tự khoá sau 1 phút chạy nền, che màn đa nhiệm, chặn chụp màn hình. Backup mã hoá bằng mật khẩu. Không mã hoá database trên máy ở Phase 1 (dựa vào mã hoá thiết bị của Android) | Mối nguy thực tế là người khác cầm máy; dữ liệu chỉ rời máy qua file backup | Confirmed |
| Privacy | App không xin quyền Internet. Dữ liệu không rời máy trừ file backup do chủ sở hữu xuất. Không analytics, không báo lỗi tự động, không ghi số tiền / giao dịch vào log | Privacy-first; chứng minh được bằng kỹ thuật | Confirmed |
| Accuracy | Tiền và số lượng dùng số thập phân chính xác, không dùng số thực dấu phẩy động. VND làm tròn đến đồng. Số lượng giữ tới 6 chữ số thập phân. Mọi số tổng hợp truy ngược được về mốc định giá gốc | PRD NFR-03 | Confirmed |
| Data | Backup có phiên bản cấu trúc; backup từ app phiên bản cũ restore được trên app mới. Mỗi lần đổi cấu trúc database có bước chuyển đổi đã kiểm thử. Mỗi số tiền lưu kèm mã tiền tệ (hiện chỉ VND). Mỗi mốc định giá lưu nguồn (nhập tay / nhập file / sau này: API) | App một máy, mất dữ liệu là rủi ro lớn nhất; để ngỏ đa tiền tệ và nối API | Confirmed |
| Compatibility | Điện thoại, màn dọc, Android 8.0 (API 26) trở lên. Không tối ưu tablet | Một người dùng, một máy | Confirmed |
| Accessibility | Không đặt chuẩn chính thức. Phóng to chữ hệ thống không vỡ bố cục; độ tương phản đủ đọc | Dùng riêng | Confirmed |
| Operability | Chủ sản phẩm tự vận hành. Không có hệ thống giám sát hay báo lỗi từ xa | Không có quyền Internet | Confirmed |
| Maintainability | Tách giao diện / nghiệp vụ / dữ liệu; nghiệp vụ không phụ thuộc framework giao diện. Mọi phép tính tiền có unit test | PRD NFR-05; chủ sản phẩm muốn phát triển tiếp | Confirmed |

## 7. Constraints

- **Deadline / budget:** Không hạn chót, không ngân sách. Chủ sản phẩm tự làm một mình vào thời gian rảnh. Mốc đầu tiên: mọi chức năng Must chạy được, đủ để bỏ Excel.
- **Platforms:** Android 8.0 (API 26)+, điện thoại. Kotlin, Jetpack Compose, Room, Hilt, Coroutines/Flow.
- **Existing systems and data:** File Excel hiện tại của chủ sản phẩm; chuyển sang qua CSV (F-016). Cấu trúc file chưa được xem (Q-003).
- **Integrations:** Không có ở Phase 1. Dữ liệu ghi nguồn định giá để thêm API nền tảng về sau mà không đổi dữ liệu cũ.
- **Legal / compliance:** Không có ở Phase 1 (dùng riêng). Nếu phát hành: xét Nghị định 13/2023 về bảo vệ dữ liệu cá nhân, chính sách quyền riêng tư, nhãn hiệu "Aha".

## 8. Out of Scope

| Item | Reason |
|------|--------|
| Nối API ngân hàng, công ty chứng khoán, nền tảng quỹ | Để giai đoạn sau; dữ liệu đã ghi nguồn sẵn |
| Tự đồng bộ giao dịch, tự cập nhật giá thị trường | Cần mạng và nguồn giá; giai đoạn sau |
| Khuyến nghị mua/bán, dự báo | App để nhìn rõ, không tư vấn đầu tư |
| TWR, XIRR, CAGR, benchmark, phân tích rủi ro | Phase 2; Phase 1 chỉ giữ đủ dữ liệu |
| Nhiều người dùng, chia sẻ, quản lý tài sản gia đình | Dùng riêng |
| Web, iOS, tablet | Một người dùng, một điện thoại Android |
| Backend, đồng bộ đám mây, đồng bộ nhiều máy | Đổi máy bằng backup / restore |
| Phát hành Play Store, tiếng Anh, onboarding, chính sách quyền riêng tư, kiểm tra nhãn hiệu | Phase 1 dùng riêng |
| Giao dịch làm nguồn của số dư | D-1 |
| Nhập lịch sử các tháng cũ từ Excel | Chỉ nhập danh sách hiện tại |
| Restore kiểu gộp dữ liệu | Dễ sinh dữ liệu lệch, hầu như không cần |
| Báo lỗi tự động, analytics | Không xin quyền Internet |
| Widget màn hình chính | Lộ số tiền, ngược với khoá app và ẩn số tiền |

## 9. Decisions

### D-1: Số chép về là gốc của giá trị hiện tại (2026-12-05)
- **Context:** Số lượng và giá trị hiện tại của một tài sản lấy từ số chủ sở hữu chép về khi cập nhật, hay từ việc cộng dồn giao dịch? Giới hạn: 1 người dùng, cập nhật ~hằng tháng, nhập liệu phải nhanh hơn Excel, giao dịch là tuỳ chọn, Phase 2 cần tính hiệu suất. Đảo ngược được một phần (đổi sau phải chuyển đổi dữ liệu lịch sử).
- **Decision:** A — Giá trị hiện tại là mốc định giá gần nhất. Giao dịch là nhật ký, không tự đổi số dư; mua / bán gợi ý tạo mốc định giá mới bằng một chạm.
- **Alternatives:** B — Giao dịch là gốc: phải ghi mọi biến động (lãi, cổ tức, chia chứng chỉ quỹ), nặng hơn Excel, quên một giao dịch là lệch âm thầm. C — Lai (giao dịch đổi số lượng, cập nhật nhanh ghi đè và sinh "Điều chỉnh"): phức tạp nhất, sửa giao dịch cũ sau một mốc khó định nghĩa, điều chỉnh tự sinh có thể che lỗi.
- **Consequences:** Tổng tài sản luôn tính từ mốc định giá gần nhất nên chuyển nội bộ không thể tính trùng. Sửa / huỷ giao dịch chỉ ảnh hưởng báo cáo dòng tiền và giá vốn, không đổi giá trị hiện tại. Phase 2 (XIRR / TWR) chạy được trên mốc định giá + nạp/rút, nên hiệu suất (chỉ cho phần đầu tư) chỉ đúng khi nạp/rút vào phần đầu tư được ghi. Dashboard dùng chữ "thay đổi", không gọi là "lãi". Đổi ý sang C khi chủ sở hữu giao dịch nhiều lần mỗi tháng và cần số lượng đúng từng ngày.

## 10. Assumptions to Validate

| Assumption | Why we assume it | How to validate | Status |
|------------|------------------|-----------------|--------|
| Khoảng 30 tài sản trên 10 nền tảng | Chủ sản phẩm bỏ qua câu hỏi quy mô | Đếm khi nhập CSV lần đầu (Q-004) | Confirmed tạm (2026-12-06); đếm thật khi nhập CSV lần đầu |
| Cập nhật 20 khoản trong ≤ 3 phút là "nhanh hơn rõ rệt" so với Excel | Chưa đo cách làm hiện tại | Bấm giờ một lần cập nhật Excel và một lần trên bản thử | Confirmed (2026-12-06) |
| Tiền gửi / quỹ chép tổng giá trị; cổ phiếu / vàng chép số lượng × giá | Đề xuất được chấp nhận, chưa xem Excel | Xem cấu trúc Excel (Q-003) | Confirmed tạm (2026-12-06); kiểm khi nhập CSV lần đầu |
| Ngưỡng số liệu cũ 35 ngày (bất động sản, trái phiếu 365 ngày), nhắc sau 30 ngày | Khớp nhịp cập nhật hằng tháng; tài sản định giá thưa không bị đánh dấu cũ thường trực | Dùng thử 2–3 tháng | Confirmed (2026-12-06) |
| Giá vốn: lệnh mua cộng (tiền mua + phí); lệnh bán giảm giá vốn theo giá vốn bình quân | Cách phổ biến, đơn giản; không ảnh hưởng giá trị hiện tại | Chủ sản phẩm xác nhận khi viết spec F-013 | Confirmed (2026-12-06, spec F-013) |

## 11. Glossary

| Term | Meaning in this project |
|------|-------------------------|
| Tài sản | Một khoản chủ sở hữu có: một sổ tiết kiệm, một mã cổ phiếu tại một công ty chứng khoán, số vàng cất ở nhà... |
| Nền tảng | Nơi giữ tài sản: ngân hàng, công ty chứng khoán, nền tảng quỹ, ví điện tử, két nhà. Không phải tài khoản đăng nhập (PRD gọi là "Tài khoản/nền tảng") |
| Nhóm tài sản | Loại theo bản chất: tiền gửi, vàng, cổ phiếu, quỹ mở... |
| Mốc định giá | Giá trị (hoặc số lượng × giá) của một tài sản tại một ngày, kèm nguồn. Giá trị hiện tại = mốc gần nhất |
| Cập nhật nhanh | Màn chép số mọi tài sản trong một lượt |
| Số liệu cũ | Tài sản quá ngưỡng ngày của nhóm mình (mặc định 35; bất động sản, trái phiếu 365) chưa có mốc mới |
| Giao dịch | Nhật ký mua, bán, nạp, rút, chuyển nội bộ, lãi, cổ tức, phí, khác. Không tự đổi giá trị hiện tại |
| Nạp / rút | Tiền đi vào / ra khỏi **phần đầu tư** (cổ phiếu, ETF, quỹ, vàng, trái phiếu...). Ví dụ chuyển từ ngân hàng sang công ty chứng khoán là nạp vào đầu tư. Lương vào, chi tiêu ra ở tiền mặt / tài khoản thanh toán / ví không cần ghi. Khác **chuyển nội bộ** giữa hai tài sản đầu tư của chủ sở hữu |
| Giá vốn | Tổng tiền đã bỏ ra cho một tài sản; dùng tính lãi/lỗ ước tính |
| Mục tiêu | Mục đích tài chính có số tiền đích |
| Phân bổ | Gán một % của tài sản vào mục tiêu; không tạo ra tiền mới |
| Tổng tài sản | Tổng giá trị hiện tại của mọi tài sản đang theo dõi. Chỉ gọi "tài sản ròng" khi có ghi nợ |

## 12. Q&A

| ID | Section | Question | Options (recommended first) | Blocks | Ask | Status | Answer |
|----|---------|----------|-----------------------------|--------|-----|--------|--------|
| Q-001 | 5 / F-025 | Bạn có khoản nợ nào muốn theo dõi trong app không (vay mua nhà, vay mua xe, thẻ tín dụng)? | A) Có — thêm chức năng nợ (Should): mỗi khoản nợ có các mốc dư nợ, cập nhật cùng màn cập nhật nhanh; dashboard hiện "Tài sản ròng". Tốn thêm ít công vì nợ dùng chung cách lưu với tài sản · B) Không — để Won't; dashboard luôn là "Tổng tài sản" | F-025, F-007 (nhãn tổng), F-005 | Chủ sản phẩm | Answered | B — Không theo dõi nợ; F-025 giữ Won't, dashboard ghi "Tổng tài sản" (2026-12-06) |
| Q-002 | 5 / F-026 | Bạn có giữ tài sản bằng USD hay ngoại tệ khác không? | A) Không — chỉ VND, khoản ngoại tệ tự quy đổi trước khi nhập · B) Có — mỗi tài sản ghi được bằng USD; ở cập nhật nhanh nhập tỷ giá USD/VND một lần, mọi tổng quy về VND (Should). Mọi phép tổng phức tạp hơn | F-026, F-005, F-007, F-010 | Chủ sản phẩm | Answered | A — Chỉ VND; khoản ngoại tệ tự quy đổi trước khi nhập; bỏ sheet tỷ giá USD (2026-12-06) |
| Q-003 | 5 / F-016 | File Excel hiện tại có những cột nào, mỗi dòng là gì, có giữ lịch sử theo tháng không? (che số thật) | Câu hỏi mở — câu trả lời quyết định file CSV mẫu và cách định giá mặc định của từng nhóm | F-016, F-002 | Chủ sản phẩm | Deferred | Chưa xem file. CSV mẫu theo trường của F-002 (spec F-016); kiểm lại khi nhập lần đầu (2026-12-06) |
| Q-004 | 6 | Hiện bạn có khoảng bao nhiêu tài sản, trên bao nhiêu nền tảng? | Câu hỏi mở — đang giả định ~30 tài sản / ~10 nền tảng | Mục tiêu tốc độ F-005, NFR Capacity | Chủ sản phẩm | Answered | Giữ giả định ~30 tài sản / ~10 nền tảng; đếm thật khi nhập CSV lần đầu (2026-12-06) |
