# Spec: F-019 — Cài đặt (kèm F-021 nhắc cập nhật)

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-06 | Bản đầu, từ brief `docs/requirements/aha-wealth/brief.md` (rev 1, F-019, F-021, luồng §4.2), PRD (FR-10), bản mẫu `Settings.dc.html` và vòng hỏi đáp đợt A (C1–C6, chủ sản phẩm chấp nhận cả 6 khuyến nghị; vòng 1 Q5 bỏ tiền tệ USD). Chủ sản phẩm đã duyệt 2026-12-06, kèm các điểm tự điền |

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất của app (brief §3).

**Vì sao:**
- Brief F-019 (Must) cần một nơi để chỉnh: ngưỡng số liệu cũ theo nhóm, khoá app, ẩn số tiền, nhắc cập nhật, backup / restore, và xem phiên bản. Hiện app chưa có màn Cài đặt hay lối vào nào.
- Brief F-021 (Should): luồng chính của app là cập nhật hằng tháng (§4.2), bắt đầu bằng thông báo "Đã 30 ngày bạn chưa cập nhật". Thiếu lời nhắc thì app dễ trôi về tình trạng số liệu cũ, đúng điều anti-goal của brief muốn tránh.

**User stories:**
- Là chủ sở hữu, tôi chạm bánh răng ở Tổng quan để mở Cài đặt và thấy mọi tuỳ chọn trong một trang.
- Là chủ sở hữu, đã 30 ngày tôi chưa cập nhật nhanh thì máy báo; tôi chạm vào, mở khoá xong là vào thẳng màn cập nhật nhanh.
- Là chủ sở hữu, tôi đổi lời nhắc thành 45 ngày, hoặc tắt hẳn.
- Là chủ sở hữu, tôi xem đang dùng phiên bản app nào và cấu trúc dữ liệu mấy.

**Phạm vi spec này:**
- **S-S1 — Cài đặt:** lối vào, bố cục, các dòng.
- **Bảng `app_setting`:** nơi lưu các cài đặt đi theo file backup.
- **F-021 trọn vẹn:** hỏi quyền thông báo, lịch kiểm tra, thông báo, mở thẳng cập nhật nhanh, dòng "Nhắc cập nhật".

**Dòng nào của spec khác, màn nào của spec khác:**

| Dòng trong S-S1 | Hành vi và màn con định nghĩa ở |
|---|---|
| Ẩn số tiền | F-009 |
| Đổi mã PIN · Mở bằng vân tay · Tự khoá sau | F-018 |
| Sao lưu và khôi phục · Sao lưu tự động | F-017 |
| Ngưỡng số liệu cũ | F-008 |
| Nhóm tài sản | F-004 (S8) |

Dòng của một chức năng chưa có trên `main` thì **không hiện**. Chức năng đó thêm dòng của nó vào S-S1 khi làm.

**Ngoài phạm vi spec này:**

| Phần | Lý do |
|---|---|
| Tiền tệ cơ sở, tỷ giá USD | Vòng 1 Q5: chỉ VND |
| Ngôn ngữ | Brief §3: chỉ tiếng Việt ở Phase 1 |
| Định dạng ngày, định dạng số | Cố định dd/MM/yyyy và `1.234.567 ₫` |

## Dữ liệu

### Bảng `app_setting` (đi theo file backup)

| Cột | Kiểu | Ràng buộc |
|---|---|---|
| `key` | TEXT | Khoá chính |
| `value` | TEXT | NOT NULL |

- Thiếu dòng → dùng giá trị mặc định trong code. Migration chỉ tạo bảng, không chèn dòng.
- Chức năng nào cần một cài đặt đi theo backup thì thêm khoá của nó. Spec này thêm `update_reminder_days`: `"0"` là tắt, `"14"`, `"30"`, `"45"` hoặc `"60"`; mặc định 30.
- F-009 thêm `hide_amounts`, F-008 tự quyết chỗ lưu ngưỡng.
- **Version:** bảng được tạo ở version DB kế tiếp lúc làm (dự kiến v5, sau F-005 lên v3 và F-004 lên v4), kèm migration, file schema và test migration. Nếu F-009 hoặc F-008 làm trước F-019 và cần bảng này, chức năng làm trước tạo bảng theo đúng định nghĩa ở đây.

