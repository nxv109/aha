# Spec: Phát hành MVP — bản 1.0.0 dùng riêng

| Revision | Date | Change |
|----------|------|--------|
| 1 | 2026-12-09 | Bản đầu, từ PRD (Milestone 6 "Hoàn thiện UX và phát hành MVP", §14 Definition of Done), brief `docs/requirements/aha-wealth/brief.md` (§35 "Phase 1 dùng riêng, không phát hành Play Store", §85–89 Security / Privacy / Compatibility, §113) và vòng hỏi đáp (Q1–Q7, chủ sản phẩm chấp nhận cả 7 khuyến nghị) |

## Objective

**Người dùng:** chủ sở hữu, người dùng duy nhất của app (brief §3), cài app lên điện thoại của mình.

**Vì sao:**
- Mọi chức năng của brief (F-001 → F-023) đã xong và đã merge. F-024 → F-026 là Won't. App vẫn chỉ chạy bằng bản debug.
- Bản debug không dùng thật được:
  - ký bằng khoá debug của máy dev;
  - chưa thu gọn code (R8 tắt);
  - dùng chung `applicationId` với mọi lần kiểm trên máy, nên mỗi lần kiểm đều đè lên dữ liệu thật.
- PRD Milestone 6 và §14 đặt điều kiện "sẵn sàng phát hành", nhưng chưa ai đối chiếu điều kiện đó với những gì đã làm.

**Phạm vi:** "phát hành" ở Phase 1 nghĩa là **một file APK ký bằng khoá riêng, cài tay** lên máy chủ sở hữu (brief §35).

Không làm:
- Play Store và AAB;
- chính sách quyền riêng tư, kiểm tra nhãn hiệu;
- tiếng Anh (brief §113; dòng "Tiếng Việt và Tiếng Anh" ở PRD §1 không áp dụng cho Phase 1);
- CI.

**User stories:**
- Là chủ sở hữu, tôi build được một APK release ký bằng khoá của tôi, cài lên máy và dùng như app thật.
- Là chủ sở hữu, tôi chuyển từ bản đang cài sang bản release mà không mất dữ liệu.
- Là chủ sở hữu, tôi kiểm thử bản debug trên cùng máy mà không đụng tới dữ liệu thật.
- Là chủ sở hữu, tôi biết MVP đã đạt từng điều kiện của PRD §14 hay chưa, và còn việc gì phải tự kiểm bằng tay.

## Quy tắc

| # | Quy tắc |
|---|---------|
| R1 | **Khoá ký nằm ngoài repo.**<br>• Chủ sở hữu tạo keystore bằng `keytool` (lệnh ở Commands) và cất ngoài repo.<br>• Build đọc 4 Gradle property, đặt trong `~/.gradle/gradle.properties`: `aha.release.storeFile`, `aha.release.storePassword`, `aha.release.keyAlias`, `aha.release.keyPassword`.<br>• Thiếu bất kỳ property nào thì mọi task đóng gói bản release dừng, với câu `Release signing is not configured: set aha.release.storeFile, aha.release.storePassword, aha.release.keyAlias and aha.release.keyPassword in ~/.gradle/gradle.properties.` Không bao giờ ra APK release chưa ký hay ký bằng khoá debug.<br>• Bản debug và cổng kiểm tra không cần các property này. |
| R2 | **Cất giữ khoá.**<br>• Mất keystore hoặc mật khẩu thì không cài bản mới đè lên được nữa: phải gỡ app rồi khôi phục từ backup.<br>• `docs/release.md` nhắc chủ sở hữu cất một bản keystore cùng hai mật khẩu ở nơi an toàn ngoài máy dev, ví dụ trình quản lý mật khẩu. |
| R3 | **Tách bản debug khỏi bản thật.**<br>• Bản debug có `applicationIdSuffix = ".debug"` (gói `com.aha.wealth.debug`) và tên trên màn hình chính "Aha (debug)".<br>• Bản release giữ gói `com.aha.wealth` và tên "Aha".<br>• Hai bản cài song song, dữ liệu riêng. Từ nay mọi lần kiểm trên máy dùng bản debug. |
| R4 | **Chuyển sang bản release lần đầu.** Bản đang cài trên máy (`com.aha.wealth`, ký khoá debug) không cập nhật lên bản release được, vì khoá ký khác. Quy trình:<br>1. Ở bản đang cài: Cài đặt → Sao lưu, xuất file `.aha` có mật khẩu (F-017), ghi lại tổng tài sản, số tài sản, số giao dịch.<br>2. Gỡ app.<br>3. Cài bản release.<br>4. Đặt PIN mới.<br>5. Khôi phục file `.aha`.<br>6. So tổng tài sản, số tài sản, số giao dịch với bước 1.<br>7. Bật lại vân tay và sao lưu tự động (khoá Keystore và quyền thư mục không đi theo file backup).<br>Quy trình này nằm trong `docs/release.md`. |
| R5 | **R8 cho bản release:** `isMinifyEnabled = true`, `isShrinkResources = true`, cùng file luật mặc định `proguard-android-optimize.txt` và `app/proguard-rules.pro`.<br>• Thêm luật keep chỉ khi bản release lỗi vì R8, kèm một dòng chú thích vì sao.<br>• Không dùng `-dontobfuscate` hay keep cả gói.<br>• `mapping.txt` của mỗi bản phát hành được cất cạnh APK, ngoài repo. |
| R6 | **Phiên bản:** bản này là `versionName = "1.0.0"`, `versionCode = 1`. Mỗi lần phát hành sau tăng `versionCode` thêm 1 và đổi `versionName` theo semver. Commit phát hành được gắn tag git `v1.0.0` (rồi `v1.0.1` …). |
| R7 | **Bản release không debuggable, giữ nguyên mọi bảo vệ của F-018:**<br>• `secure_window` bật, nên ảnh chụp và màn đa nhiệm bị che;<br>• `allowBackup=false`;<br>• danh sách quyền giữ đúng danh sách cho phép, không có `INTERNET`. |

