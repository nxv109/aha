# Spec: F-018 — Khoá app

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-06 | Bản đầu, từ brief `docs/requirements/aha-wealth/brief.md` (rev 1), PRD (FR-10, NFR-01, §10), bản mẫu `Settings.dc.html` (sheet "Đặt mã PIN") và vòng hỏi đáp đợt A (A1–A9, chủ sản phẩm chấp nhận cả 9 khuyến nghị). Chủ sản phẩm đã duyệt 2026-12-06, kèm các điểm tự điền |
| 2 | 2026-12-11 | Thêm tuỳ chọn tắt / bật khoá app trong Cài đặt (L12, màn L4). Tắt phải nhập PIN hiện tại. Sửa L1, L5, Boundaries và Open Questions mục 1 (trước đây khoá không có nút tắt). Chủ sản phẩm yêu cầu 2026-12-11 |

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất của app (brief §3).

**Vì sao:** brief §6 Security xác định mối nguy thực tế là **người khác cầm máy**. App không có tài khoản đăng nhập, nên khoá app là lớp bảo vệ duy nhất cho số liệu tài chính trên máy. Brief F-018 (Must): mở app phải qua PIN hoặc vân tay, tự khoá khi chạy nền quá 1 phút, che nội dung ở màn đa nhiệm, chặn chụp màn hình.

**User stories:**
- Là chủ sở hữu, lần đầu mở app tôi đặt mã PIN 6 số, rồi chọn có mở bằng vân tay hay không.
- Là chủ sở hữu, mỗi lần mở app tôi chạm vân tay (hoặc gõ PIN) rồi vào đúng màn tôi đang xem dở.
- Là chủ sở hữu, tôi để app chạy nền quá 1 phút thì lần quay lại phải mở khoá.
- Là chủ sở hữu, tôi không muốn số dư hiện ra ở màn đa nhiệm hay bị chụp màn hình.
- Là chủ sở hữu, tôi đổi mã PIN khi nghi người khác đã thấy.
- Là chủ sở hữu, khi tôi chắc chỉ mình tôi dùng máy, tôi tắt khoá để mở app thẳng vào màn chính; muốn thì bật lại.

**Phạm vi spec này:**
- **L1 — Đặt mã PIN** (lần mở đầu tiên) và hỏi bật vân tay.
- **L2 — Màn khoá** (mở bằng vân tay hoặc PIN, khoá tạm khi sai nhiều lần).
- **L3 — Đổi mã PIN**, mở từ Cài đặt.
- **L4 — Tắt khoá app**, mở từ công tắc "Khoá ứng dụng" trong Cài đặt (bật lại không cần màn riêng).
- Logic tự khoá, `FLAG_SECURE`, lưu PIN.
- Các mục "Khoá ứng dụng", "Đổi mã PIN", "Mở bằng vân tay", "Tự khoá sau" trong Cài đặt được **mô tả ở đây**, màn Cài đặt dựng ở F-019.

**Ngoài phạm vi spec này:**

| Phần | Để ở |
|---|---|
| Màn Cài đặt, lối vào bánh răng | F-019 |
| Hỏi quyền thông báo sau khi đặt PIN | F-019 (phần F-021), nối tiếp ngay sau L1 |
| Mã hoá database (F-024) | Không làm ở Phase 1 (vòng 1, Q2) |
| Ẩn số tiền | F-009 |

## Dữ liệu

**Không đổi database.** Mọi trạng thái khoá là của **riêng máy này** và **không** nằm trong file backup (F-017, B6). Lưu bằng `SharedPreferences` riêng của app (file `aha_device`, `MODE_PRIVATE`), bọc trong `DeviceSettingsStore`. Không thêm thư viện lưu trữ.

