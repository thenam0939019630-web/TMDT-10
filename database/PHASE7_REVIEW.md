# Nghiệm thu Giai đoạn 7 — PCGear Store

Ngày thực hiện: **28/12/2026**, máy local, múi giờ Asia/Ho_Chi_Minh. Reviewer/tester/bug-fixer: Codex, task `task_58890beb2565`, dispatch `ctx_153580724769`, run `run_d64ca89e2fb7`.

## Kết luận toàn dự án: PASS sau khi sửa

PCGear Store sẵn sàng bàn giao mã nguồn và chạy demo/phát triển local trong phạm vi Giai đoạn 2–7. Lượt kiểm thử cuối thực tế đạt **110 tests, 0 failures, 0 errors, 0 skipped — BUILD SUCCESS**, kết thúc lúc **13:28:23 +07:00**. Hai kiểm tra Node đều exit code 0. Không còn lỗi chặn bàn giao được phát hiện trong phạm vi review này; kết luận không thay thế nghiệm thu production với hạ tầng và khóa dịch vụ thật.

## Lỗi tìm thấy và đã sửa trực tiếp

1. **Link CSS Admin bị vỡ:** `templates/admin/layouts/default.html` tham chiếu `/admin/assets/css/main.css` không tồn tại. Đã bỏ link thừa; giữ các stylesheet thực có. Bổ sung regression test kiểm tra đường dẫn stylesheet/script/ảnh cục bộ viết trực tiếp trong template.
2. **README ghi sai nền tảng test và thiếu điều kiện chạy:** JUnit 5 được ghi trong tài liệu trong khi dependency Spring Boot 4.0.1 quản lý JUnit Jupiter **6.0.1**. Đã sửa phiên bản, giải thích `mvn -o test` vẫn cần SQL Server và dependency/plugin có sẵn trong cache; lần cài đầu cần tải dependency. Gộp lệnh Maven/Node để tránh `cd E-CommercePlatform` hai lần, bổ sung Node.js vào yêu cầu.
3. **Tài liệu bàn giao thiếu giới hạn vận hành:** đã bổ sung tên các biến tùy chọn MoMo/Gemini/JPA, yêu cầu đổi callback khi đổi cổng, ý nghĩa API POST `/chat` và endpoint SockJS `/ws-chat`, xử lý tài khoản dev công khai, HTTPS/cookie secure/quyền SQL và giới hạn kiểm thử/engine tương thích.
4. **Trang thanh toán thành công hứa gửi email nhưng dự án không có mail sender:** thay lời khẳng định đã gửi email bằng hướng dẫn theo dõi đơn hàng. Test render trang thanh toán kiểm tra nội dung này.
5. **Trang thanh toán thất bại bỏ qua lỗi do controller cung cấp:** controller đặt thuộc tính `error` cho đơn không tồn tại, template chỉ đọc `message`. Đã ưu tiên hiển thị `error`, sau đó `message`, rồi thông báo mặc định; vẫn dùng `th:text` để escape nội dung. Test gọi route thật xác nhận thông báo đúng.

Không thay đổi schema, seed hay service ghi dữ liệu nghiệp vụ. Không chạy commit/push. Thư mục được cung cấp không có metadata Git nên không thể xác minh bằng `git diff`; danh sách thay đổi trong lượt này được ghi rõ dưới đây.

## Dọn tài nguyên, branding và bí mật

- Xác nhận 5 file đã xóa không tồn tại trong source và classpath: `templates/auth/example.html`, `templates/client/chart.html`, `templates/client/payment-result.html`, `static/client/payment-result.css`, `templates/index.html`.
- Không có controller/template/link đang hoạt động trỏ tới các file đó. Các chuỗi tên file còn trong smoke test là assertion kiểm tra **không tồn tại**, không phải tham chiếu runtime; các báo cáo giai đoạn trước giữ nguyên nội dung lịch sử.
- Không tìm thấy `TechStore`, `laptop_mac`, `VNPAY` trong `src/main`, README và `.env.example`. Các tên branding cũ còn trong test là assertion chống tái xuất hiện.
- Kiểm tra tĩnh **106 tham chiếu literal** view trả về từ controller, Thymeleaf fragment và đường dẫn tài nguyên cục bộ trong template: **0 thiếu** sau sửa. Phép quét này không chứng minh mọi URL động hoặc CDN bên ngoài đều khả dụng.
- Quét 382 file thuộc `src`, README, `.env.example`, `database/pcgear_db.sql` mà không đọc `.env`: không phát hiện API key thật/private key hoặc mật khẩu SQL thật hardcode. Các kết quả khớp mẫu còn lại là placeholder `YOUR_LOCAL_SQL_PASSWORD`, `CHANGE_ME_STRONG_DB_PASSWORD` và ký hiệu hàm `Password:function` trong thư viện Uppy; không phải bí mật.
- `application.properties` dùng `${DB_PASSWORD:}`, `${GEMINI_API_KEY:}`, `${MOMO_SECRET_KEY:}`; cấu hình `ddl-auto=none`. `.gitignore` loại `.env`, biến thể `.env.*` ngoài `.env.example`, cấu hình local/secret và `target/`.
- Không mở/in `.env` bằng công cụ review. Spring Boot tự nạp cấu hình local khi chạy integration test như thiết kế; các biến API đã được override bằng chuỗi rỗng trong lệnh chạy. Tài khoản mẫu README là dữ liệu dev công khai; test BCrypt xác nhận đúng cả admin và ba khách hàng.

