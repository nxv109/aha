# Aha — Logo v0.2

- **Trạng thái:** Draft, chờ duyệt
- **Dựa trên:** PRD mục 1.0 (wordmark `aha.`, tagline "Understand More. Own Better.", bảng màu nhận diện), [aha-design-tokens.md](../aha-design-tokens.md) mục 1 (màu thương hiệu)

## 1. Ý tưởng

- **Ký hiệu:** chữ **A** hoa dựng bằng hai chân ivory và một thanh ngang, nét tròn đầu. Đỉnh A là **một chấm vàng**, có viền khoét tách khỏi hai chân.
- **Understand More:** hai chân là con đường đi lên, càng lên càng thấy rõ. **Own Better:** chấm vàng ở đỉnh là điều bạn nắm được, đúng khoảnh khắc "aha".
- **Tính cách:** Minimal (một chữ cái, hai màu và một điểm nhấn), Intelligent (hình học chính xác), Calm (nét dày, đều, nhiều khoảng trống).
- **Một điểm nhấn vàng** trên mỗi bản logo, theo quy tắc màu của design token.
- **Wordmark** vẫn là `aha.` chữ thường theo PRD, vẽ bằng nét hình học riêng, chấm vàng ở cuối. Ký hiệu (A hoa) và wordmark (a thường) cùng bảng màu và cùng chấm vàng nhưng không cùng một họ chữ. Nếu muốn đồng bộ hơn thì vẽ lại wordmark theo nét của ký hiệu (xem mục 5).

## 2. Màu

| Vai trò | Token | Giá trị |
|---|---|---|
| Nền icon, chữ trên nền sáng | `brand.forest` | `#202C28` |
| Chữ A trên nền tối | `brand.ivory` | `#EAE7DC` |
| Chấm vàng | `brand.gold` | `#B89A70` |

Logo là nhãn hiệu nên không bị ràng buộc tỷ lệ tương phản 3:1 của thành phần giao diện (chấm vàng trên nền ivory chỉ 2.15:1). Chấm là điểm nhấn, không mang thông tin.

## 3. Bộ file

| File | Dùng cho |
|---|---|
| [aha-app-icon.svg](aha-app-icon.svg) | Icon đầy đủ (nền forest), dùng cho bản xem trước, ảnh cửa hàng, icon cũ (legacy) |
| [aha-icon-foreground.svg](aha-icon-foreground.svg), [aha-icon-background.svg](aha-icon-background.svg) | Hai lớp của adaptive icon (lưới 108dp) |
| [aha-icon-monochrome.svg](aha-icon-monochrome.svg) | Lớp `monochrome` của adaptive icon (themed icon, Android 13+) |
| [aha-symbol-on-light.svg](aha-symbol-on-light.svg), [aha-symbol-on-dark.svg](aha-symbol-on-dark.svg) | Ký hiệu riêng, nền trong suốt (màn khởi động, màn khoá, About) |
| [aha-wordmark-on-light.svg](aha-wordmark-on-light.svg), [aha-wordmark-on-dark.svg](aha-wordmark-on-dark.svg) | `aha.` ngang, nền trong suốt |

- Chữ A là **một đường viền duy nhất** (không dùng mặt nạ), viền khoét quanh chấm là lỗ thật. Vì vậy các file này dùng đúng trên mọi nền và chuyển được sang vector drawable.
- Toàn bộ là hình vẽ bằng đường, không phụ thuộc font.
- [explorations/](explorations/) giữ các hướng đã thử (B, D, E, F, H, I, FA, HA, IA) và 3 trang so sánh, chỉ để tham khảo.

## 4. Quy tắc dùng

- **Vùng trống:** quanh ký hiệu chừa tối thiểu bằng bề dày một chân của chữ A.
- **Cỡ tối thiểu:** ký hiệu 24dp, wordmark cao 16dp (tính cả chiều cao chữ "h"). Từ cỡ 32dp trở xuống khoang giữa chữ A gần như kín, chữ A vẫn đọc được nhờ hai chân và chấm vàng.
- **Glyph nằm trong vùng an toàn 66dp** của adaptive icon: điểm xa tâm nhất cách 30,67 trên 33, mọi mặt nạ (tròn, vuông bo, giọt nước) đều không cắt chữ.
- **Không:** đổi màu chấm, thêm bóng hay gradient, kéo giãn, xoay, đặt ký hiệu trên nền sage hoặc vàng, bỏ viền khoét quanh chấm vàng.
- Bản một màu (in, khắc, dấu chìm): dùng forest hoặc ivory cho cả chấm; viền khoét vẫn giữ để chấm tách khỏi hai chân.

## 5. Chưa làm / cần quyết định

- Wordmark chữ thường và ký hiệu chữ hoa chưa cùng một họ nét. Cần quyết: giữ `aha.` như PRD hay vẽ lại wordmark theo nét của chữ A.
- Chưa nối vào app: manifest chưa khai báo `android:icon`. Bước nối cần chuyển SVG sang vector drawable và thêm `mipmap-anydpi/ic_launcher.xml`.
- Chưa tra cứu nhãn hiệu, tên miền (PRD mục 1.0 đã nêu). Cần kiểm tra trước khi phát hành thương mại.
- Cần kiểm tra trên máy thật với launcher có mặt nạ khác nhau và themed icon.