| Khoá | Kiểu | Ý nghĩa |
|---|---|---|
| `pin_hash` | String (Base64) | PBKDF2-HMAC-SHA256 của PIN |
| `pin_salt` | String (Base64) | 16 byte ngẫu nhiên (`SecureRandom`), sinh lại mỗi lần đặt / đổi PIN |
| `pin_iterations` | Int | Số vòng PBKDF2 lúc băm (mặc định 100.000), để đổi số vòng về sau mà PIN cũ vẫn mở được |
| `biometric_enabled` | Boolean | Mặc định `false` |
| `auto_lock` | String | `IMMEDIATE` · `ONE_MINUTE` (mặc định) · `FIVE_MINUTES` |
| `failed_attempts` | Int | Số lần sai liên tiếp |
| `lockout_until` | Long (epoch ms) | Hết khoá tạm lúc nào; 0 là không khoá |
| `lock_setup_at` | Long (epoch ms) | Lúc đặt PIN lần đầu. F-021 đếm ngày từ đây khi chưa có lần cập nhật nhanh nào |
| `lock_enabled` | Boolean | Mặc định `true`; thiếu khoá là `true`. `false` khi chủ sở hữu tắt khoá (L12) |

Không bao giờ lưu PIN gốc, không ghi PIN hay độ dài nhập vào log.

## Quy tắc nghiệp vụ

| ID | Quy tắc |
|---|---|
| L1 | **Khoá bắt buộc cho tới khi chủ sở hữu tự tắt (L12).** Chưa có `pin_hash` → mọi lần mở đều vào L1, không có đường bỏ qua. Cách duy nhất tắt khoá là công tắc ở Cài đặt, và nó đòi PIN hiện tại. |
| L2 | **PIN** là đúng 6 chữ số `0–9`. Không chặn PIN dễ đoán (dùng riêng, chủ sản phẩm tự chịu). |
| L3 | **Băm PIN:** PBKDF2WithHmacSHA256, salt 16 byte, `pin_iterations` vòng, khoá 256 bit. So sánh bằng `MessageDigest.isEqual`. Băm chạy ngoài luồng giao diện. |
| L4 | **Khoá tạm khi sai:** sai 5 lần liên tiếp → khoá 30 giây. Mỗi lần sai tiếp theo (lần 6, 7…) sau khi hết khoá → khoá gấp đôi lần trước (60 s, 120 s…), tối đa 15 phút. Mở đúng → `failed_attempts = 0`. Trong lúc khoá tạm: bàn phím PIN và vân tay đều không dùng được. Không bao giờ xoá dữ liệu. `failed_attempts` và `lockout_until` lưu lại, nên tắt app mở lại không thoát được khoá tạm. Vân tay sai không tính vào `failed_attempts` (hệ thống tự giới hạn). |
| L5 | **Khi nào khoá:** (a) mở app từ đầu (tiến trình mới) luôn khoá; (b) `lock_enabled = false` → không bao giờ khoá, kể cả tiến trình mới (xem L12); (c) app rời màn hình (`MainActivity.onStop`) rồi quay lại (`onStart`) sau thời gian ≥ ngưỡng `auto_lock` thì khoá: `IMMEDIATE` = 0, `ONE_MINUTE` = 60 s, `FIVE_MINUTES` = 300 s. Đo bằng `SystemClock.elapsedRealtime()`, không bằng giờ hệ thống. |
| L6 | **Ngoại lệ trình chọn của chính app:** khi app tự mở một màn hệ thống (trình chọn file của F-016 / F-017 / F-020 / F-023, hộp vân tay, trang cài đặt thông báo), thời gian ở màn đó không tính là chạy nền. Cờ `externalFlowInProgress` bật ngay trước khi mở và tắt khi kết quả trả về. |
| L7 | **Khi khoá, nội dung app không được vẽ:** màn khoá thay hẳn cây giao diện của app (không đè lên trên), để trình đọc màn hình không đọc được gì phía sau. Trạng thái điều hướng được giữ (`SaveableStateHolder`), mở khoá xong quay về đúng màn đang xem, kể cả sheet đang mở dở. |
| L8 | **`FLAG_SECURE`** bật trên cửa sổ `MainActivity` ở bản **release** (chặn chụp, quay màn hình, màn đa nhiệm hiện trắng). Bản **debug** không bật, để chụp màn kiểm giao diện trên máy. Điều khiển bằng `BuildConfig.DEBUG` hoặc resource theo build type. |
| L9 | **Vân tay:** dùng `androidx.biometric`, chỉ `BIOMETRIC_STRONG`, không dùng `DEVICE_CREDENTIAL` (khoá màn hình của máy không thay được PIN của app). Không dùng `CryptoObject` (mối nguy là người cầm máy, không phải root). Máy không có cảm biến loại mạnh → không hỏi, không hiện tuỳ chọn. Máy có cảm biến nhưng chưa đăng ký → tuỳ chọn hiện nhưng không bật được (F-019). Sau khi bật, nếu `BiometricManager.canAuthenticate` không còn `SUCCESS` (đã xoá hết vân tay) thì màn khoá chỉ hiện PIN, `biometric_enabled` giữ nguyên. |
| L10 | **Đổi PIN:** phải nhập PIN hiện tại đúng trước. Nhập sai ở bước này tính vào L4 như ở màn khoá. PIN mới nhập hai lần. Đổi xong sinh salt mới. PIN mới được phép trùng PIN cũ. |
| L11 | **Đặt PIN lần đầu** ghi `lock_setup_at = now` (chỉ lần đầu, đổi PIN không ghi lại). |
| L12 | **Tắt / bật khoá.** Tắt: phải nhập PIN hiện tại đúng (sai tính vào L4 như L10); đúng → `lock_enabled = false` và `biometric_enabled = false`, app đang mở giữ nguyên. Từ lần mở sau, app vào thẳng S0, không qua màn khoá, không tự khoá khi rời app. `pin_hash` **giữ nguyên**, để người cầm máy lúc khoá đang tắt không đặt được PIN của họ mà chặn chủ sở hữu. Bật: một chạm, không hỏi gì, dùng lại PIN cũ (vân tay phải bật lại). Khi khoá tắt, Cài đặt ẩn "Đổi mã PIN", "Mở bằng vân tay", "Tự khoá sau". Cài mới vẫn bắt đặt PIN ở L1 trước, rồi mới tắt được. |

