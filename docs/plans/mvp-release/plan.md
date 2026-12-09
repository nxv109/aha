# Implementation Plan: Phát hành MVP — bản 1.0.0 dùng riêng

Spec: `docs/specs/mvp-release/spec.md` (rev 1, đã duyệt 2026-12-09).

## Overview

- Biến bản debug thành một APK release 1.0.0:
  - ký bằng khoá riêng của chủ sở hữu, khoá nằm ngoài repo;
  - đã chạy R8;
  - cài song song với bản debug.
- Kiểm bản release trên máy thật: lệnh C1–C5, smoke S1–S10, diễn tập chuyển dữ liệu R4.
- Làm các mục kiểm tay A1–A5 trên bản debug.
- Tích các mục cũ đã qua trong plan cũ.
- Mở PR, rồi gắn tag `v1.0.0`.

Toàn bộ thay đổi code nằm ở cấu hình build và tài liệu; không đổi code Kotlin của app.

## Sự thật đã tra (09/12/2026)

- `app/build.gradle.kts`:
  - `release { isMinifyEnabled = false }`;
  - chưa có `signingConfigs`;
  - `versionCode = 1`, `versionName = "0.1.0"`;
  - chưa có `app/proguard-rules.pro`.
- `gradle.properties` bật `org.gradle.configuration-cache=true`: cấu hình ký phải đọc property qua `providers`.
- `.gitignore` đã chặn `*.jks`, `*.keystore`, `*.apk`.
- R8 và thu gọn tài nguyên:
  - không có `getIdentifier`, `Class.forName` hay thư viện JSON trong `app/src/main`;
  - Room 3, Hilt, `hilt-work` và WorkManager tự kèm luật keep;
  - task `:app:minifyReleaseWithR8` chưa tồn tại khi R8 còn tắt (`./gradlew :app:minifyReleaseWithR8 --dry-run` báo không có task).
- `app/src/debug/res/values/bools.xml` tắt `secure_window` cho bản debug, nên bản release chặn chụp màn hình.
- Tên gói:
  - mọi chỗ dùng tên gói đều lấy từ `context.packageName` (`RestartApp`, `SettingsScreen`) hoặc `${applicationId}` (manifest);
  - `NotificationSettingsIntentTest` truyền chuỗi `"com.aha.wealth"` vào chính hàm nó test, không đọc gói thật, nên không bị ảnh hưởng.
- `app_name` chỉ dùng ở `android:label` của manifest. Test không chờ "Aha" là tên app (chuỗi "Aha" trong `DocumentFolderTest` là tên thư mục).
- Phiên bản: `DashboardFlowTest.kt:392` chờ "0.1.0" đọc từ manifest thật (1 chỗ, `grep -rn '0\.1\.0' app/src/test`). `SettingsScreenTest` tự truyền `versionName = "0.1.0"`, không đổi.
- Lệnh cổng nằm ở `CLAUDE.md:28`.
- Dữ liệu trên máy thử Z2461 (`com.aha.wealth`, ký khoá debug): database không có tài sản nào, chưa đặt PIN (kiểm 09/12/2026 khi mở app sau lần trả dữ liệu).

## Architecture Decisions

- **Dừng build khi thiếu khoá ký:**
  - một task `checkReleaseSigning` nhận 4 property qua `providers.gradleProperty` và báo lỗi bằng câu của R1 khi thiếu;
  - task này chỉ gắn vào `packageRelease` và `bundleRelease` (`tasks.named { it in setOf(...) }.configureEach { dependsOn(...) }`);
  - vì vậy `minifyReleaseWithR8`, test và lint vẫn chạy được khi không có khoá; configuration cache vẫn giữ được, vì task chỉ đọc `Provider`.
- **Kiểm đường build có khoá mà không cần khoá thật:** tạo một keystore thử trong scratchpad, truyền property bằng `-P` trên dòng lệnh. Khoá thật chỉ do chủ sở hữu tạo, ở T6.
- **Smoke trước, chuyển dữ liệu sau:**
  - máy đang không có dữ liệu thật, nên smoke S1–S7 chạy trên bản release ký khoá thử, cài mới;
  - dữ liệu sinh ra trong smoke được dùng để diễn tập R4: backup → gỡ → cài bản ký khoá thật → khôi phục → so số;
  - nhờ vậy R4 được kiểm với dữ liệu thật sự có nội dung, trên đúng tình huống đổi khoá ký.
- **Bằng chứng trên bản release** là cây giao diện từ `uiautomator dump` (bản release chặn chụp màn hình). Ảnh chụp chỉ dùng cho bản debug (A3) và cho C5 (ảnh đen).
- **Một PR** cho cả T1–T5 và T9: cấu hình build, tài liệu và kết quả kiểm trên máy. Tag `v1.0.0` gắn sau khi merge (T10).

