# Phát hành Aha

Cách build, kiểm và cài một bản Aha thật lên điện thoại. Phase 1 chỉ dùng riêng: bản phát hành là một file APK ký bằng khoá của chủ sở hữu, cài tay, không đưa lên Play Store. Quy tắc gốc ở `docs/specs/mvp-release/spec.md`.

Hai bản cài song song trên cùng máy:

| | Bản thật (release) | Bản thử (debug) |
|---|---|---|
| Gói | `com.aha.wealth` | `com.aha.wealth.debug` |
| Tên trên màn hình chính | Aha | Aha (debug) |
| Ký bằng | khoá riêng ở mục 1 | khoá debug của Android Studio |
| Dữ liệu | dữ liệu thật | riêng, dùng để kiểm thử |

## 1. Tạo khoá ký (một lần)

```
mkdir -p ~/keys
keytool -genkeypair -v -keystore ~/keys/aha-release.jks -alias aha -keyalg RSA -keysize 4096 -validity 10000
```

`keytool` hỏi mật khẩu của keystore, mật khẩu của khoá, và vài thông tin như tên (chỉ mình bạn thấy). Khoá dùng được khoảng 27 năm.

**Cất giữ khoá.**
- Mất file `aha-release.jks` hoặc quên mật khẩu thì **không bao giờ cập nhật được app đang cài nữa**. Android chỉ cho cài đè bản ký cùng khoá.
- Lối thoát duy nhất khi mất khoá: sao lưu dữ liệu ra file `.aha` (Cài đặt → Sao lưu và khôi phục → Xuất file sao lưu), gỡ app, cài bản ký khoá mới, khôi phục file `.aha`.
- Vì vậy, cất một bản sao file `.jks` kèm hai mật khẩu ở nơi an toàn ngoài máy dev, ví dụ trình quản lý mật khẩu.
- Không đưa file `.jks` vào repo (`.gitignore` đã chặn `*.jks`), không gửi cho ai.

## 2. Cho Gradle biết khoá ở đâu

Thêm 4 dòng vào `~/.gradle/gradle.properties` (file của máy, không phải file trong repo):

```
aha.release.storeFile=/đường/dẫn/tuyệt/đối/tới/aha-release.jks
aha.release.storePassword=<mật khẩu keystore>
aha.release.keyAlias=aha
aha.release.keyPassword=<mật khẩu khoá>
```

Thiếu một dòng thì `./gradlew assembleRelease` dừng với câu `Release signing is not configured: …`. Build không bao giờ ra APK chưa ký hay ký bằng khoá debug. Bản debug, test, lint và bước R8 của cổng không cần các dòng này.

## 3. Tăng phiên bản

Trong `app/build.gradle.kts`, khối `defaultConfig`:
- `versionCode`: tăng thêm 1 mỗi lần phát hành (1, 2, 3 …). Android từ chối cài bản có `versionCode` thấp hơn bản đang có.
- `versionName`: theo semver — sửa lỗi `1.0.1`, thêm chức năng `1.1.0`.

Test `DashboardFlowTest` đọc `versionName` thật, nên đổi chuỗi trong test theo.

## 4. Build và kiểm APK

```
./gradlew spotlessCheck testDebugUnitTest koverXmlReportDebug koverVerifyDebug lintDebug assembleDebug :app:minifyReleaseWithR8
./gradlew assembleRelease
```

APK ở `app/build/outputs/apk/release/app-release.apk`. Kiểm bằng công cụ trong Android SDK (`$ANDROID_HOME/build-tools/<phiên bản>/`):

```
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
aapt2 dump badging app/build/outputs/apk/release/app-release.apk
aapt2 dump permissions app/build/outputs/apk/release/app-release.apk
```

Phải thấy:
- `apksigner`: chứng chỉ của khoá ở mục 1, không có "Android Debug".
- `badging`:
  - `package: name='com.aha.wealth'` với đúng `versionCode` và `versionName` vừa đặt;
  - `application-label:'Aha'`;
  - không có dòng `application-debuggable`.
- `permissions`: đúng các quyền trong `ManifestPermissionsTest` (`USE_BIOMETRIC`, `USE_FINGERPRINT`, `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `POST_NOTIFICATIONS`), cộng quyền nội bộ `com.aha.wealth.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. **Không có `INTERNET`.**

## 5. Cất APK và mapping

Mỗi bản phát hành, cất **ngoài repo**, trong một thư mục theo phiên bản (ví dụ `~/aha-releases/1.0.0/`):
- `app-release.apk`;
- `app/build/outputs/mapping/release/mapping.txt`: R8 đổi tên class, nên cần file này để đọc lại stack trace khi app lỗi (`retrace mapping.txt stacktrace.txt`, công cụ ở `$ANDROID_HOME/cmdline-tools/latest/bin/`).

## 6. Cài lên điện thoại

**Bản sau, cùng khoá:** cài đè, dữ liệu giữ nguyên.

```
adb install -r app/build/outputs/apk/release/app-release.apk
```

**Lần đầu chuyển sang bản ký khoá riêng** (ví dụ máy đang có bản `com.aha.wealth` ký khoá debug): Android không cho cài đè vì khoá khác, nên phải gỡ, và gỡ thì mất dữ liệu. Làm theo thứ tự:

1. Ở bản đang cài: Cài đặt → Sao lưu và khôi phục → Xuất file sao lưu, đặt mật khẩu, lưu ra ngoài thư mục của app (ví dụ Tải xuống). Ghi lại **tổng tài sản** ở Tổng quan, **số tài sản** ở tab Tài sản, **số giao dịch** ở Lịch sử.
2. Kiểm file `.aha` mở được: Cài đặt → Sao lưu và khôi phục → Khôi phục từ file → chọn file → nhập mật khẩu → tới hộp thoại "Ghi đè toàn bộ dữ liệu?" thì bấm **Huỷ**.
3. Gỡ app.
4. `adb install app/build/outputs/apk/release/app-release.apk`.
5. Mở app, đặt PIN mới.
6. Cài đặt → Sao lưu và khôi phục → Khôi phục từ file → chọn file `.aha` → nhập mật khẩu → xác nhận ghi đè. App khởi động lại.
7. So ba con số ở bước 1.
8. Bật lại những thứ không đi theo file backup: "Mở bằng vân tay" (Cài đặt → Bảo mật) và "Sao lưu tự động" (chọn lại thư mục, đặt lại mật khẩu).

## 7. Gắn tag

Sau khi PR phát hành được merge vào `main` của `nxv109/aha`, gắn tag lên đúng commit merge rồi tạo GitHub Release:

```
git fetch upstream
git tag -a v1.0.0 <commit merge> -m "Aha 1.0.0"
git push upstream v1.0.0
```

Không đính APK vào GitHub Release: app dùng riêng, APK chỉ nằm ở mục 5.