## Màn hình

Bản mẫu chỉ có sheet "Đặt mã PIN" trong `Settings.dc.html` (hai ô nhập). **Không có bản mẫu màn khoá.** Spec chọn bàn phím số tự vẽ cho cả L1, L2, L3, giống nhau về bố cục. Màu, chữ, khoảng cách lấy từ theme (`CLAUDE.md`).

**Bố cục chung của màn PIN** (L1, L2, L3):
- Giữa trên: chữ "aha" và dấu "." màu `accentText` (như thanh trên của S0), dưới là tiêu đề và dòng phụ.
- Sáu chấm tròn: chấm đã nhập tô `colorScheme.primary`, chấm chưa nhập viền `outline`. Mô tả cho trình đọc màn hình: "Đã nhập {n} trên 6 số".
- Dòng lỗi màu `error` dưới hàng chấm (giữ chỗ để bố cục không nhảy).
- Bàn phím 3 × 4: `1–9`, ô trống (L2: nút vân tay nếu L9 cho phép), `0`, nút xoá (biểu tượng, mô tả "Xoá số vừa nhập"). Mỗi phím ≥ `AhaSize.touchTarget`. Nhập đủ 6 số là tự kiểm, không có nút "Xác nhận".
- Sai → hàng chấm rung nhẹ, xoá hết số đã nhập, hiện lỗi.
- Phóng to chữ hệ thống: bàn phím co lại theo chiều cao màn, không tràn (brief §6 Accessibility).