### `DeviceSettingsStore` (riêng máy, không đi theo backup; F-018 tạo)

Thêm khoá `last_reminder_at` (Long, epoch ms): lúc gửi thông báo nhắc gần nhất.

Thêm khoá `theme_mode` (String): `"system"`, `"light"` hoặc `"dark"`. Thiếu hoặc giá trị lạ thì là `"system"`. Riêng máy nên không đi theo backup: khôi phục file backup sang máy khác không đổi giao diện của máy đó. Đọc đồng bộ để lúc mở app không chớp sai màu.

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| R1 | **Bật / tắt nhắc:** `update_reminder_days` thuộc {14, 30, 45, 60} là bật, `0` là tắt. Thiếu khoá thì là 30. |
| R2 | **Mốc đếm ngày** = `saved_at` lớn nhất trong bảng `quick_update` (F-005). Chưa có lần cập nhật nhanh nào thì dùng `lock_setup_at` (F-018). Số ngày = ngày hôm nay − ngày của mốc, theo múi giờ máy, đếm theo ngày lịch. |
| R3 | **Gửi thông báo** khi đủ cả 6 điều kiện: (a) R1 bật; (b) số ngày ≥ N; (c) có ít nhất một tài sản `TRACKED`; (d) app được phép gửi thông báo (`NotificationManagerCompat.areNotificationsEnabled()`); (e) giờ máy trong khoảng [09:00, 21:00); (f) chưa nhắc từ sau mốc, hoặc lần nhắc gần nhất đã cách ít nhất 7 ngày lịch. Gửi xong ghi `last_reminder_at = now`. |
| R4 | **Lịch kiểm tra:** một `PeriodicWorkRequest` 6 giờ một lần, tên duy nhất `update_reminder`, không cần điều kiện mạng hay pin. App kiểm R3 mỗi lần chạy, nên mỗi ngày đều có lượt rơi vào khung giờ ở R3e. Không dùng báo thức chính xác. Mỗi lần app khởi động (kể cả sau khi khôi phục backup) và mỗi lần đổi cài đặt, lịch được đồng bộ: bật thì `enqueueUniquePeriodicWork(KEEP)`, tắt thì huỷ. |
| R5 | **Lưu một lượt cập nhật nhanh** thì gỡ thông báo nhắc đang hiện (nếu có). Mốc đếm ngày mới tự có từ R2. |
| R6 | **Chạm thông báo** mở `MainActivity` kèm đích `quick-update`. App qua màn khoá (F-018) rồi mới điều hướng tới route `quick-update` của F-005. App đang mở sẵn thì cũng qua khoá nếu đang khoá, rồi điều hướng như trên. Đích được giữ qua lúc xoay màn và qua màn khoá, dùng xong là bỏ. |
| R7 | **Hỏi quyền thông báo** (Android 13+, API 33) ngay sau khi đặt PIN lần đầu (F-018 L1 bước 5), vì R1 mặc định bật. Trước hộp thoại hệ thống có hộp thoại giải thích của app. Từ chối thì không hỏi lại tự động; dòng "Nhắc cập nhật" báo và có lối sang cài đặt thông báo của Android. Android 8–12 không có quyền chạy lúc dùng, chỉ kiểm R3d. |
| R8 | **Nội dung thông báo** không có số tiền hay tên tài sản. Kênh `update_reminder`, tên "Nhắc cập nhật", mô tả "Nhắc khi đã lâu chưa cập nhật giá trị tài sản", mức `IMPORTANCE_DEFAULT`. Chạm vào thì thông báo tự gỡ. |
| R9 | **Dòng "Phiên bản"** = `versionName` của bản build. **Dòng "Cấu trúc dữ liệu"** = `v{version của AhaDatabase}`. |
| R10 | **Giao diện:** `theme_mode` = `"light"` thì cả app dùng bảng màu sáng, `"dark"` thì bảng màu tối, `"system"` hoặc thiếu thì theo chế độ tối của hệ thống, kể cả khi hệ thống đổi lúc app đang mở. Áp dụng cho mọi màn, màn khoá (F-018), hộp thoại và sheet. Lưu xong đổi ngay, không khởi động lại app. Màu biểu tượng thanh trạng thái và thanh điều hướng đi theo lựa chọn của app, không theo hệ thống. **Hạn chế đã biết:** lúc mở app lạnh, nền cửa sổ vẫn theo hệ thống nên có thể chớp một khung khi lựa chọn khác hệ thống (ví dụ máy tối, app sáng); kiểm trên máy. |