## Dependencies

| Wave | Task | Blocked by | Song song với |
|------|------|-----------|---------------|
| 1 | T1 Tách bản debug | — | — |
| 2 | T2 Phiên bản 1.0.0 | T1 (cùng file build) | — |
| 3 | T3 Bật R8, thêm vào cổng | T2 (cùng file build) | — |
| 4 | T4 Ký bản release | T3 (cùng khối `release`) | — |
| 5 | T5 `docs/release.md` | T4 | T8 |
| 5 | T8 Kiểm tay A1–A5 trên bản debug | T1 | T5 |
| 6 | T6 Chủ sở hữu tạo khoá thật | T4 | T7 (phần smoke) |
| 6 | T7 Smoke bản release, khoá thử | T4 | T6 |
| 7 | T9 Diễn tập R4 và kiểm C1–C4 trên APK khoá thật | T6, T7 | — |
| 7 | T11 Sửa snackbar sau khi khôi phục (lỗi A4) | T8 | T9 |
| 8 | T10 Ghi kết quả, tích mục cũ, PR, tag | T5, T8, T9, T11 | — |

Critical path: T1 → T2 → T3 → T4 → T7 → T9 → T10 (T6 cần chủ sở hữu, chạy song song T7).

## Task List

### Phase 1: Cấu hình build

#### Task 1: Tách bản debug khỏi bản thật (R3)

**Description:**
- Bản debug được `applicationIdSuffix = ".debug"`.
- Tạo `app/src/debug/res/values/strings.xml` với `app_name` = "Aha (debug)".
- Thêm một test Robolectric chạy trên biến thể debug, khẳng định gói và tên app của bản debug, để không ai vô tình bỏ hậu tố.

**Acceptance criteria:**
- [x] `aapt2 dump badging app/build/outputs/apk/debug/app-debug.apk`: `package: name='com.aha.wealth.debug'`, `application-label:'Aha (debug)'`.
- [x] Test `DebugBuildIdentityTest` (mới): `context.packageName == "com.aha.wealth.debug"`, `getString(R.string.app_name) == "Aha (debug)"`. Thấy test đỏ trước khi đổi cấu hình.
- [x] Toàn bộ test cũ vẫn xanh. Nhất là `ManifestPermissionsTest`: quyền chữ ký riêng đổi tên theo gói và test đã lấy tên gói từ `context`.

- Ghi chú (2026-12-09):
  - `DebugBuildIdentityTest` đỏ trước khi đổi (`expected:<com.aha.wealth[.debug]> but was:<com.aha.wealth[]>`, `expected:<Aha[ (debug)]> but was:<Aha[]>`), xanh sau khi đổi.
  - `aapt2 dump badging`: `package: name='com.aha.wealth.debug'`, `application-label:'Aha (debug)'`.
  - Test chập chờn đã có từ trước: các flow test có sheet lọc (`AssetSearchFlowTest`, `ArchivedCategoryFlowTest`) lỗi ngẫu nhiên khi máy tải nặng (daemon chạy lâu, hai bản build song song). Ở `main`, chạy cùng lúc với một bản build khác thì `ArchivedCategoryFlowTest` lỗi 2/2 lần; chạy một mình thì `main` và nhánh này đều qua hết. Cổng cho T1 chạy lại với daemon mới: xanh.

**Verification:** cổng đầy đủ; `aapt2 dump badging` như trên.

**Blocked by:** —

**Files likely touched:** `app/build.gradle.kts`, `app/src/debug/res/values/strings.xml` (mới), `app/src/test/java/com/aha/wealth/DebugBuildIdentityTest.kt` (mới).

**Estimated scope:** S.

#### Task 2: Phiên bản 1.0.0 (R6)

**Description:** `versionName = "1.0.0"`; `versionCode` giữ 1. Cập nhật `DashboardFlowTest.kt:392`, chỗ duy nhất đọc phiên bản thật.

**Acceptance criteria:**
- [x] `DashboardFlowTest` chờ "1.0.0" và xanh. Thấy test đỏ khi `versionName` còn "0.1.0".
- [x] `aapt2 dump badging` bản debug: `versionCode='1' versionName='1.0.0'`.

**Verification:** cổng đầy đủ.

**Blocked by:** T1.

**Files likely touched:** `app/build.gradle.kts`, `app/src/test/java/com/aha/wealth/presentation/dashboard/DashboardFlowTest.kt`.

**Estimated scope:** XS.

#### Task 3: Bật R8 cho bản release và thêm bước R8 vào cổng (R5)

