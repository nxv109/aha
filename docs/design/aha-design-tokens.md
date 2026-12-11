# Aha — Bộ design token v0.1

- **Trạng thái:** Draft, chờ duyệt
- **Nguồn giá trị:** [aha-design-tokens.json](aha-design-tokens.json) (định dạng W3C Design Tokens, nhập được vào Figma Variables qua Tokens Studio và sinh code qua Style Dictionary). File này là bản đọc cho người, nếu lệch thì JSON là chuẩn.
- **Dựa trên:** PRD mục 1.0 (nhận diện), FR-01 (Dashboard), NFR-06 (khả năng sử dụng)
- **Tính cách:** Minimal, Intelligent, Calm — ít màu, nhiều khoảng trống, số liệu là nhân vật chính.

---

## 1. Màu thương hiệu

| Token | Giá trị | Vai trò |
|---|---|---|
| `brand.forest` | `#202C28` | Chữ chính, nút chính (sáng), nền thẻ (tối) |
| `brand.ivory` | `#EAE7DC` | Nền màn hình (sáng), chữ chính (tối) |
| `brand.sage` | `#A9B6A9` | Vùng nhấn nhẹ, nút chính (tối) |
| `brand.gold` | `#B89A70` | Điểm nhấn — dùng ít, chủ yếu làm **nền**, không làm chữ trên nền sáng |

## 2. Màu giao diện theo vai trò

Code và thiết kế chỉ gọi tên vai trò (`onSurface`, `gain`…), không gọi mã màu.

| Token | Sáng | Tối | Dùng cho |
|---|---|---|---|
| `background` | `#EAE7DC` | `#141C19` | Nền màn hình |
| `surface` | `#F6F4EE` | `#202C28` | Thẻ, bottom sheet, **nền biểu đồ** |
| `surfaceContainer` | `#E1DDD0` | `#2A3833` | Ô nhập liệu, chip, vùng phân nhóm |
| `onSurface` | `#202C28` | `#EAE7DC` | Chữ chính, số tiền |
| `onSurfaceVariant` | `#56625C` | `#A9B6A9` | Chữ phụ, nhãn, thời điểm cập nhật |
| `primary` | `#202C28` | `#A9B6A9` | Nút chính, tab đang chọn |
| `onPrimary` | `#EAE7DC` | `#141C19` | Chữ trên nút chính |
| `primaryContainer` | `#A9B6A9` | `#2A3833` | Nút phụ có nền, FAB, chỉ báo tab |
| `onPrimaryContainer` | `#202C28` | `#EAE7DC` | Chữ trên `primaryContainer` |
| `accent` | `#B89A70` | `#B89A70` | Nền điểm nhấn: huy hiệu mục tiêu, thanh tiến độ |
| `onAccent` | `#202C28` | `#202C28` | Chữ trên nền vàng |
| `accentText` | `#7A5C30` | `#C9AE86` | Khi bắt buộc dùng chữ màu vàng |
| `outline` | `#76837B` | `#7A8A82` | Viền ô nhập, viền nút viền |
| `outlineVariant` | `#D6D2C5` | `#34433D` | Đường kẻ phân cách (chỉ trang trí) |
| `gain` | `#276B4A` | `#6FC59A` | Lãi, tăng |
| `loss` | `#A3432F` | `#EE9480` | Lỗ, giảm |
| `warning` | `#86570C` | `#E8B866` | Dữ liệu cũ, định giá quá hạn |
| `error` | `#B3261E` | `#FFB4AB` | Lỗi nhập liệu, lỗi hệ thống |
| `scrim` | `#141C19` | `#000000` | Màu lớp phủ sau dialog, bottom sheet (màu đặc) |
| `scrimOpacity` | 0.6 | 0.7 | Độ mờ của lớp phủ. Tách riêng vì các thành phần Material 3 tự ghi đè độ mờ của màu scrim |

### Các ô màu Material 3 còn lại