## Màn hình

Câu chữ lấy từ bản mẫu `Settings.dc.html` khi có, đổi theo các quyết định ở Open Questions. Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`). Thẻ nhóm truyền `AhaRadius.card`. Mỗi dòng cao tối thiểu `AhaSize.touchTarget`.

**Lối vào:** nút bánh răng (biểu tượng, mô tả "Cài đặt") ở bên phải thanh trên của S0 (F-007). Khi F-009 có, nút mắt nằm bên trái bánh răng, như bản mẫu `Main.dc.html`.

**S-S1 — Cài đặt** (route `settings`). Bản mẫu: `Settings.dc.html`.
- Thanh trên: nút quay lại, tiêu đề "Cài đặt".
- Các nhóm theo thứ tự dưới đây. Mỗi nhóm có tiêu đề nhỏ phía trên và một thẻ chứa các dòng, giữa các dòng có đường kẻ:

| Nhóm | Dòng | Bên phải / dòng phụ | Chạm → |
|---|---|---|---|
| **Hiển thị** | Ẩn số tiền *(F-009)* | Công tắc | F-009 |
| | Giao diện | "Theo hệ thống" / "Sáng" / "Tối" › | Hộp thoại "Giao diện" |
| **Bảo mật** | Khoá ứng dụng *(F-018)* | Công tắc | L4 khi tắt |
| | Đổi mã PIN *(F-018)* | › | L3 |
| | Mở bằng vân tay *(F-018)* | Công tắc | F-018 |
| | Tự khoá sau *(F-018)* | "1 phút" › | Hộp thoại F-018 |
| **Nhắc nhở** | Nhắc cập nhật | "Sau 30 ngày" / "Tắt" › | Hộp thoại "Nhắc cập nhật" |
| **Dữ liệu** | Sao lưu và khôi phục *(F-017)* | Dòng phụ "Lần gần nhất dd/MM/yyyy" / "Chưa sao lưu lần nào" › | S-B1 |
| | Sao lưu tự động *(F-017)* | "Hằng tuần" / "Hằng tháng" / "Tắt" › | S-B4 |
| | Ngưỡng số liệu cũ *(F-008)* | › | Màn của F-008 |
| | Nhóm tài sản *(F-004)* | › | S8 của F-004 |
| **Giới thiệu** | Phiên bản | "0.1.0" | — |
| | Cấu trúc dữ liệu | "v5" | — |

- Chân trang (`onSurfaceVariant`, căn giữa): "Dữ liệu chỉ nằm trên máy này." / "Aha dùng được khi không có mạng và không gửi số liệu của bạn đi đâu."

**Dòng "Nhắc cập nhật":**
- Bên phải: `R1` bật thì "Sau {N} ngày", tắt thì "Tắt".
- Đang bật mà R3d sai → dòng phụ màu `warning` "Chưa cho phép thông báo".
- Hộp thoại "Nhắc cập nhật":
  - Dòng giải thích "Aha nhắc khi đã quá số ngày này mà bạn chưa cập nhật nhanh."
  - Chọn một trong: "14 ngày" / "30 ngày" / "45 ngày" / "60 ngày" / "Tắt".
  - Nút "Huỷ" / "Lưu".
  - R3d sai và đang chọn khác "Tắt" → thêm dòng màu `warning` "Thông báo của Aha đang bị tắt." và nút chữ "Mở cài đặt thông báo". Nút này mở `Settings.ACTION_APP_NOTIFICATION_SETTINGS`, có cờ L6 của F-018. Quay lại app thì dòng tự cập nhật.
  - Android 13+ chưa từng hỏi quyền, người dùng chọn một số ngày → hỏi quyền như R7 sau khi lưu.

**Dòng "Giao diện" (R10):**
- Bên phải: giá trị đang chọn, "Theo hệ thống" / "Sáng" / "Tối".
- Hộp thoại "Giao diện": chọn một trong "Theo hệ thống" / "Sáng" / "Tối" (radio), nút "Huỷ" / "Lưu". Mở ra thì radio đứng ở giá trị đang lưu. "Lưu" đổi giao diện ngay; "Huỷ" không đổi gì.

**Hộp thoại giải thích trước khi hỏi quyền (R7):**
- "Cho phép Aha nhắc cập nhật?"
- "Aha gửi thông báo khi đã {N} ngày bạn chưa cập nhật nhanh. Thông báo không có số tiền."
- "Để sau" / "Cho phép". "Cho phép" → hộp thoại quyền của hệ thống.
- Kết quả nào cũng đi tiếp vào S0 (ở luồng đặt PIN) hoặc về S-S1.

**Thông báo nhắc:**
- Tiêu đề "Đã {d} ngày bạn chưa cập nhật", `d` là số ngày thật theo R2, không phải N.
- Nội dung "Chạm để cập nhật nhanh giá trị tài sản."
- Biểu tượng nhỏ là biểu tượng đơn sắc của app.

**Điều hướng:**
- `settings` là màn cấp hai, mở trên tab Tổng quan, ẩn thanh điều hướng dưới như các màn chi tiết.
- Đồ thị Cài đặt chứa `settings/change-pin` (F-018), `settings/backup` và `settings/backup/auto` (F-017), cùng màn của F-008. Mỗi chức năng tự đăng ký route của nó.
- Đích `quick-update` từ thông báo: `AhaApp` đọc từ `Intent` (cả `onNewIntent`), chờ `AppLockState` mở khoá rồi gọi điều hướng tới route của F-005.

## Tech Stack

Như spec F-001. WorkManager và `hilt-work` đã thêm ở F-017. Nếu F-019 làm trước F-017 thì F-019 thêm hai thư viện này (đã duyệt ở B8). Không thêm thư viện nào khác. Thông báo dùng `NotificationCompat` / `NotificationManagerCompat` của `androidx.core`, đã có sẵn.

**Quyền thêm:** `POST_NOTIFICATIONS` (đã duyệt ở C1). Danh sách cho phép trong test manifest thêm quyền này.

## Commands

```
Build debug:       ./gradlew assembleDebug
Install debug:     ./gradlew installDebug
Format fix:        ./gradlew spotlessApply
Cổng trước commit: ./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug
Chạy nhắc ngay:    adb shell cmd jobscheduler run -f com.aha.wealth <job id>   (kiểm thủ công trên máy)
```

## Project Structure

```
app/src/main/java/com/aha/wealth/
  data/settings/                 → AppSettingEntity, AppSettingDao, RoomAppSettingsRepository
  domain/settings/               → AppSettingsRepository (Flow có kiểu cho từng khoá), UpdateReminderDays
  domain/reminder/               → ReminderPolicy (R2, R3), CheckUpdateReminderUseCase (trả về Notify(d) hoặc Skip(lý do))
  data/reminder/                 → UpdateReminderWorker (HiltWorker), ReminderScheduler (R4), ReminderNotifier (kênh, thông báo, R8)
  core/database/                 → AhaDatabase thêm AppSettingEntity, MigrationXToY, schema mới
  core/navigation/               → route settings; đọc đích quick-update từ Intent (R6)
  presentation/settings/         → SettingsScreen (S-S1), SettingsViewModel, ReminderDialog, NotificationPermissionPrompt (R7), ThemeDialog (R10)
  presentation/                  → AhaThemeHost (R10): đọc `theme_mode`, truyền `darkTheme` cho `AhaTheme`, báo `MainActivity` để đặt kiểu thanh hệ thống qua `enableEdgeToEdge`
  presentation/dashboard/        → nút bánh răng trên thanh trên của S0
  presentation/quickupdate/      → gỡ thông báo nhắc khi lưu (R5), qua ReminderNotifier