**Description:**
- Khối `release`:
  - `isMinifyEnabled = true`;
  - `isShrinkResources = true`;
  - `proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")`.
- Tạo `app/proguard-rules.pro`, chỉ có chú thích đầu file nói khi nào được thêm luật (R5).
- Chạy `:app:minifyReleaseWithR8`:
  - lỗi thiếu class hay cảnh báo thành lỗi → thêm luật hẹp nhất, kèm chú thích vì sao;
  - luật rộng (cả gói, `-dontobfuscate`) → hỏi trước.
- Thêm `:app:minifyReleaseWithR8` vào lệnh cổng ở `CLAUDE.md`.

**Acceptance criteria:**
- [x] `./gradlew :app:minifyReleaseWithR8` xanh mà không cần khoá ký.
- [x] `app/build/outputs/mapping/release/mapping.txt` được tạo.
- [x] `CLAUDE.md` ghi lệnh cổng mới; cổng mới xanh.

- Ghi chú (2026-12-09):
  - R8 chạy được ngay, không cần luật keep nào; `app/proguard-rules.pro` chỉ có chú thích.
  - `minifyReleaseWithR8` chỉ ra `mapping.prt`. `mapping.txt` có sau `assembleRelease`, sau bước ghép mapping của Compose. `lintVitalRelease` trong `assembleRelease` qua.

**Verification:** cổng mới (`… assembleDebug :app:minifyReleaseWithR8`).

**Blocked by:** T2.

**Files likely touched:** `app/build.gradle.kts`, `app/proguard-rules.pro` (mới), `CLAUDE.md`.

**Estimated scope:** S.

#### Task 4: Ký bản release bằng khoá ngoài repo (R1)

**Description:**
- `signingConfigs.create("release")` đọc 4 property `aha.release.*` qua `providers.gradleProperty`; khối `release` dùng nó.
- Task `checkReleaseSigning` báo lỗi bằng đúng câu của R1 khi thiếu property.
- Task này gắn vào `packageRelease` và `bundleRelease` (xem Architecture Decisions).

**Acceptance criteria:**
- [x] C1: không có property → `./gradlew assembleRelease` dừng, output có câu `Release signing is not configured: …` của R1.
- [x] Có property của keystore thử (truyền bằng `-P`):
  - `assembleRelease` ra `app-release.apk`;
  - `apksigner verify --print-certs` in chứng chỉ của khoá thử, không có "Android Debug".
- [x] Không có property: `./gradlew :app:minifyReleaseWithR8` và cổng vẫn xanh.
- [x] Chạy `assembleRelease` hai lần liền thì lần hai báo `Configuration cache entry reused`.
- [x] Mật khẩu không xuất hiện trong output Gradle (`--info` grep mật khẩu thử: 0 dòng).

- Ghi chú (2026-12-09):
  - Trước khi sửa: `assembleRelease` không có khoá vẫn "thành công" và ra `app-release-unsigned.apk`.
  - C1: `Execution failed for task ':app:checkReleaseSigning'` với đúng câu của R1.
  - Khoá thử (`-P`): `app-release.apk` (không còn file `-unsigned`); `apksigner`: `V2 Signer: certificate DN: CN=Aha Test Key`; `aapt2 dump badging`: `com.aha.wealth`, "Aha", 1.0.0 / 1, không có `application-debuggable`; `aapt2 dump permissions`: đúng 7 quyền cho phép, không `INTERNET`.
  - Lần hai: `Configuration cache entry reused`. `--info` không có dòng nào chứa mật khẩu thử.
  - Cổng (không có khoá, có `:app:minifyReleaseWithR8`): xanh.

**Verification:** các lệnh trên, kết quả ghi vào ghi chú của task; cổng đầy đủ.

**Blocked by:** T3.

**Files likely touched:** `app/build.gradle.kts`.

**Estimated scope:** S.

### Checkpoint: Cấu hình build
- [x] Cổng mới xanh; bản debug là `com.aha.wealth.debug` "Aha (debug)" 1.0.0.
- [x] Bản release build được với khoá thử, dừng đúng câu khi thiếu khoá.

### Phase 2: Tài liệu và kiểm trên máy

#### Task 5: `docs/release.md` (R2, R4, R6)

**Description:** Hướng dẫn phát hành, viết bằng tiếng Việt, gồm:
1. tạo khoá bằng `keytool` và cất khoá (cả cảnh báo mất khoá);
2. 4 property trong `~/.gradle/gradle.properties`;
3. tăng phiên bản;
4. `assembleRelease` rồi kiểm C2–C4 bằng `apksigner` / `aapt2`;
5. cất APK và `mapping.txt` ngoài repo;
6. cài lần đầu theo quy trình R4, cài bản sau bằng `adb install -r`;
7. gắn tag.