JSON khai báo **đủ 48 ô màu** của `ColorScheme`, đúng tên ô. Ô nào không khai báo, Material 3 tự điền màu mặc định của nó (tông tím) vào sheet, hộp thoại, ô nhập… Ô trùng giá trị dùng tham chiếu `{color.light.primary}` trong JSON.

| Token | Sáng | Tối | Dùng cho |
|---|---|---|---|
| `secondary` / `onSecondary` | = `primary` / `onPrimary` | = `primary` / `onPrimary` | Aha không có màu phụ riêng |
| `secondaryContainer` / `onSecondaryContainer` | = `primaryContainer` / `onPrimaryContainer` | `#44564E` / `#EAE7DC` | Ô nổi của mục đang chọn ở thanh điều hướng dưới. Tối không dùng `#2A3833` vì trùng màu nền thanh tab. Chip đang chọn (`AhaChoiceChip`) dùng `primary` / `onPrimary` như bản mẫu; nút chuyển (`AhaSegmentedSwitch`) là rãnh `surfaceContainer` với ô đang chọn `surface` |
| `tertiary` / `onTertiary` | = `accent` / `onAccent` | = `accent` / `onAccent` | |
| `tertiaryContainer` / `onTertiaryContainer` | `#EADBC4` / `#4A3517` | `#4A3D2A` / `#EAD9BF` | Nền nhấn tông vàng đồng |
| `onBackground` | = `onSurface` | = `onSurface` | |
| `surfaceVariant` | = `surfaceContainer` | = `surfaceContainer` | |
| `surfaceTint` | = `primary` | = `primary` | |
| `surfaceContainerLowest` | `#FBFAF6` | `#0F1613` | |
| `surfaceContainerLow` | = `surface` | = `surface` | Bottom sheet |
| `surfaceContainerHigh` | = `surface` | = `surface` | Hộp thoại, chọn ngày. Cố ý cùng màu với sheet thay vì tối hơn một bậc như quy ước Material 3 |
| `surfaceContainerHighest` | = `surfaceContainer` | = `surfaceContainer` | Ô nhập có nền, thẻ có nền, rãnh công tắc |
| `surfaceDim` / `surfaceBright` | = `surfaceContainer` / = `surfaceContainerLowest` | = `background` / = `outlineVariant` | |
| `inverseSurface` / `inverseOnSurface` | `#202C28` / `#EAE7DC` | `#EAE7DC` / `#202C28` | Snackbar |
| `inversePrimary` | `#A9B6A9` | `#44564E` | Nút trong Snackbar |
| `errorContainer` / `onErrorContainer` | `#F9DEDC` / `#410E0B` | `#8C1D18` / `#F9DEDC` | Nền thông báo lỗi |
| `primaryFixed`, `secondaryFixed`, `tertiaryFixed` (và các ô `…Dim`, `on…Fixed`, `on…FixedVariant`) | = container sáng tương ứng | = như sáng | Theo định nghĩa Material 3, ô fixed giống nhau ở hai chế độ. Aha hiện chưa dùng |

### Quy tắc dùng màu

- **Lãi/lỗ không chỉ dựa vào màu:** luôn kèm dấu `+`/`−` hoặc mũi tên ▲▼.
- **Vàng thương hiệu không làm chữ trên nền sáng** (tương phản chỉ 2.15:1). Cần chữ vàng thì dùng `accentText`.
- **Mỗi màn hình tối đa một điểm nhấn vàng**, để giữ cảm giác điềm tĩnh.
- **Chế độ ẩn số tiền** (FR-01) thay số bằng `•••••` cùng màu `onSurface`, không làm mờ.
- **Dark mode là bảng màu riêng**, không đảo ngược tự động.

### Độ tương phản đã kiểm tra (WCAG 2.x)

