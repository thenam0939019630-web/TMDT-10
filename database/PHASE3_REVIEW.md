# PCGear Store — Review Giai đoạn 3

Ngày kiểm thử: 28/12/2026 (Asia/Ho_Chi_Minh). Reviewer/tester/bug-fixer: Codex; Run `run_d64ca89e2fb7`, Task `task_43cef5634121`.

## Kết luận: PASS sau khi sửa

Đã review các endpoint và thành phần bảo mật Giai đoạn 3, sửa các lỗi bên dưới, chạy Maven offline thực tế và kiểm tra HTTP/STOMP sống trên cổng 8082. Không thực hiện Giai đoạn 4–7, không commit/push, không DROP/reset database và không ghi dữ liệu nghiệp vụ trong kiểm thử.

## Lỗi tìm thấy và đã sửa

Các đường dẫn Java/resources/test dưới đây tính từ `E-CommercePlatform/src/`.

1. **STOMP wildcard subscription vượt kiểm tra prefix, và client có thể publish thẳng vào broker.**
   - File: `main/java/com/group4/ecommerceplatform/config/WebSocketConfig.java`.
   - Trước sửa: chặn `/topic/admin...` nhưng cho phép wildcard như `/topic/**`; SEND chỉ kiểm tra đúng tên `/app/chat.sendToUser`, còn destination broker có thể bỏ qua `ChatController`.
   - Sau sửa: allowlist destination chính xác cho cả ADMIN và USER; SUBSCRIBE chỉ `/user/topic/messages` hoặc ADMIN `/topic/admin/messages`; SEND chỉ `/app/chat.sendToAdmin` hoặc ADMIN `/app/chat.sendToUser`. Các destination khác, wildcard, queue nội bộ và frame thiếu Authentication bị chặn.
   - `ChatController` hiện lấy sender từ Principal, ghi đè senderId/senderName/receiverId của khách và định tuyến trả lời theo email Principal; kiểm thử mock xác nhận payload giả mạo không được lưu thành sender giả.

2. **SockJS fallback POST bị HTTP CSRF chặn; cấu hình origin cho phép mọi cổng localhost.**
   - File: `main/java/com/group4/ecommerceplatform/config/SecurityConfig.java`, `config/WebSocketConfig.java`.
   - Bỏ qua HTTP CSRF riêng namespace `/ws-chat/**` để SockJS xhr/xhr_send hoạt động; vẫn bắt buộc đăng nhập và kiểm tra Authentication trên STOMP.
   - Bỏ wildcard localhost origin, dùng cơ chế same-origin mặc định của Spring WebSocket/SockJS. Cross-origin từ một cổng localhost khác trả 403; cùng origin kết nối được. Đây là ràng buộc origin bảo vệ transport được miễn HTTP CSRF, cần giữ nguyên khi bàn giao.
   - `/payment/momo/notify` tiếp tục được miễn CSRF theo thiết kế webhook; các endpoint ghi khác vẫn yêu cầu CSRF.

3. **Đăng ký bind trực tiếp User cho phép nhận ID/quan hệ entity ngoài ý muốn.**
   - File: `main/java/com/group4/ecommerceplatform/controllers/auth/AuthController.java`, `services/auth/impl/AuthServiceImpl.java`.
   - Thêm allowlist bind `fullName,email,password,phone,address`, chặn id/role/isActive/cart và các quan hệ nested do client gửi; controller vẫn ép USER/active.
   - Service từ chối đối tượng đăng ký có ID trước mọi truy cập repository để tránh merge vào tài khoản hiện hữu.
   - Regression dùng mock repository; không tạo hay sửa tài khoản thật.

4. **Stored XSS trong trang chat Admin qua tên khách hàng.**
   - File: `main/resources/templates/admin/pages/messages.html`.
   - Tên khách từng được nội suy vào innerHTML của sidebar và tiêu đề cuộc trò chuyện. Chuyển sang textContent cho tên/avatar/tiêu đề; HTML khung được giữ tĩnh.
   - Nội dung tin nhắn client/admin dùng textContent; chat AI escape HTML trước khi tạo link `/products/<id>`; review UI escape tên/nội dung khi render.

5. **GlobalExceptionHandler biến lỗi đầu vào/route/method MVC thành 500 và có thể nuốt AuthenticationException.**
   - File: `main/java/com/group4/ecommerceplatform/exceptions/GlobalExceptionHandler.java`.
   - Kế thừa ResponseEntityExceptionHandler để các exception chuẩn MVC giữ 400/404/405; AuthenticationException được ném lại cho security xử lý.
   - JSON lỗi 400/404 dùng thông báo chung thay vì thông tin exception nội bộ; IllegalArgumentException không message không còn làm Map.of ném NPE.
   - Nhận diện thêm API cart count/save-address. Lỗi không dự kiến trả thông báo chung 500, không có stack trace trong response.
   - `ClientReviewController` không còn trả raw message exception hệ thống; lỗi quyền sở hữu đi qua handler 403, dữ liệu sai kiểu trả 400 chung, exception không dự kiến đi vào handler 500.

