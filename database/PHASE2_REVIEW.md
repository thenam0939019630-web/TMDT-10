# Báo cáo review và kiểm thử Giai đoạn 2 — PCGear Store

**Kết luận: PASS trong phạm vi Giai đoạn 2, đủ điều kiện chuyển sang Giai đoạn 3.**

Đã sửa trực tiếp mã nguồn; không triển khai Spring Security filter chain, redesign UI hoặc PC Builder. Không chạy git commit/push; workspace hiện tại không có Git metadata. Không DROP/reset database hoặc cập nhật dữ liệu database đang có; các truy vấn và integration test trên SQL Server đều chỉ đọc.

## Các lỗi đã phát hiện và sửa

Đường dẫn Java dưới đây có tiền tố E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/; template có tiền tố E-CommercePlatform/src/main/resources/templates/.

1. **MoMo có thể xác nhận thanh toán bằng URL trả về chưa xác thực.**
   - controllers/client/ClientCartController.java: tạo đơn MOMO ở trạng thái PENDING trước khi gọi gateway; hủy và hoàn tồn kho nếu không tạo được URL; mã đơn dùng UUID để tránh trùng giữa nhiều checkout cùng mili giây; endpoint checkout cũ đưa về bước nhập địa chỉ.
   - controllers/client/MomoPaymentController.java: URL return chỉ đọc trạng thái DB và kiểm tra chủ đơn; không tạo đơn, không ghi PAID; trang success chỉ hiển thị đơn MOMO đã PAID.
   - services/payment/impl/MomoPaymentServiceImpl.java: kiểm tra cấu hình và dữ liệu đầu vào; xác thực chữ ký HMAC bằng thư viện chuẩn, so sánh constant-time; đối chiếu partner, số tiền và phương thức; cập nhật trạng thái trong transaction có khóa đơn; ghi TransactionHistory; callback lặp không cập nhật lại; callback thất bại hoàn tồn kho; lỗi DB rollback toàn bộ; số tiền gửi gateway phải là số nguyên VND chính xác.
   - repositories/OrderRepository.java: thêm truy vấn khóa đơn theo code/id.
   - repositories/TransactionHistoryRepository.java: thêm tra cứu giao dịch theo order_id và transaction_code để các callback thất bại có transId giống nhau giữa nhiều đơn không xung đột.
   - controllers/client/ClientOrderController.java và templates client/orders.html: không cho khách hủy MOMO đang xử lý để tránh hoàn tồn kho khi gateway vẫn có thể thu tiền.

2. **Tổng giỏ hàng dùng Long và longValue làm mất phần thập phân của DECIMAL(18,2).**
   - services/client/CartService.java; services/client/impl/CartServiceImpl.java; services/client/OrderService.java; services/client/impl/OrderServiceImpl.java; controllers/client/ClientCartController.java: dùng BigDecimal xuyên suốt, tính tổng từ giá DB, kiểm tra giá giỏ hàng đã thay đổi.
   - admin/pages/product-create.html; admin/pages/product-detail.html: input giá chấp nhận step=0.01.

3. **Tạo/hủy đơn có thể làm sai tồn kho và thông tin nhận hàng.**
   - services/client/impl/OrderServiceImpl.java: kiểm tra phương thức COD/MOMO, giỏ rỗng, số lượng dương, sản phẩm trùng/ngừng bán; khóa sản phẩm khi trừ kho; lưu receiver_phone và note đúng cột; lưu tên sản phẩm snapshot; trả về danh sách chi tiết vừa tạo; khi hủy hợp lệ hoàn tồn kho đúng một lần và hủy trạng thái vận chuyển.
   - repositories/ProductRepository.java: thêm truy vấn khóa sản phẩm.
   - controllers/client/ClientCartController.java: không nối phone/note vào shipping_address; bỏ log địa chỉ/số điện thoại trực tiếp.
   - services/admin/impl/OrderServiceImpl.java: kiểm tra trạng thái COD hợp lệ và xóa paid_at khi chuyển khỏi PAID.
   - client/orders.html; client/order-detail.html: hiển thị productNameSnapshot thay vì tên sản phẩm hiện tại.

4. **Đăng nhập vẫn chấp nhận plaintext; BCrypt có giới hạn 72 byte; đăng ký dịch vụ có thể giữ role tùy ý.**
   - services/auth/impl/AuthServiceImpl.java: chỉ chấp nhận BCrypt; chuẩn hóa email bằng Locale.ROOT; giới hạn mật khẩu theo byte UTF-8; đăng ký luôn role USER.
   - entities/User.java: không serialize password/hash ra JSON.
   - config/MomoConfig.java: loại accessKey và secretKey khỏi Lombok toString.

