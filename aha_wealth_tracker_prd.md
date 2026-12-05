# Product Requirements Document (PRD)
## Aha — Personal Wealth Tracker for Android

- **Phiên bản:** 0.2
- **Trạng thái:** Draft — đã chốt tên sản phẩm và định hướng thương hiệu; còn các quyết định nghiệp vụ/technical cần xác nhận
- **Nền tảng giai đoạn 1:** Android
- **Định hướng giai đoạn 2:** Portfolio Analytics
- **Ngôn ngữ sản phẩm:** Tiếng Việt (mặc định) và Tiếng Anh
- **Tiền tệ cơ sở:** VND (mặc định) và USD

---

## 1. Tổng quan sản phẩm

### 1.0 Thương hiệu và định vị

- **Tên sản phẩm:** Aha
- **Tên hiển thị đề xuất:** `aha.` (wordmark); tên chức năng: `aha. wealth`
- **Tagline:** “Understand More. Own Better.”
- **Ý nghĩa tên gọi:** “Aha” đại diện cho khoảnh khắc nhận ra và hiểu rõ hơn — trong sản phẩm này là hiểu rõ tình hình tài chính, cấu trúc tài sản và những lựa chọn của bản thân.
- **Định vị:** Ứng dụng quản lý tài sản cá nhân giúp người dùng nhìn rõ bức tranh tài chính, không phải nền tảng giao dịch hay tư vấn đầu tư.
- **Tính cách thương hiệu:** Minimal, Intelligent, Calm.
- **Triết lý:** Self-awareness & Financial Clarity.

**Định hướng nhận diện ban đầu**

| Thành phần | Đề xuất |
|---|---|
| Màu chủ đạo | Deep Forest `#202C28` |
| Nền sáng | Warm Ivory `#EAE7DC` |
| Màu phụ | Sage `#A9B6A9` |
| Điểm nhấn | Muted Gold `#B89A70` |
| Typography | Manrope hoặc Inter |
| Phong cách UI | Tối giản, rõ thứ bậc thông tin, hạn chế trang trí và hiệu ứng gây nhiễu |

**Kiến trúc tên sản phẩm:** `aha. wealth` dành cho quản lý tài sản ở Phase 1; `aha. analytics` là định hướng mở rộng phân tích danh mục ở Phase 2.

> Lưu ý: Tên Aha và hệ thống nhận diện hiện là quyết định sản phẩm nội bộ. Chưa thực hiện tra cứu nhãn hiệu, tên miền hoặc khả năng đăng ký thương hiệu; cần kiểm tra trước khi phát hành thương mại.

### 1.1 Bối cảnh

Người dùng đang phân bổ tiền và tài sản trên nhiều loại tài sản và nền tảng khác nhau, ví dụ:

- Vàng
- Cổ phiếu
- ETF
- Quỹ mở
- Tiền gửi ngân hàng
- Quỹ khẩn cấp
- Quỹ tiết kiệm cho con
- Tiền mặt và các tài sản tài chính khác

Thông tin bị phân tán khiến người dùng khó nắm bắt tổng tài sản, vị trí lưu giữ, mục tiêu sử dụng, lịch sử biến động và tình hình tài chính tổng thể.

### 1.2 Vấn đề cần giải quyết

Ứng dụng cần giúp người dùng trả lời nhanh và đáng tin cậy:

1. Hiện tôi đang sở hữu những tài sản nào?
2. Tổng giá trị tài sản và tài sản ròng hiện tại là bao nhiêu?
3. Tài sản nằm ở nền tảng/tài khoản nào?
4. Tài sản đang phục vụ mục tiêu tài chính nào?
5. Giá trị tài sản thay đổi như thế nào theo thời gian?
6. Tôi có thể cập nhật và đối soát dữ liệu dễ dàng không?

### 1.3 Tầm nhìn sản phẩm

Xây dựng Aha — một ứng dụng quản lý tài sản cá nhân tập trung, bảo mật và dễ sử dụng; tạo nền tảng dữ liệu đáng tin cậy để mở rộng thành hệ thống phân tích danh mục đầu tư trong tương lai.

### 1.4 Định hướng sản phẩm

- **Phase 1 — Personal Wealth Tracker:** Quản lý tài sản, tài khoản, giao dịch, mục tiêu tài chính, tổng tài sản và báo cáo cơ bản.
- **Phase 2 — Portfolio Analytics:** Phân tích hiệu suất, lợi nhuận, rủi ro, phân bổ, benchmark và hỗ trợ quyết định đầu tư.