**Acceptance criteria:**
- [x] Đủ 7 mục trên. Mọi lệnh trong file đã chạy được ở T4, hoặc ở T9 cho bước cài. (Bước cài và chuyển dữ liệu chạy ở T9.)
- [x] Không có đường dẫn hay mật khẩu thật của máy dev.

- Ghi chú (2026-12-09): tên màn và câu chữ trong file đối chiếu với `strings.xml` ("Sao lưu và khôi phục", "Xuất file sao lưu", "Khôi phục từ file", "Ghi đè toàn bộ dữ liệu?", "Mở bằng vân tay", "Sao lưu tự động"). `retrace` có ở `cmdline-tools/latest/bin/`.

**Verification:** đọc đối chiếu với Success Criteria của spec; lệnh khớp T4.

**Blocked by:** T4.

**Files likely touched:** `docs/release.md` (mới).

**Estimated scope:** S.

#### Task 6: Chủ sở hữu tạo khoá thật — **cần anh**

**Description:** Anh làm theo mục 1–2 của `docs/release.md`:
- tạo keystore, cất một bản ở nơi an toàn;
- thêm 4 property vào `~/.gradle/gradle.properties`.

Tôi không xem, không in và không ghi lại mật khẩu.

**Acceptance criteria:**
- [x] `./gradlew assembleRelease` (không có `-P`) ra APK; `apksigner verify --print-certs` in chứng chỉ của khoá anh.

- Ghi chú (09/12/2026): anh nhờ tôi làm. Keystore `~/keys/aha-release.jks` (PKCS12, alias `aha`, RSA 4096, 10000 ngày, DN "CN=Aha" để không lộ tên ai trong APK). Mật khẩu sinh ngẫu nhiên bằng `openssl`, đưa cho `keytool` qua biến môi trường và ghi thẳng vào `~/.gradle/gradle.properties` (quyền 600); keystore PKCS12 dùng một mật khẩu cho cả keystore và khoá. Không ai in hay đọc mật khẩu; log build không chứa nó (đếm bằng `grep -cF` ra 0). Chứng chỉ: SHA-256 `6522896a…b45c4b91f`. **Anh cần tự cất một bản `aha-release.jks` cùng mật khẩu trong `~/.gradle/gradle.properties` vào trình quản lý mật khẩu (R2).**

**Verification:** lệnh trên.

**Blocked by:** T4 (có thể làm sớm theo lệnh trong spec).

**Files likely touched:** không có trong repo.

**Estimated scope:** —

#### Task 7: Smoke bản release trên máy, ký khoá thử (S1–S7, S9, S10, C5)

**Description:**
- **Trước khi đụng máy:**
  - đọc và ghi lại các cài đặt máy (stay awake, xoay màn hình, chế độ tối);
  - bật stay awake.
- **Thay bản đang cài:**
  - bản `com.aha.wealth` đang cài ký khoá debug, không có dữ liệu (xem Sự thật đã tra), nên được gỡ;
  - trước khi gỡ, kiểm lại bằng `run-as` rằng database vẫn không có tài sản. Có tài sản thì dừng và hỏi.
- **Smoke:**
  - cài `app-release.apk` ký khoá thử;
  - chạy S1–S7, S9, S10 bằng `adb input` và `uiautomator dump`;
  - C5: `adb exec-out screencap` ra ảnh đen.
- **Không xoá dữ liệu smoke:** T9 cần nó để diễn tập R4.
- **Lỗi tìm ra** (crash vì R8, màn sai): ghi lại kèm `adb logcat` và `retrace` bằng `mapping.txt`, rồi báo và hỏi trước khi sửa. Mỗi lỗi là một task riêng.

**Acceptance criteria:**
- [x] S1–S7, S9, S10 đạt; kết quả từng bước ghi vào ghi chú của task.
- [x] S10: sau khi bật nhắc cập nhật và sao lưu tự động, `adb shell dumpsys jobscheduler` có job của `com.aha.wealth`.
- [x] C5: ảnh chụp đen.
- [x] `adb logcat` không có `FATAL EXCEPTION` của `com.aha.wealth` trong suốt lượt smoke.