5. **Form cũ làm mất các trường mới hoặc tự gán sai dữ liệu.**
   - services/admin/impl/ProductServiceImpl.java: bắt buộc chọn thương hiệu, không âm thầm lấy thương hiệu đầu tiên.
   - admin/pages/product-detail.html: giữ isFeatured khi sửa sản phẩm.
   - admin/pages/category-detail.html: giữ displayOrder/isActive khi sửa tên danh mục.
   - services/admin/impl/CategoryServiceImpl.java: mã và slug tự sinh không vượt chiều dài cột SQL.

6. **Tổng cấu hình PC mẫu sai.**
   - database/pcgear_db.sql: tổng 40.230.000 lệch so với tổng linh kiện 38.480.000; bản ghi mẫu mới được tính tổng từ sản phẩm và số lượng ngay trong nhánh tạo mới.
   - Không UPDATE bản ghi đã tồn tại khi chạy lại script.
   - **Lưu ý dữ liệu đang có:** PCGearDB.pc_builds.id=1 vẫn có total_price=40.230.000, trong khi tổng linh kiện hiện tại là 38.480.000; cố ý không cập nhật DB hiện hữu trong lượt kiểm thử này.

7. **Thiếu loại trừ output build.**
   - .gitignore: thêm **/target/.

## Các mục đã review và không cần sửa thêm

- .env.example, .gitignore, application.properties, AIConfig.java, admin/layouts/default.html và toàn bộ src đã được quét/rà soát.
- Không thấy DB password, Gemini API key, MoMo key hay TinyMCE key thật còn cứng trong source/config; các literal test là giá trị giả dùng cho unit test.
- application.properties giữ ddl-auto=none và PhysicalNamingStrategyStandardImpl; secrets dùng placeholder môi trường có mặc định rỗng.
- TinyMCE cloud key đã được bỏ; không khôi phục script có key.
- Script có 16 bảng, đủ PK/FK/UNIQUE/CHECK, tiền DECIMAL(18,2), trường tiếng Việt NVARCHAR/NVARCHAR(MAX).
- Có 10 danh mục, 30 sản phẩm, 124 thông số; spec_key, spec_unit và UNIQUE(product_id, spec_key) khớp Entity.
- Mỗi CREATE TABLE/INDEX có điều kiện tồn tại; CREATE DATABASE chỉ trong IF DB_ID IS NULL; seed dùng INSERT IF NOT EXISTS/MERGE chỉ WHEN NOT MATCHED; không DROP database, không UPDATE dữ liệu đã có.
- Đối chiếu tĩnh: toàn bộ cột của 16 Entity khớp SQL, không có cột dư/thiếu; integration test đối chiếu lại với schema SQL Server thật.
- StatsRepository dùng CONVERT(VARCHAR(5), created_at, 105), không gọi FORMAT trong query thực thi.
- ProductRepository, ChatMessageRepository, TransactionHistoryRepository và các repo nền tảng mới khởi tạo bình thường; derived query/JPQL được Spring kiểm tra khi context khởi động.
- ChatService đọc lazy relations trong transaction; các template được render thực tế không phát sinh SpEL/NPE/LazyInitializationException trong các trường hợp đã kiểm tra.
- Không còn truy cập các thuộc tính laptop cũ trong template/service đang dùng; một số icon/text demo laptop vẫn là nội dung trình bày, không phải property binding.

## Kiểm thử thực tế

1. mvn -o compile test-compile: BUILD SUCCESS.
2. mvn -o test ban đầu: không chạy được vì thiếu org.junit.platform:junit-platform-launcher:6.0.1 trong cache offline.
3. mvn test online: tải được dependency còn thiếu; lượt không cấp DB_PASSWORD bị lỗi đăng nhập sa và target cũ báo NoClassDefFoundError: Cart.
4. mvn -o clean compile test-compile: BUILD SUCCESS, javac biên dịch lại 84 file; loại bỏ class target cũ.
5. mvn -o compile test-compile test -Dtest=Phase2RegressionTests: BUILD SUCCESS; lượt regression đầu 11 test.
6. mvn -o test cuối cùng, với DB_URL/DB_USERNAME/DB_PASSWORD qua môi trường, GEMINI_API_KEY và MOMO_PARTNER_CODE/ACCESS_KEY/SECRET_KEY rỗng: **18 test, 0 failure, 0 error, 0 skipped; BUILD SUCCESS**.
   - Phase2RegressionTests.java: 13 test BCrypt, tiền lẻ, phương thức thanh toán, tạo/hủy đơn, snapshot, brand bắt buộc, callback chữ ký/số tiền/partner/replay/thất bại và URL return không được tạo/xác nhận đơn.
   - ApplicationTests.java: 5 test context, fallback AI, schema 16 Entity và DECIMAL(18,2), đọc query Dashboard/messages/BCrypt seed, render cart/orders/order-detail bằng session khách mẫu.
   - Unit test nghiệp vụ dùng mock; integration test và MockMvc dùng DB thật nhưng không ghi dữ liệu.