PRD này chỉ quy định phạm vi Phase 1, nhưng yêu cầu thiết kế dữ liệu có khả năng hỗ trợ Phase 2.

---

## 2. Mục tiêu và tiêu chí thành công

### 2.1 Mục tiêu

- Tập hợp tài sản cá nhân từ nhiều nền tảng vào một nơi.
- Cung cấp góc nhìn tổng thể về tài sản và nghĩa vụ tài chính.
- Ghi nhận được lịch sử giao dịch và thay đổi giá trị.
- Phân loại tài sản theo loại, tài khoản và mục tiêu tài chính.
- Hỗ trợ cập nhật thủ công thuận tiện, hoạt động offline.
- Bảo vệ dữ liệu tài chính cá nhân.

### 2.2 Tiêu chí thành công MVP

Các tiêu chí định lượng cần được xác nhận trong quá trình thiết kế và kiểm thử:

- Người dùng có thể thêm một tài sản mới trong vòng 1 phút với luồng nhập liệu cơ bản.
- Dashboard thể hiện tổng tài sản từ tất cả tài sản đã ghi nhận.
- Người dùng có thể xem lại lịch sử giao dịch và lịch sử định giá.
- Tổng số dư theo tài khoản và tổng giá trị tài sản không bị tính trùng.
- Người dùng có thể backup và khôi phục dữ liệu.
- Các thao tác quản lý cơ bản hoạt động khi không có Internet.

---

## 3. Người dùng mục tiêu và use cases

### 3.1 Người dùng mục tiêu

Cá nhân tự quản lý tài chính, sở hữu nhiều loại tài sản và sử dụng nhiều nền tảng lưu giữ/đầu tư. Không yêu cầu người dùng có kiến thức tài chính chuyên sâu.

### 3.2 Use cases chính

- Xem tổng quan tài sản cá nhân.
- Thêm, chỉnh sửa và lưu trữ thông tin tài sản.
- Quản lý tài khoản/nền tảng lưu giữ tài sản.
- Ghi nhận mua, bán, nạp, rút, nhận lãi và các biến động khác.
- Cập nhật giá trị tài sản tại một thời điểm.
- Tạo và theo dõi mục tiêu tài chính.
- Xem phân bổ tài sản theo loại, tài khoản và mục tiêu.
- Xem báo cáo tài sản theo thời gian.
- Xuất dữ liệu và khôi phục khi đổi thiết bị.

---

## 4. Phạm vi sản phẩm

### 4.1 In scope — Phase 1

1. Dashboard tổng quan.
2. Quản lý tài sản đa loại.
3. Quản lý tài khoản/nền tảng.
4. Ghi nhận giao dịch và lịch sử.
5. Cập nhật định giá thủ công.
6. Quản lý mục tiêu tài chính.
7. Phân bổ tài sản vào mục tiêu.
8. Báo cáo và biểu đồ cơ bản.
9. Tìm kiếm, lọc và sắp xếp.
10. Backup/restore dữ liệu.
11. Cài đặt cơ bản và bảo mật ứng dụng.
12. Hoạt động offline.

### 4.2 Out of scope — Phase 1

- Kết nối trực tiếp với ngân hàng, công ty chứng khoán hoặc nền tảng đầu tư.
- Tự động đồng bộ giao dịch từ tài khoản bên ngoài.
- Tự động cập nhật giá thị trường.
- Khuyến nghị mua/bán tài sản.
- Dự báo lợi nhuận hoặc thị trường.
- Phân tích rủi ro chuyên sâu.
- Tính benchmark, TWR, XIRR hoặc CAGR chính thức.
- Multi-user, chia sẻ danh mục hoặc quản lý tài sản gia đình nhiều người.
- Web app hoặc iOS app.
- Backend/cloud sync bắt buộc.

---

## 5. Khái niệm và quy tắc nghiệp vụ

### 5.1 Asset — Tài sản

Đại diện cho tài sản người dùng đang sở hữu hoặc khoản tiền được quản lý.

Ví dụ:

- Vàng: có thể quản lý theo gram, chỉ, lượng hoặc đơn vị tùy cấu hình.
- Cổ phiếu/ETF: mã chứng khoán, số lượng đơn vị.
- Quỹ mở: số chứng chỉ quỹ.
- Tiền gửi: số dư gốc và thông tin kỳ hạn nếu cần.
- Tiền mặt: số dư.
- Tài sản khác: giá trị do người dùng cập nhật.

