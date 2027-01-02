# Nghiệm thu thanh toán VietQR

Ngày 02/01/2027, macOS, Java 21, Spring Boot, Maven, SQL Server qua Docker và Chrome. Nhánh feature/bank-qr-payment từ feature/staff-support tại 3af6b51.

| Phép kiểm tra | Kết quả thực tế |
|---|---|
| H2, mvn -Ph2 test | 145 đạt, 0 lỗi, 0 bỏ qua trong profile |
| SQL Server QA, mvn package | 148 đạt, 0 lỗi, 0 bỏ qua |
| Playwright với Chrome | 15/15 đạt sau lần chạy lại trên dữ liệu mới |
| JavaScript | phase6-ui.test.cjs và node --check cho bank.js, pc-builder.js, bank.spec.js đạt |
| SQL nâng cấp | Áp dụng hai lần trên schema trước VietQR. EXCEPT không phát hiện mất hoặc sửa dữ liệu mẫu của đơn theo mã, phương thức, trạng thái, tổng tiền và thời gian thu. So sánh toàn bộ cột cũ của giao dịch, tồn kho và lượt coupon đạt |
| Cài mới | pcgear_db.sql chạy thành công và chấp nhận chạy lại migration riêng |
| Bản xem thử dùng dữ liệu giả | /auth/login và /products trên 127.0.0.1:18190 trả HTTP 200 |

H2 và SQL Server có nhiều bài chung. Không cộng số bài giữa các bộ. SQL thử nghiệm gồm PCGearBankQA27010201 cho nâng cấp và Java, PCGearBankQA27010202 và PCGearBankQA27010203 cho cài mới và Chrome. Không xóa catalog. Chỉ đọc cấu trúc và đếm đơn MoMo PENDING của PCGearDB trước khi thay đổi, kết quả 0 tại thời điểm kiểm tra. Chưa chạy migration trên PCGearDB.

## Phạm vi

- BankPaymentTests giải mã PNG trả từ HTTP bằng ZXing, kiểm tra trường BIN và tài khoản giả, nội dung duy nhất, giá 16.890.000 đồng giảm 500.000 còn 16.390.000 đồng, CRC được tính độc lập. Thử gửi giá và trạng thái giả qua request.
- MockMvc và Spring Security kiểm tra quyền USER, STAFF, ADMIN, chủ đơn khác, CSRF, chặn giao hàng trước khi thanh toán, mã trùng khác đơn, yêu cầu kiểm tra lại, từ chối, xác nhận, hai yêu cầu đồng thời chỉ có một lần thu, hủy lặp, hoàn tồn kho và coupon, hoàn tiền cần xác nhận riêng.
- BankDisabledTests chạy không có cấu hình ngân hàng, kiểm tra từ chối BANK_TRANSFER và MOMO, sau đó dùng cùng giỏ hàng để đặt COD. Các bài callback cũ vẫn kiểm tra MoMo.
- Chrome kiểm tra checkout, tải QR, chặn tải ảnh để kiểm tra hướng dẫn nhập tay, chiều rộng 375 và 1440 px, báo đã chuyển, Admin xác nhận, hủy và ghi nhận hoàn tiền. Hồi quy gồm COD, coupon, PC Builder, đánh giá, sản phẩm, dashboard, tài khoản, chat, nhân viên và thu hồi socket. HTTP 403 khi khách mở dashboard là kết quả dự kiến.
- Đã sửa xung đột import Order trong test, tách persistence context giữa các request giả lập để đọc lại giỏ từ database, gộp tạo đơn QR với xóa giỏ trong một transaction và kiểm tra quyền hủy sau khi khóa đơn. Tìm đơn bằng nội dung PCGEAR kèm ID đã được bổ sung.

## Chạy lại

Dùng catalog thử nghiệm đã seed mới với tên PCGearBankQA kèm chữ số. Nếu tạo từ bản SQL cài mới, thay tên PCGearDB trong bản sao tạm của script, gồm cả CREATE và USE. Kiểm tra tên catalog trước khi chạy. Đặt thông tin SQL phù hợp trong .env cục bộ. Bộ E2E và kiểm thử đồng thời có ghi dữ liệu thử. Không trỏ tới database kinh doanh.