6. **Thu hẹp Long userId thành Integer khi kiểm tra quyền xem chat history.**
   - File: `main/java/com/group4/ecommerceplatform/controllers/client/ChatHistoryController.java`.
   - So sánh Long đầy đủ với ID hiện tại, không dùng intValue trước kiểm tra quyền; ví dụ 4294967297 không còn khớp user 1 do tràn số.

7. **Fallback tin userId trong legacy session và request cache còn sót.**
   - File: `main/java/com/group4/ecommerceplatform/controllers/client/ClientCartController.java`, `ClientOrderController.java`, `ClientReviewController.java`, `MomoPaymentController.java`, `security/CustomAuthenticationSuccessHandler.java`.
   - Controller luôn lấy ID qua CurrentUserHelper; bỏ fallback tin session userId khi helper vắng mặt và bắt buộc inject helper MoMo.
   - Xóa saved request cả khi login về `/products`, tránh lưu request không được phép sử dụng lại.
   - Open redirect: các helper lấy URI raw path/query và trả đường dẫn nội bộ; URL ngoài host chỉ trở thành path nội bộ, URL malformed/scheme-only/double-slash bị bỏ qua. Regression xác nhận cả cart và login.

## Phạm vi xác nhận nghiệp vụ và bảo mật

- `/admin/**`: khách chưa login bị chuyển login/401 API; USER 403; ADMIN truy cập được. Static `/admin/assets/**` được công khai theo thiết kế.
- `/cart/**`, `/orders/**`, `/api/chat/**`, `/ws-chat/**`, `/reviews/status/**`, `/reviews/submit`, MoMo return/success: yêu cầu Authentication; giả session user/userId/userRole không cấp quyền.
- Login BCrypt hoạt động theo role, mật khẩu sai bị từ chối; account disabled bị DaoAuthenticationProvider từ chối bằng AccountStatusException trong test mock, không cần thay đổi tài khoản DB.
- Session ID đổi sau login. GET logout không đăng xuất; POST thiếu CSRF bị chặn; POST hợp lệ invalidate session, bỏ SecurityContext và expire JSESSIONID.
- Form Thymeleaf POST dùng th:action được Spring thêm hidden CSRF; xác nhận token HTML login thật và token metadata catalog dùng được qua AJAX header.
- `chat-ai.js` và AJAX submit review trong `order-detail.html` đã gửi CSRF header; checkout đang dùng form POST, không có fetch POST save-address trong UI hiện tại.
- `/api/chat/history/{userId}`: owner/ADMIN đọc được, khách khác 403; sender spoofing không được tin.
- Order detail/cancel/delete và confirm-received kiểm tra owner trước khi đọc/ghi; test foreign owner dùng mock, verify không gọi cancel/delete/save. Review status/submit kiểm tra đúng đơn, owner, trạng thái DELIVERED và sản phẩm thuộc đơn.
- MoMo return/success không dùng resultCode của browser để tạo đơn hay đánh dấu PAID; yêu cầu getOrderDetail với ID từ Authentication và kiểm tra trạng thái/phương thức trước hiển thị success. Regression Giai đoạn 2 cho webhook hợp lệ/không hợp lệ và tính idempotent vẫn PASS.
- Global error responses không trả stack trace; application.properties giữ include-stacktrace=never, cookie HttpOnly và SameSite=Lax. HTTP sống xác nhận cookie flags.

## Kiểm thử thực tế

1. Lượt chạy trong sandbox ban đầu không gắn được Mockito/ByteBuddy agent, dẫn đến lỗi khởi tạo mock. Chạy lại ngoài sandbox theo cơ chế escalation cho phép: unit tests PASS; đây là lỗi môi trường kiểm thử, không sửa giả kết quả.
2. Worker ban đầu không có DB env; automatic approval review từ chối đọc credential từ cấu hình container. Điều phối viên cấp `.env` cục bộ đã gitignore, chmod 600; ứng dụng nạp qua spring.config.import. Không in credential vào log/báo cáo.
3. Lệnh cuối: `GEMINI_API_KEY='' MOMO_PARTNER_CODE='' MOMO_ACCESS_KEY='' MOMO_SECRET_KEY='' mvn -o test`, chạy tại `E-CommercePlatform`, DB connection trỏ PCGearDB từ `.env` được cấp.
4. **Kết quả cuối: BUILD SUCCESS — 42 tests, 0 failures, 0 errors, 0 skipped.**

   | Test class | Số test | Kết quả |
   | --- | ---: | --- |
   | Phase3SecurityTests | 13 | PASS |
   | Phase3RegressionTests (mới) | 11 | PASS |
   | Phase2RegressionTests | 13 | PASS |
   | ApplicationTests | 5 | PASS |