**L1 — Đặt mã PIN** (lần mở đầu tiên):
1. Tiêu đề "Đặt mã PIN", dòng phụ "Mã PIN 6 số dùng để mở Aha."
2. Nhập đủ 6 số → bước 2: tiêu đề "Nhập lại mã PIN", dòng phụ "Nhập lại để chắc bạn nhớ đúng." Có nút chữ "Đặt lại" (về bước 1).
3. Không khớp → về bước 1, lỗi "Hai lần nhập không khớp. Đặt lại mã PIN."
4. Khớp → lưu (L3, L11). Nếu L9 cho phép: hộp thoại "Mở bằng vân tay?" / "Lần sau bạn có thể mở Aha bằng vân tay thay cho mã PIN." · "Để sau" / "Bật". "Bật" → hộp vân tay của hệ thống, thành công thì `biometric_enabled = true`; huỷ hoặc lỗi thì giữ `false`, không báo lỗi.
5. Tiếp theo là bước hỏi quyền thông báo của F-021 (nếu F-021 đã có), rồi vào S0.

**L2 — Màn khoá:**
- Tiêu đề "Nhập mã PIN để mở Aha".
- `biometric_enabled` và L9 cho phép → mở màn là tự hiện hộp vân tay: tiêu đề "Mở khoá Aha", nút phủ định "Dùng mã PIN". Huỷ → còn bàn phím, nút vân tay ở góc trái dưới bàn phím (mô tả "Mở bằng vân tay") để gọi lại.
- Sai PIN, còn lượt trước khi khoá tạm (lần 1–4): "Mã PIN không đúng. Còn {5 − n} lần thử." Sau lần khoá tạm đầu: "Mã PIN không đúng."
- Đang khoá tạm (L4): thay dòng lỗi bằng "Nhập sai quá nhiều lần. Thử lại sau {m:ss}.", đếm ngược mỗi giây; bàn phím mờ và không nhận chạm; nút vân tay ẩn.
- Dòng chữ nhỏ cuối màn (`onSurfaceVariant`): "Quên mã PIN? Xoá dữ liệu của Aha trong Cài đặt Android, rồi khôi phục từ file sao lưu."
- Nút Back của hệ thống ở màn khoá: đưa app về nền (không vượt khoá).

**L3 — Đổi mã PIN** (từ Cài đặt, route `settings/change-pin`):
- Có thanh trên với nút quay lại và tiêu đề "Đổi mã PIN".
- Bước 1 "Nhập mã PIN hiện tại" (lỗi và khoá tạm như L2; khi khoá tạm đếm ngược tại chỗ). Bước 2 "Mã PIN mới". Bước 3 "Nhập lại mã PIN mới" (không khớp → về bước 2, "Hai lần nhập không khớp. Đặt lại mã PIN.").
- Xong → quay về Cài đặt, snackbar "Đã đổi mã PIN".

**Các mục trong Cài đặt (F-019 dựng):**
- "Đổi mã PIN" → L3.
- Công tắc "Khoá ứng dụng" (hàng đầu nhóm Bảo mật), dòng phụ "Hỏi mã PIN mỗi khi mở Aha" khi bật, "Ai cầm máy cũng mở được Aha" khi tắt. Bật → tắt: mở L4. Tắt → bật: bật ngay (L12).
- Công tắc "Mở bằng vân tay", dòng phụ "Dùng vân tay thay cho mã PIN". Bật → hộp vân tay, thành công mới bật. Tắt → tắt ngay. Máy không có cảm biến loại mạnh → không hiện mục. Có cảm biến nhưng chưa đăng ký → mục mờ, dòng phụ "Máy chưa đăng ký vân tay".
- "Tự khoá sau", giá trị hiện tại bên phải → hộp thoại chọn một: "Ngay khi rời ứng dụng" / "1 phút" / "5 phút".