| Cặp | Tỷ lệ | Mức đạt |
|---|---|---|
| `onSurface` trên `background` (sáng) | 11.68 | AAA |
| `onSurfaceVariant` trên `background` (sáng) | 5.14 | AA |
| `accentText` / `gain` / `loss` / `warning` trên `background` (sáng) | 4.99 / 5.16 / 4.99 / 5.02 | AA |
| `onAccent` trên `accent` | 5.44 | AA |
| `onPrimary` trên `primary` (tối) | 8.22 | AAA |
| `onSurfaceVariant` trên `surfaceContainer` (tối) | 5.81 | AA |
| `gain` / `loss` / `warning` trên `surface` (tối) | 6.97 / 6.32 / 7.90 | AA |
| `outline` trên `background` (sáng) | 3.20 | Đạt 3:1 cho viền thành phần |
| `onSurfaceVariant` / `loss` trên `surfaceContainerHighest` (sáng) | 4.69 / 4.54 | AA |
| `onSurfaceVariant` trên `surfaceContainerHighest` (tối) | 5.81 | AA |
| `inverseOnSurface` trên `inverseSurface` | 11.68 | AAA |
| `inversePrimary` trên `inverseSurface` (sáng / tối) | 6.85 / 6.31 | AA |
| `onTertiaryContainer` trên `tertiaryContainer` (sáng / tối) | 8.51 / 7.62 | AAA |
| `onSecondaryContainer` trên `secondaryContainer` (tối) | 6.31 | AA |
| Ô nổi tab (`secondaryContainer`) so với nền thanh tab (`surfaceContainer`), sáng / tối | 1.55 / 1.57 | Chỉ để tách khối; trạng thái chọn còn có màu biểu tượng và chữ |

## 3. Màu biểu đồ theo nhóm tài sản

Thứ tự **cố định** theo PRD mục 5.3: màu đi theo nhóm tài sản, không theo thứ hạng. Lọc bớt nhóm không làm đổi màu các nhóm còn lại.

| # | Token | Nhóm | Sáng | Tối |
|---|---|---|---|---|
| 1 | `chart.cash` | Tiền mặt | `#448C56` | `#63AB74` |
| 2 | `chart.deposit` | Tiền gửi | `#2C6FAE` | `#5590CC` |
| 3 | `chart.gold` | Vàng/kim loại quý | `#B97F2B` | `#C69449` |
| 4 | `chart.stock` | Cổ phiếu | `#0083A0` | `#009BB1` |
| 5 | `chart.etf` | ETF | `#C06240` | `#D07758` |
| 6 | `chart.fund` | Quỹ mở | `#7457A3` | `#9076BE` |
| 7 | `chart.bond` | Trái phiếu | `#808F3B` | `#92A24A` |
| 8 | `chart.realEstate` | Bất động sản | `#AA5478` | `#C06F8F` |
| — | `chart.other` | Tài sản khác và nhóm tùy chỉnh | `#8C877D` | `#8E9A93` |

- Đã chạy script kiểm tra bảng màu (dataviz `validate_palette.js`) cho cả hai chế độ: **đạt** dải độ sáng, độ bão hòa, phân biệt cho người mù màu (ΔE ≥ 8, kém nhất 11.1 ở sáng / 10.6 ở tối), phân biệt với mắt thường (ΔE ≥ 15) và tương phản ≥ 3:1.
- **Biểu đồ phải vẽ trên `surface`**, không vẽ trực tiếp trên `background`. Trên `background` sáng, màu vàng (2.77) và trái phiếu (2.87) xuống dưới 3:1.
- Nhóm tùy chỉnh do người dùng tạo **gộp vào `chart.other`**, không sinh màu mới. Nếu cần hiển thị riêng thì dùng nhãn tên.
- Luôn có chú thích (legend). Biểu đồ ≤ 4 nhóm thì ghi nhãn trực tiếp. Số tiền và nhãn dùng màu chữ (`onSurface`), không dùng màu của nhóm.
- Giữa các phần của biểu đồ tròn/cột chồng có khe `size.chartSegmentGap` (2dp) màu `surface`. Đường biểu đồ dày `size.chartStroke` (2dp).

## 4. Chữ