app/src/main/res/                → strings.xml (S-S1, hộp thoại, thông báo), drawable biểu tượng thông báo đơn sắc
```

`ReminderPolicy` nhận `Clock` và `ZoneId` qua constructor. Domain không import `android.*`. Mỗi file code dưới 200 dòng.

## Code Style

Như spec F-001: quy tắc trong `domain`, ViewModel phát một `StateFlow<UiState>`, màn hình không giữ trạng thái.

```kotlin
object ReminderPolicy {
    private val window = LocalTime.of(9, 0)..<LocalTime.of(21, 0)
    private const val REPEAT_DAYS = 7L

    /** R3: whether to notify now; returns the day count to show, or null to stay quiet. */
    fun daysToNotify(input: ReminderInput, now: ZonedDateTime): Long? {
        if (input.thresholdDays == 0 || !input.hasTrackedAssets || !input.notificationsAllowed) return null
        if (now.toLocalTime() !in window) return null
        val days = ChronoUnit.DAYS.between(input.anchor.toLocalDate(), now.toLocalDate())
        if (days < input.thresholdDays) return null
        val last = input.lastReminder
        val quietSinceAnchor = last == null || last.isBefore(input.anchor)
        val repeatDue = last != null && ChronoUnit.DAYS.between(last.toLocalDate(), now.toLocalDate()) >= REPEAT_DAYS
        return if (quietSinceAnchor || repeatDue) days else null
    }
}
```

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, đồng hồ giả | R1: thiếu khoá thì 30, `0` là tắt. R2: có / chưa có lượt cập nhật nhanh, qua nửa đêm, đổi múi giờ. R3 từng điều kiện ở biên: 29/30 ngày, 08:59/09:00/20:59/21:00, không có tài sản `TRACKED`, không có quyền, đã nhắc 6/7 ngày trước, đã nhắc trước mốc |
| DAO | Room in-memory trên Robolectric | `app_setting` đọc / ghi / Flow phát lại khi đổi |
| Migration | `MigrationTestHelper` | Từ version trước lên version mới: tạo bảng, dữ liệu cũ còn nguyên; file schema mới có trong `app/schemas` |
| Worker | `work-testing` | Đủ điều kiện → gửi một thông báo đúng tiêu đề, ghi `last_reminder_at`; chạy lần hai cùng ngày → không gửi lại. Tắt → `ReminderScheduler` huỷ việc định kỳ |
| ViewModel | coroutines-test, Turbine | S-S1 hiện đúng giá trị từng dòng; đổi nhắc lưu vào `app_setting`; trạng thái "Chưa cho phép thông báo" |
| UI | Compose UI Test trên Robolectric | Thứ tự nhóm và dòng; dòng của chức năng chưa có thì ẩn; hộp thoại nhắc; hộp thoại giải thích quyền; chân trang |
| Luồng (Hilt) | `@HiltAndroidTest` + `createAndroidComposeRule<MainActivity>` | Bánh răng ở S0 mở S-S1. Mở `MainActivity` với đích `quick-update` → màn khoá → mở khoá → màn cập nhật nhanh |
| Manifest | Robolectric | Danh sách quyền khớp danh sách cho phép (có `POST_NOTIFICATIONS`), không có `INTERNET` |
| Thủ công trên máy | Android 13+ và Android 8–12 nếu có | Hỏi quyền sau khi đặt PIN; từ chối → dòng cảnh báo và nút mở cài đặt; chỉnh đồng hồ máy để kiểm thông báo thật và chạm mở cập nhật nhanh |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain` và `data`: ≥ 90% dòng, ≥ 80% nhánh.