**L4 — Tắt khoá app** (từ Cài đặt, route `settings/turn-off-lock`):
- Cùng bố cục L3 bước 1: thanh trên có nút quay lại và tiêu đề "Tắt khoá ứng dụng", tiêu đề "Nhập mã PIN hiện tại", cùng thông báo lỗi và đếm ngược khoá tạm như L2.
- PIN đúng → quay về Cài đặt, công tắc "Khoá ứng dụng" đã tắt. Bản mẫu có thông báo "Đã tắt khóa ứng dụng"; spec không làm thông báo này, công tắc đổi trạng thái là đủ.
- Quay lại giữa chừng → khoá vẫn bật.

**Điều hướng:** màn khoá không phải một route; `AhaApp` (hoặc một `AppLockGate` bọc nó) chọn giữa L1 / L2 / nội dung app theo `AppLockState`. Intent mở app kèm đích (thông báo F-021) được giữ lại và xử lý sau khi mở khoá.

## Tech Stack

Như spec F-001. **Thêm** (đã duyệt ở A6): `androidx.biometric:biometric` (bản ổn định mới nhất lúc làm). Thư viện này kéo theo `androidx.fragment`; `MainActivity` đổi từ `ComponentActivity` sang `FragmentActivity` vì `BiometricPrompt` cần nó. Thư viện cũng gộp quyền `USE_BIOMETRIC` và `USE_FINGERPRINT` vào manifest.

## Commands

```
Build debug:       ./gradlew assembleDebug
Build release:     ./gradlew assembleRelease
Install debug:     ./gradlew installDebug
Format fix:        ./gradlew spotlessApply
Cổng trước commit: ./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug
```

## Project Structure

```
app/src/main/java/com/aha/wealth/
  core/security/                 → DeviceSettingsStore (SharedPreferences "aha_device"), PinHasher (PBKDF2),
                                   BiometricAvailability (bọc BiometricManager), SecureWindow (FLAG_SECURE theo build type)
  domain/lock/                   → AppLockState, PinRules (L2), LockoutPolicy (L4), AutoLockPolicy (L5),
                                   SetPinUseCase, VerifyPinUseCase, ChangePinUseCase, AppLockManager (giữ trạng thái, đồng hồ inject được)
  presentation/lock/             → AppLockGate, PinPad, PinDots, SetPinScreen (L1), UnlockScreen (L2), ChangePinScreen (L3),
                                   các ViewModel; BiometricPromptLauncher
  MainActivity.kt                → FragmentActivity, gọi SecureWindow, báo onStart/onStop cho AppLockManager
app/src/main/res/values/strings.xml → chuỗi của L1–L3
app/src/test/.../NoPermissionsManifestTest.kt → đổi thành danh sách cho phép cố định (xem Boundaries)
```

Domain không import `android.*`: `AppLockManager` nhận `MonotonicClock` (bọc `elapsedRealtime`) và `Clock` (epoch ms) qua constructor. Mỗi file code dưới 200 dòng.

## Code Style

Như spec F-001: quy tắc trong `domain`, kết quả là kiểu `sealed`, ViewModel phát một `StateFlow<UiState>`.

```kotlin
object LockoutPolicy {
    const val FREE_ATTEMPTS = 5
    private const val FIRST_LOCK_MS = 30_000L
    private const val MAX_LOCK_MS = 15 * 60_000L

    /** L4: how long to lock after [failedAttempts] consecutive wrong PINs; 0 means no lock. */
    fun lockMillis(failedAttempts: Int): Long {
        if (failedAttempts < FREE_ATTEMPTS) return 0
        val doublings = failedAttempts - FREE_ATTEMPTS
        return (FIRST_LOCK_MS shl doublings.coerceAtMost(5)).coerceAtMost(MAX_LOCK_MS)
    }
}
```

## Testing Strategy