- **Font:** Manrope, **nhúng sẵn trong app** (file biến thể `manrope_variable`, giấy phép OFL). Tất cả số tiền bật **chữ số đều độ rộng** (`tnum`) để các cột số thẳng hàng và số không "nhảy" khi cập nhật.
- Đơn vị dùng `sp` để tôn trọng cỡ chữ hệ thống. Bố cục phải chịu được cỡ chữ 200%.

| Token | Cỡ / dòng | Độ đậm | Dùng cho |
|---|---|---|---|
| `amountHero` | 36 / 44 | 700 | Tổng tài sản ròng ở Dashboard |
| `amountLarge` | 24 / 32 | 700 | Giá trị trong màn chi tiết tài sản, mục tiêu |
| `amountMedium` | 16 / 24 | 600 | Số tiền trong danh sách |
| `headlineLarge` | 28 / 36 | 600 | Tiêu đề màn hình lớn |
| `headlineMedium` | 24 / 32 | 600 | Tiêu đề màn hình |
| `headlineSmall` | 22 / 28 | 600 | Tiêu đề nhỏ (để thang chữ không bị hai bậc bằng nhau) |
| `titleLarge` | 20 / 28 | 600 | Tiêu đề khu vực, thanh trên cùng |
| `titleMedium` | 16 / 24 | 600 | Tên tài sản, tiêu đề thẻ |
| `bodyLarge` | 16 / 24 | 400 | Nội dung, ô nhập liệu |
| `bodyMedium` | 14 / 20 | 400 | Nội dung phụ |
| `bodySmall` | 12 / 16 | 400 | Ghi chú, thời điểm cập nhật |
| `labelLarge` | 14 / 20 | 500 | Chữ trên nút |
| `labelMedium` | 12 / 16 | 500 | Chip, tab điều hướng |
| `labelSmall` | 11 / 16 | 500 | Nhãn trục biểu đồ |

## 5. Khoảng cách

Thang bội số 4dp.

| Token | Giá trị | | Token ngữ nghĩa | Trỏ tới |
|---|---|---|---|---|
| `space.xxs` | 2dp | | `space.screenPadding` | `lg` — 16dp |
| `space.xs` | 4dp | | `space.cardPadding` | `lg` — 16dp |
| `space.sm` | 8dp | | `space.cardGap` | `md` — 12dp |
| `space.md` | 12dp | | `space.sectionGap` | `xl` — 24dp |
| `space.lg` | 16dp | | | |
| `space.xl` | 24dp | | | |
| `space.xxl` | 32dp | | | |
| `space.xxxl` | 48dp | | | |

## 6. Bo góc, độ nổi, kích thước

| Bo góc | Giá trị | | Kích thước | Giá trị |
|---|---|---|---|---|
| `radius.xs` | 4dp | | `size.touchTarget` | 48dp (tối thiểu cho mọi vùng chạm) |
| | | | `size.chip` | 40dp (chip và ô của nút chuyển; vùng chạm vẫn `size.touchTarget`) |
| `radius.sm` | 8dp | | `size.icon` / `iconSm` | 24dp / 16dp |
| `radius.md` — ô nhập | 12dp | | `size.assetAvatar` | 40dp |
| `radius.lg` — thẻ, ô tìm | 16dp | | `size.buttonHeight` | 48dp (nút Material 3 mặc định chỉ 40dp, phải đặt rõ) |
| `radius.xl` — bottom sheet | 24dp | | `size.inputHeight` | 56dp |
| `radius.full` — nút | 999dp | | `size.fab` | 56dp |
| | | | `size.bottomNavHeight` | 80dp |
| | | | `size.chartHeight` | 100dp (biểu đồ đường lịch sử định giá) |
| | | | `size.trendChartHeight` | 140dp (biểu đồ biến động tổng tài sản ở Tổng quan) |
| | | | `size.progressBarHeight` | 8dp (thanh tiến độ mục tiêu) |
| | | | `size.chartDot` | 6dp (chấm mỗi mốc, có viền `surface` rộng `size.chartStroke`) |
| | | | `size.stepBarHeight` | 4dp (thanh tiến độ các bước của luồng thêm tài sản, ghi giao dịch) |
| | | | `size.doneBadge` | 72dp (vòng tròn dấu tích ở màn "Đã …" cuối luồng) |