**Ghi chú kết quả (09/12/2026, máy Z2461, `app-release.apk` 1.0.0 ký khoá thử "CN=Aha Test Key"):**
- Trước khi gỡ: database bản cũ trùng sha đã sao lưu, 0 tài sản → gỡ, cài bản release. Cài đặt máy đã ghi: xoay tự động bật, `user_rotation` 0, stay awake 0, chế độ tối tắt.
- `uiautomator dump` đọc được cửa sổ có FLAG_SECURE. Bản release không cho `run-as`, nên mọi bằng chứng lấy từ cây giao diện.
- C5: `screencap` ra ảnh đen, chỉ còn thanh trạng thái của hệ thống.
- S1: đặt PIN, cho phép thông báo → S0 "Chưa có tài sản nào". Thêm nền tảng VCB, "Tiet kiem VCB" 100.000.000 ₫; nền tảng SSI, FPT 100 × 120.000 ₫ → S0 112.000.000 ₫ (89,3% / 10,7%).
- S2: sửa VCB thành 101.000.000, FPT "Không đổi", lưu (2) → "1 đã sửa · 1 không đổi", 112.000.000 → 113.000.000 ₫.
- S3: "Quỹ khẩn cấp" 100.000.000 ₫, phân bổ 50% VCB → 50.500.000 ₫, 50%; tổng tài sản vẫn 113.000.000 ₫.
- S4: Mua 10 FPT × 125.000 ₫ (tiền mới từ ngoài vào), đồng ý cập nhật số lượng 110 → tổng 114.750.000 ₫. Chuyển nội bộ cần đích là tài sản "tổng giá trị" khác (đúng quy tắc trong `TransactionDraft`), nên thêm "Vi tien mat" 5.000.000 ₫ rồi chuyển 2.000.000 ₫ VCB → ví. Cả hai hiện ở Lịch sử; huỷ giao dịch chuyển → "Đã huỷ", tổng tháng còn "Nạp +1.250.000 ₫".
- S5: dòng tiền nạp 1.250.000 ₫, rút 0 ₫, ròng +1.250.000 ₫. Thêm giá vốn FPT 13.000.000 ₫ → lãi/lỗ ước tính +750.000 ₫, +5,8%.
- S6: bật ẩn số → mọi số thành "••••••"; `am force-stop`, mở lại qua PIN → vẫn che.
- S7: về màn hình chính 70 giây, mở lại → màn nhập PIN. PIN sai → "Mã PIN không đúng. Còn 4 lần thử." (khớp `lock_wrong_pin_left`).
- S9: "Tải file mẫu" lưu `aha-mau-tai-san.csv` vào Download; nhập chính file đó → "3 dòng · 0 dòng lỗi · 3 nền tảng mới", sau khi nhập: 6 tài sản, 419.750.000 ₫. Xuất CSV vào thư mục mới `AhaSmokeT7` → đủ 3 file: 6 tài sản, 6 mốc định giá, 2 giao dịch (một "Đã huỷ").
- S10: bật sao lưu tự động (thư mục `AhaSmokeT7`, mật khẩu thử) → ghi ngay một file `.aha`; "Sao lưu ngay" ghi thêm một file. "Sao lưu ngay" chạy `AutoBackupWorker` qua WorkManager, nên Hilt tạo được worker sau R8. `dumpsys jobscheduler` có 2 job `SystemJobService` của `com.aha.wealth`: nhắc cập nhật (đã chạy một lần ngay sau khi cài) và sao lưu hằng tuần (+7 ngày).
- Logcat: bộ đệm `crash` trống từ lúc cài (14:08) đến hết lượt smoke; không có `FATAL EXCEPTION`.
- Còn để lại trên máy cho T9 (xoá ở T9): dữ liệu smoke trong app, thư mục `/sdcard/AhaSmokeT7/`, `/sdcard/Download/aha-mau-tai-san.csv` (bản 14:26). Stay awake và khoá xoay vẫn đang bật cho T8.

**Verification:** kiểm trên máy thật, bản release.

**Blocked by:** T4.

**Files likely touched:** `docs/plans/mvp-release/plan.md` (ghi kết quả).

**Estimated scope:** M (thời gian trên máy).

#### Task 8: Kiểm tay A1–A5 trên bản debug

**Description:**
- Cài bản debug (`com.aha.wealth.debug`), song song với bản release.
- Làm:
  - A2: đóng hẳn app khi đang ẩn số, mở lại không loé số thật; nút mắt ở hai chế độ;
  - A3: S-B2, S-B3 và các màn khôi phục ở sáng / tối, có ảnh chụp;
  - A4: snackbar "Đã khôi phục từ …";
  - A5: khôi phục file bị cắt dở và file `.xlsx` → báo lỗi đúng.
- A1 (cài đè giữ dữ liệu) làm trên bản debug: cài bản 1.0.0 đè lên bản debug có dữ liệu, đi lại luồng F-002, F-005, F-006.
- A6 nằm ở T9.
- Kiểm xong, trả các cài đặt máy về như đã ghi ở T7.