## Boundaries

- **Always:** như F-001 · mọi cài đặt đi theo backup nằm trong `app_setting`, mọi cài đặt riêng máy nằm trong `DeviceSettingsStore` · đồng bộ lịch nhắc mỗi lần app khởi động · thông báo luôn qua màn khoá.
- **Ask first:** thêm khoá mới vào `app_setting` ngoài các khoá spec đã ghi · thêm quyền ngoài danh sách cho phép (kể cả `SCHEDULE_EXACT_ALARM`) · thêm thư viện.
- **Never:** như F-001 · đưa số tiền, tên tài sản hay tên nền tảng vào thông báo · nhắc ngoài khung 09:00–21:00 · hỏi lại quyền thông báo tự động sau khi bị từ chối · thêm lựa chọn tiền tệ hay ngôn ngữ vào S-S1.

## Success Criteria

**Cài đặt**
- [ ] S0 có nút bánh răng "Cài đặt"; chạm vào mở S-S1 với các nhóm Hiển thị, Bảo mật, Nhắc nhở, Dữ liệu, Giới thiệu theo thứ tự. Mỗi dòng chỉ hiện khi chức năng của nó đã có.
- [ ] "Phiên bản" khớp `versionName`, "Cấu trúc dữ liệu" khớp version của `AhaDatabase`.
- [ ] Không có dòng tiền tệ, tỷ giá USD, ngôn ngữ hay định dạng.
- [ ] Chân trang "Dữ liệu chỉ nằm trên máy này. …".