**Độ nổi:** ưu tiên phân lớp bằng màu nền (`background` → `surface` → `surfaceContainer`) thay vì đổ bóng. `level0` 0dp (mặc định cho thẻ), `level1` 1dp, `level2` 3dp (FAB, bottom sheet), `level3` 6dp (dialog).

## 7. Chuyển động

| Token | Giá trị | Dùng cho |
|---|---|---|
| `motion.duration.short` | 150ms | Nhấn nút, đổi trạng thái chip |
| `motion.duration.medium` | 250ms | Mở bottom sheet, chuyển tab |
| `motion.duration.long` | 400ms | Chuyển màn hình, biểu đồ hiện dần |
| `motion.easing.standard` | `cubic-bezier(0.2, 0, 0, 1)` | Mặc định |
| `motion.easing.decelerate` | `cubic-bezier(0, 0, 0, 1)` | Phần tử đi vào |
| `motion.easing.accelerate` | `cubic-bezier(0.3, 0, 1, 1)` | Phần tử đi ra |

Không dùng hiệu ứng nảy (bounce) hay số chạy đếm dài. Khi người dùng bật "giảm chuyển động" trong hệ thống thì tắt hết hiệu ứng trang trí.

## 8. Ánh xạ sang Compose (Material 3)

| Token | Compose |
|---|---|
| 48 ô màu chuẩn trong `color.*` | `ColorScheme`, cùng tên (`AhaLightColors`, `AhaDarkColors`) |
| `gain`, `loss`, `warning`, `accentText`, `chart.*` | `AhaTheme.extendedColors` (`AhaExtendedColors`, cung cấp qua `CompositionLocal`) |
| `scrim` + `scrimOpacity` | `AhaTheme.extendedColors.modalScrim`, truyền vào `scrimColor` của bottom sheet |
| `typography.*` chuẩn | `MaterialTheme.typography` (`AhaTypography`) |
| `amountHero/Large/Medium` | `AmountHero`, `AmountLarge`, `AmountMedium`, có `fontFeatureSettings = "tnum"` |
| `radius.*` | `AhaRadius`; `MaterialTheme.shapes` (`AhaShapes`) lấy từ đó |
| `space.*` | `AhaSpace` |
| `size.*` | `AhaSize` |
| `elevation.*`, `motion.*` | Không cần code riêng: trùng giá trị mặc định của Material 3 |

Thành phần Material 3 không lấy bo góc theo token ở hai chỗ: thẻ mặc định bo 12dp (`shapes.medium`), ô nhập viền bo 4dp (`shapes.extraSmall`). Khi dựng thẻ và ô nhập của Aha, truyền `shape` từ `AhaRadius.card` và `AhaRadius.input`. Ô nhập của form dùng `radius.input` (12dp); ô tìm (Lịch sử, danh sách tài sản, chọn tài sản) dùng `radius.search` = `radius.lg` (16dp). `InputShapeArchitectureTest` kiểm từng `OutlinedTextField`.

Hai bài kiểm tra `AhaColorTokenParityTest` và `AhaTypeShapeDimenTokenParityTest` đọc thẳng file JSON này và so với code (mọi ô màu, màu mở rộng, màu biểu đồ, kiểu chữ, bo góc, khoảng cách, kích thước): đổi token mà không đổi code (hoặc ngược lại) thì kiểm tra báo đỏ.

## 9. Việc cần chốt

1. Màu lãi/lỗ: đang theo quy ước xanh tăng, đỏ giảm như sàn chứng khoán Việt Nam. Cần xác nhận.
2. Thứ tự nhóm tài sản nếu PRD đổi danh sách mặc định — màu đi theo thứ tự trong bảng mục 3.