## Đối chiếu Definition of Done (PRD §14)

| # | Điều kiện của PRD §14 | Bằng chứng | Còn thiếu |
|---|------------------------|------------|-----------|
| D1 | Tạo và quản lý account (nền tảng), asset, goal | F-001, F-002, F-004, F-011; `AddPlatformFlowTest`, `PlatformLifecycleFlowTest`, `AddAssetFlowTest`, `AssetLifecycleFlowTest`, `GoalAcceptanceFlowTest`; smoke S1, S3 đạt trên bản release (09/12/2026) | — |
| D2 | Ghi nhận và xem lại giao dịch | F-013; `RecordTransactionUseCaseTest`, `TransactionAcceptanceFlowTest`, `ObserveTransactionsUseCaseTest`; smoke S4 đạt | — |
| D3 | Cập nhật và xem lịch sử định giá | F-005, F-006; `QuickUpdateFlowTest`, `AddValuationFlowTest`, `EditValuationFlowTest`; smoke S2, A1 đạt | Bấm giờ 20 khoản ≤ 3 phút (M2) |
| D4 | Dashboard tổng hợp đúng | F-007, F-008, F-010; `ObserveDashboardUseCaseTest`, `DashboardFlowTest`, `ObserveWealthHistoryUseCaseTest` | — |
| D5 | Phân bổ vào mục tiêu không tính trùng | F-011 (kèm F-012): tổng % của một tài sản ≤ 100%, phân bổ không đổi tổng tài sản; `AllocateUseCaseTest`, `SetAssetAllocationsUseCaseTest`, `ObserveGoalSharesUseCaseTest` | — |
| D6 | Chuyển nội bộ không làm tăng tổng tài sản | F-013 D-1 (giao dịch không đổi giá trị hiện tại), chuyển nội bộ không tính là nạp/rút; `RecordTransactionUseCaseTest`, `TransactionRulesTest`, `CashFlowClassifierTest`, `ObserveCashFlowReportUseCaseTest` | — |
| D7 | Sửa / huỷ giao dịch cập nhật đúng dữ liệu dẫn xuất | F-013 (giá vốn bình quân tính lại); `UpdateTransactionUseCaseTest`, `CancelTransactionUseCaseTest` | — |
| D8 | Báo cáo đối soát được với dữ liệu gốc | F-014; `ObserveCashFlowReportUseCaseTest`, `ObserveCostValueReportUseCaseTest`, `ReportsAcceptanceFlowTest`; xuất CSV (F-020) cho đối soát ngoài app; smoke S5, S9 đạt | Mở file CSV bằng Excel thật (M5) |
| D9 | Chạy offline cho chức năng cốt lõi | Không xin `INTERNET` (`ManifestPermissionsTest`, chạy trên bản debug); C3 trên chính APK release ký khoá thật: không `INTERNET` | — |
| D10 | Backup và restore đã được kiểm thử | F-017, F-023; `ExportBackupUseCaseTest`, `RestoreBackupUseCaseTest`, `BackupAcceptanceFlowTest`, `RestoreFlowTest`; kiểm trên máy 08/12/2026; S8 / R4 trên bản release khoá thật khớp ba con số, S10, A3–A6 đạt (lỗi snackbar A4 sửa ở T11, `RestoreNoticeFlowTest`) | — |
| D11 | Có khoá app và bảo vệ dữ liệu | F-018, F-009; `AppLockAcceptanceFlowTest`, `AutoLockFlowTest`, `UnlockBiometricFlowTest`, `HideAmountsFlowTest`; smoke S6, S7, A2 đạt; C5: ảnh chụp bản release ra đen | Vân tay thật, TalkBack (M3, M4) |
| D12 | Không còn lỗi nghiêm trọng đã biết về tính đúng của số liệu | Không có issue mở ở `nxv109/aha` (09/12/2026). Smoke và kiểm tay tìm ra một lỗi hiển thị (snackbar sau khôi phục không hiện), không sai số liệu; đã sửa ở T11 | — |

