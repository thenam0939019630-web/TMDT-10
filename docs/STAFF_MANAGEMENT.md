# Quản lý nhân viên và vận hành trên macOS

## Chuẩn bị

Dùng Java 21, Maven 3.9+, SQL Server cổng 1433. Chạy `java -version` và `mvn -version` để kiểm tra. Bật Docker nếu SQL Server chạy trong container.

- Cài mới bằng [pcgear_db.sql](../database/pcgear_db.sql). File này tạo PCGearDB và dữ liệu mẫu. Không dùng làm bản nâng cấp cho database đang có dữ liệu.
- Nâng cấp bằng [upgrade_pcgear_db.sql](../database/upgrade_pcgear_db.sql) sau khi dừng phiên bản cũ, sao lưu đầy đủ và kiểm tra khả năng phục hồi. Trong công cụ SQL chọn đúng database PCGearDB, chạy toàn bộ script ở chế độ hỗ trợ GO. Script dùng transaction, giữ người dùng và mật khẩu, thêm session_version, support_conversations, support_events và messages.conversation_id. Tên ràng buộc vai trò của schema gốc là ck_users_role.
- Trước và sau nâng cấp, so sánh tổng số tài khoản, tin nhắn và kiểm tra tin chưa ghép. Tin không xác định được khách USER vẫn tồn tại, cần kiểm tra riêng, không tự gán cho người khác.

```sql
SELECT DB_NAME() AS database_name;
SELECT COUNT(*) AS accounts FROM dbo.users;
SELECT COUNT(*) AS messages FROM dbo.messages;
-- Sau nâng cấp
SELECT COUNT(*) AS unlinked FROM dbo.messages WHERE conversation_id IS NULL;
SELECT status,COUNT(*) AS total FROM dbo.support_conversations GROUP BY status;
```

Nếu lỗi kiểm tra, ngừng triển khai và đối chiếu bản sao lưu. Không chạy ứng dụng mới trên schema cũ. Khi quay lại phiên bản cũ cần phối hợp khôi phục database trước lúc cho phép phát sinh giao dịch mới.

## Chạy ứng dụng

Tại thư mục gốc, giữ nguyên file .env đang có. Nếu chưa có, chạy các lệnh dưới rồi điền DB_URL, DB_USERNAME, DB_PASSWORD và SERVER_PORT trong .env bằng trình soạn thảo.

```bash
cp -n .env.example .env
chmod 600 .env
cd E-CommercePlatform
mvn spring-boot:run
```

Spring tự đọc .env ở thư mục cha. Cổng mặc định 8080, có thể đặt SERVER_PORT=8081 nếu trống. Không source file .env bằng shell vì JDBC URL có dấu chấm phẩy. Chỉ dùng tài khoản mẫu trong môi trường phát triển.

## Admin

1. Đăng nhập qua /auth/login, mở **Quản lý nhân viên** ở /admin/staff.
2. Chọn **Thêm nhân viên**, nhập họ tên, email duy nhất, điện thoại 9–15 chữ số có thể bắt đầu bằng + và mật khẩu riêng ít nhất 12 ký tự, tối đa 72 byte UTF-8. Hệ thống cố định vai trò STAFF.
3. Chuyển thông tin đăng nhập qua kênh riêng phù hợp. Yêu cầu nhân viên đổi mật khẩu ngay. Hệ thống chưa bắt buộc đổi ở lần đăng nhập đầu.
4. Tìm theo tên/email, lọc trạng thái, chọn **Sửa** hoặc **Lịch sử**. Đổi email làm hết hiệu lực phiên cũ. **Đặt lại mật khẩu** cần xác nhận mật khẩu hiện tại của Admin. Không thể xem lại mật khẩu cũ.
5. Chọn **Khóa** khi nhân viên nghỉ việc. Hội thoại đang xử lý trở về hàng chờ. Mở khóa không khôi phục phiên cũ. Báo cáo tại /admin/staff/stats.

## Nhân viên

Đăng nhập bằng email riêng để vào /staff/messages. Trên điện thoại nhấn **Menu**. Mở **Tổng quan hỗ trợ** để xem tải công việc, **Tài khoản cá nhân** để đổi mật khẩu, sau đó đăng nhập lại. Xem [quy trình chat](STAFF_CHAT_WORKFLOW.md) để nhận ca, nhắn tin và đề nghị chuyển.

## GitHub

Kiểm tra `git status -sb`, `git diff --check fix/audit-stability...HEAD` và `git log --oneline fix/audit-stability..HEAD`. Sau khi chủ dự án đồng ý, chạy `git push -u origin feature/staff-support`. Tạo pull request với nhánh đích do chủ dự án chọn, đính kèm báo cáo kiểm thử và kế hoạch sao lưu. Không force push.