Mỗi tài sản cần có loại tài sản, tài khoản lưu giữ, đơn vị đo, tiền tệ, phương pháp định giá và trạng thái.

### 5.2 Account — Tài khoản/nền tảng

Đại diện cho nơi tài sản được lưu giữ hoặc quản lý.

Ví dụ:

- Ngân hàng A
- Công ty chứng khoán B
- Nền tảng quỹ mở C
- Ví điện tử
- Tài khoản tiền mặt cá nhân
- Nơi lưu giữ vàng

Account không nhất thiết là tài khoản đăng nhập. Phase 1 không lưu username, password hoặc thông tin xác thực của nền tảng bên ngoài.

### 5.3 Asset Class — Nhóm tài sản

Phân loại tài sản theo bản chất, ví dụ:

- Tiền mặt
- Tiền gửi
- Vàng/kim loại quý
- Cổ phiếu
- ETF
- Quỹ mở
- Trái phiếu
- Bất động sản
- Tài sản khác

Cần hỗ trợ nhóm mặc định và khả năng mở rộng nhóm tùy chỉnh.

### 5.4 Financial Goal — Mục tiêu tài chính

Ví dụ:

- Quỹ khẩn cấp
- Quỹ tiết kiệm cho con
- Mua nhà
- Nghỉ hưu
- Tích lũy dài hạn
- Mục tiêu tùy chỉnh

Mỗi mục tiêu có tên, số tiền mục tiêu, ngày mục tiêu tùy chọn, mô tả và trạng thái.

### 5.5 Goal Allocation — Phân bổ tài sản vào mục tiêu

Một tài sản có thể được phân bổ cho một hoặc nhiều mục tiêu, nhưng tổng số tiền phân bổ không được vượt quá giá trị tài sản có thể phân bổ.

Phân bổ mục tiêu là cách nhìn quản trị tài chính, không tạo ra tài sản mới và không làm tăng tổng tài sản.

Nếu một tài khoản có số dư 100 triệu và phân bổ 60 triệu vào quỹ khẩn cấp, 40 triệu vào quỹ cho con, tổng tài sản vẫn là 100 triệu.

### 5.6 Transaction — Giao dịch

Giao dịch là sự kiện làm thay đổi số lượng tài sản, số dư, giá vốn hoặc dòng tiền.

Các loại giao dịch Phase 1 dự kiến:

- Buy / Mua
- Sell / Bán
- Deposit / Nạp tiền
- Withdraw / Rút tiền
- Transfer / Chuyển tiền hoặc tài sản
- Interest / Nhận lãi
- Dividend / Nhận cổ tức
- Fee / Phí
- Adjustment / Điều chỉnh số dư
- Other / Khác

Cần phân biệt giao dịch chuyển nội bộ với dòng tiền đi vào/ra khỏi tổng tài sản để tránh tính sai hiệu suất trong Phase 2.

### 5.7 Valuation — Định giá

Lưu giá trị hoặc giá đơn vị của tài sản tại một thời điểm.

- Giá trị hiện tại có thời điểm cập nhật rõ ràng.
- Không mặc định giá trị cũ là giá thị trường hiện tại.
- Cho phép nhập giá trị tổng hoặc giá đơn vị tùy loại tài sản.
- Lưu nguồn định giá: nhập thủ công, giá giao dịch, nguồn khác.
- Cho phép xem lịch sử định giá.

### 5.8 Net Worth — Tài sản ròng

**Tài sản ròng = Tổng tài sản − Tổng nợ phải trả**

Phase 1 nên hỗ trợ ghi nhận nghĩa vụ tài chính cơ bản, dù việc quản lý nợ có thể được ưu tiên ở phiên bản sau của MVP.

Không được gọi tổng tài sản là tài sản ròng nếu chưa ghi nhận nợ.

---

## 6. Functional Requirements

### FR-01 — Dashboard

Ứng dụng phải:

- Hiển thị tổng tài sản.
- Hiển thị tổng nợ và tài sản ròng nếu người dùng quản lý nợ.
- Hiển thị thời điểm cập nhật dữ liệu gần nhất.
- Hiển thị phân bổ tài sản theo nhóm.
- Hiển thị phân bổ theo tài khoản.
- Hiển thị phân bổ theo mục tiêu tài chính.
- Hiển thị biểu đồ biến động tổng tài sản theo thời gian khi có dữ liệu lịch sử.
- Cho phép ẩn số tiền nhạy cảm.
- Cho phép nhấn vào số liệu để xem danh sách tài sản liên quan.

### FR-02 — Quản lý tài sản

Người dùng có thể:

- Tạo tài sản.
- Xem chi tiết tài sản.
- Chỉnh sửa thông tin.
- Đóng/ngừng theo dõi tài sản mà không xóa lịch sử.
- Tìm kiếm, lọc và sắp xếp tài sản.
- Xem giá trị hiện tại, giá vốn nếu có, số lượng và lịch sử định giá.
- Gắn tài sản với một account và asset class.
- Chọn tiền tệ và đơn vị đo.

Thông tin tài sản tối thiểu:

- Tên
- Loại tài sản
- Tài khoản/nền tảng
- Số lượng hoặc số dư
- Đơn vị
- Tiền tệ
- Giá trị hiện tại
- Ngày định giá
- Ghi chú
- Trạng thái

### FR-03 — Quản lý tài khoản

Người dùng có thể:

- Tạo, sửa và lưu trữ account.
- Đặt tên, loại account, nền tảng và ghi chú.
- Xem tổng giá trị tài sản thuộc account.
- Xem danh sách tài sản và giao dịch liên quan.

Không lưu thông tin đăng nhập của nền tảng bên ngoài.

### FR-04 — Quản lý giao dịch

Người dùng có thể:

- Tạo giao dịch.
- Chọn tài sản liên quan.
- Chọn loại giao dịch.
- Nhập ngày, số lượng, đơn giá, phí và tổng tiền.
- Thêm ghi chú.
- Sửa hoặc hủy giao dịch; hệ thống phải cập nhật lại số dư và các giá trị dẫn xuất.
- Xem lịch sử giao dịch theo tài sản, account, loại giao dịch và khoảng thời gian.

Các giao dịch chuyển tài sản nội bộ phải liên kết nguồn và đích hoặc được ghi nhận theo cách không làm thay đổi tổng tài sản.

### FR-05 — Cập nhật định giá

Người dùng có thể:

- Cập nhật giá đơn vị hoặc tổng giá trị.
- Ghi nhận ngày và nguồn định giá.
- Xem lịch sử định giá.
- Nhận cảnh báo dữ liệu định giá đã cũ theo ngưỡng cấu hình.

### FR-06 — Mục tiêu tài chính

Người dùng có thể:

- Tạo, chỉnh sửa, tạm dừng và hoàn thành mục tiêu.
- Thiết lập số tiền mục tiêu.
- Thiết lập ngày mục tiêu tùy chọn.
- Phân bổ tài sản vào mục tiêu.
- Xem số tiền đã phân bổ và tỷ lệ hoàn thành.
- Xem lịch sử tiến độ.

Tỷ lệ hoàn thành được tính dựa trên giá trị phân bổ hiện tại so với số tiền mục tiêu, không cộng trùng tài sản.

### FR-07 — Báo cáo cơ bản

Ứng dụng phải cung cấp:

- Tổng tài sản theo nhóm tài sản.
- Tổng tài sản theo account.
- Tổng tài sản theo mục tiêu.
- Lịch sử tổng tài sản theo ngày/tháng.
- Lịch sử dòng tiền nạp/rút.
- Tóm tắt giá vốn và giá trị hiện tại đối với tài sản có dữ liệu giá vốn.
- Lãi/lỗ ước tính đơn giản khi đủ dữ liệu.

Báo cáo Phase 1 phải ghi rõ đây là số liệu quản lý, không phải báo cáo hiệu suất đầu tư chuẩn hóa.

### FR-08 — Tìm kiếm và lọc

Hỗ trợ tìm kiếm theo tên tài sản, account và ghi chú; lọc theo loại tài sản, account, mục tiêu và trạng thái.

### FR-09 — Backup và Restore

Ứng dụng phải:

- Cho phép xuất dữ liệu ra file.
- Cho phép nhập file backup hợp lệ.
- Có xác nhận trước khi ghi đè hoặc hợp nhất dữ liệu.
- Kiểm tra phiên bản schema và tính toàn vẹn dữ liệu.
- Thông báo lỗi rõ ràng nếu backup không hợp lệ.