## Kiểm trên bản release

**Kiểm bằng lệnh (C), Claude làm:**
- **C1.** Thiếu property ký → `assembleRelease` dừng với câu ở R1.
- **C2.** `apksigner verify --print-certs` trên APK release in ra chứng chỉ của khoá release, không phải "Android Debug".
- **C3.** `aapt2 dump permissions` trên APK release ra đúng danh sách cho phép của `ManifestPermissionsTest`, không có `INTERNET`.
- **C4.** `aapt2 dump badging`:
  - bản release có gói `com.aha.wealth`, nhãn "Aha", `versionName 1.0.0`, `versionCode 1`, không `debuggable`;
  - bản debug có gói `com.aha.wealth.debug` và nhãn "Aha (debug)".

**Smoke trên máy, bản release (S), Claude làm bằng `adb` và `uiautomator`:**

Bản release chặn chụp màn hình, nên bằng chứng là cây giao diện, không phải ảnh. Ảnh đen chính là bằng chứng C5.

- **S1.** Cài mới → đặt PIN → S0 trống → thêm nền tảng, thêm tài sản "Tiền gửi" và tài sản "Cổ phiếu" (số lượng × giá) → S0 đúng tổng.
- **S2.** Cập nhật nhanh: sửa một khoản, "Không đổi" một khoản, lưu → mốc định giá mới, S0 đổi đúng.
- **S3.** Mục tiêu: tạo, phân bổ 50% một tài sản → tiến độ đúng, tổng tài sản không đổi.
- **S4.** Giao dịch: Mua và Chuyển nội bộ → hiện ở Lịch sử; huỷ một giao dịch.
- **S5.** Báo cáo dòng tiền và lãi/lỗ ước tính mở được, đúng số.
- **S6.** Ẩn số tiền: một chạm che số ở S0, đóng hẳn app, mở lại vẫn che.
- **S7.** Khoá app:
  - đưa app xuống nền hơn 1 phút → mở lại phải qua PIN;
  - nhập sai PIN → thông báo đúng.
- **S8.** Backup ra file `.aha` → khôi phục → dữ liệu như trước. Làm cùng bước R4.
- **S9.** Nhập CSV từ file mẫu, xuất CSV ra thư mục → đúng số file.
- **S10.** Bật sao lưu tự động → "Sao lưu ngay" ra file. Bật nhắc cập nhật → lịch nhắc được xếp (WorkManager qua Hilt chạy được sau R8).
- **C5.** `adb exec-out screencap` khi đang mở app ra ảnh đen (`secure_window`).

**Kiểm tay còn treo từ các plan cũ:**

Claude làm trên bản debug hoặc bản release (A):