**Giao diện**
- [ ] Nhóm Hiển thị có dòng "Giao diện" dưới "Ẩn số tiền"; chưa chọn gì thì hiện "Theo hệ thống".
- [ ] Máy đang sáng, chọn "Tối" → "Lưu" → cả app (kể cả màn khoá, hộp thoại, thanh trạng thái) chuyển sang tối ngay. Máy đang tối, chọn "Sáng" thì ngược lại.
- [ ] Chọn "Theo hệ thống" → đổi chế độ tối của máy lúc app đang mở thì app đổi theo.
- [ ] "Huỷ" trong hộp thoại không đổi gì. Tắt hẳn rồi mở lại app vẫn giữ lựa chọn.
- [ ] Khôi phục file backup không đổi `theme_mode` của máy.

**Nhắc cập nhật**
- [ ] Đặt PIN lần đầu trên Android 13+ → hộp thoại "Cho phép Aha nhắc cập nhật?" → "Cho phép" → hộp thoại hệ thống.
- [ ] Từ chối quyền → dòng "Nhắc cập nhật" có "Chưa cho phép thông báo". Hộp thoại có "Mở cài đặt thông báo", cho phép xong quay lại thì dòng cảnh báo biến mất.
- [ ] Lượt cập nhật nhanh gần nhất cách 30 ngày, lúc 10:00, có tài sản đang theo dõi → thông báo "Đã 30 ngày bạn chưa cập nhật". Cùng ngày không báo lại. 7 ngày sau chưa cập nhật → báo lại "Đã 37 ngày…".
- [ ] 22:00 thì không báo. Đặt "Tắt" thì không báo. Không có tài sản đang theo dõi thì không báo.
- [ ] Chạm thông báo khi app đang tắt → màn khoá → màn cập nhật nhanh.
- [ ] Lưu một lượt cập nhật nhanh → thông báo đang hiện bị gỡ, lần nhắc sau tính từ hôm nay.
- [ ] Đổi thành "45 ngày" → dòng hiện "Sau 45 ngày". Khôi phục một file backup có `update_reminder_days = 60` → dòng hiện "Sau 60 ngày" và lịch nhắc theo 60.