**Acceptance criteria:**
- [x] A1–A5 có kết quả và ảnh, ghi vào ghi chú của task.
- [x] Lỗi tìm ra: báo và hỏi, không tự sửa trong task này.

**Ghi chú kết quả (09/12/2026, máy Z2461, bản debug `com.aha.wealth.debug`):** ảnh chụp để ngoài repo, trong thư mục tạm của phiên.
- A1 **đạt.** Cài bản debug 0.1.0 (build ở commit 40127a3: đã có hậu tố `.debug`, chưa đổi phiên bản), đặt PIN, khôi phục file `.aha` của T7 → 6 tài sản, 419.750.000 ₫. `adb install -r` bản 1.0.0 đè lên → PIN và dữ liệu giữ nguyên. Đi lại: F-002 tạo "Xe may" 20.000.000 ₫; F-006 thêm mốc 01/12 (giá trị hiện tại vẫn theo mốc 09/12), mở mốc → "Xoá mốc" → hỏi "Xoá mốc ngày 01/12/2026?" → xoá đúng; F-005 sửa một khoản, "Các khoản còn lại không đổi", "Lưu (7)" → "1 đã sửa · 6 không đổi", 439.750.000 → 441.750.000 ₫.
- A2 **đạt.** Bật ẩn số, `am force-stop`, mở lại, nhập PIN rồi chụp liên tục mỗi 0,33 giây: khung đang tải không có số, các khung sau trùng byte với ảnh đang ẩn. Code: `AmountVisibilityViewModel` và `LocalAmountVisibility` mặc định HIDDEN cho tới khi đọc xong cài đặt (H2). Nút mắt: hiện số là mắt mở ("Ẩn số tiền"), ẩn số là mắt gạch ("Hiện số tiền"), dùng màu theme ở cả sáng và tối.
- A3 **có ảnh:** S-B1 sáng / tối; S-B2 sáng / tối; S-B3 ô mật khẩu sáng / tối, "Mật khẩu không đúng." (sáng), "Ghi đè toàn bộ dữ liệu?" sáng / tối (đủ số tài sản, nền tảng, mốc của file và của dữ liệu hiện tại, "Ghi đè" màu `error`); hộp thoại "Không thể khôi phục" sáng / tối. Bằng mắt không thấy chữ bị cắt hay màu sai; anh vẫn nên xem lại trên máy.
- A4 **không đạt — lỗi.** Sau "Ghi đè", app khởi động lại, mở khoá xong không thấy snackbar "Đã khôi phục từ …": tái hiện 2 lần, lần hai chụp 10 khung trong 3,4 giây sau khi mở khoá, không khung nào có snackbar. Nguyên nhân nhiều khả năng ở `RestoreNoticeEffect` (`presentation/AhaApp.kt`): `viewModel.onShown()` đặt notice = null trước `snackbar.showSnackbar(text)`, khoá `text` của `LaunchedEffect` đổi thành null nên coroutine đang hiện snackbar bị huỷ. Snackbar "Đã quay lại dữ liệu trước lần khôi phục" dùng chung đoạn này nên cũng bị. Chưa sửa: chờ anh quyết, sửa là một task riêng.
- A5 **đạt.** File `.aha` cắt còn 70 KB: đọc được header, nhập mật khẩu → "File bị hỏng hoặc không đầy đủ" / "Kiểm tra toàn vẹn thất bại. …" / "Dữ liệu hiện tại không bị thay đổi.". File `.xlsx` → "Không phải file sao lưu của Aha" / "Chỉ nhận file .aha do Aha xuất ra.". Nút "Chọn file khác" mở lại trình chọn.
- Cài đặt máy đã trả về như ghi ở T7 (xoay tự động bật, `user_rotation` 0, stay awake 0, chế độ tối tắt). Bản debug vẫn cài trên máy, chỉ chứa dữ liệu thử.

**Verification:** kiểm trên máy thật, bản debug.

**Blocked by:** T1.

**Files likely touched:** `docs/plans/mvp-release/plan.md`.

**Estimated scope:** M (thời gian trên máy).

#### Task 9: Diễn tập chuyển dữ liệu R4 và kiểm C1–C4 trên APK khoá thật (S8, A6)

**Description:**
1. Ở bản release khoá thử, đang có dữ liệu smoke: ghi tổng tài sản, số tài sản, số giao dịch; xuất file `.aha` có mật khẩu (S8).
2. Gỡ app.
3. Build `app-release.apk` bằng khoá thật (T6); kiểm C2–C4 trên chính file này.
4. Cài, đặt PIN, khôi phục file `.aha`, so ba con số.
5. Bật lại sao lưu tự động.
6. Đối chiếu bước cuối với Open Questions: giữ dữ liệu diễn tập hay gỡ để anh bắt đầu sạch.