| # | Từ plan | Việc |
|---|---------|------|
| A1 | F-004 | Cài đè bản mới lên dữ liệu cũ, đi lại luồng F-002, F-005, F-006 không đổi. Smoke S1–S2 trên dữ liệu đã khôi phục ở R4 phủ việc này. |
| A2 | F-009 | Đóng hẳn app khi đang ẩn số, mở lại không thấy số thật loé lên; nút mắt đúng màu ở hai chế độ. |
| A3 | F-017 | S-B2, S-B3 và các màn khôi phục ở chế độ sáng và tối, xem bằng mắt (trên bản debug, vì ảnh chụp được). |
| A4 | F-017 | Snackbar "Đã khôi phục từ …" hiện trên màn hình. |
| A5 | F-017 | File bị cắt dở và file `.xlsx` khi khôi phục → báo lỗi đúng. |
| A6 | F-017 | Gỡ cài rồi khôi phục: chính là R4. |

Chủ sở hữu làm (M), vì `adb` không thay được người thật, vân tay thật hay Excel:

| # | Từ plan | Việc |
|---|---------|------|
| M1 | F-002 | Thêm một tài sản Tiền gửi bằng bàn phím thật (Telex), bấm giờ: dưới 1 phút. |
| M2 | F-005 | Một lượt cập nhật nhanh 20 khoản, bấm giờ: dưới 3 phút. |
| M3 | F-018 | Đăng ký vân tay, mở app bằng vân tay; xoá hết vân tay → app quay về PIN. |
| M4 | F-009, F-018 | TalkBack đọc "Số tiền đã ẩn" và đọc được màn khoá L2. |
| M5 | F-016, F-020 | Mở file CSV mẫu và file xuất bằng Excel tiếng Việt; cột "Giá trị hiện tại" cộng được. |

Những mục chưa tích còn lại trong các plan cũ không phải việc kiểm:
- "Người dùng duyệt trước khi mở PR" / "trước khi sang …": đã qua khi PR được merge.
- "Cổng xanh": cổng đã xanh lúc merge.
- Mục có điều kiện ở F-007 Task 3: query plan đã đạt, nên mục "nếu không đạt" không xảy ra.

Bản này tích các mục đó và ghi lý do ngay tại chỗ.

## Tech Stack

AGP 9.5.3, Kotlin 2.4.21, R8 đi kèm AGP. Không thêm thư viện. `apksigner` và `aapt2` lấy từ Android SDK build-tools.

## Commands

```
Tạo khoá (chủ sở hữu, một lần):
  keytool -genkeypair -v -keystore ~/keys/aha-release.jks -alias aha -keyalg RSA -keysize 4096 -validity 10000
Cổng trước PR:
  ./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug :app:minifyReleaseWithR8
Build bản phát hành:
  ./gradlew assembleRelease            → app/build/outputs/apk/release/app-release.apk
Kiểm APK:
  $ANDROID_HOME/build-tools/<bản>/apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
  $ANDROID_HOME/build-tools/<bản>/aapt2 dump permissions app/build/outputs/apk/release/app-release.apk
  $ANDROID_HOME/build-tools/<bản>/aapt2 dump badging app/build/outputs/apk/release/app-release.apk
Cài:
  adb install app/build/outputs/apk/release/app-release.apk
```

`:app:minifyReleaseWithR8` chỉ có khi R8 đã bật (R5). Task này chạy R8 mà không cần khoá ký. Nhờ vậy, cổng bắt được lỗi R8 (thiếu class, luật sai) ở mọi PR. Cập nhật lệnh cổng trong `CLAUDE.md` cho khớp.

## Project Structure

```
app/build.gradle.kts                  → signingConfigs "release" từ Gradle property (R1), R8 (R5), phiên bản (R6),
                                        applicationIdSuffix của debug (R3)
app/proguard-rules.pro                → mới; chỉ chứa luật keep khi bản release cần (R5)
app/src/debug/res/values/strings.xml  → mới; app_name = "Aha (debug)" (R3)
docs/release.md                       → mới; quy trình phát hành và chuyển máy (R2, R4, R6), tiếng Việt
docs/specs/mvp-release/spec.md        → spec này
docs/plans/mvp-release/plan.md        → plan
docs/plans/*/plan.md                  → tích các mục đã qua, kèm lý do (mục cuối của "Kiểm trên bản release")
CLAUDE.md                             → lệnh cổng thêm :app:minifyReleaseWithR8
```

