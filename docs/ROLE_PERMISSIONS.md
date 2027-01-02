# Quyền truy cập PCGear

| Chức năng | ADMIN | STAFF | USER |
|---|---|---|---|
| Sau đăng nhập | /admin/dashboard | /staff/messages | /products hoặc trang khách đã lưu |
| /admin/** và /api/admin/** | Có | Không | Không |
| /staff/** | Không | Có | Không |
| Tạo, sửa, khóa, đặt lại mật khẩu nhân viên | Có | Không | Không |
| Đổi mật khẩu của mình | Tài khoản | /staff/password | Tài khoản |
| Đăng ký công khai | Chỉ tạo USER | Không trong portal | Chỉ tạo USER |
| Danh sách chờ | Đầy đủ | Mã, thời gian, trạng thái, số tin | Không |
| Nội dung hội thoại | Tất cả | Được giao, kể cả đã đóng nếu còn gán | Của mình |
| Phản hồi hỗ trợ | Có, trừ hội thoại đóng | Chỉ đang phụ trách | Gửi yêu cầu của mình |
| Phân công, tiếp quản | Có | Chỉ nhận hàng chờ và xin chuyển | Không |
| Báo cáo bộ phận | Có | Chỉ tổng quan cá nhân | Không |
| Tra cứu hàng | Quản trị | Đọc thông tin tư vấn | Cửa hàng |
| Quản trị kinh doanh và khách hàng | Có | Không | Không |
| Giỏ, thanh toán, đánh giá, PC Builder | Theo quyền đăng nhập cũ | Không | Có |

Tài nguyên tĩnh công khai không cấp quyền truy cập nghiệp vụ. Spring Security kiểm tra URL và phiên. StaffGuard chỉ cho nhân viên vào portal, tài nguyên giao diện, logout và kết nối chat. API lịch sử của khách không mở cho STAFF. Các thao tác ghi qua HTTP dùng CSRF. Chính sách cùng nguồn của SockJS và ngoại lệ IPN MoMo giữ nguyên.

Thông tin nhân viên được nhận qua các trường hồ sơ chỉ định. Mã nhân viên hiển thị theo khóa chính NV-ID. Không có thao tác xóa. Mật khẩu được băm BCrypt. Khi đổi email, đổi mật khẩu hoặc thay đổi trạng thái, session_version tăng. Phiên cũ bị từ chối ngay cả sau mở khóa và bị hủy khi có yêu cầu tiếp theo. Kết nối của nhân viên bị đóng sau commit trên tiến trình hiện tại.