## Đối chiếu README với triển khai

- `pom.xml`: Java 21, parent Spring Boot 4.0.1, Spring Security 7, Hibernate 7, JUnit Jupiter 6.0.1; H2 chỉ ở scope test. Môi trường chạy thực tế: OpenJDK **21.0.12.1**, Maven **3.9.16**, Node **v25.8.0**, macOS aarch64.
- Các route `/`, `/products`, `/products/{id}`, `/pc-builder`, `/pc-builder/my-builds`, `/cart/checkout`, `/admin/**` khớp controller/security. `/chat` là POST JSON có CSRF; `/ws-chat` là SockJS/STOMP yêu cầu đăng nhập, không phải trang HTML thông thường.
- Các biến README/`.env.example` khớp placeholder cấu hình: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `SERVER_PORT`, `MOMO_PARTNER_CODE`, `MOMO_ACCESS_KEY`, `MOMO_SECRET_KEY`, `MOMO_ENDPOINT`, `MOMO_RETURN_URL`, `MOMO_NOTIFY_URL`, `MOMO_REQUEST_TYPE`, `GEMINI_API_KEY`, `GEMINI_MODEL`; `JPA_SHOW_SQL` là tùy chọn bổ sung trong properties.
- Schema seed có đúng 16 bảng được mô tả, 10 danh mục, 18 thương hiệu, 30 sản phẩm, 124 thông số, 3 coupon. Script dùng `IF NOT EXISTS`/`MERGE ... WHEN NOT MATCHED` để thêm dữ liệu thiếu; UPDATE tổng cấu hình chỉ nằm trong nhánh tạo cấu hình mẫu mới. **Không chạy lại script SQL trong lượt review này.**
- Lệnh chạy ứng dụng/test khớp cấu trúc Maven một module; test phụ thuộc dữ liệu mẫu `PCGearDB`, không phải bộ test hoàn toàn độc lập với SQL Server.

## Kết quả kiểm thử thực tế

Lệnh chạy từ `E-CommercePlatform`:

```bash
GEMINI_API_KEY='' MOMO_PARTNER_CODE='' MOMO_ACCESS_KEY='' MOMO_SECRET_KEY='' mvn -o test
node src/test/js/phase6-ui.test.cjs
node --check src/main/resources/static/client/js/pc-builder.js
```

| Bộ test | Tests | Failures / Errors / Skipped |
| --- | ---: | --- |
| Phase2RegressionTests | 13 | 0 / 0 / 0 |
| Phase3SecurityTests | 13 | 0 / 0 / 0 |
| Phase3RegressionTests | 11 | 0 / 0 / 0 |
| Phase4StorefrontTests | 13 | 0 / 0 / 0 |
| Phase5AdminTests | 14 | 0 / 0 / 0 |
| Phase5AdminRegressionTests | 12 | 0 / 0 / 0 |
| Phase6FeatureTests | 10 | 0 / 0 / 0 |
| Phase6RegressionTests | 8 | 0 / 0 / 0 |
| Phase7EndToEndSmokeTests | 11 | 0 / 0 / 0 |
| ApplicationTests | 5 | 0 / 0 / 0 |
| **Tổng** | **110** | **0 / 0 / 0** |

Node UI: `PASS: checkout coupon input, submit, CSRF, remove, and stale response checks`. Kiểm tra cú pháp `pc-builder.js` thành công, không có output lỗi.