## Code Style

Như các spec trước: Kotlin DSL, không hard-code bí mật, đọc cấu hình qua `providers` để giữ configuration cache.

```kotlin
val releaseSigning =
    listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
        .associateWith { providers.gradleProperty("aha.release.$it").orNull }

android {
    signingConfigs {
        create("release") {
            releaseSigning["storeFile"]?.let { storeFile = file(it) }
            storePassword = releaseSigning["storePassword"]
            keyAlias = releaseSigning["keyAlias"]
            keyPassword = releaseSigning["keyPassword"]
        }
    }
}
```

Cách dừng build khi thiếu property (R1) chọn ở plan. Cách đó phải giữ configuration cache, và không được chặn các task không đóng gói bản release, như `minifyReleaseWithR8`, test hay lint.

## Testing Strategy

- **JVM (Robolectric):** `ManifestPermissionsTest` vẫn chạy trên bản debug. Gói đổi thành `com.aha.wealth.debug` không làm đổi test này, vì test lấy tên gói từ `context`.
- **Lệnh (C1–C4):** chạy sau khi build, kết quả ghi vào plan.
- **Trên máy (S1–S10, C5, A1–A6):**
  - bản release chạy trên máy thật;
  - A3 chạy trên bản debug, vì cần ảnh;
  - kết quả ghi vào plan;
  - dữ liệu thật trên máy chỉ đi qua quy trình R4.
- **Không thêm `androidTest`.** Kiểm thử trên máy thật tự động hoá là việc riêng, cần thêm thư viện.

## Boundaries

- **Always:** keystore và mật khẩu chỉ nằm ngoài repo; không in mật khẩu ra log hay output Gradle · backup dữ liệu thật bằng F-017 trước khi gỡ hay cài đè · mỗi luật keep có chú thích vì sao · trả stay awake, chế độ xoay và các cài đặt máy khác về như cũ sau khi kiểm trên máy.
- **Ask first:** thêm thư viện hay `androidTest` · đổi `applicationId` của bản release · luật keep rộng (cả gói, `-dontobfuscate`) · sửa lỗi tìm ra khi smoke hay đối chiếu DoD (mỗi lỗi là một task riêng) · gỡ app trên máy chủ sở hữu khi chưa có file backup đã kiểm mở được.
- **Never:** commit keystore, mật khẩu hay `mapping.txt` · ký bản release bằng khoá debug · bật `debuggable` cho bản release · tải APK lên bất kỳ đâu (Play Store, chia sẻ) · thêm quyền `INTERNET`.

## Success Criteria

- [x] Không có property ký → `./gradlew assembleRelease` dừng với câu ở R1 (C1).
- [x] Có property ký → `assembleRelease` ra `app-release.apk`. R8 và thu gọn tài nguyên đã bật; APK ký bằng khoá release (C2); quyền đúng danh sách cho phép, không `INTERNET` (C3); `com.aha.wealth`, "Aha", 1.0.0 / 1, không debuggable (C4).
- [x] Bản debug là `com.aha.wealth.debug`, nhãn "Aha (debug)", cài song song với bản release (C4).
- [x] Cổng trước PR có `:app:minifyReleaseWithR8` và xanh; `CLAUDE.md` ghi lệnh mới.
- [x] Smoke S1–S10 và C5 đạt trên bản release, chạy trên máy thật.
- [x] Quy trình R4 làm xong trên máy thật: tổng tài sản, số tài sản, số giao dịch trước và sau khớp nhau.
- [x] `docs/release.md` có: tạo và cất khoá (R1, R2), build và kiểm APK (Commands), chuyển sang bản release (R4), tăng phiên bản và gắn tag (R6).
- [x] Bảng đối chiếu DoD không còn ô "Còn thiếu" nào ngoài các mục M1–M5 của chủ sở hữu. A1–A6 đã kiểm và ghi kết quả.
- [x] Các mục chưa tích trong plan cũ: mục đã qua thì tích kèm lý do; mục kiểm tay thì trỏ về A1–A6 / M1–M5 của spec này.
- [x] Tag `v1.0.0` được gắn lên commit merge của bản phát hành, sau khi chủ sở hữu duyệt.

## Open Questions

Không còn. Các quyết định đã chốt ở vòng hỏi đáp Q1–Q7.
