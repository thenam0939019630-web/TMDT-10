# Hộp thư hỗ trợ

1. Khách đăng nhập, mở nút hỗ trợ và chọn nhân viên. Tin gửi qua STOMP đến `/app/chat.sendToAdmin`. Máy chủ xác định người gửi từ Principal. Gemini tiếp tục dùng `/chat` độc lập.
2. Mỗi khách có một hội thoại. Khi khách gửi lần đầu hoặc gửi lại sau khi đóng, trạng thái là OPEN. Hàng chờ của STAFF ẩn tên và nội dung. Khóa trên bản ghi khách chống tạo trùng. Khóa ghi trên bản ghi hội thoại tuần tự hóa các lượt nhận.
3. Nhân viên chọn mã và nhấn **Tiếp nhận**. Trạng thái chuyển thành IN_PROGRESS. Chỉ người phụ trách và Admin đọc được lịch sử. Mở nội dung khi đang phụ trách sẽ đánh dấu tin đã đọc. Admin xem giám sát không làm mất dấu chưa đọc của nhân viên.
4. Trả lời bằng Enter, xuống dòng bằng Shift+Enter. Trong **Tra cứu sản phẩm**, lọc theo danh mục, mở thông số và chọn **Chèn vào chat**. Kiểm tra nội dung trước khi gửi. Phản hồi được ghi qua POST có CSRF, phát riêng đến khách tại `/user/topic/messages` sau commit. Nhân viên chỉ được đăng ký `/topic/support`, nơi phát tín hiệu tải lại, không phát nội dung. Khi kết nối lại, giao diện tải lại dữ liệu theo quyền. Hộp thư bổ sung đồng bộ 15 giây khi tab đang mở.
5. **Yêu cầu chuyển** ghi lý do và người đề nghị tiếp nhận. Người cũ vẫn phụ trách tới khi Admin vào **Tin nhắn khách hàng**, chọn nhân viên và **Phân công** hoặc **Tiếp quản**. Admin trả lời trực tiếp một hội thoại chờ sẽ tự nhận. Khóa người phụ trách đưa lượt đang xử lý về OPEN.
6. **Kết thúc** chuyển sang CLOSED. Lần mở lại tính một lượt mới, gỡ người cũ và giữ tin nhắn. Người nhận tiếp theo xem được lịch sử hỗ trợ trước đó của cùng khách. Không có API xóa lịch sử.

## Cách đọc báo cáo

Thẻ trên cùng là ảnh chụp trạng thái hiện tại. Bộ lọc ngày, tuần từ thứ Hai hoặc tháng áp dụng cho sự kiện phát sinh trong kỳ, theo giờ ứng dụng. Số hội thoại của mỗi người đếm mã khác nhau có phân công, phản hồi hoặc hoàn thành. Lượt đóng tính cho người được giao lúc đóng, kể cả khi Admin bấm kết thúc. Thời gian xử lý tính từ lúc nhận đầu tiên đến khi đóng, kể cả thời gian chuyển giao. Phản hồi đầu tính từ lúc mở lượt đến trả lời đầu tiên, ghi cho người thực sự trả lời. Chưa phản hồi hoặc chưa đóng không tham gia trung bình tương ứng. Tin cũ được liên kết nhưng không dựng lại số liệu nhân viên trong quá khứ.