**Chung**
- [ ] Database lên version mới có bảng `app_setting`, có migration, schema và test migration.
- [ ] Cổng (spotless, test, Kover, lint, build) xanh; độ phủ `domain` + `data` ≥ 90% dòng, ≥ 80% nhánh.
- [ ] Manifest không có `INTERNET`; test manifest khớp danh sách cho phép.
- [ ] Đã kiểm trên máy thật ở chế độ sáng và tối, kể cả khi lựa chọn của app khác hệ thống (bản mẫu là HTML).

## Open Questions

**Đã chốt trong vòng hỏi đáp (2026-12-06), lệch bản mẫu:**
1. Bỏ tiền tệ cơ sở, tỷ giá USD, ngôn ngữ, định dạng ngày và số, giao diện. *(Phần "giao diện" bị đảo bởi CR 2026-12-11, xem Change History: dòng "Giao diện" Sáng / Tối / Theo hệ thống được thêm vào S-S1, R10.)*
2. Thêm các dòng brief yêu cầu mà bản mẫu thiếu: Đổi mã PIN, Nhắc cập nhật, Sao lưu tự động, Nhóm tài sản.
3. Bỏ công tắc "Khóa ứng dụng", vì khoá bắt buộc (F-018).
4. "Cảnh báo giá cũ sau" (một ngưỡng chung 7/14/30/60) thành "Ngưỡng số liệu cũ" theo nhóm, màn chi tiết ở F-008.
5. Nhắc: 14 / 30 / 45 / 60 ngày hoặc Tắt, mặc định 30, khung 09:00–21:00, nhắc lại sau 7 ngày, đếm từ lượt cập nhật nhanh gần nhất (chưa có thì từ lúc đặt PIN).
6. Lối vào bằng bánh răng trên thanh trên của S0.

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-06:**
1. **Bảng `app_setting` (key / value)** cho các cài đặt đi theo backup. Nhờ vậy chúng tự nằm trong bản chụp DB của F-017 mà không phải sửa F-017. Cái giá là database lên một version.
2. WorkManager chạy 6 giờ một lần, để mỗi ngày có lượt rơi vào khung 09:00–21:00 (vòng hỏi ghi "mỗi ngày kiểm tra một lần"). Bạn vẫn chỉ nhận tối đa một thông báo mỗi đợt, nhắc lại sau 7 ngày.
3. Không nhắc khi không có tài sản đang theo dõi. Lưu cập nhật nhanh thì gỡ thông báo đang hiện.
4. Tiêu đề thông báo ghi số ngày thật ("Đã 37 ngày…"), không ghi N.
5. Có hộp thoại giải thích của app trước hộp thoại quyền của hệ thống.
6. Câu chữ không có trong bản mẫu: hộp thoại "Nhắc cập nhật", hộp thoại giải thích quyền, nội dung thông báo, "Chưa cho phép thông báo", "Thông báo của Aha đang bị tắt.", chân trang bỏ vế "khi chưa có sự đồng ý" (app không có mạng).

**Phụ thuộc:**
- R2, R5, R6 cần F-005 (bảng `quick_update`, route `quick-update`, nhánh `feat/f-005-quick-update`).
- Lối vào cần S0 của F-007 (nhánh `feat/f-007-dashboard`).
- R2 và R7 cần F-018 (`lock_setup_at`, bước sau khi đặt PIN).

## Change History

| Date | Source | Change | Approved by |
|------|--------|--------|-------------|
| 2026-12-11 | Yêu cầu trực tiếp trong phiên (CR) | Thêm dòng "Giao diện" (Theo hệ thống / Sáng / Tối) vào nhóm Hiển thị của S-S1, quy tắc R10, khoá `theme_mode` trong `DeviceSettingsStore`. Đảo quyết định loại giao diện ra khỏi phạm vi (2026-12-06). Sửa kèm dòng Theme của F-001 | Chủ sản phẩm |