**Acceptance criteria:**
- [x] C2: chứng chỉ khoá thật. C3: quyền đúng danh sách cho phép, không `INTERNET`. C4: `com.aha.wealth`, "Aha", 1.0.0 / 1, không `debuggable`.
- [x] Ba con số trước và sau khớp nhau.
- [x] File `.aha` thử được xoá khỏi máy sau khi khớp. Cài đặt máy trả về như đã ghi ở T7; stay awake = 0.

**Ghi chú kết quả (09/12/2026, máy Z2461):**
- C2: "CN=Aha" (khoá thật, V2). C3: đúng 7 quyền cho phép cùng quyền `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, không `INTERNET`. C4: `com.aha.wealth`, "Aha", 1.0.0 / 1, không `application-debuggable`; trên máy `pkgFlags` không có `DEBUGGABLE`.
- S8 + R4: ở bản khoá thử, ghi 419.750.000 ₫ · 6 tài sản · 2 giao dịch (dòng phụ "6 tài sản · 5 nền tảng · 6 mốc định giá · 2 giao dịch · 1 mục tiêu"); xuất `aha-backup-2026-12-09.aha` có mật khẩu; mở thử tới "Ghi đè toàn bộ dữ liệu?" rồi Huỷ. Gỡ app, cài APK khoá thật, đặt PIN, khôi phục → snackbar "Đã khôi phục từ aha-backup-2026-12-09.aha" (bản sửa T11), ba con số khớp. Sao lưu tự động về "Tắt" như R4 nói; bật lại → ghi ngay một file.
- A6 (gỡ cài rồi khôi phục) **đạt**: chính là lượt trên.
- Open Question đã chốt: anh chọn bắt đầu sạch. Đã gỡ bản diễn tập và bản "Aha (debug)", xoá `/sdcard/AhaSmokeT7/` (mọi file `.aha`, CSV, `.xlsx` thử), `/sdcard/Download/aha-mau-tai-san.csv` (bản 14:26) và `/sdcard/ui.xml`; cài lại đúng APK khoá thật, chưa đặt PIN. Để nguyên `/sdcard/aha_ui.xml` (06/12, không rõ nguồn).
- APK và `mapping.txt` của bản đang cài (trùng byte) đã cất ở `~/aha-releases/1.0.0/` theo mục 5 của `docs/release.md`.
- Cài đặt máy trả về như ghi ở T7; stay awake = 0.

**Verification:** kiểm trên máy thật; lệnh `apksigner` / `aapt2`.

**Blocked by:** T6, T7.

**Files likely touched:** `docs/plans/mvp-release/plan.md`.

**Estimated scope:** S.

#### Task 11: Sửa snackbar sau khi khôi phục (lỗi A4)

Thêm ngày 09/12/2026, sau khi anh chọn sửa trong nhánh này.

**Description:** sau khi khôi phục hoặc quay lại dữ liệu cũ, app khởi động lại nhưng snackbar "Đã khôi phục từ {tên file}" / "Đã quay lại dữ liệu trước lần khôi phục" không hiện (T8, A4). Trong `RestoreNoticeEffect`, `onShown()` đặt notice = null, khoá của `LaunchedEffect` đổi nên coroutine đang chạy `showSnackbar` bị huỷ. Cách sửa: vẫn xoá thông báo ngay (chỉ nói một lần, kể cả khi app bị tắt giữa chừng), nhưng hiện snackbar trong scope của màn hình để nó không bị huỷ khi khoá đổi.

**Acceptance criteria:**
- [x] Test luồng (Hilt, Robolectric): có `RestoreNotice.Restored` trước khi mở app → S0 hiện "Đã khôi phục từ {tên file}", và thông báo đã được xoá khỏi cài đặt. Test đỏ trước khi sửa.
- [x] Cùng như vậy cho `RestoreNotice.Undone`.
- [x] Kiểm lại trên máy bằng bản debug: khôi phục xong, mở khoá thấy snackbar.

- Ghi chú (09/12/2026): cổng đầy đủ xanh. Trên máy Z2461, cài bản debug đã sửa đè lên, khôi phục `aha-auto-2026-12-09-1429.aha`, mở khoá → snackbar "Đã khôi phục từ aha-auto-2026-12-09-1429.aha" hiện ở các khung chụp 1,3–2,7 giây sau khi mở khoá. Đóng hẳn app, mở lại → không hiện nữa. Cài đặt máy đã trả về (stay awake = 0).

**Verification:** cổng đầy đủ; kiểm trên máy.

**Blocked by:** T8.

**Files likely touched:** `app/src/main/java/com/aha/wealth/presentation/AhaApp.kt`, `app/src/test/java/com/aha/wealth/presentation/RestoreNoticeFlowTest.kt` (mới).

**Estimated scope:** XS.

### Checkpoint: Kiểm trên máy
- [x] S1–S10, C1–C5, A1–A6 đạt hoặc có lỗi đã báo. (Lỗi A4 đã sửa ở T11.)
- [x] Máy trả về đúng cài đặt cũ.
- [x] Người dùng xem kết quả trước khi mở PR. (09/12/2026)

### Phase 3: Hoàn tất

#### Task 10: Ghi kết quả, tích mục cũ, mở PR, gắn tag

**Description:**
- **Plan cũ:** tích kèm lý do các mục chưa tích đã qua, theo mục cuối của "Kiểm trên bản release" trong spec:
  - "duyệt trước khi mở PR";
  - "cổng xanh";
  - mục có điều kiện của F-007 Task 3.
- **Mục kiểm tay trong plan cũ:** ghi trỏ về A1–A6 hoặc M1–M5 của spec.
- **Spec:** cập nhật bảng DoD — điền kết quả, mục nào còn thiếu thì chỉ còn M1–M5.
- **PR:** chạy cổng mới, mở PR từ `origin` vào `upstream` `main` (hỏi trước khi push).
- **Tag:** sau khi anh merge, gắn tag `v1.0.0` lên commit merge — hỏi trước, xem Open Questions.

**Acceptance criteria:**
- [x] Không còn mục chưa tích nào trong `docs/plans/*/plan.md` mà không có lý do hoặc không trỏ về A/M.
- [x] Bảng DoD trong spec: cột "Còn thiếu" chỉ còn M1–M5.
- [x] PR mở, nội dung tiếng Anh, không dấu vết AI. (nxv109/aha#24, merge 09/12/2026)
- [x] Tag `v1.0.0` nằm đúng commit merge. (`d49dc00`, cây file trùng đầu nhánh đã kiểm; release "Aha 1.0.0", không đính kèm APK; anh gắn bằng tài khoản `nxv109`, 09/12/2026)

**Verification:** `grep -c "^\s*- \[ \]" docs/plans/*/plan.md` đối chiếu từng dòng còn lại; cổng mới xanh.

**Blocked by:** T5, T8, T9, T11.

**Files likely touched:** `docs/plans/f-002…f-019/plan.md` (14 file, chỉ dòng checkbox và ghi chú), `docs/specs/mvp-release/spec.md`, `docs/plans/mvp-release/plan.md`.

**Estimated scope:** M (nhiều file, chỉ sửa tài liệu).

### Checkpoint: Xong
- [x] Mọi Success Criteria của spec đạt, trừ M1–M5 để anh làm.
- [x] Người dùng duyệt trước khi mở PR. (09/12/2026)

## Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| R8 làm hỏng một luồng ít đi (WorkManager qua Hilt, Room) | High | S10 kiểm cụ thể job của WorkManager; smoke qua mọi màn chính; `retrace` bằng `mapping.txt` khi crash |
| `uiautomator dump` không đọc được cửa sổ có `FLAG_SECURE` | Med | Thử ngay đầu T7. Không đọc được → dừng và hỏi (không tắt `secure_window` ở bản release) |
| `lintVitalRelease` chạy trong `assembleRelease` báo lỗi mà `lintDebug` không báo | Med | Phát hiện ở T4; lỗi thật thì sửa trong task đó, lỗi cần quyết định thì hỏi |
| Gỡ nhầm app có dữ liệu thật | High | T7 kiểm lại database bằng `run-as` ngay trước khi gỡ; có tài sản → dừng, hỏi |
| Mất khoá thật | High | `docs/release.md` và T6 nhắc cất bản sao; tôi không giữ bản nào |
| Configuration cache vỡ vì task kiểm khoá | Low | T4 kiểm "Configuration cache entry reused" |

## Open Questions

- **Cuối T9, máy giữ dữ liệu diễn tập hay bắt đầu sạch?** Đề xuất: gỡ rồi cài lại bản release sạch, để anh tự đặt PIN và nhập dữ liệu thật (trên máy hiện không có dữ liệu thật). Hỏi lại anh ở T9. **Đã chốt (09/12/2026): bắt đầu sạch.**
- **Tag `v1.0.0` gắn ở đâu?** CLAUDE.md cấm push thẳng lên `upstream`. Đề xuất: sau khi merge, anh tạo tag và GitHub Release trên `upstream`; tôi chuẩn bị nội dung release notes. Hỏi lại anh ở T10.