5. Dependency classpath thực tế: Boot parent 4.0.1; starter-security/boot-security 4.0.3; security config/web/core/crypto 7.0.3; security-test 7.1.1. Giữ các version theo yêu cầu cache offline; Maven có warning POM boot-security 4.0.1 transitive chưa có nhưng vẫn resolve dependency trực tiếp 4.0.3 và BUILD SUCCESS.
6. HTTP sống: `SERVER_PORT=8082 ... mvn -o spring-boot:run`; anonymous admin 302, chat history 401, USER admin 403, public catalog/cart/orders tương ứng 200, missing CSRF 403, rendered AJAX CSRF 200, invalid webhook 400, invalid path 400, missing route 404, logout 302 và sau logout mất quyền.
7. STOMP sống qua SockJS xhr/xhr_send: CONNECT với Principal hợp lệ; USER subscribe `/user/topic/messages` thành công; ADMIN subscribe `/topic/admin/messages` thành công; `/topic/**`, direct broker SEND `/topic/admin/messages`, USER SEND `/app/chat.sendToUser` bị từ chối. Không gửi tin nhắn nghiệp vụ được chấp nhận/lưu DB. Lượt script đầu đợi SUBSCRIBE receipt nên timeout vì Spring simple broker không hỗ trợ receipt đó; đổi cách xác nhận bằng DISCONNECT ACK và chạy lại toàn bộ PASS.
8. Cookie logout trên HTTP thật được Tomcat expire bằng Expires; kiểm tra cookie rỗng, có expiry và không còn truy cập được protected route. MockMvc xác nhận maxAge=0 trước khi container serialize cookie.
9. Server test đã nhận SIGTERM, shutdown ứng dụng và pool, cổng 8082 không còn listener. Maven run wrapper báo process exit 143/BUILD FAILURE do dừng chủ động bằng SIGTERM; đây không phải kết quả của lệnh mvn test, vốn BUILD SUCCESS.

Các file test đã cập nhật: `test/java/com/group4/ecommerceplatform/Phase3SecurityTests.java`, `Phase2RegressionTests.java`, và mới `Phase3RegressionTests.java`. Log tạm của lượt cuối: `/private/tmp/pcgear-phase3-final.log`; HTTP/STOMP: `/private/tmp/pcgear-phase3-live.log`.

## Bảo toàn dữ liệu

Chỉ dùng SELECT để chụp số lượng và SHA-256 dữ liệu đã sắp xếp của từng bảng; snapshot trước lượt kiểm thử cuối/HTTP sống và sau cả HTTP sống/lượt Maven cuối cùng trùng nhau toàn bộ 16 bảng. Không dùng rollback để giả lập việc ghi DB; mọi kiểm thử nghiệp vụ ghi dùng repository/service mock. Lượt Maven trước snapshot cũng chỉ có các thao tác đọc trên DB; login/cart count không tạo cart.

`users=4`, `categories=10`, `brands=18`, `products=30`, `product_images=30`, `product_specifications=124`, `carts=0`, `cart_products=0`, `pc_builds=1`, `pc_build_items=8`, `coupons=3`, `orders=5`, `order_details=13`, `transaction_histories=4`, `reviews=3`, `messages=2`.

Assignment_1 và PCGearDB đều còn tồn tại. Không thực thi DDL, INSERT, UPDATE, DELETE hay seed/reset dữ liệu trong lượt review.

## Bàn giao Giai đoạn 4

- Có thể tiếp tục Giai đoạn 4 với kết quả PASS trong phạm vi trên; không có lỗi chặn còn mở từ lượt review này.
- Giữ CSRF metadata/header khi redesign UI và giữ th:action cho form POST; logout phải tiếp tục POST.
- Giữ same-origin SockJS và allowlist STOMP chính xác. Nếu triển khai frontend khác origin phải thiết kế lại origin/CSRF rõ ràng, không mở wildcard.
- Giữ textContent/escape dữ liệu khách hàng trong trang Admin chat và mọi UI mới; không đưa tên khách hoặc tin nhắn vào innerHTML.
- Giữ dependency cache offline hiện tại theo yêu cầu; khi có đợt nâng dependency được phép, nên đồng bộ version test/runtime và chạy lại đầy đủ suite.
- Chưa thử thanh toán cổng MoMo/Gemini thật vì API key chủ động để rỗng; không thực hiện checkout/review/chat persist thật trên DB hiện hữu. Các đường ghi đã được kiểm tra bằng mock và quyền truy cập bằng filter/controller thực tế.