Định dạng backup cần được lựa chọn trong Technical Design; đề xuất JSON có version schema hoặc SQLite backup được mã hóa.

### FR-10 — Cài đặt

- Chọn tiền tệ cơ sở.
- Chọn định dạng ngày và số.
- Bật/tắt ẩn số dư.
- Thiết lập khóa ứng dụng bằng PIN hoặc sinh trắc học nếu được hỗ trợ.
- Quản lý backup.
- Xem thông tin phiên bản ứng dụng.

---

## 7. Non-functional Requirements

### NFR-01 — Bảo mật và riêng tư

- Dữ liệu tài chính mặc định được lưu cục bộ.
- Không gửi dữ liệu tài chính ra ngoài nếu chưa có sự đồng ý rõ ràng.
- Không lưu thông tin đăng nhập ngân hàng hoặc sàn đầu tư.
- Hỗ trợ khóa ứng dụng.
- Cân nhắc mã hóa dữ liệu nhạy cảm tại rest.
- Không ghi số dư, giao dịch hoặc thông tin nhạy cảm vào log production.
- Backup có thể chứa dữ liệu nhạy cảm và cần cảnh báo người dùng.

### NFR-02 — Offline-first

- Các chức năng xem và quản lý dữ liệu cốt lõi hoạt động offline.
- Không phụ thuộc API bên ngoài để mở app hoặc xem dashboard.
- Các tính năng online trong tương lai không được làm mất khả năng sử dụng local.

### NFR-03 — Tính chính xác

- Sử dụng kiểu số thập phân phù hợp cho tiền và số lượng tài sản; tránh floating-point cho phép tính tài chính cốt lõi.
- Quy định rõ quy tắc làm tròn theo tiền tệ và đơn vị tài sản.
- Không tính giao dịch chuyển nội bộ là dòng tiền bên ngoài.
- Không tính phân bổ mục tiêu thành tài sản mới.
- Các số liệu tổng hợp phải có thể đối soát với dữ liệu gốc.

### NFR-04 — Hiệu năng

- Dashboard phản hồi nhanh với danh mục cá nhân quy mô thông thường.
- Danh sách hỗ trợ phân trang hoặc tải theo lô khi dữ liệu lớn.
- Các phép tổng hợp nặng không chạy trên main thread.
- Mục tiêu hiệu năng cụ thể sẽ được xác nhận trong giai đoạn technical design và testing.

### NFR-05 — Khả năng bảo trì và mở rộng

- Phân tách UI, domain logic và data layer.
- Domain model không phụ thuộc trực tiếp vào UI framework.
- Hỗ trợ migration database có kiểm soát.
- Dữ liệu Phase 1 phải đủ nền tảng cho hiệu suất và phân tích Phase 2.
- Tránh thiết kế quá mức cho backend/cloud khi chưa có nhu cầu thực tế.

### NFR-06 — Khả năng sử dụng

- Luồng thêm tài sản và ghi giao dịch ngắn, dễ hiểu.
- Có validation và thông báo lỗi rõ ràng.
- Hỗ trợ trạng thái empty, loading, error và dữ liệu cũ.
- Tránh yêu cầu người dùng nhập quá nhiều trường không cần thiết.

---

## 8. Đề xuất UX và Navigation

### 8.1 Navigation chính

Đề xuất Bottom Navigation 4 mục:

1. **Tổng quan** — Dashboard
2. **Tài sản** — Danh sách tài sản và tài khoản
3. **Mục tiêu** — Financial Goals
4. **Lịch sử** — Transactions và reports

Nút hành động nhanh có thể đặt ở Dashboard hoặc navigation để thêm tài sản/giao dịch.

### 8.2 Luồng thêm tài sản

1. Người dùng chọn Add Asset.
2. Chọn loại tài sản.
3. Nhập tên và account.
4. Nhập số lượng/số dư, đơn vị và tiền tệ.
5. Nhập giá trị hiện tại hoặc giá đơn vị.
6. Nhập giá vốn nếu có.
7. Chọn mục tiêu phân bổ tùy chọn.
8. Xác nhận lưu.
9. Dashboard và các báo cáo cập nhật.

### 8.3 Luồng ghi giao dịch

1. Chọn Add Transaction.
2. Chọn tài sản và loại giao dịch.
3. Nhập ngày, số lượng, giá, phí hoặc tổng tiền phù hợp.
4. Xem trước tác động đến số dư.
5. Xác nhận.
6. Cập nhật số dư, lịch sử và dữ liệu tổng hợp.

