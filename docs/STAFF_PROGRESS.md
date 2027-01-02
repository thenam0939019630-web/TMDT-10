# PCGear Store – Nhật ký triển khai hỗ trợ khách hàng

Nhánh feature/staff-support được tạo từ fix/audit-stability tại 9b36794. Thư mục làm việc ban đầu sạch. Giữ nguyên .env cục bộ và dữ liệu PCGearDB.

## Giai đoạn 1 – Chờ điều phối

Lần gọi worker-start từ IDE bị từ chối do thiếu ORCA_TERMINAL_HANDLE. Chưa có dispatch Antigravity hoặc kết quả review. Tiếp tục bằng Codex trong Orca tại TMDT-10. Kiểm tra dispatch hiện có trước khi giao việc.

Phạm vi cần rà soát gồm ràng buộc ck_users_role, quan hệ sender_id và receiver_id trong messages, ChatService truy vấn theo người dùng, SecurityConfig, WebSocketConfig, giao diện và bộ kiểm thử. Yêu cầu kế hoạch chuyển đổi dữ liệu cũ, khóa khi nhận hội thoại, thu hồi phiên HTTP và WebSocket, kiểm thử SQL Server tách biệt. Chỉ sang giai đoạn 2 sau khi Codex duyệt kế hoạch.