| Mức | Công cụ | Kiểm cái gì |
|---|---|---|
| Unit (domain) | JUnit4, coroutines-test, đồng hồ giả | L2 (5/6/7 số, có chữ); L4 ở các biên: lần 4 không khoá, lần 5 khoá 30 s, lần 6 60 s, trần 15 phút, đúng PIN thì về 0, khoá tạm còn hiệu lực sau khi tạo lại manager; L5 với cả ba ngưỡng ở biên (59,999 s / 60 s), tiến trình mới luôn khoá; L6 thời gian trong trình chọn không tính; L10 sai PIN hiện tại tính vào L4; L11 chỉ ghi lần đầu |
| Unit (core) | JUnit4 trên Robolectric | `PinHasher`: cùng PIN + salt cho cùng hash, salt khác cho hash khác, đổi `pin_iterations` vẫn kiểm đúng hash cũ; `DeviceSettingsStore` đọc / ghi đủ khoá |
| ViewModel | coroutines-test, Turbine | L1 hai bước, không khớp về bước 1; L2 đếm lượt còn lại, đếm ngược khoá tạm; L3 ba bước |
| UI | Compose UI Test trên Robolectric | Sáu chấm và mô tả cho trình đọc màn hình; bàn phím mờ khi khoá tạm; dòng "Quên mã PIN?"; nút vân tay chỉ khi bật và máy hỗ trợ (giả `BiometricAvailability`) |
| Luồng (Hilt) | `@HiltAndroidTest` + `createAndroidComposeRule<MainActivity>` | Lần đầu: L1 → S0. Lần sau: L2 → đúng PIN → S0. Đang ở S7, đưa app xuống nền > 60 s rồi lên → L2 → mở khoá về S7. Dưới 60 s → không khoá |
| Manifest | Robolectric | Danh sách quyền đúng bằng danh sách cho phép; không có `INTERNET` |
| Thủ công trên máy | Bản release | Chụp màn hình bị chặn, màn đa nhiệm trắng; vân tay thật mở được; xoá hết vân tay → chỉ còn PIN |

- Test viết trước, đỏ vì assertion rồi mới viết code.
- Độ phủ (Kover) cho `domain` và `data`: ≥ 90% dòng, ≥ 80% nhánh.

## Boundaries

- **Always:** như F-001 · băm PIN ngoài luồng giao diện · mọi lối vào app (launcher, thông báo F-021, khôi phục xong F-017) đều đi qua `AppLockGate`.
- **Ask first:** đổi số vòng PBKDF2 khác 100.000 sau khi đo trên máy (mục tiêu: kiểm PIN ≤ 300 ms trên máy tầm trung) · thêm thư viện ngoài `androidx.biometric` · thêm quyền ngoài danh sách cho phép.
- **Never:** như F-001 · lưu hoặc log PIN gốc · có đường tắt khoá không qua PIN hiện tại (L12) hay bỏ qua L1 (kể cả ở bản debug) · dùng `DEVICE_CREDENTIAL` thay PIN · xoá dữ liệu vì nhập sai PIN · vẽ nội dung app dưới màn khoá.

**Danh sách quyền cho phép sau F-018:** `USE_BIOMETRIC`, `USE_FINGERPRINT` (do `androidx.biometric` gộp vào), cộng quyền chữ ký riêng của app như test hiện có. `NoPermissionsManifestTest` đổi tên thành `ManifestPermissionsTest`, so đúng bằng danh sách này và kiểm riêng là không có `INTERNET`.

## Success Criteria