7. grep quét toàn bộ src và .env.example cho mẫu Gemini/OpenAI/TinyMCE key: không có kết quả; grep các thuộc tính secrets trong application.properties xác nhận đều dùng placeholder môi trường.
   - Regex rộng có false positive ở JS thư viện và chuỗi định dạng chữ ký MoMo, không phải credentials cứng.
8. JDBC chỉ đọc trên SQL Server thật:
   - Assignment_1 và PCGearDB vẫn tồn tại.
   - PCGearDB: 16 bảng; users=4, categories=10, brands=18, products=30, product_images=30, specifications=124, carts=0, cart_products=0, pc_builds=1, pc_build_items=8, coupons=3, orders=5, order_details=13, transaction_histories=4, reviews=3, messages=2.
   - non_bcrypt_users=0; inconsistent_orders=0.
   - Có chênh lệch cấu hình PC mẫu cũ như nêu trên.
9. Chạy mvn -o spring-boot:run với port=8082, DB env và Gemini/MoMo rỗng: khởi động thành công.
   - HTTP 200: /products, /products/1, lọc category/search, /auth/login, /auth/register, /admin/dashboard, dashboard/export Excel, admin products/list/create/detail, admin categories/list/detail, admin orders, admin messages/customers/history, /api/chat/history/2.
   - /cart và /orders chưa đăng nhập: HTTP 302 về login.
   - POST /chat: HTTP 200 và đúng thông báo fallback AI.
   - POST /payment/momo/notify với JSON rỗng: HTTP 400.
   - GET return MoMo giả khi chưa đăng nhập: HTTP 302 về login; unit test riêng xác nhận return của khách đăng nhập không tạo đơn hoặc ghi PAID.
   - Tổng 23 request đạt status mong đợi; log server không có ERROR/Exception.
   - Đã SIGTERM process group server thử; exit=143 do dừng chủ động; socket 8082 đóng, lsof xác nhận không còn listener.
10. Không chạy lại script seed trên database hiện hữu để tránh ghi thêm dữ liệu; tính idempotent được review tĩnh và schema/data hiện có được kiểm tra chỉ đọc.
11. Chưa gọi gateway MoMo thật hoặc Gemini thật do không có key; callback MoMo được kiểm chứng bằng unit test ký HMAC với secret giả, không phải thanh toán tiền thật.

Log tại E-CommercePlatform/target/phase2-review/: maven-test.log, server.log, http-smoke.log, database-snapshot.log; test reports ở target/surefire-reports. target là output có thể bị xóa khi clean, báo cáo này giữ kết quả chính.

## Bàn giao Giai đoạn 3

- Bật Spring Security, phân quyền admin/client, CSRF và bảo vệ session/IDOR; các admin/chat endpoint hiện vẫn có thể truy cập khi chưa xác thực theo thiết kế chuyển tiếp, không coi là production-ready.
- Suy ra sender/customer/user từ principal thay vì tin ID client; không bật full filter chain trong lượt này.
- Dữ liệu plaintext legacy sẽ bị từ chối đăng nhập; nếu cần migration phải làm có chủ đích trên đúng DB, không đụng Assignment_1.
- Cấu hình MoMo thật phải có return/IPN URL truy cập được; cần kiểm thử end-to-end gateway và chính sách đối soát/timeout/refund cho đơn PENDING không nhận IPN; hiện không tự hủy MOMO đang có giao dịch.
- Gemini có key thật chưa được kiểm thử; thiếu key đã được chứng minh không cản khởi động.
- Quyết định xử lý riêng bản ghi PC build mẫu cũ lệch tổng; script đã đúng cho bản ghi mới, không tự sửa lịch sử.
- Template vẫn dựa vào Open EntityManager in View mặc định cho một số quan hệ; nếu tắt OSIV về sau cần DTO/fetch plan hoặc transaction phù hợp.