---

## 9. Data Model định hướng

Đây là mô hình khái niệm, chưa phải schema database cuối cùng.

### 9.1 Entity chính

#### AssetClass
- id
- name
- type
- icon
- is_system
- created_at
- updated_at

#### Account
- id
- name
- provider
- account_type
- currency
- note
- status
- created_at
- updated_at

#### Asset
- id
- name
- asset_class_id
- account_id
- symbol (nullable)
- quantity
- unit
- currency
- cost_basis (nullable)
- valuation_method
- status
- note
- created_at
- updated_at

#### Transaction
- id
- asset_id
- transaction_type
- transaction_date
- quantity (nullable)
- unit_price (nullable)
- gross_amount
- fee
- net_amount
- currency
- external_flow_type
- transfer_group_id (nullable)
- note
- created_at
- updated_at
- status

#### Valuation
- id
- asset_id
- valuation_date
- quantity (nullable)
- unit_price (nullable)
- total_value
- currency
- source
- note
- created_at

#### FinancialGoal
- id
- name
- target_amount
- currency
- target_date (nullable)
- description
- status
- created_at
- updated_at

#### GoalAllocation
- id
- goal_id
- asset_id
- allocated_amount
- currency
- created_at
- updated_at

#### Liability (có thể đưa vào MVP hoặc phiên bản kế tiếp)
- id
- name
- account_id (nullable)
- liability_type
- outstanding_amount
- currency
- valuation_date
- note
- status

#### AppSettings
- key
- value
- updated_at

### 9.2 Nguyên tắc dữ liệu

- Mỗi entity có ID ổn định.
- Lưu timestamp tạo/cập nhật.
- Giao dịch và định giá là dữ liệu lịch sử; không chỉ lưu đè số liệu mới.
- Dữ liệu xóa nên ưu tiên soft delete/archive khi có lịch sử liên quan.
- Tiền tệ và đơn vị tài sản phải được ghi rõ.
- Có schema version cho database và backup.
- Cần xác định rõ trường nào là dữ liệu gốc, trường nào là dữ liệu dẫn xuất.

---

## 10. Công nghệ đề xuất

| Layer | Đề xuất |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Architecture | MVVM + domain/data separation |
| Local Database | Room |
| Async | Kotlin Coroutines + Flow |
| Dependency Injection | Hilt |
| Background Tasks | WorkManager khi có tác vụ nền phù hợp |
| Navigation | Navigation Compose |
| Charts | Thư viện Compose chart được đánh giá tại thời điểm triển khai |
| Security | Android Keystore, BiometricPrompt; mã hóa DB/backup theo threat model |
| Testing | JUnit, coroutine testing, Room/database tests, Compose UI tests |

Đây là đề xuất ban đầu. Cần xác nhận phiên bản thư viện, khả năng tương thích và nhu cầu mã hóa trước khi chốt Technical Blueprint.

---

## 11. Kế hoạch phát triển

### Milestone 1 — Product & Domain Foundation
- Chốt PRD.
- Chốt định nghĩa tài sản, account, transaction, valuation và goal.
- Xác định quy tắc tính tổng tài sản và chuyển nội bộ.
- Thiết kế database schema.
- Thiết lập project và architecture.

### Milestone 2 — Asset & Account Management
- CRUD account.
- CRUD asset.
- Asset class mặc định.
- Search, filter, sort.
- Asset detail.

### Milestone 3 — Transaction & Valuation
- Ghi nhận giao dịch.
- Cập nhật số lượng và số dư.
- Lịch sử định giá.
- Đối soát dữ liệu.
- Xử lý sửa/hủy giao dịch.

### Milestone 4 — Dashboard & Reports
- Tổng tài sản.
- Phân bổ theo loại/account.
- Biểu đồ lịch sử.
- Thời điểm cập nhật dữ liệu.
- Ẩn số dư.

### Milestone 5 — Financial Goals
- CRUD mục tiêu.
- Phân bổ tài sản.
- Tiến độ mục tiêu.
- Validation chống phân bổ trùng/vượt giá trị.

### Milestone 6 — Backup, Security & Release
- Backup/restore.
- Khóa ứng dụng.
- Kiểm thử tính chính xác.
- Kiểm thử offline.
- Hoàn thiện UX và phát hành MVP.