Bổ sung 6 test Giai đoạn 7 so với 5 test ban đầu: xác minh BCrypt bốn tài khoản mẫu; guest checkout + chatbot fallback + SockJS; trang kết quả thanh toán từ trạng thái đã lưu; render checkout có COD/MoMo/coupon/CSRF và redirect khi giỏ rỗng; tài nguyên tĩnh template; trạng thái/schema/count DB chỉ đọc. Checkout dùng mock cart service và product/coupon đọc thật, transaction chỉ đọc để render quan hệ lazy; không tạo giỏ hàng trong PCGearDB. Luồng ghi COD/MoMo/coupon/PC Builder tiếp tục được kiểm tra bằng mock; rollback PC Builder dùng H2 trong bộ nhớ.

Chứng cứ được lưu tại [`phase7-review/mvn-test.log`](phase7-review/mvn-test.log), [`phase7-review/test-summary.json`](phase7-review/test-summary.json), [`phase7-review/node-test.log`](phase7-review/node-test.log). Summary chỉ trích thuộc tính kết quả suite, không sao chép cấu hình nhạy cảm từ XML.

Minh bạch các lượt chưa đạt: lượt đầu trong sandbox thất bại **104 tests, 6 failures, 90 errors**, do TCP SQL Server localhost và Mockito attach bị chặn (`/tmp/phase7-mvn-initial.log`). Sau khi cấp quyền cần thiết, lượt mở rộng đầu có 2 failure do test giả định giỏ seed có dữ liệu; lượt sau có 1 error do fixture detached Brand lazy. Đã sửa fixture bằng mock cart và transaction chỉ đọc, không thêm dữ liệu nghiệp vụ. Lượt sau đạt 109/109; sau bổ sung smoke và sửa nội dung payment, lượt cuối đạt **110/110** như bảng trên. Không lấy kết quả giai đoạn trước thay cho lần chạy này.

## Database — chỉ đọc

Truy vấn trạng thái từ `sys.databases` xác nhận **Assignment_1=ONLINE**, **PCGearDB=ONLINE**. Metadata xác nhận PCGearDB có 16 bảng `dbo`, mapping 16 entity khớp cột và DECIMAL(18,2), tài khoản dùng BCrypt; truy vấn dashboard đọc được.

| Bảng PCGearDB | Số dòng quan sát |
| --- | ---: |
| users | 4 |
| categories | 10 |
| brands | 18 |
| products | 30 |
| product_images | 30 |
| product_specifications | 124 |
| carts | 0 |
| cart_products | 0 |
| coupons | 3 |
| orders | 5 |
| order_details | 13 |
| transaction_histories | 4 |
| reviews | 3 |
| messages | 2 |
| pc_builds | 1 |
| pc_build_items | 8 |

Các snapshot số dòng/trạng thái ở lượt mở rộng đầu và lượt cuối giống nhau. Đây là quan sát count/trạng thái, không phải checksum chứng minh mọi giá trị trong DB không đổi. Bảo đảm không ghi dựa trên việc review nhánh thực thi test, chỉ dùng SELECT/metadata trên SQL Server, không thực thi migration/DDL/DML và dùng mock/H2 cho nhánh ghi; `Connection.setReadOnly(true)` chỉ là khai báo JDBC, không được coi là cơ chế phân quyền SQL tuyệt đối. Không mở nội dung bảng Assignment_1, không chạy DROP/reset/delete/insert/update trên hai database nghiệp vụ.

## Danh sách file chỉnh sửa và phạm vi bàn giao

- `README.md`
- `E-CommercePlatform/src/test/java/com/group4/ecommerceplatform/Phase7EndToEndSmokeTests.java`
- `E-CommercePlatform/src/main/resources/templates/admin/layouts/default.html`
- `E-CommercePlatform/src/main/resources/templates/client/payment-success.html`
- `E-CommercePlatform/src/main/resources/templates/client/payment-failed.html`
- `database/PHASE7_REVIEW.md` và chứng cứ mới trong `database/phase7-review/`.

Giới hạn bàn giao: chưa click E2E trình duyệt, chưa kiểm tra CDN bên ngoài/mọi layout trực quan, không gọi MoMo/Gemini thật, không tạo đơn/CRUD trực tiếp trên DB nghiệp vụ, chưa stress-test cạnh tranh khóa trên SQL Server. MockMvc dùng security và Thymeleaf thật cho các trang đã nêu; Node dùng DOM tối thiểu. Production cần khóa dịch vụ và callback thật, TLS/cookie secure, quyền SQL tối thiểu và thay/vô hiệu hóa tài khoản dev; tài liệu đã ghi rõ. Không có migration hoặc thao tác dữ liệu nào cần chạy để áp dụng các sửa lỗi trong báo cáo này.