- [ ] Cài mới, mở app → L1; đặt 123456 hai lần → (máy có vân tay) hỏi "Mở bằng vân tay?" → S0.
- [ ] Gõ lại sai ở bước "Nhập lại mã PIN" → về bước 1 với "Hai lần nhập không khớp. Đặt lại mã PIN."
- [ ] Đóng hẳn app mở lại → L2. PIN đúng → S0. Bật vân tay → hộp vân tay tự hiện; "Dùng mã PIN" → bàn phím.
- [ ] Sai 4 lần → "Mã PIN không đúng. Còn 1 lần thử."; sai lần 5 → "Nhập sai quá nhiều lần. Thử lại sau 0:30.", bàn phím mờ; tắt app mở lại vẫn đếm tiếp; hết giờ, sai lần 6 → khoá 1:00.
- [ ] Ở S7, về màn chính Android 30 giây rồi quay lại → không khoá; 61 giây → L2, mở khoá → về S7.
- [ ] "Tự khoá sau: Ngay khi rời ứng dụng" → rời app rồi quay lại ngay → L2.
- [ ] Mở trình chọn file của app (khi F-017 có) 2 phút rồi quay lại → không khoá.
- [ ] Đổi mã PIN: sai PIN hiện tại → lỗi và tính lượt; đúng → đặt PIN mới hai lần → snackbar "Đã đổi mã PIN"; PIN cũ không mở được nữa.
- [ ] Cài đặt → Khoá ứng dụng → tắt → nhập sai PIN hiện tại → lỗi và tính lượt; đúng → công tắc tắt, ba mục "Đổi mã PIN", "Mở bằng vân tay", "Tự khoá sau" biến mất. Quay lại giữa chừng → khoá vẫn bật.
- [ ] Khoá tắt: đóng hẳn app mở lại → vào thẳng S0; rời app quá 5 phút quay lại → không khoá.
- [ ] Khoá tắt: bật công tắc → ba mục hiện lại; đóng hẳn app mở lại → L2, PIN cũ mở được; vân tay tắt.
- [ ] Bản release: chụp màn hình bị chặn, màn đa nhiệm không hiện số. Bản debug chụp được.
- [ ] Trình đọc màn hình ở L2 không đọc được nội dung màn phía sau.
- [ ] Cổng (spotless, test, Kover, lint, build) xanh; test manifest khớp danh sách cho phép, không có `INTERNET`.
- [ ] Không log PIN; database không đổi version.
- [ ] Đã kiểm trên máy thật ở chế độ sáng và tối, chữ hệ thống phóng to 200% (màn khoá không có bản mẫu).

## Open Questions

**Đã chốt trong vòng hỏi đáp (2026-12-06):**
1. ~~Khoá bắt buộc, không có nút tắt~~ → rev 2 (2026-12-11): có công tắc "Khoá ứng dụng" như bản mẫu, nhưng tắt phải nhập PIN hiện tại (bản mẫu tắt không hỏi) và bật lại dùng PIN cũ (bản mẫu bắt đặt PIN mới). Brief F-018 (Must) viết "mở app phải qua PIN hoặc vân tay": rev 2 đi ngược chữ này theo yêu cầu của chủ sản phẩm.
2. PIN 6 số; sai 5 lần khoá 30 giây, gấp đôi tới 15 phút; không xoá dữ liệu.
3. Quên PIN: không có đường khôi phục trong app.
4. Vân tay qua `androidx.biometric`, chỉ loại mạnh; bản mẫu ghi "Vân tay hoặc khuôn mặt", spec giữ chữ "vân tay" như brief.
5. Tự khoá: Ngay / 1 phút / 5 phút, mặc định 1 phút; trình chọn của app không tính là chạy nền.
6. `FLAG_SECURE` chỉ ở bản release.

**Tự điền, chủ sản phẩm đã duyệt cùng spec 2026-12-06:**
1. **Không có bản mẫu màn khoá:** chọn bàn phím số tự vẽ, sáu chấm, cho cả đặt / mở / đổi PIN (bản mẫu dùng hai ô nhập). Cần kiểm bằng mắt trên máy.
2. Toàn bộ câu chữ của L1–L3 ngoài "Đặt mã PIN", "Mã PIN 6 số dùng để mở Aha.", "Hai lần nhập không khớp." (bản mẫu).
3. Trạng thái khoá lưu ở `SharedPreferences` riêng (`aha_device`), không phải database, để không đi theo file backup; không thêm DataStore.
4. PBKDF2 100.000 vòng cho PIN (đo lại trên máy khi làm).
5. Vân tay sai không tính vào lượt khoá tạm.
6. `MainActivity` đổi sang `FragmentActivity`; test manifest đổi sang danh sách cho phép có `USE_BIOMETRIC`, `USE_FINGERPRINT`.