---

## 12. Rủi ro và quyết định cần xác nhận

### 12.1 Rủi ro

- **Sai lệch số liệu:** giao dịch sửa/hủy không cập nhật đúng số dư hoặc báo cáo.
- **Tính trùng tài sản:** tiền chuyển giữa tài khoản bị tính thành tài sản mới hoặc dòng tiền mới.
- **Định giá cũ:** dashboard thể hiện số liệu không còn cập nhật nhưng người dùng hiểu là giá hiện tại.
- **Khác biệt đơn vị:** vàng, chứng khoán, quỹ và tiền gửi có đơn vị/chu kỳ định giá khác nhau.
- **Phân bổ mục tiêu trùng:** cùng một tài sản được gán toàn bộ cho nhiều mục tiêu.
- **Mất dữ liệu:** thiết bị hỏng hoặc người dùng cài lại app mà chưa backup.
- **Scope creep:** tích hợp giá thị trường, cloud sync và analytics quá sớm làm chậm MVP.

### 12.2 Các câu hỏi cần chốt trước Technical Design

1. Có quản lý nợ phải trả trong MVP không?
2. Có cần hỗ trợ nhiều loại tiền tệ ngay từ đầu không?
3. Người dùng nhập số lượng và giá đơn vị, hay có thể nhập trực tiếp tổng giá trị?
4. Giao dịch có phải nguồn dữ liệu chính để tính số dư, hay cho phép chỉnh sửa số dư trực tiếp?
5. Mục tiêu tài chính có thể phân bổ một tài sản cho nhiều mục tiêu không?
6. Backup dùng file JSON, SQLite hay định dạng khác?
7. Có yêu cầu mã hóa toàn bộ database hay chỉ bảo vệ backup và khóa app?
8. App có cần hỗ trợ nhiều danh mục/người dùng trong tương lai gần không?

---

## 13. Định hướng Phase 2 — Portfolio Analytics

Phase 2 không thuộc MVP, nhưng cần được hỗ trợ bởi dữ liệu Phase 1.

Các tính năng dự kiến:

- Tính hiệu suất theo dòng tiền và thời gian.
- XIRR/IRR và TWR khi dữ liệu đủ chính xác.
- Lợi nhuận đã thực hiện và chưa thực hiện.
- Benchmark theo loại tài sản.
- Phân tích tỷ trọng và mức độ tập trung.
- Phân tích biến động và rủi ro.
- Tự động cập nhật giá thị trường từ nguồn phù hợp.
- Cảnh báo tỷ trọng vượt ngưỡng mục tiêu.
- Báo cáo và insight hỗ trợ quyết định đầu tư.

**Nguyên tắc:** Phase 2 là lớp phân tích trên dữ liệu quản lý tài sản đã có; không nên làm hỏng hoặc thay đổi ý nghĩa dữ liệu gốc của Phase 1.

---

## 14. Definition of Done — MVP

MVP được xem là sẵn sàng phát hành khi:

- Người dùng tạo và quản lý account, asset, goal được.
- Ghi nhận và xem lại transaction được.
- Cập nhật và xem lịch sử valuation được.
- Dashboard tổng hợp đúng dữ liệu.
- Tài sản phân bổ vào goal không bị tính trùng.
- Chuyển tiền nội bộ không làm tăng tổng tài sản.
- Sửa/hủy giao dịch cập nhật đúng các dữ liệu dẫn xuất.
- Báo cáo có thể đối soát với dữ liệu gốc.
- App hoạt động offline cho chức năng cốt lõi.
- Backup và restore được kiểm thử.
- Có cơ chế khóa app và chính sách bảo vệ dữ liệu phù hợp.
- Không còn lỗi nghiêm trọng đã biết liên quan đến tính đúng của dữ liệu tài chính.

---

## 15. Tài liệu tiếp theo

Sau khi xác nhận PRD, các tài liệu nên được tạo theo thứ tự:

1. **Domain Model & Business Rules** — định nghĩa entity, quan hệ và quy tắc tính toán.
2. **Database Schema** — Room entities, indexes, constraints và migration.
3. **UX/UI Specification** — screen map, wireframes và interaction states.
4. **Technical Architecture** — module boundaries, repositories, use cases và dependency graph.
5. **Implementation Plan** — backlog, task breakdown và acceptance criteria.
6. **Testing Strategy** — unit, integration, database, UI và financial correctness tests.

