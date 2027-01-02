# Tiến độ PCGear Support

1. Đã đối chiếu 16 bảng thật, source và cấu hình trên feature/staff-support từ 9b36794. H2 ban đầu 131/131, Node thành công. Không thay đổi PCGearDB. Thực hiện trực tiếp theo yêu cầu mới, thay kế hoạch điều phối trước.
2. Kế hoạch mở rộng role, phiên có phiên bản, một hộp thư mỗi khách, liên kết tin cũ.
3. Quản lý STAFF qua DTO và thu hồi phiên.
4. Khóa giao dịch khi phân công, lưu sự kiện theo lượt, STOMP báo cập nhật và tải lại theo quyền.
5–7. Quản trị, portal, tra cứu, thống kê.
8–10. Kiểm thử bảo mật và hồi quy trên H2, SQL riêng và trình duyệt, tài liệu.

Giai đoạn 2 đã chạy H2 131/131, migration hai lần trên PCGearStaffQA27010215 từ schema cũ, 2/2 tin được liên kết.

Giai đoạn 3 đã có API hồ sơ, mật khẩu, khóa và phiên. 131 kiểm thử hồi quy H2 đạt, cần kiểm thử riêng sau khi tích hợp chat.

Giai đoạn 4 đã tích hợp hộp thư và STOMP. H2 131 bài cũ và 3 bài SupportTests riêng đã đạt, gồm tranh chấp nhận hội thoại.

Giai đoạn 5 đã tích hợp menu và quản lý nhân viên. node --check và SupportTests đạt, chờ nghiệm thu trình duyệt.

Giai đoạn 6 đã ghép portal, tra cứu và hộp thư. node --check, 13 bài SupportTests và Phase7EndToEndSmokeTests H2 đạt.

Giai đoạn 7 đã bổ sung thống kê. mvn package trên PCGearStaffQA27010215 đạt 137/137, cần kiểm tra hiển thị bằng trình duyệt.

Giai đoạn 8 đã bổ sung kiểm tra STOMP với phiên cũ, mạo danh, dữ liệu hàng chờ, mật khẩu, lọc STAFF khỏi danh sách khách và khóa sau đổi mật khẩu. Đã xác minh 137 bài H2, 140 bài SQL Server. Migration QA chạy hai lần giữ tài khoản, tin nhắn và tồn kho mẫu. Chrome đã đạt 14 bài với WebSocket trực tiếp, đang kiểm tra lại menu điện thoại.
