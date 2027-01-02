# Tiến độ PCGear Support

Nhánh feature/staff-support từ fix/audit-stability tại 9b36794. Nhật ký này thay cho kế hoạch cũ trong STAFF_PROGRESS.md. Triển khai trực tiếp trên workspace. Không push, merge hoặc thay đổi schema thật.

| Giai đoạn | Kết quả |
|---|---|
| 1. Phân tích | Đã đọc cấu trúc 16 bảng thật, đăng nhập, phân quyền, chat, UI và test. H2 ban đầu 131 đạt. Giữ users, messages, thêm hội thoại mỗi khách và lịch sử từng lượt |
| 2. Dữ liệu và quyền | Hoàn thành tại 7b3d066. Migration riêng và schema khởi tạo, H2 131 đạt |
| 3. Tài khoản | Hoàn thành tại 9320224. Hồ sơ, khóa, thu hồi phiên. H2 131 đạt |
| 4. Chat | Hoàn thành tại deec171. Khóa giao dịch, lịch sử, chuyển, mở lại và ba bài tích hợp đầu tiên đạt |
| 5. Admin | Hoàn thành tại 9bd4db5. Kiểm tra cú pháp và SupportTests đạt |
| 6. Portal | Hoàn thành tại bd5e72b. Hộp thư, sản phẩm, thông tin cá nhân. 13 bài H2 liên quan đạt |
| 7. Thống kê | Hoàn thành tại f557315. SQL Server QA 137 bài đạt tại thời điểm này |
| 8. Review | Hoàn thành tại 5282193. Sửa phiên, phân quyền, kết nối và menu nhỏ. Bộ mở rộng 137 H2, 140 SQL Server đạt |
| 9. Hồi quy | Hoàn thành tại 8a2e3c2. 14/14 Playwright trên Chrome đạt sau sửa menu. Node đạt |
| 10. Bàn giao | README và bốn tài liệu kèm nhật ký này. Xem STAFF_TEST_REPORT.md để chạy lại và biết giới hạn |

## Khi tiếp tục

Bản QA chạy cục bộ tại http://127.0.0.1:18088 trên PCGearStaffQA27010217 trong phiên kiểm tra. Nếu cần mở lại, tại E-CommercePlatform sau khi đóng tiến trình trước và có file .env cục bộ, dùng lệnh sau.

```bash
DB_URL='jdbc:sqlserver://localhost:1433;databaseName=PCGearStaffQA27010217;encrypt=true;trustServerCertificate=true;' SERVER_PORT=18088 java -jar target/E-CommercePlatform-0.0.1-SNAPSHOT.jar --server.address=127.0.0.1 --server.servlet.session.cookie.name=PCGEARQA
```

Cần sao lưu trước khi nâng cấp PCGearDB. Xem STAFF_MANAGEMENT.md. Chưa triển khai thật, chưa chạy tải lớn, Azure SQL Edge riêng hoặc dịch vụ ngoài dùng khóa thật. Không dùng nhánh này với schema chưa nâng cấp.

## Danh sách file so với 9b36794

A là thêm mới, M là chỉnh sửa.

```text
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/config/SecurityConfig.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/config/WebSocketConfig.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/controllers/socket/ChatController.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/entities/ChatMessage.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/entities/User.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/repositories/ChatMessageRepository.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/repositories/UserRepository.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/security/CustomAuthenticationSuccessHandler.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/security/CustomUserDetails.java
A	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/security/StaffGuard.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/services/admin/impl/UserServiceImpl.java
M	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/services/socket/ChatService.java
A	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/support/AdviceController.java
A	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/support/InboxController.java
A	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/support/StaffController.java
A	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/support/StaffService.java
A	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/support/StaffSessions.java
A	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/support/SupportInbox.java
A	E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/support/SupportReport.java
M	E-CommercePlatform/src/main/resources/static/client/js/chat-admin.js
A	E-CommercePlatform/src/main/resources/static/css/support.css
A	E-CommercePlatform/src/main/resources/static/js/chat-transport.js
A	E-CommercePlatform/src/main/resources/static/js/inbox.js
A	E-CommercePlatform/src/main/resources/static/js/staff.js
A	E-CommercePlatform/src/main/resources/static/js/support-common.js
M	E-CommercePlatform/src/main/resources/templates/admin/fragments/startbar.html
M	E-CommercePlatform/src/main/resources/templates/admin/pages/messages.html
A	E-CommercePlatform/src/main/resources/templates/admin/pages/staff.html
A	E-CommercePlatform/src/main/resources/templates/admin/pages/support-report.html
M	E-CommercePlatform/src/main/resources/templates/client/fragments/chat-admin.html
A	E-CommercePlatform/src/main/resources/templates/staff/messages.html
A	E-CommercePlatform/src/main/resources/templates/support/inbox.html
M	E-CommercePlatform/src/test/java/com/group4/ecommerceplatform/ApplicationTests.java
M	E-CommercePlatform/src/test/java/com/group4/ecommerceplatform/Phase3RegressionTests.java
M	E-CommercePlatform/src/test/java/com/group4/ecommerceplatform/Phase7EndToEndSmokeTests.java
A	E-CommercePlatform/src/test/java/com/group4/ecommerceplatform/SupportTests.java
M	E-CommercePlatform/src/test/resources/h2/data.sql
M	E-CommercePlatform/src/test/resources/h2/schema.sql
M	README.md
M	database/pcgear_db.sql
A	database/staff_support.sql
A	docs/ROLE_PERMISSIONS.md
A	docs/STAFF_CHAT_WORKFLOW.md
A	docs/STAFF_IMPLEMENTATION_PROGRESS.md
A	docs/STAFF_MANAGEMENT.md
A	docs/STAFF_TEST_REPORT.md
M	e2e/helpers.js
M	e2e/playwright.config.js
A	e2e/support.spec.js
```
