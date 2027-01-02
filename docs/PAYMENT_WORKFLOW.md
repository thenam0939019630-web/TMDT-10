# Đối soát thanh toán PCGear

## Khách hàng và cửa hàng

| Sự kiện | Trạng thái thanh toán | Hệ quả |
|---|---|---|
| Tạo đơn QR | UNPAID | Giữ tồn kho, dùng coupon, xóa giỏ trong cùng giao dịch |
| Khách bấm Tôi đã chuyển khoản | PENDING_VERIFICATION | Ghi thời điểm, ngừng hiển thị mã để tránh chuyển lần nữa |
| Admin yêu cầu kiểm tra | UNPAID | Hiện nhắc kiểm tra lại, giữ lịch sử |
| Admin từ chối | FAILED | Chưa được giao, khách có thể báo lại hoặc hủy |
| Admin xác nhận tiền về | PAID | Ghi mã ngân hàng, người xác nhận, thời gian, ghi chú. Được phép chuyển bước giao hàng |
| Hủy khi chưa trả tiền | CANCELLED | Hủy vận chuyển, trả tồn kho và lượt coupon một lần |
| Hủy sau khi trả tiền | REFUND_PENDING | Hủy vận chuyển, trả tồn kho và lượt coupon, lập yêu cầu hoàn tiền |
| Xác nhận tiền đã hoàn | REFUNDED | Ghi mã giao dịch hoàn và Admin thực hiện |

COD giữ trạng thái PENDING ban đầu và quy trình thu tiền hiện hành. Trạng thái vận chuyển độc lập. Đơn được phép hủy trước khi đóng gói theo quy tắc hiện tại. Báo cáo doanh thu chỉ tính đơn PAID chưa hủy vận chuyển.

## Thao tác Admin

1. Đăng nhập Admin và vào /admin/orders. Lọc VietQR và Chờ xác nhận. Tìm theo mã đơn hoặc nội dung đầy đủ như PCGEAR1025. Mở chi tiết.
2. Kiểm tra sao kê tài khoản nhận trong ứng dụng ngân hàng. Đối chiếu giao dịch ghi có thực tế với số tiền, nội dung và đúng đơn. Không dựa vào ảnh chụp của khách.
3. Chọn **Xác nhận đã nhận tiền** khi khớp. Kiểm tra lại số tiền, mã đơn trong hộp thoại, nhập mã giao dịch ngân hàng và ghi chú nội bộ. Mã tham chiếu dài 3–100 ký tự, bắt đầu bằng chữ hoặc số, cho phép dấu chấm, gạch ngang, gạch dưới và gạch chéo. Hệ thống bỏ khoảng trắng ngoài, chuẩn hóa chữ hoa và áp dụng chỉ mục duy nhất cho giao dịch ngân hàng.
4. Nếu chưa khớp, nhập lý do và chọn **Từ chối xác nhận** hoặc **Yêu cầu khách kiểm tra lại**. Khách thấy trạng thái khi tải lại trang, ghi chú nội bộ chỉ hiện trong Admin. Không yêu cầu khách gửi thêm tiền nếu chưa rõ kết quả.
5. Với đơn chờ hoàn, xác minh người nhận và thực hiện hoàn tiền bên ngoài website. Sau khi xác nhận tiền đã đi, chọn **Xác nhận đã hoàn tiền**, nhập mã giao dịch hoàn riêng. Website không thực hiện lệnh chuyển tiền.
6. Đối chiếu bảng giao dịch ở cuối trang. Mã EVENT là sự kiện nội bộ. Các dòng CONFIRM và REFUND chứa mã ngân hàng. Không cộng tất cả các dòng audit để tính doanh thu.

Khách chỉ truy cập QR của mình. STAFF không được vào trang thanh toán hay API Admin. Máy chủ khóa đơn trước khi xử lý, kiểm tra quyền và trạng thái, không nhận số tiền hoặc tài khoản từ trình duyệt. Không tự hết hạn, tự xác nhận hay tự hoàn tiền. Với chuyển khoản muộn sau khi hủy, Admin tra sao kê và xử lý thủ công ngoài luồng, không mở lại đơn đã hủy. Nếu cần xác nhận đơn mà khách chưa báo, yêu cầu khách báo từ trang đơn hàng.

MoMo đã bị loại khỏi checkout. API tạo URL mới bị vô hiệu hóa. Giữ dữ liệu, giao diện lịch sử, return và IPN có xác minh chữ ký cho đơn MoMo cũ. Duy trì cấu hình MoMo trước đây nếu còn giao dịch đang chờ. Không cần MoMo cho VietQR.