```bash
cd E-CommercePlatform
BANK_CODE='' BANK_ACCOUNT_NUMBER='' BANK_ACCOUNT_NAME='' BANK_NAME='' mvn -Ph2 test
node src/test/js/phase6-ui.test.cjs
export PCGEAR_TEST_CATALOG=PCGearBankQA12345
export DB_URL='jdbc:sqlserver://localhost:1433;databaseName=PCGearBankQA12345;encrypt=true;trustServerCertificate=true;'
export BANK_CODE=999999 BANK_ACCOUNT_NUMBER=0000000000 BANK_ACCOUNT_NAME='QA TEST ONLY' BANK_NAME='BANK QA'
export SERVER_PORT=18189 GEMINI_API_KEY='' MOMO_SECRET_KEY=''
mvn package
cd ../e2e
npm ci --ignore-scripts
PCGEAR_BROWSER=chrome npm test
```

Chạy trong terminal riêng để các biến giả không ghi đè cấu hình lần chạy sau. Nếu không có catalog QA và tài khoản giả tương ứng, Playwright bỏ qua bài đối soát. Thử nghiệm cục bộ này đã dùng cấu hình QA và chạy bài đó.

## Giới hạn

Không chuyển tiền thật, không xác thực chủ tài khoản tại ngân hàng, chưa kiểm tra quét bằng ứng dụng BIDV hoặc ứng dụng ngân hàng khác. Không có API sao kê, tự động hoàn tiền hay thời hạn giữ hàng. Chưa kiểm thử giao dịch MoMo thật, Gemini với khóa thật, Azure SQL Edge riêng, tải lớn hoặc nhiều máy chủ. Gemini không thay đổi, chỉ chạy hồi quy có sẵn. Cần đối chiếu người nhận, số tiền và nội dung trực tiếp trên ứng dụng ngân hàng trước khi triển khai.

## Các file so với 3af6b51

A là thêm mới, M là chỉnh sửa. Không liệt kê file .env cục bộ và sản phẩm build.

```text
M	.env.example
M	E-CommercePlatform/pom.xml
A	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/bank/BankConfig.java
A	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/bank/BankLedger.java
A	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/bank/BankPaymentController.java
A	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/bank/BankPaymentService.java
A	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/bank/VietQr.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/config/SecurityConfig.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/controllers/admin/OrderController.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/controllers/client/ClientCartController.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/controllers/client/ClientOrderController.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/entities/Order.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/entities/TransactionHistory.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/repositories/OrderRepository.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/repositories/TransactionHistoryRepository.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/services/admin/impl/OrderServiceImpl.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/services/client/OrderService.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/services/client/impl/OrderServiceImpl.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/services/payment/impl/MomoPaymentServiceImpl.java
M	E-CommercePlatform/src/main/resources/application.properties
A	E-CommercePlatform/src/main/resources/static/client/bank.css
A	E-CommercePlatform/src/main/resources/static/client/js/bank.js
M	E-CommercePlatform/src/main/resources/templates/admin/pages/order-detail.html
M	E-CommercePlatform/src/main/resources/templates/admin/pages/order-list.html
A	E-CommercePlatform/src/main/resources/templates/client/bank-transfer.html
M	E-CommercePlatform/src/main/resources/templates/client/checkout.html
M	E-CommercePlatform/src/main/resources/templates/client/home.html
M	E-CommercePlatform/src/main/resources/templates/client/order-detail.html
M	E-CommercePlatform/src/main/resources/templates/client/orders.html
M	E-CommercePlatform/src/main/resources/templates/client/policy-shipping.html
A	E-CommercePlatform/src/test/java/com/group4/ecommerceplatform/BankDisabledTests.java
A	E-CommercePlatform/src/test/java/com/group4/ecommerceplatform/BankPaymentTests.java
M	E-CommercePlatform/src/test/java/com/group4/ecommerceplatform/Phase2RegressionTests.java
M	E-CommercePlatform/src/test/java/com/group4/ecommerceplatform/Phase6FeatureTests.java
M	E-CommercePlatform/src/test/java/com/group4/ecommerceplatform/Phase6RegressionTests.java
M	E-CommercePlatform/src/test/java/com/group4/ecommerceplatform/Phase7EndToEndSmokeTests.java
M	E-CommercePlatform/src/test/java/com/group4/ecommerceplatform/SupportTests.java
M	E-CommercePlatform/src/test/resources/h2/data.sql
M	E-CommercePlatform/src/test/resources/h2/schema.sql
M	README.md
A	database/bank_transfer.sql
M	database/pcgear_db.sql
A	docs/BANK_QR_PAYMENT.md
A	docs/PAYMENT_TEST_REPORT.md
A	docs/PAYMENT_WORKFLOW.md
A	e2e/bank.spec.js
```
